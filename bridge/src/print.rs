//! The pages the active sheet prints on. The app draws them, with the phone's fonts: the engine's
//! own PDF holds only letters that the PDF format's built-in fonts have, which Bangla's are not.

use gridcraft_engine::cmd::print::{HfContext, PrintOptions, SheetLayout, expand_header_footer, hf_date_time, layouts};
use gridcraft_engine::core::{CellRef, RangeRef};
use gridcraft_engine::model::Sheet;

use crate::WorkbookSession;
use crate::drawing::TextAnchor;
use crate::grid::CellRange;

const POINTS_PER_UNIT: f32 = 0.75;
const HEADER_TEXT_SIZE: f32 = 10.0;

/// One printed page. Its measures are in points, from the page's top left corner.
#[derive(Debug, Clone, uniffi::Record)]
pub struct PrintPage {
    pub width: f32,
    pub height: f32,
    /// The points a sheet unit takes.
    pub scale: f32,
    pub gridlines: bool,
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
    /// The active sheet's pages, as its page setup says. Headers may show `file_name`.
    pub fn print_pages(&self, file_name: String) -> Vec<PrintPage> {
        let Some((wb, _, _)) = self.snapshot() else { return vec![] };
        let (date, time) = hf_date_time(&wb);
        let mut pages = Vec::new();
        for layout in layouts(&wb, &PrintOptions::default()) {
            let Some(sheet) = wb.sheet(layout.sheet) else { continue };
            for (index, (row_band, col_band)) in layout.pages.iter().enumerate() {
                let (rows, cols) = (layout.row_bands[*row_band], layout.col_bands[*col_band]);
                let context = HfContext {
                    page: index + 1,
                    pages: layout.pages.len(),
                    sheet: sheet.name.clone(),
                    file: file_name.clone(),
                    path: String::new(),
                    date: date.clone(),
                    time: time.clone(),
                };
                pages.push(PrintPage {
                    width: layout.page_w,
                    height: layout.page_h,
                    scale: layout.scale * POINTS_PER_UNIT,
                    gridlines: layout.settings.gridlines,
                    blocks: blocks(sheet, &layout, rows, cols),
                    texts: texts(&layout, &context),
                });
            }
        }
        pages
    }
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
    let spare_width = layout.page_w - left - right - cols.iter().map(|band| width(*band)).sum::<f32>();
    let spare_height = layout.page_h - top - bottom - rows.iter().map(|band| height(*band)).sum::<f32>();
    let start_x = if layout.settings.center_h { left + (spare_width / 2.0).max(0.0) } else { left };
    let mut y = if layout.settings.center_v { top + (spare_height / 2.0).max(0.0) } else { top };
    let mut blocks = Vec::new();
    for row in rows {
        let mut x = start_x;
        for col in &cols {
            let cells = RangeRef::new(CellRef::new(row.0, col.0), CellRef::new(row.1, col.1)).into();
            blocks.push(PrintBlock { cells, x, y, width: width(*col), height: height(row) });
            x += width(*col);
        }
        y += height(row);
    }
    blocks
}

fn texts(layout: &SheetLayout, context: &HfContext) -> Vec<PrintText> {
    let [left, right, _, _, header_margin, footer_margin] = layout.margins;
    let anchors = [(left, TextAnchor::Start), (layout.page_w / 2.0, TextAnchor::Middle), (layout.page_w - right, TextAnchor::End)];
    let kind = layout.settings.hf_page(context.page == 1, context.page);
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
