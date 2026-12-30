//! The GridCraft engine as the RowCraft app sees it: one [`WorkbookSession`] holding one open
//! workbook, exported to Kotlin through UniFFI.
//!
//! Sheets, rows and columns count from 0. Positions and sizes are in sheet units (96 to the inch)
//! from the sheet's top left corner. Colours are ARGB in an `i32`, as Android holds them.
//!
//! Most of the grid, chart and data reading is adapted from GridCraft for Android; see `NOTICE`.

uniffi::setup_scaffolding!();

mod ask;
mod comments;
mod convert;
mod drawing;
mod error;
mod filter;
mod format;
mod grid;
mod look;
mod objects;
mod pivots;
mod print;
mod rules;
mod selection;
mod session;
mod sheet;
mod tables;
mod validation;
mod version;
mod workbook;

pub use ask::{CellRun, ColumnKind, ColumnText, FormulaTrial, TextChange};
pub use convert::{CellKind, Converted};
pub use error::EngineError;
pub use grid::CellRange;
pub use print::{PrintChoice, PrintFit, PrintPage, PrintPaper, PrintWhat};
pub use session::{CommandCall, WorkbookSession};
pub use version::engine_version;
