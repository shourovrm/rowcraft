//! The visible part of the active sheet, as the app draws it.

use gridcraft_engine::cf::CfCache;
use gridcraft_engine::core::{CellRef, MAX_COLS, MAX_ROWS, RangeRef, Value};
use gridcraft_engine::model::{Color, Sheet, Underline, Workbook};

use crate::WorkbookSession;
use crate::drawing::{ChartPrim, offset, prim};
use crate::look::{across, argb, color_or, down, edge, look, shown};

/// The most cells one viewport describes: a phone screen zoomed all the way out shows a few
/// thousand, so this only stops a hostile request.
const MAX_VIEW_CELLS: u64 = 40_000;

/// The default font's digit width in sheet units, what General numbers are narrowed by when the
/// app gives none.
const DIGIT_WIDTH: f32 = 7.0;

/// A row or column on screen: its number (0-based), where it starts and how big it is.
#[derive(Debug, Clone, Copy, PartialEq, uniffi::Record)]
pub struct Line {
    pub index: u32,
    pub start: f64,
    pub size: f32,
}

/// A block of cells, inclusive, 0-based.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct CellRange {
    pub first_row: u32,
    pub first_col: u32,
    pub last_row: u32,
    pub last_col: u32,
}

impl From<RangeRef> for CellRange {
    fn from(r: RangeRef) -> Self {
        CellRange { first_row: r.start.row, first_col: r.start.col, last_row: r.end.row, last_col: r.end.col }
    }
}

/// How a border line is drawn.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum Stroke {
    Thin,
    Medium,
    Thick,
    Dashed,
    Dotted,
    Double,
    Hair,
    MediumDashed,
    DashDot,
    MediumDashDot,
    DashDotDot,
    MediumDashDotDot,
    SlantDashDot,
}

/// One side of a cell's border.
#[derive(Debug, Clone, Copy, PartialEq, uniffi::Record)]
pub struct Edge {
    pub stroke: Stroke,
    pub color: i32,
}

/// Where text sits across a cell. `General` puts numbers and dates on the right, text on the
/// left and logical values and errors in the middle ([`CellView::numeric`] tells which).
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum Across {
    General,
    Left,
    Center,
    Right,
    Fill,
    Justify,
    OverSelection,
    Distributed,
}

/// Where text sits down a cell.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum Down {
    Top,
    Center,
    Bottom,
    Justify,
    Distributed,
}

/// A conditional format's data bar: how much of the cell's width it fills and its colour.
#[derive(Debug, Clone, Copy, PartialEq, uniffi::Record)]
pub struct DataBar {
    pub fraction: f32,
    pub color: i32,
    pub gradient: bool,
}

/// A conditional format's icon: its set (such as `3Arrows`) and which of them (0 = lowest).
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CellIcon {
    pub set: String,
    pub index: u32,
}

/// A cell as the grid draws it.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CellView {
    pub row: u32,
    pub col: u32,
    /// What the cell shows, number format applied (a General number narrowed to the column).
    pub text: String,
    pub color: i32,
    /// The text is in the automatic colour (black on white), which a dark grid shows light.
    pub auto_color: bool,
    pub fill: Option<i32>,
    pub font: String,
    /// In points.
    pub size: f32,
    pub bold: bool,
    pub italic: bool,
    /// 0 none, 1 single, 2 double (the accounting underlines draw as these).
    pub underline: u8,
    pub strike: bool,
    pub across: Across,
    pub down: Down,
    /// The value is a number (or a date), which General alignment puts on the right.
    pub numeric: bool,
    /// A logical value or an error, which General alignment centres.
    pub centred: bool,
    pub wrap: bool,
    pub shrink: bool,
    pub indent: u8,
    /// Degrees, -90 to 90, or 255 for text stacked letter by letter.
    pub rotation: i16,
    /// A format that repeats a character to fill the cell (`* ` in a format code): the character.
    pub repeat: Option<String>,
    pub left: Option<Edge>,
    pub top: Option<Edge>,
    pub right: Option<Edge>,
    pub bottom: Option<Edge>,
    pub bar: Option<DataBar>,
    pub icon: Option<CellIcon>,
    pub comment: bool,
    /// The comment is a thread (drawn in another colour than a note's).
    pub threaded_comment: bool,
    pub link: bool,
    pub filter_button: bool,
    /// The filter button's column is filtered (its button shows a funnel).
    pub filtered: bool,
    /// A checkbox cell: whether it is ticked (`None` for other cells).
    pub checkbox: Option<bool>,
    /// A picture placed in the cell (its bytes: [`WorkbookSession::cell_picture`]).
    pub picture: bool,
}

/// A sparkline in a cell: its drawing, in sheet units from the cell's top left corner.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SparklineView {
    pub row: u32,
    pub col: u32,
    pub prims: Vec<ChartPrim>,
}

