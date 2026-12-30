//! What Ask AI needs: what the sheets look like without their data, trying a formula, and one
//! column's texts.

use std::collections::{HashMap, HashSet};

use gridcraft_engine::calc::eval::precedents;
use gridcraft_engine::calc::{Area, Calc, Key};
use gridcraft_engine::core::addr::col_to_letters;
use gridcraft_engine::core::parse::parse_input;
use gridcraft_engine::core::{CellError, CellRef, RangeRef, Value};
use gridcraft_engine::display::formula_hidden;
use gridcraft_engine::formula::ast::{Expr, Reference, SheetSel};
use gridcraft_engine::formula::print_r1c1;
use gridcraft_engine::model::sheet::Visibility;
use gridcraft_engine::model::{Sheet, Workbook};
use gridcraft_engine::numfmt::{NumberFormat, format_value};
use serde_json::json;

use crate::{CommandCall, EngineError, WorkbookSession};

/// How far down the heading row is looked for: forms have a title, details and notes first.
const HEADING_ROWS: u32 = 30;
const MAX_TEXTS: usize = 2_000;
const MAX_RUNS: usize = 100;

/// Functions that reach outside the workbook, here or in another app that opens the file.
const OUTSIDE: [&str; 9] = ["WEBSERVICE", "FILTERXML", "IMAGE", "HYPERLINK", "RTD", "CALL", "REGISTER.ID", "STOCKHISTORY", "INFO"];

/// What most of a column's values are.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ColumnKind {
    Number,
    Date,
    Text,
    Logical,
    Empty,
}

/// Rows of a column that hold typed values, blank ones between them included, or one formula
/// copied down.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CellRun {
    pub first_row: u32,
    pub last_row: u32,
    /// The first row's formula, without its text when the sheet hides it; none for typed values.
    pub formula: Option<String>,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ColumnOutline {
    pub col: u32,
    /// The column's letters.
    pub name: String,
    /// Empty when the sheet has no heading row, or the column no heading.
    pub heading: String,
    pub kind: ColumnKind,
    /// What the visible rows below the heading hold, from the top.
    pub runs: Vec<CellRun>,
}

/// A visible sheet without its data. Hidden columns are left out.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SheetOutline {
    pub name: String,
    pub active: bool,
    /// The row of the headings, from 0.
    pub heading_row: Option<u32>,
    /// The first and last row that hold data, from 0.
    pub first_row: u32,
    pub last_row: u32,
    pub columns: Vec<ColumnOutline>,
}

/// What a formula gives, without putting it in the sheet.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FormulaTrial {
    /// The result as a cell with the number format shows it, or the error, such as `#N/A`.
    pub text: String,
    pub is_error: bool,
    /// Whether the cell would need its own result, directly or through other formulas.
    pub circular: bool,
}

/// A text of a column and how many cells hold it.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ColumnText {
    pub text: String,
    pub cells: u32,
}

#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct TextChange {
    pub from: String,
    pub to: String,
}

#[uniffi::export]
impl WorkbookSession {
    /// The visible sheets that hold something: their headings and what kind each column is.
    pub fn outline(&self) -> Vec<SheetOutline> {
        let Some((workbook, active, _)) = self.snapshot() else { return vec![] };
        let visible = workbook.sheets.iter().enumerate().filter(|(_, sheet)| sheet.visibility == Visibility::Visible);
        visible.filter_map(|(index, sheet)| sheet_outline(&workbook, sheet, index == active)).collect()
    }

    /// Calculates `formula` as if it stood in the cell, and shows it in the number format
    /// `format`. A formula that cannot be entered, that uses an unknown name, or that reaches
    /// outside the workbook, is refused.
    pub fn try_formula(&self, formula: String, row: u32, col: u32, format: String) -> Result<FormulaTrial, EngineError> {
        let body = formula.strip_prefix('=').unwrap_or(&formula);
        let expression = gridcraft_engine::formula::parse(body).map_err(|error| EngineError::Command(error.to_string()))?;
        if reaches_outside(&expression) {
            return Err(EngineError::Command("The formula uses something outside this workbook.".into()));
        }
        // Checks the numbers of arguments, which parsing does not.
        let cell = CellRef::new(row, col);
        self.execute("formulas.evaluate".into(), json!({"formula": formula, "cell": cell.a1()}).to_string())?;
        let (workbook, sheet, _) = self.snapshot().ok_or_else(|| EngineError::Command("No workbook is open.".into()))?;
        let value = gridcraft_engine::calc::recalc::evaluate_expr(&workbook, sheet, cell, &expression);
        let first = match &value {
            Value::Array(values) => values.get(0, 0).cloned().unwrap_or_default(),
            single => single.clone(),
        };
        if first == Value::Error(CellError::Name) {
            return Err(EngineError::Command("The formula uses a function or name that is not known here.".into()));
        }
        let text = format_value(&first, &NumberFormat::parse(&format), workbook.date_system).text;
        let (areas, _) = precedents(&workbook, sheet, &expression);
        let circular = self.lock().active().is_some_and(|document| reads_itself(&document.calc, (sheet, cell), &areas));
        Ok(FormulaTrial { text, is_error: matches!(first, Value::Error(_)), circular })
    }

