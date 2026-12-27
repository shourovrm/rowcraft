//! The active cell's formatting and what the formatting menus offer.

use gridcraft_engine::core::{CellRef, MAX_COLS, RangeRef};
use gridcraft_engine::model::{Color, Style, Underline};
use serde_json::json;

use crate::WorkbookSession;
use crate::grid::{Across, Down};
use crate::look::{across, argb, down};

/// The active cell's formatting, for the palette's buttons.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CellFormat {
    pub font: String,
    /// In points.
    pub size: f32,
    pub bold: bool,
    pub italic: bool,
    pub underline: bool,
    pub strike: bool,
    pub across: Across,
    pub down: Down,
    pub wrap: bool,
    /// The cell is in a merged block.
    pub merged: bool,
    /// Orientation: degrees -90..=90 (positive rises), or 255 for stacked letters.
    pub rotation: i16,
    pub indent: u8,
    /// The number format's kind: `General`, `Number`, `Currency`, `Accounting`, `Date`, `Time`,
    /// `Percentage`, `Fraction`, `Scientific`, `Text` or `Custom`.
    pub number_kind: String,
    /// The number format's code (`0.00`, `m/d/yyyy`…).
    pub number_code: String,
    /// The active cell's row height (points) and column width (characters).
    pub row_height: f32,
    pub col_width: f32,
}

/// A colour to pick: `color` is what the colour commands take, as JSON (`"#RRGGBB"`, or a theme
/// colour `{"theme": 4, "tint": 0.4}` that follows the workbook's theme), `argb` how it looks.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct Swatch {
    pub color: String,
    pub argb: i32,
}

/// The colours the colour menus offer: the workbook theme's ten colours in rows of shades, and
/// the standard colours.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ColorChoices {
    /// Six rows of ten: the theme colours, then five lighter or darker shades of each.
    pub theme: Vec<Vec<Swatch>>,
    pub standard: Vec<Swatch>,
}

/// A cell's text as AutoFit Column Width measures it, so the app can measure it with real font
/// metrics. `extra` is the room around it: padding, indent and a filter button.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct FitText {
    pub col: u32,
    pub text: String,
    pub font: String,
    /// In points.
    pub size: f32,
    pub bold: bool,
    pub italic: bool,
    pub extra: f32,
}

#[uniffi::export]
impl WorkbookSession {
    /// The active cell's value as number format `code` shows it: the Custom format's sample.
    pub fn format_preview(&self, code: String) -> String {
        let s = self.lock();
        let Some(d) = s.active() else { return String::new() };
        let v = d.wb.active().map(|sh| sh.value(d.selection.active)).unwrap_or_default();
        let code: String = code.chars().take(255).collect();
        let f = gridcraft_engine::numfmt::NumberFormat::parse(&code);
        gridcraft_engine::numfmt::format_value(&v, &f, d.wb.date_system).text.chars().take(200).collect()
    }

    /// The active cell's font, alignment and number format.
    pub fn cell_format(&self) -> CellFormat {
        let s = self.lock();
        let Some(d) = s.active() else { return cell_format(&Style::default(), false) };
        let c = d.selection.active;
        match d.wb.active() {
            Some(sh) => CellFormat {
                // the sheet keeps pixels (96 to the inch)
                row_height: sh.row_height(c.row) * 0.75,
                col_width: gridcraft_engine::cmd::format::points_to_chars(f64::from(sh.col_width(c.col))) as f32,
                ..cell_format(d.wb.styles.get(sh.style_id(c)), sh.merge_at(c).is_some())
            },
            None => cell_format(&Style::default(), false),
        }
    }

    /// The colours the colour menus offer, from the workbook's theme.
    pub fn color_choices(&self) -> ColorChoices {
        let theme = self.snapshot().map(|(wb, _, _)| wb.theme.clone()).unwrap_or_default();
        color_choices(&theme)
    }

    /// The workbook theme's fonts: headings, then body.
    pub fn theme_fonts(&self) -> Vec<String> {
        let theme = self.snapshot().map(|(wb, _, _)| wb.theme.clone()).unwrap_or_default();
        vec![theme.major_font, theme.minor_font]
    }

    /// The lines of text in columns `first_col..=last_col` of the active sheet, for autofit to
    /// measure (merged cells are left out, as autofit leaves them).
    pub fn fit_texts(&self, first_col: u32, last_col: u32) -> Vec<FitText> {
        let Some((wb, si, _)) = self.snapshot() else { return vec![] };
        let Some(sh) = wb.sheet(si) else { return vec![] };
        let Some(u) = sh.used_range() else { return vec![] };
        let (a, b) = (first_col.min(MAX_COLS), last_col.min(MAX_COLS));
        let (a, b) = (a.max(u.start.col), b.min(u.end.col));
        let mut out = Vec::new();
        for c in a..=b {
            let col = RangeRef::new(CellRef::new(u.start.row, c), CellRef::new(u.end.row, c));
            for (cell, _) in sh.cells.iter_range(col) {
                if sh.merge_at(cell).is_some_and(|m| !m.is_single()) {
                    continue;
                }
                let st = wb.styles.get(sh.style_id(cell));
                let text = gridcraft_engine::display::cell_text(&wb, sh, cell);
                let extra = 6.0 + f32::from(st.align.indent) * 9.0 + sh.filter_button_space(cell);
                for line in text.lines().filter(|l| !l.is_empty()) {
                    out.push(FitText {
                        col: c,
                        text: line.chars().take(2_000).collect(),
                        font: st.font.name.clone(),
                        size: st.font.size,
                        bold: st.font.bold,
                        italic: st.font.italic,
                        extra,
                    });
                    if out.len() >= 100_000 {
                        return out;
                    }
                }
            }
        }
        out
    }
}

