//! Data validation: what a cell allows, offers and says.

use crate::WorkbookSession;

/// The active cell's data validation, as the grid offers it: the list to pick from (a list rule
/// with an in-cell drop-down) and the input message to show.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ValidationView {
    pub items: Vec<String>,
    pub title: String,
    pub message: String,
}

/// What a cell's data validation says to an entry it doesn't allow.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct EntryAlert {
    /// `stop` (the entry can't go in), `warning` or `information` (it can, if the user says so).
    pub style: String,
    pub title: String,
    pub message: String,
}

/// The active cell's data validation rule in full, as the Data Validation dialog edits it.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ValidationRule {
    /// `any`, `whole`, `decimal`, `list`, `date`, `time`, `textLength` or `custom`.
    pub kind: String,
    /// `between`, `notBetween`, `equal`, `notEqual`, `greater`, `less`, `greaterOrEqual` or
    /// `lessOrEqual`.
    pub operator: String,
    /// As one would type them: a list's items without quotes, a date as `2026-01-31`, a time as
    /// `9:30`, else the formula without its `=`.
    pub formula1: String,
    pub formula2: String,
    pub ignore_blank: bool,
    pub dropdown: bool,
    pub input_title: String,
    pub input_message: String,
    /// `stop`, `warning` or `information`.
    pub error_style: String,
    pub error_title: String,
    pub error_message: String,
}

#[uniffi::export]
impl WorkbookSession {
    /// The active cell's data validation list and input message, if it has either.
    pub fn validation(&self) -> Option<ValidationView> {
        let s = self.lock();
        let d = s.active()?;
        let si = d.wb.active_sheet();
        let c = d.selection.active;
        let dv = d.wb.active()?.validations.iter().find(|v| v.ranges.iter().any(|r| r.contains(c)))?;
        let items = if dv.kind == gridcraft_engine::model::ValidationKind::List && dv.in_cell_dropdown {
            gridcraft_engine::cmd::data::list_items(&d.wb, si, c, dv).into_iter().take(10_000).collect()
        } else {
            vec![]
        };
        let (title, message) = if dv.show_input { (dv.input_title.clone(), dv.input_message.clone()) } else { (String::new(), String::new()) };
        if items.is_empty() && message.is_empty() && title.is_empty() {
            return None;
        }
        Some(ValidationView { items, title, message })
    }

    /// What the active cell's data validation says to `input`, or `None` when it allows it.
    pub fn check_entry(&self, input: String) -> Option<EntryAlert> {
        use gridcraft_engine::model::ErrorStyle;
        let s = self.lock();
        let d = s.active()?;
        let (dv, message) = gridcraft_engine::cmd::data::check_validation(&d.wb, d.wb.active_sheet(), d.selection.active, &input)?;
        let style = match dv.error_style {
            ErrorStyle::Stop => "stop",
            ErrorStyle::Warning => "warning",
            ErrorStyle::Information => "information",
        };
        Some(EntryAlert { style: style.into(), title: dv.error_title, message })
    }

    /// The active cell's data validation rule, if it has one.
    pub fn validation_rule(&self) -> Option<ValidationRule> {
        use gridcraft_engine::model::{CfOperator as Op, ErrorStyle, ValidationKind as K};
        let s = self.lock();
        let d = s.active()?;
        let c = d.selection.active;
        let sys = d.wb.date_system;
        let dv = d.wb.active()?.validations.iter().find(|v| v.ranges.iter().any(|r| r.contains(c)))?;
        let shown = |f: &str| -> String {
            let f = f.trim();
            if dv.kind == K::List && f.starts_with('"') {
                return f.trim_matches('"').to_string();
            }
            if matches!(dv.kind, K::Date | K::Time)
                && let Ok(n) = f.parse::<f64>()
                && let Some(t) = gridcraft_engine::core::date::datetime_from_serial(sys, n)
            {
                return if dv.kind == K::Date { format!("{:04}-{:02}-{:02}", t.year, t.month, t.day) } else { format!("{}:{:02}", t.hour, t.minute) };
            }
            f.to_string()
        };
        Some(ValidationRule {
            kind: match dv.kind {
                K::Any => "any",
                K::Whole => "whole",
                K::Decimal => "decimal",
                K::List => "list",
                K::Date => "date",
                K::Time => "time",
                K::TextLength => "textLength",
                K::Custom => "custom",
            }
            .into(),
            operator: match dv.op {
                Op::Between => "between",
                Op::NotBetween => "notBetween",
                Op::Equal => "equal",
                Op::NotEqual => "notEqual",
                Op::Greater => "greater",
                Op::Less => "less",
                Op::GreaterOrEqual => "greaterOrEqual",
                Op::LessOrEqual => "lessOrEqual",
            }
            .into(),
            formula1: shown(&dv.f1),
            formula2: dv.f2.as_deref().map(shown).unwrap_or_default(),
            ignore_blank: dv.allow_blank,
            dropdown: dv.in_cell_dropdown,
            input_title: dv.input_title.clone(),
            input_message: dv.input_message.clone(),
            error_style: match dv.error_style {
                ErrorStyle::Stop => "stop",
                ErrorStyle::Warning => "warning",
                ErrorStyle::Information => "information",
            }
            .into(),
            error_title: dv.error_title.clone(),
            error_message: dv.error_message.clone(),
        })
    }
}