    /// The different texts typed below `heading_row` in a column of the active sheet, in the order
    /// they appear. Formulas and hidden rows are left out.
    pub fn column_texts(&self, col: u32, heading_row: Option<u32>) -> Vec<ColumnText> {
        let Some((workbook, active, _)) = self.snapshot() else { return vec![] };
        let Some(sheet) = workbook.sheet(active) else { return vec![] };
        let mut texts: Vec<ColumnText> = Vec::new();
        let mut places: HashMap<String, usize> = HashMap::new();
        for (_, text) in typed_texts(sheet, col, heading_row) {
            if let Some(place) = places.get(&text) {
                texts[*place].cells += 1;
            } else if texts.len() < MAX_TEXTS {
                places.insert(text.clone(), texts.len());
                texts.push(ColumnText { text, cells: 1 });
            }
        }
        texts
    }

    /// Replaces whole texts that [`Self::column_texts`] listed, in one undo step. Returns how many
    /// cells changed.
    pub fn replace_column_texts(&self, col: u32, heading_row: Option<u32>, changes: Vec<TextChange>) -> Result<u32, EngineError> {
        let Some((workbook, active, _)) = self.snapshot() else { return Ok(0) };
        let Some(sheet) = workbook.sheet(active) else { return Ok(0) };
        let mut calls = Vec::new();
        for (cell, text) in typed_texts(sheet, col, heading_row) {
            let Some(change) = changes.iter().find(|change| change.from == text && change.to != text) else { continue };
            // The apostrophe keeps a text that looks like a formula or a number a text.
            let stays_text = !change.to.starts_with('=') && matches!(parse_input(&change.to, workbook.date_system).value, Value::Text(_));
            let input = if stays_text { change.to.clone() } else { format!("'{}", change.to) };
            calls.push(CommandCall { id: "cell.set".into(), params: json!({"cell": cell.a1(), "input": input}).to_string() });
        }
        let cells = calls.len() as u32;
        if cells > 0 {
            self.execute_together(calls)?;
        }
        Ok(cells)
    }
}

fn typed_texts(sheet: &Sheet, col: u32, heading_row: Option<u32>) -> Vec<(CellRef, String)> {
    let Some(used) = sheet.used_range() else { return vec![] };
    let first = heading_row.map_or(used.start.row, |row| row + 1);
    if first > used.end.row {
        return vec![];
    }
    let cells = sheet.cells.iter_range(RangeRef::new(CellRef::new(first, col), CellRef::new(used.end.row, col)));
    let typed = cells.filter(|(at, cell)| cell.formula.is_none() && !sheet.is_row_hidden(at.row));
    typed
        .filter_map(|(at, _)| match sheet.value(at) {
            Value::Text(text) if !text.trim().is_empty() => Some((at, text.to_string())),
            _ => None,
        })
        .collect()
}

fn sheet_outline(workbook: &Workbook, sheet: &Sheet, active: bool) -> Option<SheetOutline> {
    let used = sheet.used_range()?;
    let heading_row = heading_row(sheet, used);
    let first_row = heading_row.map_or(used.start.row, |row| (row + 1).min(used.end.row));
    let columns = (used.start.col..=used.end.col).filter(|col| !sheet.is_col_hidden(*col));
    let columns = columns.map(|col| ColumnOutline {
        col,
        name: col_to_letters(col),
        heading: heading_row.map(|row| sheet.value(CellRef::new(row, col)).display()).unwrap_or_default(),
        kind: column_kind(workbook, sheet, col, (first_row, used.end.row)),
        runs: cell_runs(workbook, sheet, col, (first_row, used.end.row)),
    });
    Some(SheetOutline { name: sheet.name.clone(), active, heading_row, first_row, last_row: used.end.row, columns: columns.collect() })
}

