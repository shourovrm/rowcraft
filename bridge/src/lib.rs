//! The GridCraft engine as the RowCraft app sees it: one [`WorkbookSession`] holding one open
//! workbook, exported to Kotlin through UniFFI.
//!
//! Sheets, rows and columns count from 0.

uniffi::setup_scaffolding!();

mod error;
mod session;
mod version;
mod workbook;

pub use error::EngineError;
pub use session::WorkbookSession;
pub use version::engine_version;
