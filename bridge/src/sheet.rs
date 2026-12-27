//! The active sheet's layout, and where its rows and columns are.

use gridcraft_engine::core::{MAX_COLS, MAX_ROWS, RangeRef};
use gridcraft_engine::model::Sheet;

use crate::WorkbookSession;

/// The active sheet's layout and view settings.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SheetView {
    pub default_col_width: f32,
    pub default_row_height: f32,
    /// Frozen rows at the top and columns at the left (0: none).
    pub frozen_rows: u32,
    pub frozen_cols: u32,
    /// One past the used range's last row and column (0 for an empty sheet).
    pub used_rows: u32,
    pub used_cols: u32,
    pub max_rows: u32,
    pub max_cols: u32,
    pub gridlines: bool,
    pub headings: bool,
    pub right_to_left: bool,
    /// The sheet's zoom, in percent.
    pub zoom: u32,
    /// The rows a filter is narrowing (their numbers show in blue), first and last.
    pub filtered_rows: Option<RowSpan>,
    /// The sheet has an AutoFilter (its buttons are up).
    pub autofilter: bool,
    /// Show Formulas: cells show their formulas rather than their values.
    pub show_formulas: bool,
    /// The deepest outline level of the rows and of the columns (0: no outline), and their
    /// groups (Data > Group), inner groups before the groups around them.
    pub row_levels: u8,
    pub col_levels: u8,
    pub row_groups: Vec<OutlineGroupView>,
    pub col_groups: Vec<OutlineGroupView>,
}

/// An outline group: lines `start..=end` at outline level `level` or deeper. Its − / + button
/// sits on the line after `end`, and `collapsed` says its detail is hidden.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct OutlineGroupView {
    pub level: u8,
    pub start: u32,
    pub end: u32,
    pub collapsed: bool,
}

/// Rows `first..=last`, 0-based.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct RowSpan {
    pub first: u32,
    pub last: u32,
}

/// A cell under a point.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct CellAt {
    pub row: u32,
    pub col: u32,
}

#[uniffi::export]
impl WorkbookSession {
    /// The active sheet's sizes and view settings.
    pub fn sheet_view(&self) -> SheetView {
        let Some((wb, si, _)) = self.snapshot() else { return empty_view() };
        let Some(sh) = wb.sheet(si) else { return empty_view() };
        let used = sh.used_range();
        let (fr, fc) = sh.freeze.unwrap_or((0, 0));
        SheetView {
            default_col_width: sh.default_col_width,
            default_row_height: sh.default_row_height,
            frozen_rows: fr,
            frozen_cols: fc,
            used_rows: used.map_or(0, |u| u.end.row.saturating_add(1)),
            used_cols: used.map_or(0, |u| u.end.col.saturating_add(1)),
            max_rows: MAX_ROWS,
            max_cols: MAX_COLS,
            gridlines: sh.show_gridlines,
            headings: sh.show_headings,
            right_to_left: sh.right_to_left,
            zoom: u32::from(sh.zoom),
            filtered_rows: filtered_rows(sh),
            autofilter: sh.autofilter.is_some(),
            show_formulas: sh.show_formulas,
            row_levels: gridcraft_engine::outline::max_level(&sh.rows),
            col_levels: gridcraft_engine::outline::max_level(&sh.cols),
            row_groups: outline_groups(&sh.rows),
            col_groups: outline_groups(&sh.cols),
        }
    }

    /// Where row `row` starts, from the sheet's top.
    pub fn row_top(&self, row: u32) -> f64 {
        self.snapshot().and_then(|(wb, si, _)| wb.sheet(si).map(|sh| sh.row_top(row.min(MAX_ROWS)))).unwrap_or(0.0)
    }

    /// Where column `col` starts, from the sheet's left.
    pub fn col_left(&self, col: u32) -> f64 {
        self.snapshot().and_then(|(wb, si, _)| wb.sheet(si).map(|sh| sh.col_left(col.min(MAX_COLS)))).unwrap_or(0.0)
    }

    /// The cell under the point (`x`, `y`), from the sheet's top left corner.
    pub fn cell_at(&self, x: f64, y: f64) -> CellAt {
        let finite = |v: f64| if v.is_finite() { v.max(0.0) } else { 0.0 };
        match self.snapshot().and_then(|(wb, si, _)| wb.sheet(si).map(|sh| (sh.row_at(finite(y)), sh.col_at(finite(x))))) {
            Some((row, col)) => CellAt { row, col },
            None => CellAt { row: 0, col: 0 },
        }
    }
}

fn empty_view() -> SheetView {
    SheetView {
        default_col_width: gridcraft_engine::model::DEFAULT_COL_WIDTH,
        default_row_height: gridcraft_engine::model::DEFAULT_ROW_HEIGHT,
        frozen_rows: 0,
        frozen_cols: 0,
        used_rows: 0,
        used_cols: 0,
        max_rows: MAX_ROWS,
        max_cols: MAX_COLS,
        gridlines: true,
        headings: true,
        right_to_left: false,
        zoom: 100,
        filtered_rows: None,
        autofilter: false,
        show_formulas: false,
        row_levels: 0,
        col_levels: 0,
        row_groups: vec![],
        col_groups: vec![],
    }
}

fn outline_groups(lines: &std::collections::BTreeMap<u32, gridcraft_engine::model::LineInfo>) -> Vec<OutlineGroupView> {
    gridcraft_engine::outline::groups(lines)
        .into_iter()
        .take(10_000)
        .map(|g| OutlineGroupView { level: g.level, start: g.start, end: g.end, collapsed: g.collapsed })
        .collect()
}

/// The data rows under a filter that has criteria (the sheet's AutoFilter, else a table's).
fn filtered_rows(sh: &Sheet) -> Option<RowSpan> {
    let span = |r: RangeRef| (r.end.row > r.start.row).then(|| RowSpan { first: r.start.row + 1, last: r.end.row });
    if let Some(af) = sh.autofilter.as_ref().filter(|af| !af.criteria.is_empty()) {
        return span(af.range);
    }
    sh.tables.iter().find(|t| !t.filter.is_empty() && t.header_row).and_then(|t| span(t.range))
}
