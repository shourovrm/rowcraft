//! Charts and pictures over the active sheet.

use gridcraft_engine::core::{MAX_COLS, MAX_ROWS};
use gridcraft_engine::model::{Anchor, LegendPos};

use crate::WorkbookSession;
use crate::drawing::{ChartPrim, prim};

/// A chart or picture over the active sheet, and where it sits (sheet units).
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SheetObject {
    pub kind: ObjectKind,
    /// Its place in the sheet's list of that kind: what [`WorkbookSession::chart_prims`] and [`WorkbookSession::image_bytes`] take.
    pub index: u32,
    /// What the object and chart commands take as `id`.
    pub id: u32,
    pub x: f64,
    pub y: f64,
    pub width: f64,
    pub height: f64,
    pub alt: String,
}

#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum ObjectKind {
    Chart,
    Picture,
}

/// What the chart screen edits.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct ChartInfo {
    /// The chart's type as files name it: `ColumnClustered`, `Line`, `Pie`…
    pub kind: String,
    pub title: String,
    /// `none`, `bottom`, `top`, `left` or `right`.
    pub legend: String,
    pub x_title: String,
    pub y_title: String,
    /// The range the chart was made from; empty when not known.
    pub source: String,
}

#[uniffi::export]
impl WorkbookSession {
    /// The charts and pictures of the active sheet, bottom one first.
    pub fn objects(&self) -> Vec<SheetObject> {
        let Some((wb, si, _)) = self.snapshot() else { return vec![] };
        let Some(sh) = wb.sheet(si) else { return vec![] };
        let place = |kind, index: usize, id, anchor: &Anchor, alt: &str| SheetObject {
            kind,
            index: u32::try_from(index).unwrap_or(u32::MAX),
            id,
            x: sh.col_left(anchor.cell.col.min(MAX_COLS)) + f64::from(anchor.dx),
            y: sh.row_top(anchor.cell.row.min(MAX_ROWS)) + f64::from(anchor.dy),
            width: f64::from(anchor.width),
            height: f64::from(anchor.height),
            alt: alt.to_string(),
        };
        let pictures = sh.images.iter().enumerate().map(|(i, image)| place(ObjectKind::Picture, i, image.id, &image.anchor, &image.alt));
        let charts =
            sh.charts.iter().enumerate().map(|(i, chart)| place(ObjectKind::Chart, i, chart.id, &chart.anchor, chart.title.as_deref().unwrap_or("")));
        pictures.chain(charts).collect()
    }

    /// Chart `index` of the active sheet laid out at `width` × `height` (its own units, the
    /// size it is drawn at), as drawing steps.
    pub fn chart_prims(&self, index: u32, width: f32, height: f32) -> Vec<ChartPrim> {
        let Some((wb, si, _)) = self.snapshot() else { return vec![] };
        let Some(chart) = wb.sheet(si).and_then(|sh| sh.charts.get(index as usize)) else { return vec![] };
        let size = |v: f32| if v.is_finite() { v.clamp(1.0, 8192.0) } else { 1.0 };
        let data = gridcraft_chart::resolve(&wb, si, chart);
        gridcraft_chart::render(chart, &data, size(width), size(height), &gridcraft_chart::ApproxMeasure)
            .into_iter()
            .take(100_000)
            .map(prim)
            .collect()
    }

    /// The picture's file as the workbook holds it.
    pub fn image_bytes(&self, index: u32) -> Option<Vec<u8>> {
        let (wb, si, _) = self.snapshot()?;
        Some(wb.sheet(si)?.images.get(index as usize)?.data.to_vec())
    }

    /// What the chart with id `id` on the active sheet shows.
    pub fn chart_info(&self, id: u32) -> Option<ChartInfo> {
        let (wb, si, _) = self.snapshot()?;
        let chart = wb.sheet(si)?.charts.iter().find(|chart| chart.id == id)?;
        let legend = match chart.legend {
            LegendPos::None => "none",
            LegendPos::Bottom => "bottom",
            LegendPos::Top => "top",
            LegendPos::Left => "left",
            LegendPos::Right => "right",
        };
        Some(ChartInfo {
            kind: format!("{:?}", chart.kind),
            title: chart.title.clone().unwrap_or_default(),
            legend: legend.into(),
            x_title: chart.x_title.clone().unwrap_or_default(),
            y_title: chart.y_title.clone().unwrap_or_default(),
            source: chart.source.clone().unwrap_or_default(),
        })
    }
}