/// The visible part of the active sheet.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct Viewport {
    pub sheet: u32,
    pub revision: u64,
    /// The rows and columns asked for, hidden ones left out.
    pub rows: Vec<Line>,
    pub cols: Vec<Line>,
    /// The cells that show something: text, a fill, a border, a bar or an icon.
    pub cells: Vec<CellView>,
    /// Merged blocks that reach into the viewport.
    pub merges: Vec<CellRange>,
    /// The sparklines in the viewport's cells.
    pub sparklines: Vec<SparklineView>,
}

#[uniffi::export]
impl WorkbookSession {
    /// The rows `first_row..=last_row` and columns `first_col..=last_col` of the active sheet as
    /// the grid draws them. `digit_width` is the default font's digit width in sheet units at
    /// the app's text size (General numbers are narrowed to fit their column); 0 for the usual.
    pub fn viewport(&self, first_row: u32, first_col: u32, last_row: u32, last_col: u32, digit_width: f32) -> Viewport {
        let Some((wb, si, revision)) = self.snapshot() else {
            return Viewport { sheet: 0, revision: 0, rows: vec![], cols: vec![], cells: vec![], merges: vec![], sparklines: vec![] };
        };
        let digit = if digit_width.is_finite() && digit_width > 0.5 { digit_width } else { DIGIT_WIDTH };
        build_viewport(&wb, si, revision, (first_row, first_col, last_row, last_col), digit)
    }

    /// The encoded bytes (PNG, JPEG…) of the picture placed in cell (`row`, `col`) of the active sheet.
    pub fn cell_picture(&self, row: u32, col: u32) -> Option<Vec<u8>> {
        let (wb, si, _) = self.snapshot()?;
        wb.sheet(si)?.cell_pictures.get(&CellRef::new(row.min(MAX_ROWS - 1), col.min(MAX_COLS - 1))).map(|p| p.data.clone())
    }
}

/// Header cell `c` heads a column with a filter on it (the sheet's AutoFilter or a table's).
fn column_filtered(sh: &Sheet, c: CellRef) -> bool {
    let on = |range: RangeRef, criteria: &[(u32, gridcraft_engine::model::FilterCriterion)]| {
        range.start.row == c.row && range.contains(c) && criteria.iter().any(|(o, _)| *o == c.col - range.start.col)
    };
    sh.autofilter.as_ref().is_some_and(|af| on(af.range, &af.criteria)) || sh.tables.iter().any(|t| t.header_row && on(t.range, &t.filter))
}

/// The lines `first..=last` of an axis, hidden ones left out: (index, start, size).
fn lines(first: u32, last: u32, max: u32, start_of: impl Fn(u32) -> f64, size_of: impl Fn(u32) -> f32) -> Vec<Line> {
    let last = last.min(max.saturating_sub(1));
    let first = first.min(last);
    let mut out = Vec::new();
    let mut at = start_of(first);
    for i in first..=last {
        let size = size_of(i);
        if size > 0.0 {
            out.push(Line { index: i, start: at, size });
        }
        at += f64::from(size);
    }
    out
}

