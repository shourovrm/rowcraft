use std::path::{Path, PathBuf};
use std::sync::Arc;

use rowcraft::{EngineError, WorkbookSession, engine_version};

fn fixture(name: &str) -> String {
    let path: PathBuf = [env!("CARGO_MANIFEST_DIR"), "tests", "files", name].iter().collect();
    path.to_str().unwrap().to_string()
}

fn opened(path: &Path) -> Arc<WorkbookSession> {
    let session = WorkbookSession::new();
    session.open(path.to_str().unwrap().to_string(), None).unwrap();
    session
}

/// The file was written by a library that stores formulas without their results.
#[test]
fn formulas_without_stored_results_are_calculated_on_opening() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    assert_eq!(session.sheet_names().unwrap(), ["Sales", "Summary"]);
    assert_eq!(session.cell_text(0, 1, 2).unwrap(), "12.00");
    assert_eq!(session.cell_text(1, 0, 1).unwrap(), "22");
}

#[test]
fn an_edit_updates_other_sheets_and_survives_saving() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    session.execute("cell.set".into(), r#"{"cell": "A2", "input": "10"}"#.into()).unwrap();
    assert_eq!(session.cell_text(1, 0, 1).unwrap(), "50");

    let folder = tempfile::tempdir().unwrap();
    let saved = folder.path().join("saved.xlsx");
    std::fs::write(&saved, session.xlsx_bytes().unwrap()).unwrap();
    assert_eq!(opened(&saved).cell_text(1, 0, 1).unwrap(), "50");
}

#[test]
fn a_file_that_cannot_be_opened_leaves_the_open_workbook() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    let result = session.open(fixture("missing.xlsx"), None);
    assert!(matches!(result, Err(EngineError::Open(_))));
    assert_eq!(session.sheet_names().unwrap(), ["Sales", "Summary"]);
}

#[test]
fn a_protected_file_asks_for_its_password() {
    let session = WorkbookSession::new();
    let open = |password: Option<&str>| session.open(fixture("protected.xlsx"), password.map(str::to_string));
    assert!(matches!(open(None), Err(EngineError::NeedsPassword)));
    assert!(matches!(open(Some("wrong")), Err(EngineError::WrongPassword)));
    open(Some("rowcraft")).unwrap();
    assert_eq!(session.sheet_names().unwrap(), ["Sales", "Summary"]);
}

#[test]
fn a_cell_outside_the_sheet_is_an_error() {
    let result = WorkbookSession::new().cell_text(0, 0, 16_384);
    assert!(matches!(result, Err(EngineError::NoCell { .. })));
}

#[test]
fn the_engine_version_is_known() {
    assert!(engine_version().starts_with("0."));
}
