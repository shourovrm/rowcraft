//! Turning the selected cells' text into numbers or dates, and back.

use gridcraft_engine::core::date::{MONTHS, serial_from_ymd};
use gridcraft_engine::core::parse::{number_stored_as_text, parse_input, parse_number_text};
use gridcraft_engine::core::{CellRef, DateSystem, RangeRef, Value};
use gridcraft_engine::model::{Sheet, Workbook};
use serde_json::{Value as Json, json};

use crate::{EngineError, WorkbookSession};

/// What cells become.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum CellKind {
    Number,
    /// Dates written `25/12/2026`.
    DayFirst,
    /// Dates written `12/25/2026`.
    MonthFirst,
    /// Dates written `2026-12-25`.
    YearFirst,
    Text,
}

/// How many cells were converted, and how many texts could not be read as what was asked.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Record)]
pub struct Converted {
    pub cells: u32,
    pub left: u32,
}

/// Converted cells below one another that share a number format.
struct Run {
    first: CellRef,
    format: String,
    values: Vec<Json>,
}

#[uniffi::export]
impl WorkbookSession {
    /// Converts the selected cells, in one undo step. Formulas and cells that already are what is
    /// asked for stay as they are.
    pub fn convert_cells(&self, kind: CellKind) -> Result<Converted, EngineError> {
        let mut session = self.lock();
        let Some(document) = session.active() else { return Ok(Converted { cells: 0, left: 0 }) };
        let Some(sheet) = document.wb.active() else { return Ok(Converted { cells: 0, left: 0 }) };
        let used = sheet.used_range();
        let selected = document.selection.ranges.iter().filter_map(|range| range.intersection(&used?));
        let mut runs: Vec<Run> = Vec::new();
        let mut left = 0;
        for range in selected {
            for col in range.start.col..=range.end.col {
                for row in range.start.row..=range.end.row {
                    let cell = CellRef::new(row, col);
                    match converted(&document.wb, sheet, cell, kind) {
                        Some((value, format)) => add(&mut runs, cell, value, format),
                        None => left += u32::from(kind != CellKind::Text && unread_text(sheet, cell)),
                    }
                }
            }
        }
        let cells = runs.iter().map(|run| run.values.len() as u32).sum();
        session.grouped("Convert", |session| {
            for Run { first, format, values } in runs {
                let last = CellRef::new(first.row + values.len() as u32 - 1, first.col);
                let rows: Vec<Json> = values.into_iter().map(|value| json!([value])).collect();
                session.execute("range.setValues", json!({"range": first.a1(), "values": rows, "parse": false}))?;
                // Last, because a number format widens the column for the numbers it finds.
                session.execute("home.numberFormat", json!({"range": RangeRef::new(first, last).a1(), "code": format}))?;
            }
            Ok(())
        })?;
        Ok(Converted { cells, left })
    }
}

fn add(runs: &mut Vec<Run>, cell: CellRef, value: Json, format: String) {
    if let Some(run) = runs.last_mut()
        && run.format == format
        && run.first.col == cell.col
        && run.first.row + run.values.len() as u32 == cell.row
    {
        run.values.push(value);
        return;
    }
    runs.push(Run { first: cell, format, values: vec![value] });
}

fn has_formula(sheet: &Sheet, cell: CellRef) -> bool {
    sheet.cell(cell).is_some_and(|content| content.formula.is_some())
}

fn unread_text(sheet: &Sheet, cell: CellRef) -> bool {
    !has_formula(sheet, cell) && matches!(sheet.value(cell), Value::Text(text) if !text.trim().is_empty())
}

/// The cell's new value and number format, or nothing when it stays.
fn converted(wb: &Workbook, sheet: &Sheet, cell: CellRef, kind: CellKind) -> Option<(Json, String)> {
    if has_formula(sheet, cell) {
        return None;
    }
    let value = sheet.value(cell);
    if kind == CellKind::Text {
        let is_text = matches!(value, Value::Text(_) | Value::Empty);
        return (!is_text).then(|| (json!(gridcraft_engine::display::cell_text(wb, sheet, cell)), "@".into()));
    }
    let Value::Text(text) = value else { return None };
    let text = latin_digits(text.trim());
    if kind == CellKind::Number {
        let number = number_stored_as_text(&text)?;
        let format = parse_input(&text, wb.date_system).format.unwrap_or("General");
        return Some((json!(number), format.into()));
    }
    let format = match kind {
        CellKind::DayFirst => "dd/mm/yyyy",
        CellKind::MonthFirst => "mm/dd/yyyy",
        _ => "yyyy-mm-dd",
    };
    let (date, time) = date_and_time(&text);
    let day = read_date(date, kind, wb.date_system)?;
    match time {
        None => Some((json!(day), format.into())),
        Some(time) => Some((json!(day + parse_number_text(time)?), format!("{format} hh:mm"))),
    }
}

/// Bangla digits as the engine's 0 to 9.
fn latin_digits(text: &str) -> String {
    text.chars().map(|c| if ('০'..='৯').contains(&c) { char::from(b'0' + (c as u32 - '০' as u32) as u8) } else { c }).collect()
}

/// Cuts the time off `25/12/2026 14:30`; AM and PM belong to it.
fn date_and_time(text: &str) -> (&str, Option<&str>) {
    let Some(colon) = text.find(':') else { return (text, None) };
    match text[..colon].rfind(' ') {
        Some(space) => (text[..space].trim_end(), Some(&text[space + 1..])),
        None => (text, None),
    }
}

/// The day's serial number. A month may be a word, wherever it stands: `25 Dec 2026`.
fn read_date(text: &str, order: CellKind, system: DateSystem) -> Option<f64> {
    let parts: Vec<&str> = text.split(|c: char| c.is_whitespace() || "/-.,".contains(c)).filter(|part| !part.is_empty()).collect();
    let [a, b, c] = parts[..] else { return None };
    let word = parts.iter().position(|part| part.chars().all(char::is_alphabetic));
    let (year, month, day) = match (word, order) {
        (Some(0), _) => (c, a, b),
        (Some(1), CellKind::YearFirst) => (a, b, c),
        (Some(1), _) => (c, b, a),
        (Some(_), _) => return None,
        (None, CellKind::YearFirst) => (a, b, c),
        (None, CellKind::MonthFirst) => (c, a, b),
        (None, _) => (c, b, a),
    };
    let month = if word.is_some() { month_named(month)? } else { month.parse().ok()? };
    let (year, day) = (full_year(year)?, day.parse().ok()?);
    let real = (1..=12).contains(&month) && (1..=days_in(year, month)).contains(&day);
    if real { serial_from_ymd(system, year, month, day) } else { None }
}

fn month_named(word: &str) -> Option<i64> {
    let word = word.to_lowercase();
    let index = MONTHS.iter().position(|month| word.len() >= 3 && month.to_lowercase().starts_with(&word))?;
    Some(index as i64 + 1)
}

/// Two digits mean 1930 to 2029, as in other spreadsheets.
fn full_year(text: &str) -> Option<i64> {
    let year: i64 = text.parse().ok()?;
    match text.len() {
        2 => Some(if year < 30 { 2000 + year } else { 1900 + year }),
        4 => Some(year),
        _ => None,
    }
}

fn days_in(year: i64, month: i64) -> i64 {
    match month {
        2 if year % 4 == 0 && (year % 100 != 0 || year % 400 == 0) => 29,
        2 => 28,
        4 | 6 | 9 | 11 => 30,
        _ => 31,
    }
}
