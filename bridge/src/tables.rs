//! The table around the active cell, and its rows as forms.

use gridcraft_engine::core::CellRef;
use gridcraft_engine::model::TotalsFn;

use crate::WorkbookSession;
use crate::grid::CellRange;

/// The table the active cell is in: its name, style and style options, where it is, and where the
/// active cell is in it.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct TableInfo {
    pub name: String,
    pub style: String,
    pub header_row: bool,
    pub totals_row: bool,
    pub banded_rows: bool,
    pub banded_cols: bool,
    pub first_col: bool,
    pub last_col: bool,
    pub range: CellRange,
    /// The active cell is in the header row.
    pub in_header: bool,
    /// The column the active cell totals, when it is in the total row, and its function there
    /// (`sum`, `average`… as `table.totalFunction` takes them; "" for none or a label).
    pub total_column: Option<String>,
    pub total_function: String,
}

/// The table the active cell is in, as Cards View shows it: its name, its column names, and its
/// data rows (hidden and filtered-out ones left out).
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct TableCards {
    pub name: String,
    pub fields: Vec<String>,
    /// The table's first column on the sheet (0-based); field `i` is in column `first_col + i`.
    pub first_col: u32,
    pub cards: Vec<TableCard>,
    /// The table has more rows than were sent.
    pub more: bool,
}

/// One data row of a table: its row on the sheet (0-based) and its values as the cells show them,
/// in field order.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct TableCard {
    pub row: u32,
    pub values: Vec<String>,
}

/// The most rows and fields Cards View is sent.
const MAX_CARDS: usize = 5_000;

const MAX_CARD_FIELDS: u32 = 100;

#[uniffi::export]
impl WorkbookSession {
    /// The table the active cell is in, if any.
    pub fn table_info(&self) -> Option<TableInfo> {
        let s = self.lock();
        let d = s.active()?;
        let c = d.selection.active;
        let t = d.wb.active()?.table_at(c)?;
        let total = (t.totals_row && c.row == t.range.end.row).then(|| t.columns.get((c.col - t.range.start.col) as usize)).flatten();
        let total_function = match total.map(|col| col.totals) {
            Some(TotalsFn::Average) => "average",
            Some(TotalsFn::Count) => "count",
            Some(TotalsFn::CountNums) => "countNums",
            Some(TotalsFn::Max) => "max",
            Some(TotalsFn::Min) => "min",
            Some(TotalsFn::Sum) => "sum",
            Some(TotalsFn::StdDev) => "stdDev",
            Some(TotalsFn::Var) => "var",
            _ => "",
        };
        Some(TableInfo {
            name: t.name.clone(),
            style: t.style.clone(),
            header_row: t.header_row,
            totals_row: t.totals_row,
            banded_rows: t.banded_rows,
            banded_cols: t.banded_cols,
            first_col: t.first_col,
            last_col: t.last_col,
            range: t.range.into(),
            in_header: t.header_row && c.row == t.range.start.row,
            total_column: total.map(|col| col.name.clone()),
            total_function: total_function.into(),
        })
    }

    /// The table the active cell is in, as cards: at most 5,000 rows of 100 fields, each value cut
    /// to 1,000 characters.
    pub fn table_cards(&self) -> Option<TableCards> {
        let s = self.lock();
        let d = s.active()?;
        let sh = d.wb.active()?;
        let t = sh.table_at(d.selection.active)?;
        let first = t.range.start.col;
        let last = t.range.end.col.min(first.saturating_add(MAX_CARD_FIELDS - 1));
        let fields = (first..=last)
            .enumerate()
            .map(|(i, c)| {
                t.columns.get(i).map(|col| col.name.clone()).unwrap_or_else(|| {
                    // a table without a header row still names its columns
                    format!("Column{}", c - first + 1)
                })
            })
            .collect();
        let mut cards = Vec::new();
        let mut more = false;
        if let Some(data) = t.data_range() {
            for row in data.start.row..=data.end.row {
                if sh.is_row_hidden(row) {
                    continue;
                }
                if cards.len() >= MAX_CARDS {
                    more = true;
                    break;
                }
                let values = (first..=last)
                    .map(|c| gridcraft_engine::display::cell_text(&d.wb, sh, CellRef::new(row, c)).chars().take(1_000).collect())
                    .collect();
                cards.push(TableCard { row, values });
            }
        }
        Some(TableCards { name: t.name.clone(), fields, first_col: first, cards, more })
    }
}
