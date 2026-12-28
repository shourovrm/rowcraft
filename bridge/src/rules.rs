//! The active sheet's conditional formatting rules.

use gridcraft_engine::model::{Color, PatternType, Style, Workbook};

use crate::WorkbookSession;
use crate::look::argb;

/// A conditional formatting rule on the active sheet, as Manage Rules lists it.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct RuleItem {
    /// What it does, in words: `Cell Value > 5`, `Duplicate Values`, `Data Bar`.
    pub rule: String,
    /// The cells it applies to, `A1:B9,D2`.
    pub applies_to: String,
    /// Its fill and text colours (ARGB), for a swatch, when it sets them.
    pub fill: Option<i32>,
    pub text: Option<i32>,
    /// Its whole cell style as JSON, in the form `home.manageRules` takes it back; empty for rules
    /// without one.
    pub style: String,
    /// A colour scale's colours (lowest first) or a data bar's colour.
    pub colors: Vec<i32>,
    /// An icon set's name (`3Arrows`), empty for other rules.
    pub icons: String,
}

#[uniffi::export]
impl WorkbookSession {
    /// The conditional formatting rules on the active sheet, in the order `home.manageRules`
    /// counts them.
    pub fn cond_formats(&self) -> Vec<RuleItem> {
        let Some((wb, si, _)) = self.snapshot() else { return vec![] };
        let Some(sh) = wb.sheet(si) else { return vec![] };
        sh.cond_formats.iter().take(1_000).map(|cf| rule_item(&wb, cf)).collect()
    }
}

/// A conditional formatting rule in words, with its colours.
fn rule_item(wb: &Workbook, cf: &gridcraft_engine::model::CondFormat) -> RuleItem {
    use gridcraft_engine::model::{CfOperator as Op, CfRule as R};
    let quoted = |what: &str, t: &str| format!("Cell Value {what} \"{t}\"");
    let rule = match &cf.rule {
        R::CellIs { op, a, b, .. } => {
            let b = b.as_deref().unwrap_or("");
            match op {
                Op::Between => format!("Cell Value between {a} and {b}"),
                Op::NotBetween => format!("Cell Value not between {a} and {b}"),
                Op::Equal => format!("Cell Value = {a}"),
                Op::NotEqual => format!("Cell Value <> {a}"),
                Op::Greater => format!("Cell Value > {a}"),
                Op::Less => format!("Cell Value < {a}"),
                Op::GreaterOrEqual => format!("Cell Value >= {a}"),
                Op::LessOrEqual => format!("Cell Value <= {a}"),
            }
        }
        R::Expression { formula, .. } => format!("Formula: ={formula}"),
        R::ContainsText { text, .. } => quoted("contains", text),
        R::NotContainsText { text, .. } => quoted("does not contain", text),
        R::BeginsWith { text, .. } => quoted("begins with", text),
        R::EndsWith { text, .. } => quoted("ends with", text),
        R::Blanks { .. } => "Blanks".into(),
        R::NoBlanks { .. } => "No Blanks".into(),
        R::Errors { .. } => "Errors".into(),
        R::NoErrors { .. } => "No Errors".into(),
        R::Duplicate { .. } => "Duplicate Values".into(),
        R::Unique { .. } => "Unique Values".into(),
        R::Top10 { bottom, percent, rank, .. } => format!("{} {rank}{}", if *bottom { "Bottom" } else { "Top" }, if *percent { "%" } else { "" }),
        R::AboveAverage { below, equal, .. } => {
            format!("{}{} Average", if *below { "Below" } else { "Above" }, if *equal { " or Equal to" } else { "" })
        }
        R::TimePeriod { period, .. } => format!(
            "Date Occurring: {}",
            match period.as_str() {
                "yesterday" => "Yesterday",
                "today" => "Today",
                "tomorrow" => "Tomorrow",
                "last7Days" => "In the last 7 days",
                "lastWeek" => "Last week",
                "thisWeek" => "This week",
                "nextWeek" => "Next week",
                "lastMonth" => "Last month",
                "thisMonth" => "This month",
                "nextMonth" => "Next month",
                other => other,
            }
        ),
        R::ColorScale { .. } => "Graded Color Scale".into(),
        R::DataBar { .. } => "Data Bar".into(),
        R::IconSet { .. } => "Icon Set".into(),
    };
    let style = match &cf.rule {
        R::CellIs { style, .. }
        | R::Expression { style, .. }
        | R::ContainsText { style, .. }
        | R::NotContainsText { style, .. }
        | R::BeginsWith { style, .. }
        | R::EndsWith { style, .. }
        | R::Blanks { style }
        | R::NoBlanks { style }
        | R::Errors { style }
        | R::NoErrors { style }
        | R::Duplicate { style }
        | R::Unique { style }
        | R::Top10 { style, .. }
        | R::AboveAverage { style, .. }
        | R::TimePeriod { style, .. } => Some(style),
        R::ColorScale { .. } | R::DataBar { .. } | R::IconSet { .. } => None,
    };
    let colors = match &cf.rule {
        R::ColorScale { stops } => stops.iter().filter_map(|(_, c)| c.resolve(&wb.theme).map(argb)).collect(),
        R::DataBar { color, .. } => color.resolve(&wb.theme).map(argb).into_iter().collect(),
        _ => vec![],
    };
    let icons = match &cf.rule {
        R::IconSet { set, .. } => set.clone(),
        _ => String::new(),
    };
    RuleItem {
        rule,
        applies_to: cf.ranges.iter().map(|r| r.a1()).collect::<Vec<_>>().join(","),
        fill: style.filter(|s| s.fill.pattern != PatternType::None).and_then(|s| s.fill.fg.resolve(&wb.theme).map(argb)),
        text: style.filter(|s| s.font.color != Color::Auto).and_then(|s| s.font.color.resolve(&wb.theme).map(argb)),
        style: style.map(|s| style_json(s)).unwrap_or_default(),
        colors,
        icons,
    }
}

fn style_json(style: &Style) -> String {
    let mut json = serde_json::to_value(style).unwrap_or_default();
    // What the file stated is the engine's own note, which its commands refuse.
    if let Some(keys) = json.as_object_mut() {
        keys.remove("dxf_stated");
    }
    json.to_string()
}