/// Of the first rows whose cells are all texts, the one with the most of them: a title above the
/// table fills fewer cells than its headings do.
fn heading_row(sheet: &Sheet, used: RangeRef) -> Option<u32> {
    let last = used.end.row.min(used.start.row + HEADING_ROWS - 1);
    let mut best = None;
    let mut most = 0;
    for row in used.start.row..last {
        let filled: Vec<Value> =
            (used.start.col..=used.end.col).map(|col| sheet.value(CellRef::new(row, col))).filter(|value| !value.is_empty()).collect();
        if filled.len() > most && filled.iter().all(|value| matches!(value, Value::Text(_))) {
            most = filled.len();
            best = Some(row);
        }
    }
    best
}

fn cell_runs(workbook: &Workbook, sheet: &Sheet, col: u32, (first, last): (u32, u32)) -> Vec<CellRun> {
    let mut runs: Vec<CellRun> = Vec::new();
    // Written relative to its cell, a formula copied down reads the same in every row.
    let mut last_relative = None;
    for (at, cell) in sheet.cells.iter_range(RangeRef::new(CellRef::new(first, col), CellRef::new(last, col))) {
        if sheet.is_row_hidden(at.row) || (cell.formula.is_none() && sheet.value(at).is_empty()) {
            continue;
        }
        let expression = cell.formula.as_ref().and_then(|formula| formula.expr.as_ref());
        let relative = expression.map(|expression| print_r1c1(expression, at));
        let run = runs.last_mut().filter(|run| match &cell.formula {
            Some(_) => run.last_row + 1 == at.row && relative.is_some() && relative == last_relative,
            None => run.formula.is_none(),
        });
        last_relative = relative;
        if let Some(run) = run {
            run.last_row = at.row;
            continue;
        }
        if runs.len() == MAX_RUNS {
            break;
        }
        let hidden = formula_hidden(workbook, sheet, at);
        let formula = cell.formula.as_ref().map(|formula| if hidden { String::new() } else { format!("={}", formula.text) });
        runs.push(CellRun { first_row: at.row, last_row: at.row, formula });
    }
    runs
}

/// The commonest kind among the column's cells.
fn column_kind(workbook: &Workbook, sheet: &Sheet, col: u32, (first, last): (u32, u32)) -> ColumnKind {
    let kinds = [ColumnKind::Number, ColumnKind::Date, ColumnKind::Text, ColumnKind::Logical];
    let mut counts = [0_u32; 4];
    for (at, _) in sheet.cells.iter_range(RangeRef::new(CellRef::new(first, col), CellRef::new(last, col))) {
        let index = match sheet.value(at) {
            Value::Number(_) => {
                let style = workbook.styles.get(sheet.style_id(at));
                usize::from(NumberFormat::parse_cached(style.num_fmt.as_str()).is_date())
            }
            Value::Text(_) => 2,
            Value::Bool(_) => 3,
            _ => continue,
        };
        counts[index] += 1;
    }
    let most = counts.into_iter().max().unwrap_or(0);
    match counts.iter().position(|count| *count == most) {
        Some(index) if most > 0 => kinds[index],
        _ => ColumnKind::Empty,
    }
}

/// Whether a formula in `cell` that reads `areas` would read the cell itself, or a formula that
/// depends on it.
fn reads_itself(calc: &Calc, cell: Key, areas: &[Area]) -> bool {
    let mut seen = HashSet::from([cell]);
    let mut waiting = vec![cell];
    while let Some((sheet, at)) = waiting.pop() {
        if areas.iter().any(|area| area.sheet == sheet && area.range.contains(at)) {
            return true;
        }
        let mut readers = Vec::new();
        calc.graph.dependents(sheet, at, &mut readers);
        waiting.extend(readers.into_iter().filter(|reader| seen.insert(*reader)));
    }
    false
}

fn reaches_outside(expression: &Expr) -> bool {
    let mut outside = false;
    expression.walk(&mut |part| {
        outside |= match part {
            Expr::Call(name, _) => OUTSIDE.contains(&name.as_str()) || name.starts_with("CUBE"),
            Expr::Ref(Reference { sheet: SheetSel::Named(name), .. }) => name.contains('['),
            Expr::Ref(Reference { sheet: SheetSel::Span(first, _), .. }) => first.contains('['),
            Expr::Name(name) => name.contains('['),
            _ => false,
        };
    });
    outside
}
