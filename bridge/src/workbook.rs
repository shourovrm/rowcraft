//! Opening, reading and saving the workbook.

use gridcraft_engine::core::CellRef;
use gridcraft_engine::{display, io};
use serde_json::json;

use crate::{EngineError, WorkbookSession};

#[uniffi::export]
impl WorkbookSession {
    /// Open the file at `path` in place of the workbook open now, which stays when this fails.
    pub fn open(&self, path: String, password: Option<String>) -> Result<(), EngineError> {
        let mut session = self.lock();
        let before = session.active().map(|document| document.uid);
        let result = session.execute("file.open", json!({ "path": path, "password": password }));
        session.take_ui_requests();
        result.map_err(|error| EngineError::opening(&error))?;
        let opened = session.active().map(|document| document.uid);
        if let Some(earlier) = before.filter(|_| before != opened).and_then(|uid| session.document_index(uid)) {
            session.close_document(earlier);
        }
        Ok(())
    }

    pub fn sheet_names(&self) -> Result<Vec<String>, EngineError> {
        let session = self.lock();
        Ok(session.doc()?.wb.sheets.iter().map(|sheet| sheet.name.clone()).collect())
    }

    /// What the cell shows: its value in its number format.
    pub fn cell_text(&self, sheet: u32, row: u32, column: u32) -> Result<String, EngineError> {
        let session = self.lock();
        let workbook = &session.doc()?.wb;
        let cell = CellRef::new(row, column);
        let sheet_data = workbook.sheet(sheet as usize).filter(|_| cell.is_valid()).ok_or(EngineError::NoCell { sheet, row, column })?;
        Ok(display::cell_text(workbook, sheet_data, cell))
    }

    /// The workbook as an .xlsx file. The app writes the bytes where the user chose.
    pub fn xlsx_bytes(&self) -> Result<Vec<u8>, EngineError> {
        let session = self.lock();
        io::save_bytes_as(&session.doc()?.wb, "workbook.xlsx", io::FileKind::Xlsx).map_err(|error| EngineError::Save(error.to_string()))
    }
}
