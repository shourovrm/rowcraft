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

fn sheet_names(session: &WorkbookSession) -> Vec<String> {
    session.info().sheets.into_iter().map(|sheet| sheet.name).collect()
}

/// The file was written by a library that stores formulas without their results.
#[test]
fn formulas_without_stored_results_are_calculated_on_opening() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    assert_eq!(sheet_names(&session), ["Sales", "Summary"]);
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
    std::fs::write(&saved, session.export_bytes("saved.xlsx".into(), None).unwrap()).unwrap();
    assert_eq!(opened(&saved).cell_text(1, 0, 1).unwrap(), "50");
}

#[test]
fn a_file_that_cannot_be_opened_leaves_the_open_workbook() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    let result = session.open(fixture("missing.xlsx"), None);
    assert!(matches!(result, Err(EngineError::Open(_))));
    assert_eq!(sheet_names(&session), ["Sales", "Summary"]);
}

#[test]
fn a_protected_file_asks_for_its_password() {
    let session = WorkbookSession::new();
    let open = |password: Option<&str>| session.open(fixture("protected.xlsx"), password.map(str::to_string));
    assert!(matches!(open(None), Err(EngineError::NeedsPassword)));
    assert!(matches!(open(Some("wrong")), Err(EngineError::WrongPassword)));
    open(Some("rowcraft")).unwrap();
    assert_eq!(sheet_names(&session), ["Sales", "Summary"]);
}

#[test]
fn a_workbook_saved_with_a_password_opens_only_with_it() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    let folder = tempfile::tempdir().unwrap();
    let path = folder.path().join("locked.xlsx");
    std::fs::write(&path, session.save_bytes("locked.xlsx".into(), Some("গোপন 1".into())).unwrap()).unwrap();
    let open = |password: Option<&str>| session.open(path.display().to_string(), password.map(str::to_string));
    assert!(matches!(open(None), Err(EngineError::NeedsPassword)));
    open(Some("গোপন 1")).unwrap();
    assert_eq!(sheet_names(&session), ["Sales", "Summary"]);
    assert!(session.export_bytes("sales.csv".into(), Some("x".into())).is_err());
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

#[test]
fn a_new_workbook_is_blank_and_replaces_the_open_one() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    session.new_workbook();
    assert_eq!(sheet_names(&session), ["Sheet1"]);
    assert!(!session.info().dirty);
}

#[test]
fn an_edit_can_be_undone_and_redone() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    assert!(!session.info().can_undo);
    session.execute("cell.set".into(), r#"{"cell": "A2", "input": "10"}"#.into()).unwrap();
    assert!(session.info().can_undo && session.info().dirty);
    session.execute("edit.undo".into(), "{}".into()).unwrap();
    assert_eq!(session.cell_text(0, 1, 0).unwrap(), "3");
    assert!(session.info().can_redo);
}

#[test]
fn a_format_the_engine_cannot_write_is_refused() {
    let session = WorkbookSession::new();
    assert!(matches!(session.export_bytes("old.xls".into(), None), Err(EngineError::Save(_))));
}

#[test]
fn a_csv_file_holds_the_active_sheet() {
    let session = opened(Path::new(&fixture("sales.xlsx")));
    let text = String::from_utf8(session.export_bytes("sales.csv".into(), None).unwrap()).unwrap();
    assert!(text.contains("Quantity,Price,Total"), "{text}");
}

#[test]
fn saving_leaves_nothing_unsaved_and_exporting_does_not() {
    let session = WorkbookSession::new();
    session.execute("cell.set".into(), r#"{"cell": "A1", "input": "1"}"#.into()).unwrap();
    session.export_bytes("copy.xlsx".into(), None).unwrap();
    assert!(session.info().dirty);
    session.save_bytes("own.xlsx".into(), None).unwrap();
    assert!(!session.info().dirty);
}

#[test]
fn another_file_under_the_same_path_replaces_the_open_workbook() {
    let folder = tempfile::tempdir().unwrap();
    let path = folder.path().join("open.csv");
    let session = WorkbookSession::new();
    for content in ["first", "second"] {
        std::fs::write(&path, content).unwrap();
        session.open(path.to_str().unwrap().into(), None).unwrap();
        assert_eq!(session.cell_text(0, 0, 0).unwrap(), content);
    }
}
