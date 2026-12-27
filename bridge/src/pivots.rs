//! The pivot table around the active cell.

use crate::WorkbookSession;

/// The PivotTable the active cell is in, as its tab shows it.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct PivotInfo {
    pub name: String,
    /// `compact`, `outline` or `tabular`.
    pub layout: String,
    pub grand_totals_rows: bool,
    pub grand_totals_cols: bool,
    /// `none`, `top` or `bottom`.
    pub subtotals: String,
    /// `PivotStyleLight16`…
    pub style: String,
    pub show_headers: bool,
}

#[uniffi::export]
impl WorkbookSession {
    /// The PivotTable the active cell is in, if any.
    pub fn pivot_info(&self) -> Option<PivotInfo> {
        let s = self.lock();
        let d = s.active()?;
        let at = d.selection.active;
        let pt = d.wb.active()?.pivots.iter().find(|pt| pt.last_range.is_some_and(|r| r.contains(at)))?;
        Some(PivotInfo {
            name: pt.name.clone(),
            layout: match pt.layout {
                gridcraft_engine::model::PivotLayout::Compact => "compact",
                gridcraft_engine::model::PivotLayout::Outline => "outline",
                gridcraft_engine::model::PivotLayout::Tabular => "tabular",
            }
            .into(),
            grand_totals_rows: pt.grand_totals_rows,
            grand_totals_cols: pt.grand_totals_cols,
            subtotals: if !pt.subtotals {
                "none"
            } else if pt.subtotals_top {
                "top"
            } else {
                "bottom"
            }
            .into(),
            style: pt.style.clone(),
            show_headers: pt.show_headers,
        })
    }
}
