//! The list a column's filter button opens.

use std::sync::Arc;

use gridcraft_engine::core::{CellRef, MAX_COLS, MAX_ROWS, RangeRef};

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
    /// for its filter list. A table gets its filter when it is first asked for.
    pub fn filter_column(&self, row: u32, col: u32) -> Vec<FilterValue> {
        let mut s = self.lock();
        let Some(d) = s.active() else { return vec![] };
        let si = d.wb.active_sheet();
        let c = CellRef::new(row.min(MAX_ROWS - 1), col.min(MAX_COLS - 1));
        // a table's filter covers its header and data rows, not its totals row
        let table = d.wb.active().and_then(|sh| {
            if sh.autofilter.is_some() {
                return None;
            }
            let t = sh.table_at(c)?;
            let end = t.data_range().map_or(t.range.end, |r| r.end);
            Some(RangeRef::new(t.range.start, end))
        });
        if let Some(r) = table {
            // a table's header buttons filter through the sheet's filter, made over the table
            if let Some(d) = s.active_mut() {
                let wb = Arc::make_mut(&mut d.wb);
                if let Some(sh) = wb.sheet_mut(si) {
                    sh.autofilter = Some(gridcraft_engine::model::AutoFilter { range: r, criteria: vec![] });
                }
            }
        }
        let Some(d) = s.active() else { return vec![] };
        gridcraft_engine::cmd::data::filter_values(&d.wb, si, c.col)
            .into_iter()
            .take(10_000)
            .map(|(text, shown)| FilterValue { text, shown })
            .collect()
    }
}
