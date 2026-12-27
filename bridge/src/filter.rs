//! The list a column's filter button opens.

use std::sync::Arc;

use gridcraft_engine::core::{CellRef, MAX_COLS, MAX_ROWS, RangeRef};
use gridcraft_engine::model::{AutoFilter, Sheet};

use crate::WorkbookSession;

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
        let s = self.lock();
        let Some(d) = s.active() else { return vec![] };
        let si = d.wb.active_sheet();
        let c = CellRef::new(row.min(MAX_ROWS - 1), col.min(MAX_COLS - 1));
        // The engine lists values of the sheet's filter only, so a table's filter is put on a copy.
        let mut wb = Arc::clone(&d.wb);
        if let Some(filter) = d.wb.active().and_then(|sh| table_filter(sh, c))
            && let Some(sh) = Arc::make_mut(&mut wb).sheet_mut(si)
        {
            sh.autofilter = Some(filter);
        }
        gridcraft_engine::cmd::data::filter_values(&wb, si, c.col).into_iter().take(10_000).map(|(text, shown)| FilterValue { text, shown }).collect()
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