fn cell_format(st: &Style, merged: bool) -> CellFormat {
    let code = st.num_fmt.as_str().to_string();
    CellFormat {
        font: st.font.name.clone(),
        size: st.font.size,
        bold: st.font.bold,
        italic: st.font.italic,
        underline: st.font.underline != Underline::None,
        strike: st.font.strike,
        across: across(st.align.h),
        down: down(st.align.v),
        wrap: st.align.wrap,
        merged,
        rotation: st.align.rotation,
        indent: st.align.indent,
        number_kind: number_kind(&code).to_string(),
        number_code: code,
        row_height: 0.0,
        col_width: 0.0,
    }
}

/// What kind of number format a code is, as the Number Format list names them.
fn number_kind(code: &str) -> &'static str {
    let lower = code.to_ascii_lowercase();
    // quoted text, escaped characters and colours in brackets don't count
    let mut bare = String::new();
    let (mut quoted, mut bracket) = (false, false);
    let mut chars = lower.chars();
    while let Some(ch) = chars.next() {
        match ch {
            '"' => quoted = !quoted,
            '\\' if !quoted => {
                chars.next();
            }
            '[' if !quoted => bracket = true,
            ']' if !quoted => bracket = false,
            c if !quoted && !bracket => bare.push(c),
            _ => {}
        }
    }
    let first = bare.split(';').next().unwrap_or("").to_string();
    if lower == "general" {
        "General"
    } else if lower == "@" {
        "Text"
    } else if first.contains("e+") || first.contains("e-") {
        "Scientific"
    } else if first.contains('%') {
        "Percentage"
    } else if first.contains('?') && first.contains('/') {
        "Fraction"
    } else if first.contains('h') || first.contains('s') || first.contains("am/pm") {
        if first.contains('d') || first.contains('y') { "Date" } else { "Time" }
    } else if first.contains('d') || first.contains('y') || (first.contains('m') && !first.contains('0')) {
        "Date"
    } else if code.starts_with("_(") || code.starts_with("_-") || code.contains("* ") {
        "Accounting"
    } else if ["$", "€", "£", "¥", "[$"].iter().any(|c| code.contains(c)) {
        "Currency"
    } else if first.contains('0') || first.contains('#') {
        "Number"
    } else {
        "Custom"
    }
}

/// The colour grid. Each theme colour's column holds the colour and five tints of it (positive
/// lighter, negative darker): white gets darker shades from 5 to 50%, black lighter ones from 50
/// to 5%, other dark colours lighter ones, other light colours darker ones, and the rest three
/// lighter and two darker.
fn color_choices(theme: &gridcraft_engine::model::Theme) -> ColorChoices {
    let tints = |i: usize| -> [f64; 5] {
        let rgb = theme.colors.get(i).copied().unwrap_or(0);
        let (r, g, b) = (f64::from((rgb >> 16) & 0xFF), f64::from((rgb >> 8) & 0xFF), f64::from(rgb & 0xFF));
        let l = (r.max(g).max(b) + r.min(g).min(b)) / 2.0 / 255.0;
        // as the phone app's grid: by how light the colour is, white and black included (black
        // 90% to 10% lighter, white 10% to 90% darker)
        match i {
            _ if l < 0.2 => [0.9, 0.75, 0.5, 0.25, 0.1],
            _ if l > 0.8 => [-0.1, -0.25, -0.5, -0.75, -0.9],
            _ => [0.8, 0.6, 0.4, -0.25, -0.5],
        }
    };
    let swatch = |i: usize, tint: f64| {
        let c = Color::Theme(i as u8, (tint * 1000.0).round() as i16);
        let color = if tint == 0.0 { json!({ "theme": i }) } else { json!({ "theme": i, "tint": tint }) };
        Swatch { color: color.to_string(), argb: argb(c.resolve(theme).unwrap_or([0, 0, 0])) }
    };
    let mut rows = vec![(0..10).map(|i| swatch(i, 0.0)).collect::<Vec<_>>()];
    for k in 0..5 {
        rows.push((0..10).map(|i| swatch(i, tints(i)[k])).collect());
    }
    let standard = [0xC00000u32, 0xFF0000, 0xFFC000, 0xFFFF00, 0x92D050, 0x00B050, 0x00B0F0, 0x0070C0, 0x002060, 0x7030A0]
        .iter()
        .map(|&c| Swatch { color: json!(format!("#{c:06X}")).to_string(), argb: argb([(c >> 16) as u8, (c >> 8) as u8, c as u8]) })
        .collect();
    ColorChoices { theme: rows, standard }
}
