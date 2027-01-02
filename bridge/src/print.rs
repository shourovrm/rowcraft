//! The pages the active sheet prints on. The app draws them, with the phone's fonts: the engine's
//! own PDF holds only letters that the PDF format's built-in fonts have, which Bangla's are not.

use std::sync::Arc;

use gridcraft_engine::cmd::print::{HfContext, PrintOptions, SheetLayout, expand_header_footer, hf_date_time, layouts};
use gridcraft_engine::core::{CellRef, MAX_COLS, MAX_ROWS, RangeRef};
use gridcraft_engine::model::{Orientation, PrintSettings, Sheet, paper};

use crate::WorkbookSession;
use crate::drawing::TextAnchor;
use crate::grid::CellRange;

const POINTS_PER_UNIT: f32 = 0.75;
const HEADER_TEXT_SIZE: f32 = 10.0;

/// Which cells are printed.
#[derive(Debug, Clone, PartialEq, uniffi::Enum)]
pub enum PrintWhat {
    /// The active sheet's print area, or all of the sheet when it has none.
    PrintArea,
    /// All of the active sheet.
    Sheet,
    Cells {
        ranges: Vec<CellRange>,
    },
    /// Every visible sheet, each as its own print area says.
    Workbook,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum PrintFit {
    ActualSize,
    PageWide,
    OnePage,
}

/// A paper as it lies in the printer, in points: landscape when it is wider than high.
#[derive(Debug, Clone, Copy, PartialEq, uniffi::Record)]
pub struct PrintPaper {
    pub width: f32,
    pub height: f32,
}

/// What to print and how. An empty setting is the sheet's own page setup.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct PrintChoice {
    pub what: PrintWhat,
    pub fit: Option<PrintFit>,
    pub landscape: Option<bool>,
    /// Goes before `landscape`. A size the engine has no name for only turns the sheet's paper.
    pub paper: Option<PrintPaper>,
    pub gridlines: Option<bool>,
    pub headings: Option<bool>,
}

/// One printed page. Its measures are in points, from the page's top left corner.
#[derive(Debug, Clone, uniffi::Record)]
pub struct PrintPage {
    pub sheet: u32,
    pub width: f32,
    pub height: f32,
    /// The points a sheet unit takes.
    pub scale: f32,
    pub gridlines: bool,
    /// The room for row numbers and column letters beside the cells; zero when they are not printed.
    pub heading_width: f32,
    pub heading_height: f32,
    /// The page's own cells, and the heading rows and columns repeated beside them.
    pub blocks: Vec<PrintBlock>,
    pub texts: Vec<PrintText>,
}

/// Cells and where they go.
#[derive(Debug, Clone, uniffi::Record)]
pub struct PrintBlock {
    pub cells: CellRange,
    pub x: f32,
    pub y: f32,
    pub width: f32,
    pub height: f32,
    /// Whether column letters go above it, and row numbers left of it, when they are printed.
    pub letters: bool,
    pub numbers: bool,
}

/// A line of the page's header or footer; `y` is its baseline.
#[derive(Debug, Clone, uniffi::Record)]
pub struct PrintText {
    pub text: String,
    pub x: f32,
    pub y: f32,
    pub across: TextAnchor,
    pub size: f32,
    pub bold: bool,
    pub italic: bool,
}

#[uniffi::export]
impl WorkbookSession {
    /// The pages to print. Headers may show `file_name`.
    pub fn print_pages(&self, file_name: String, choice: PrintChoice) -> Vec<PrintPage> {
        let Some((mut wb, _, _)) = self.snapshot() else { return vec![] };
        for sheet in &mut Arc::make_mut(&mut wb).sheets {
            apply(&choice, &mut Arc::make_mut(sheet).print);
        }
        let ranges = match &choice.what {
            PrintWhat::Cells { ranges } => ranges.iter().filter_map(|range| printed(wb.active()?, range)).collect(),
            _ => vec![],
        };
        // The engine takes no ranges to mean the print area.
        if ranges.is_empty() && matches!(choice.what, PrintWhat::Cells { .. }) {
            return vec![];
        }
        let options = PrintOptions { all_sheets: choice.what == PrintWhat::Workbook, ranges, fit_to_page: None };
        let layouts = layouts(&wb, &options);
        let count = layouts.iter().map(|layout| layout.pages.len()).sum();
        let (date, time) = hf_date_time(&wb);
        let mut pages: Vec<PrintPage> = Vec::new();
        for layout in layouts {
            let Some(sheet) = wb.sheet(layout.sheet) else { continue };
            let scale = layout.scale * POINTS_PER_UNIT;
            for (index, (row_band, col_band)) in layout.pages.iter().enumerate() {
                let (rows, cols) = (layout.row_bands[*row_band], layout.col_bands[*col_band]);
                let context = HfContext {
                    page: pages.len() + 1,
                    pages: count,
                    sheet: sheet.name.clone(),
                    file: file_name.clone(),
                    path: String::new(),
                    date: date.clone(),
                    time: time.clone(),
                };
                pages.push(PrintPage {
                    sheet: layout.sheet as u32,
                    width: layout.page_w,
                    height: layout.page_h,
                    scale,
                    gridlines: layout.settings.gridlines,
                    heading_width: layout.heading_w * scale,
                    heading_height: layout.heading_h * scale,
                    blocks: blocks(sheet, &layout, rows, cols),
                    texts: texts(&layout, &context, index == 0),
                });
            }
        }
        pages
    }
}

