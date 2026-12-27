//! The selection, the formula bar and typing into cells.

use gridcraft_engine::core::{CellRef, MAX_COLS, MAX_ROWS, RangeRef, Value};
use gridcraft_engine::{Selection, Session};
use serde_json::json;

use crate::grid::CellRange;
use crate::session::run;
use crate::{EngineError, WorkbookSession};

/// The selection and the formula bar.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SelectionView {
    pub active_row: u32,
    pub active_col: u32,
    /// The selected blocks; the last holds the active cell.
    pub ranges: Vec<CellRange>,
    /// The name box: the active cell (`B2`) or the selection's size while dragging is up to the
    /// app; a defined name when the selection is exactly one.
    pub name_box: String,
    /// What editing the active cell starts from (its formula, or its value as typed).
    pub formula: String,
    /// The active cell can be edited (not locked on a protected sheet).
    pub editable: bool,
}

/// The aggregate bar for a selection of more than one cell: how many cells hold something, and
/// the sum and average of the numbers, shown in the active cell's number format.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SelectionStats {
    pub count: u64,
    pub numeric: u64,
    pub sum: String,
    /// Empty when no cell holds a number, as are the largest and smallest.
    pub average: String,
    pub max: String,
    pub min: String,
}

#[uniffi::export]
impl WorkbookSession {
    /// The selection and what the formula bar shows.
    pub fn selection(&self) -> SelectionView {
        selection_view(&self.lock())
    }

    /// Select the cell at (`row`, `col`), or extend the selection from its anchor to it.
    pub fn select(&self, row: u32, col: u32, extend: bool) -> Result<SelectionView, EngineError> {
        let mut s = self.lock();
        let c = CellRef::new(row.min(MAX_ROWS - 1), col.min(MAX_COLS - 1));
        let params = match s.active() {
            Some(d) if extend => {
                let anchor = d.selection.anchor;
                json!({ "range": RangeRef::new(anchor, c).a1(), "active": anchor.a1() })
            }
            _ => json!({ "range": c.a1() }),
        };
        run(&mut s, "selection.set", params)?;
        Ok(selection_view(&s))
    }

    /// Select the block `range` with the active cell at its first corner: a tapped header (a
    /// whole row or column) or the select-all corner.
    pub fn select_range(&self, range: CellRange) -> Result<SelectionView, EngineError> {
        let mut s = self.lock();
        let clamp = |r: u32, c: u32| CellRef::new(r.min(MAX_ROWS - 1), c.min(MAX_COLS - 1));
        let r = RangeRef::new(clamp(range.first_row, range.first_col), clamp(range.last_row, range.last_col));
        run(&mut s, "selection.set", json!({ "range": r.a1(), "active": r.start.a1() }))?;
        Ok(selection_view(&s))
    }

    /// Put `input` (text, a number or a `=formula`) in the active cell, as the formula bar's
    /// Enter does, then move the selection: `down`, `right`, `up`, `left` or `none`.
    pub fn commit(&self, input: String, then: String) -> Result<SelectionView, EngineError> {
        let mut s = self.lock();
        let cell = s.active().map(|d| d.selection.active.a1()).unwrap_or_else(|| "A1".into());
        run(&mut s, "cell.set", json!({ "cell": cell, "input": input }))?;
        let (dr, dc) = match then.as_str() {
            "down" => (1, 0),
            "up" => (-1, 0),
            "right" => (0, 1),
            "left" => (0, -1),
            _ => (0, 0),
        };
        if (dr, dc) != (0, 0) {
            let single = s.active().is_some_and(|d| d.selection.is_single_cell());
            if single {
                run(&mut s, "selection.move", json!({ "dr": dr, "dc": dc }))?;
            } else {
                // inside a selected block, Enter and Tab go to its next cell
                run(&mut s, "selection.next", json!({ "forward": dr + dc > 0, "byRow": dc != 0 }))?;
            }
        }
        Ok(selection_view(&s))
    }

    /// The aggregate bar's figures, for a selection of more than one cell (`None` for one cell).
    pub fn selection_stats(&self) -> Option<SelectionStats> {
        let (wb, sel) = {
            let s = self.lock();
            let d = s.active()?;
            (d.wb.clone(), d.selection.clone())
        };
        if sel.ranges.len() == 1 && sel.is_single_cell() {
            return None;
        }
        let sh = wb.active()?;
        let st = gridcraft_engine::display::stats(sh, &sel.ranges);
        let code = wb.styles.get(sh.style_id(sel.active)).num_fmt.clone();
        // in the active cell's format; a General one rounded to four decimals, as the phone app's
        // chips show 403/12 as 33.5833
        let general = code.as_str().is_empty() || code.as_str().eq_ignore_ascii_case("General");
        let shown = |n: f64| {
            let n = if general && n.is_finite() && n.abs() < 1e15 { (n * 10_000.0).round() / 10_000.0 } else { n };
            gridcraft_engine::display::format(&Value::Number(n), code.as_str(), &wb).text
        };
        Some(SelectionStats {
            count: st.count,
            numeric: st.numeric,
            sum: if st.numeric > 0 { shown(st.sum) } else { String::new() },
            average: st.average.map(shown).unwrap_or_default(),
            max: if st.numeric > 0 { shown(st.max) } else { String::new() },
            min: if st.numeric > 0 { shown(st.min) } else { String::new() },
        })
    }
}

fn selection_view(s: &Session) -> SelectionView {
    let Some(d) = s.active() else {
        return SelectionView { active_row: 0, active_col: 0, ranges: vec![], name_box: String::new(), formula: String::new(), editable: false };
    };
    let sel: &Selection = &d.selection;
    let wb = &d.wb;
    let c = sel.active;
    let (formula, editable) = match wb.active() {
        Some(sh) => {
            let locked = sh.is_protected() && wb.styles.get(sh.style_id(c)).protection.locked;
            let hidden = gridcraft_engine::display::formula_hidden(wb, sh, c);
            (if hidden { String::new() } else { gridcraft_engine::display::edit_text(wb, sh, c) }, !locked)
        }
        None => (String::new(), false),
    };
    // a defined name that is exactly the selection names it in the name box
    let current = sel.current();
    let sheet_name = wb.active().map(|sh| sh.name.clone()).unwrap_or_default();
    let named = (sel.ranges.len() == 1)
        .then(|| {
            wb.names.iter().find(|n| {
                let target = n.formula.trim_start_matches('=');
                let local = target.rsplit_once('!').map_or(target, |(sheet, r)| if sheet.trim_matches('\'') == sheet_name { r } else { "" });
                // compared as ranges: `$B:$B` and `$B$1:$B$1048576` are both column B
                !local.is_empty() && RangeRef::parse(local) == Some(current)
            })
        })
        .flatten()
        .map(|n| n.name.clone());
    SelectionView {
        active_row: c.row,
        active_col: c.col,
        ranges: sel.ranges.iter().map(|r| CellRange::from(*r)).collect(),
        name_box: named.unwrap_or_else(|| c.a1()),
        formula,
        editable,
    }
}
