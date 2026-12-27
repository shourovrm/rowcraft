//! Charts and sparklines as drawing steps.

/// How text sits on its anchor point, across and down.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum TextAnchor {
    Start,
    Middle,
    End,
}

/// One drawing step of a chart, in the chart's own space (origin top left, y down, the size asked
/// for). Points are flattened `x, y` pairs; angles are radians clockwise from 12 o'clock.
#[derive(Debug, Clone, PartialEq, uniffi::Enum)]
pub enum ChartPrim {
    Rect { x: f32, y: f32, w: f32, h: f32, fill: Option<i32>, stroke: Option<i32>, stroke_width: f32, radius: f32 },
    Line { points: Vec<f32>, color: i32, width: f32, dash: bool },
    Polygon { points: Vec<f32>, fill: i32, stroke: Option<i32>, stroke_width: f32 },
    Wedge { cx: f32, cy: f32, r_outer: f32, r_inner: f32, a0: f32, a1: f32, fill: i32, stroke: Option<i32>, stroke_width: f32 },
    Circle { cx: f32, cy: f32, r: f32, fill: Option<i32>, stroke: Option<i32>, stroke_width: f32 },
    Text { x: f32, y: f32, text: String, size: f32, color: i32, bold: bool, across: TextAnchor, down: TextAnchor, rotation: f32 },
}

/// A straight RGBA colour as an ARGB colour int.
fn rgba(c: gridcraft_chart::Rgba) -> i32 {
    ((u32::from(c[3]) << 24) | (u32::from(c[0]) << 16) | (u32::from(c[1]) << 8) | u32::from(c[2])) as i32
}

fn flat(pts: &[[f32; 2]]) -> Vec<f32> {
    pts.iter().flat_map(|p| [p[0], p[1]]).collect()
}

pub(crate) fn prim(p: gridcraft_chart::Prim) -> ChartPrim {
    use gridcraft_chart::{HAlign as H, Prim as P, VAlign as V};
    let stroke = |s: Option<(gridcraft_chart::Rgba, f32)>| (s.map(|(c, _)| rgba(c)), s.map_or(0.0, |(_, w)| w));
    match p {
        P::Rect { x, y, w, h, fill, stroke: st, radius } => {
            let (stroke, stroke_width) = stroke(st);
            ChartPrim::Rect { x, y, w, h, fill: fill.map(rgba), stroke, stroke_width, radius }
        }
        P::Line { pts, color, width, dash } => ChartPrim::Line { points: flat(&pts), color: rgba(color), width, dash },
        P::Polygon { pts, fill, stroke: st } => {
            let (stroke, stroke_width) = stroke(st);
            ChartPrim::Polygon { points: flat(&pts), fill: rgba(fill), stroke, stroke_width }
        }
        P::Wedge { cx, cy, r_outer, r_inner, a0, a1, fill, stroke: st } => {
            let (stroke, stroke_width) = stroke(st);
            ChartPrim::Wedge { cx, cy, r_outer, r_inner, a0, a1, fill: rgba(fill), stroke, stroke_width }
        }
        P::Circle { cx, cy, r, fill, stroke: st } => {
            let (stroke, stroke_width) = stroke(st);
            ChartPrim::Circle { cx, cy, r, fill: fill.map(rgba), stroke, stroke_width }
        }
        P::Text { x, y, text, size, color, bold, align, valign, rotation } => ChartPrim::Text {
            x,
            y,
            text,
            size,
            color: rgba(color),
            bold,
            across: match align {
                H::Left => TextAnchor::Start,
                H::Center => TextAnchor::Middle,
                H::Right => TextAnchor::End,
            },
            down: match valign {
                V::Top => TextAnchor::Start,
                V::Middle => TextAnchor::Middle,
                V::Bottom => TextAnchor::End,
            },
            rotation,
        },
    }
}

/// A chart step moved by (`dx`, `dy`).
pub(crate) fn offset(p: ChartPrim, dx: f32, dy: f32) -> ChartPrim {
    let shift = |pts: Vec<f32>| pts.chunks(2).flat_map(|c| [c.first().copied().unwrap_or(0.0) + dx, c.get(1).copied().unwrap_or(0.0) + dy]).collect();
    match p {
        ChartPrim::Rect { x, y, w, h, fill, stroke, stroke_width, radius } => {
            ChartPrim::Rect { x: x + dx, y: y + dy, w, h, fill, stroke, stroke_width, radius }
        }
        ChartPrim::Line { points, color, width, dash } => ChartPrim::Line { points: shift(points), color, width, dash },
        ChartPrim::Polygon { points, fill, stroke, stroke_width } => ChartPrim::Polygon { points: shift(points), fill, stroke, stroke_width },
        ChartPrim::Wedge { cx, cy, r_outer, r_inner, a0, a1, fill, stroke, stroke_width } => {
            ChartPrim::Wedge { cx: cx + dx, cy: cy + dy, r_outer, r_inner, a0, a1, fill, stroke, stroke_width }
        }
        ChartPrim::Circle { cx, cy, r, fill, stroke, stroke_width } => ChartPrim::Circle { cx: cx + dx, cy: cy + dy, r, fill, stroke, stroke_width },
        ChartPrim::Text { x, y, text, size, color, bold, across, down, rotation } => {
            ChartPrim::Text { x: x + dx, y: y + dy, text, size, color, bold, across, down, rotation }
        }
    }
}