/// The cells to print of a selection: of whole rows or columns, only those in use.
fn printed(sheet: &Sheet, range: &CellRange) -> Option<RangeRef> {
    let selected = RangeRef::new(CellRef::new(range.first_row, range.first_col), CellRef::new(range.last_row, range.last_col));
    let whole = range.last_row == MAX_ROWS - 1 || range.last_col == MAX_COLS - 1;
    if whole { selected.intersection(&sheet.used_range()?) } else { Some(selected) }
}

fn apply(choice: &PrintChoice, settings: &mut PrintSettings) {
    if choice.what == PrintWhat::Sheet {
        settings.print_area = None;
    }
    // The engine says Letter for a sheet that names no paper, and A4 is likelier then. A sheet set
    // to Letter looks the same, so it gets A4 too.
    if matches!(settings.paper.as_str(), "" | "Letter") {
        settings.paper = "A4".into();
    }
    if let Some(PrintPaper { width, height }) = choice.paper
        && let Some(name) = paper::for_size(width.min(height), width.max(height))
    {
        settings.paper = name.into();
    }
    if let Some(landscape) = choice.paper.map(|paper| paper.width > paper.height).or(choice.landscape) {
        settings.orientation = if landscape { Orientation::Landscape } else { Orientation::Portrait };
    }
    match choice.fit {
        Some(PrintFit::ActualSize) => (settings.fit_to, settings.scale) = (None, 100),
        Some(PrintFit::PageWide) => settings.fit_to = Some((1, 0)),
        Some(PrintFit::OnePage) => settings.fit_to = Some((1, 1)),
        None => {}
    }
    settings.gridlines = choice.gridlines.unwrap_or(settings.gridlines);
    settings.headings = choice.headings.unwrap_or(settings.headings);
}

/// The first and last of some rows or columns.
type Band = (u32, u32);

/// The repeated titles that come before `band`, then the band.
fn with_titles(titles: Option<Band>, band: Band) -> Vec<Band> {
    let repeated = titles.filter(|(first, _)| *first < band.0).map(|(first, last)| (first, last.min(band.0 - 1)));
    repeated.into_iter().chain([band]).collect()
}

fn blocks(sheet: &Sheet, layout: &SheetLayout, rows: Band, cols: Band) -> Vec<PrintBlock> {
    let scale = layout.scale * POINTS_PER_UNIT;
    let height = |(first, last): Band| (first..=last).map(|row| sheet.row_height(row)).sum::<f32>() * scale;
    let width = |(first, last): Band| (first..=last).map(|col| sheet.col_width(col)).sum::<f32>() * scale;
    let rows = with_titles(layout.title_rows, rows);
    let cols = with_titles(layout.title_cols, cols);
    let [left, right, top, bottom, ..] = layout.margins;
    let (heading_width, heading_height) = (layout.heading_w * scale, layout.heading_h * scale);
    let spare_width = layout.page_w - left - right - heading_width - cols.iter().map(|band| width(*band)).sum::<f32>();
    let spare_height = layout.page_h - top - bottom - heading_height - rows.iter().map(|band| height(*band)).sum::<f32>();
    let start_x = heading_width + if layout.settings.center_h { left + (spare_width / 2.0).max(0.0) } else { left };
    let mut y = heading_height + if layout.settings.center_v { top + (spare_height / 2.0).max(0.0) } else { top };
    let mut blocks = Vec::new();
    for (row_index, row) in rows.into_iter().enumerate() {
        let mut x = start_x;
        for (col_index, col) in cols.iter().enumerate() {
            let cells = RangeRef::new(CellRef::new(row.0, col.0), CellRef::new(row.1, col.1)).into();
            blocks.push(PrintBlock { cells, x, y, width: width(*col), height: height(row), letters: row_index == 0, numbers: col_index == 0 });
            x += width(*col);
        }
        y += height(row);
    }
    blocks
}

fn texts(layout: &SheetLayout, context: &HfContext, first: bool) -> Vec<PrintText> {
    let [left, right, _, _, header_margin, footer_margin] = layout.margins;
    let anchors = [(left, TextAnchor::Start), (layout.page_w / 2.0, TextAnchor::Middle), (layout.page_w - right, TextAnchor::End)];
    let kind = layout.settings.hf_page(first, context.page);
    let text_scale = if layout.settings.hf_scale_with_doc { layout.scale } else { 1.0 };
    let mut texts = Vec::new();
    for footer in [false, true] {
        let sections = expand_header_footer(layout.settings.hf(kind, footer), context);
        for (section, (x, across)) in sections.into_iter().zip(anchors) {
            let size = section.size.unwrap_or(HEADER_TEXT_SIZE) * text_scale;
            let lines: Vec<&str> = section.text.lines().collect();
            for (index, line) in lines.iter().enumerate() {
                let y = if footer {
                    layout.page_h - footer_margin - size * (0.2 + 1.2 * (lines.len() - 1 - index) as f32)
                } else {
                    header_margin + size * (0.8 + 1.2 * index as f32)
                };
                texts.push(PrintText { text: (*line).into(), x, y, across, size, bold: section.bold, italic: section.italic });
            }
        }
    }
    texts
}
