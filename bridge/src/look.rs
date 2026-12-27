//! How one cell looks: its style with tables and conditional formats applied, and its text.

use gridcraft_engine::cf::{CfCache, CfLook};
use gridcraft_engine::core::{CellRef, Value};
use gridcraft_engine::model::{BorderLine, BorderStyle, Color, HAlign, PatternType, Sheet, Style, Underline, VAlign, Workbook};

use crate::grid::{Across, Down, Edge, Stroke};

pub(crate) fn across(h: HAlign) -> Across {
    match h {
        HAlign::General => Across::General,
        HAlign::Left => Across::Left,
        HAlign::Center => Across::Center,
        HAlign::Right => Across::Right,
        HAlign::Fill => Across::Fill,
        HAlign::Justify => Across::Justify,
        HAlign::CenterAcross => Across::OverSelection,
        HAlign::Distributed => Across::Distributed,
    }
}

pub(crate) fn down(v: VAlign) -> Down {
    match v {
        VAlign::Top => Down::Top,
        VAlign::Center => Down::Center,
        VAlign::Bottom => Down::Bottom,
        VAlign::Justify => Down::Justify,
        VAlign::Distributed => Down::Distributed,
    }
}

/// An RGB colour as an opaque ARGB colour int.
pub(crate) fn argb(c: [u8; 3]) -> i32 {
    (0xFF00_0000u32 | (u32::from(c[0]) << 16) | (u32::from(c[1]) << 8) | u32::from(c[2])) as i32
}

pub(crate) fn color_or(c: Color, wb: &Workbook, default: [u8; 3]) -> i32 {
    argb(c.resolve(&wb.theme).unwrap_or(default))
}

fn numfmt_color(c: gridcraft_engine::numfmt::FormatColor) -> i32 {
    use gridcraft_engine::numfmt::FormatColor as F;
    argb(match c {
        F::Black | F::Indexed(_) => [0, 0, 0],
        F::Blue => [0, 0, 255],
        F::Cyan => [0, 255, 255],
        F::Green => [0, 128, 0],
        F::Magenta => [255, 0, 255],
        F::Red => [255, 0, 0],
        F::White => [255, 255, 255],
        F::Yellow => [255, 255, 0],
    })
}

fn stroke(s: BorderStyle) -> Option<Stroke> {
    Some(match s {
        BorderStyle::None => return None,
        BorderStyle::Thin => Stroke::Thin,
        BorderStyle::Medium => Stroke::Medium,
        BorderStyle::Thick => Stroke::Thick,
        BorderStyle::Dashed => Stroke::Dashed,
        BorderStyle::Dotted => Stroke::Dotted,
        BorderStyle::Double => Stroke::Double,
        BorderStyle::Hair => Stroke::Hair,
        BorderStyle::MediumDashed => Stroke::MediumDashed,
        BorderStyle::DashDot => Stroke::DashDot,
        BorderStyle::MediumDashDot => Stroke::MediumDashDot,
        BorderStyle::DashDotDot => Stroke::DashDotDot,
        BorderStyle::MediumDashDotDot => Stroke::MediumDashDotDot,
        BorderStyle::SlantDashDot => Stroke::SlantDashDot,
    })
}

pub(crate) fn edge(b: BorderLine, wb: &Workbook) -> Option<Edge> {
    Some(Edge { stroke: stroke(b.style)?, color: color_or(b.color, wb, [0, 0, 0]) })
}

/// A cell's style with its table's style and conditional formats applied, and its fill colour.
pub(crate) fn look(wb: &Workbook, si: usize, sh: &Sheet, c: CellRef, cf: &mut CfCache) -> (Style, Option<i32>, Option<CfLook>) {
    let mut style = wb.styles.get(sh.style_id(c)).clone();
    if let Some(t) = sh.table_at(c) {
        style = gridcraft_engine::tables::table_cell_style(wb, si, t, c);
    }
    let cfl = if sh.cond_formats.is_empty() { None } else { cf.look(wb, si, c) };
    if let Some(st) = cfl.as_ref().and_then(|l| l.style.as_ref()) {
        if st.fill.pattern != PatternType::None {
            style.fill = st.fill;
        }
        if st.font.color != Color::Auto {
            style.font.color = st.font.color;
        }
        style.font.bold |= st.font.bold;
        style.font.italic |= st.font.italic;
        if st.font.underline != Underline::None {
            style.font.underline = st.font.underline;
        }
        style.font.strike |= st.font.strike;
        // in a differential style General means "not set"
        if st.num_fmt.as_str() != "General" {
            style.num_fmt = st.num_fmt.clone();
        }
        for (dst, src) in [
            (&mut style.borders.left, st.borders.left),
            (&mut style.borders.right, st.borders.right),
            (&mut style.borders.top, st.borders.top),
            (&mut style.borders.bottom, st.borders.bottom),
        ] {
            if !src.is_none() {
                *dst = src;
            }
        }
    }
    let mut fill = match style.fill.pattern {
        PatternType::None => None,
        PatternType::Solid => style.fill.fg.resolve(&wb.theme).map(argb),
        _ => {
            // a pattern is drawn as its two colours blended, a quarter of the foreground
            let fg = style.fill.fg.resolve(&wb.theme).unwrap_or([0, 0, 0]);
            let bg = style.fill.bg.resolve(&wb.theme).unwrap_or([255, 255, 255]);
            let mix = |i: usize| ((u16::from(fg[i]) + u16::from(bg[i]) * 3) / 4) as u8;
            Some(argb([mix(0), mix(1), mix(2)]))
        }
    };
    if let Some(rgb) = cfl.as_ref().and_then(|l| l.scale_fill) {
        fill = Some(argb(rgb));
    }
    (style, fill, cfl)
}

/// What a cell shows: its text, the number format's colour, whether it counts as a number, and
/// the character a format repeats to fill the cell.
pub(crate) fn shown(
    wb: &Workbook,
    sh: &Sheet,
    c: CellRef,
    v: &Value,
    st: &Style,
    width: f32,
    digit: f32,
) -> (String, Option<i32>, bool, Option<char>) {
    if sh.show_formulas
        && let Some(f) = sh.cell(c).and_then(|x| x.formula.as_ref())
    {
        return (format!("={}", f.text), None, false, None);
    }
    if !sh.show_zeros && v.as_f64() == Some(0.0) {
        return (String::new(), None, false, None);
    }
    let code = st.num_fmt.as_str();
    // a checkbox cell draws its box; the app has no checkbox cells yet, so it shows nothing
    if code == "checkbox" && matches!(v, Value::Bool(_) | Value::Empty) {
        return (String::new(), None, false, None);
    }
    if code == "General"
        && let Value::Number(n) = v
    {
        let max_chars = ((width - 4.0) / digit).floor().max(1.0) as usize;
        return match gridcraft_engine::numfmt::format_general_fit(*n, max_chars.min(11)) {
            Some(t) => (t, None, true, None),
            None => ("#".repeat(max_chars.clamp(1, 255)), None, true, None),
        };
    }
    let f = gridcraft_engine::display::format(v, code, wb);
    (f.text, f.color.map(numfmt_color), f.numeric, f.fill.map(|(ch, _)| ch))
}