fn build_viewport(wb: &Workbook, si: usize, revision: u64, area: (u32, u32, u32, u32), digit: f32) -> Viewport {
    let (first_row, first_col, last_row, last_col) = area;
    let sheet = u32::try_from(si).unwrap_or(0);
    let Some(sh) = wb.sheet(si) else {
        return Viewport { sheet, revision, rows: vec![], cols: vec![], cells: vec![], merges: vec![], sparklines: vec![] };
    };
    let mut rows = lines(first_row, last_row, MAX_ROWS, |r| sh.row_top(r), |r| sh.row_height(r));
    let mut cols = lines(first_col, last_col, MAX_COLS, |c| sh.col_left(c), |c| sh.col_width(c));
    // a hostile request is cut down to what a screen could show
    while (rows.len() as u64) * (cols.len() as u64) > MAX_VIEW_CELLS {
        if rows.len() >= cols.len() {
            rows.truncate(rows.len() / 2);
        } else {
            cols.truncate(cols.len() / 2);
        }
    }
    let (Some(r0), Some(r1), Some(c0), Some(c1)) = (rows.first(), rows.last(), cols.first(), cols.last()) else {
        return Viewport { sheet, revision, rows, cols, cells: vec![], merges: vec![], sparklines: vec![] };
    };
    let area = RangeRef::new(CellRef::new(r0.index, c0.index), CellRef::new(r1.index, c1.index));
    let merges: Vec<CellRange> = sh.merges.iter().filter(|m| m.intersection(&area).is_some()).map(|m| CellRange::from(*m)).collect();
    let mut cf = CfCache::default();
    let mut cells = Vec::new();
    let has = |lines: &[Line], index: u32| lines.binary_search_by_key(&index, |line| line.index).is_ok();
    // a merged block may reach in from a first cell that is hidden or beyond the edge
    let outside = merges.iter().map(|m| CellRef::new(m.first_row, m.first_col)).filter(|c| !has(&rows, c.row) || !has(&cols, c.col));
    let inside = rows.iter().flat_map(|r| cols.iter().map(|col| CellRef::new(r.index, col.index)));
    for c in inside.chain(outside) {
        // a merged block is drawn by its first cell, across the whole block
        let merge = sh.merge_at(c);
        if merge.is_some_and(|m| m.start != c) {
            continue;
        }
        let width = match merge {
            Some(m) => (sh.col_left(m.end.col.saturating_add(1)) - sh.col_left(m.start.col)) as f32,
            None => sh.col_width(c.col),
        };
        let (style, fill, cfl) = look(wb, si, sh, c, &mut cf);
        let value = sh.value(c);
        let hide = cfl.as_ref().is_some_and(|l| l.hide_value);
        // a picture placed in the cell shows instead of its value
        let picture = sh.cell_pictures.contains_key(&c);
        let (text, fmt_color, numeric, repeat) =
            if value.is_empty() || hide || picture { (String::new(), None, false, None) } else { shown(wb, sh, c, &value, &style, width, digit) };
        let b = &style.borders;
        let (left, top, right, bottom) = (edge(b.left, wb), edge(b.top, wb), edge(b.right, wb), edge(b.bottom, wb));
        let bar = cfl.as_ref().and_then(|l| l.bar).map(|(f, rgb, gradient)| DataBar { fraction: f.clamp(0.0, 1.0), color: argb(rgb), gradient });
        let icon = cfl.as_ref().and_then(|l| l.icon.clone()).map(|(set, i)| CellIcon { set, index: u32::try_from(i).unwrap_or(0) });
        let comment = sh.comments.contains_key(&c);
        let threaded_comment = sh.comments.get(&c).is_some_and(|cm| cm.threaded);
        let link = sh.hyperlinks.contains_key(&c);
        let filter_button = sh.has_filter_button(c);
        let filtered = filter_button && column_filtered(sh, c);
        let checkbox = match value {
            Value::Bool(b) if style.num_fmt.as_str() == "checkbox" => Some(b),
            Value::Empty if style.num_fmt.as_str() == "checkbox" => Some(false),
            _ => None,
        };
        let shows = checkbox.is_some()
            || picture
            || !text.is_empty()
            || fill.is_some()
            || [left, top, right, bottom].iter().any(Option::is_some)
            || bar.is_some()
            || icon.is_some()
            || comment
            || filter_button;
        if !shows {
            continue;
        }
        let font = &style.font;
        let a = &style.align;
        cells.push(CellView {
            row: c.row,
            col: c.col,
            text,
            color: fmt_color.unwrap_or_else(|| color_or(font.color, wb, [0, 0, 0])),
            auto_color: fmt_color.is_none() && font.color == Color::Auto,
            fill,
            font: font.name.clone(),
            size: font.size,
            bold: font.bold,
            italic: font.italic,
            underline: match font.underline {
                Underline::None => 0,
                Underline::Double | Underline::DoubleAccounting => 2,
                _ => 1,
            },
            strike: font.strike,
            across: across(a.h),
            down: down(a.v),
            numeric,
            centred: matches!(value, Value::Bool(_) | Value::Error(_)),
            wrap: a.wrap,
            shrink: a.shrink,
            indent: a.indent,
            rotation: a.rotation,
            repeat: repeat.map(String::from),
            left,
            top,
            right,
            bottom,
            bar,
            icon,
            comment,
            threaded_comment,
            link,
            filter_button,
            filtered,
            checkbox,
            picture,
        });
    }
    // sparklines, drawn inside their cells with a small margin
    let mut sparklines = Vec::new();
    for sp in sh.sparklines.iter().filter(|sp| area.contains(sp.cell)).take(2_000) {
        let (Some(r), Some(c)) = (rows.iter().find(|l| l.index == sp.cell.row), cols.iter().find(|l| l.index == sp.cell.col)) else { continue };
        let (w, h) = ((c.size - 6.0).max(1.0), (r.size - 6.0).max(1.0));
        let vals: Vec<Option<f64>> = match gridcraft_engine::calc::evaluate(wb, si, sp.cell, &sp.source) {
            Value::Array(a) => a.data.iter().take(10_000).map(Value::as_f64).collect(),
            v => vec![v.as_f64()],
        };
        let rgb = sp.color.resolve(&wb.theme).unwrap_or([0x2B, 0x7C, 0xD3]);
        let prims = gridcraft_chart::render_sparkline(sp.kind, &vals, [rgb[0], rgb[1], rgb[2], 255], sp.markers, w, h);
        // moved in by the margin, so the drawing is in the cell's own space
        let prims = prims.into_iter().map(|p| offset(prim(p), 3.0, 3.0)).collect();
        sparklines.push(SparklineView { row: sp.cell.row, col: sp.cell.col, prims });
    }
    Viewport { sheet, revision, rows, cols, cells, merges, sparklines }
}
