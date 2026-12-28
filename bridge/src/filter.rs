//! The list a column's filter button opens.

use std::sync::Arc;

use gridcraft_engine::core::{CellRef, MAX_COLS, MAX_ROWS, RangeRef};
use gridcraft_engine::model::{AutoFilter, Sheet, Workbook};

use crate::WorkbookSession;
use crate::look::argb;

/// The colours a filter column can be filtered by, in the order they appear. `None` is no fill, or
/// the automatic text colour.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FilterColors {
    pub fills: Vec<Option<i32>>,
    pub texts: Vec<Option<i32>>,
}

/// A value of a filter column's list, and whether rows with it show.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FilterValue {
    pub text: String,
    pub shown: bool,
}

#[uniffi::export]
impl WorkbookSession {
    /// The values of the filter column at (`row`, `col`) (a filter's or a table's header cell),
    /// for its filter list.
    pub fn filter_column(&self, row: u32, col: u32) -> Vec<FilterValue> {
        let Some(wb) = self.with_filter_at(row, col) else { return vec![] };
        let values = gridcraft_engine::cmd::data::filter_values(&wb, wb.active_sheet(), col);
        values.into_iter().take(10_000).map(|(text, shown)| FilterValue { text, shown }).collect()
    }

    /// The colours shown in the filter column at (`row`, `col`).
    pub fn filter_colors(&self, row: u32, col: u32) -> FilterColors {
        let mut colors = FilterColors { fills: vec![], texts: vec![] };
        let Some(wb) = self.with_filter_at(row, col) else { return colors };
        for shown in gridcraft_engine::cmd::data::filter_colors(&wb, wb.active_sheet(), col) {
            let (fill, text) = (shown.fill.map(argb), shown.font.map(argb));
            if !colors.fills.contains(&fill) {
                colors.fills.push(fill);
            }
            if !colors.texts.contains(&text) {
                colors.texts.push(text);
            }
        }
        colors
    }
}

impl WorkbookSession {
    /// The workbook with the filter that has a header cell at (`row`, `col`). The engine reads the
    /// sheet's filter only, so a table's filter is put on a copy.
    fn with_filter_at(&self, row: u32, col: u32) -> Option<Arc<Workbook>> {
        let (mut wb, sheet, _) = self.snapshot()?;
        let header = CellRef::new(row.min(MAX_ROWS - 1), col.min(MAX_COLS - 1));
        if let Some(filter) = table_filter(wb.sheet(sheet)?, header) {
            Arc::make_mut(&mut wb).sheet_mut(sheet)?.autofilter = Some(filter);
        }
        Some(wb)
    }
}

/// The filter a table's header buttons work with, when the sheet has none: over the table's header
/// and data rows, not its totals row.
fn table_filter(sheet: &Sheet, header: CellRef) -> Option<AutoFilter> {
    if sheet.autofilter.is_some() {
        return None;
    }
    let table = sheet.table_at(header)?;
    let end = table.data_range().map_or(table.range.end, |data| data.end);
    Some(AutoFilter { range: RangeRef::new(table.range.start, end), criteria: table.filter.clone() })
}
