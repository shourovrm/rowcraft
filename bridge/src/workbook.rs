//! Creating, opening, describing and saving the workbook.

use gridcraft_engine::core::CellRef;
use gridcraft_engine::model::{Visibility, Workbook};
use gridcraft_engine::{Session, display, io};
use serde_json::json;

use crate::look::argb;
use crate::session::run;
use crate::{EngineError, WorkbookSession};

/// A sheet's tab.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct SheetTab {
    pub name: String,
    /// Hidden (or very hidden) sheets have no tab until they are unhidden.
    pub hidden: bool,
    pub protected: bool,
    /// The protection has a password (unprotecting asks for it).
    pub password: bool,
    pub tab_color: Option<i32>,
}

/// The workbook as the editor's chrome shows it.
#[derive(Debug, Clone, uniffi::Record)]
pub struct WorkbookInfo {
    /// Changes when another workbook is opened or created.
    pub document_id: u64,
    /// Changes with every edit, undo and redo: ask for the viewport again when it does.
    pub revision: u64,
    pub title: String,
    pub path: Option<String>,
    pub dirty: bool,
    pub can_undo: bool,
    pub can_redo: bool,
    pub undo_label: Option<String>,
    pub redo_label: Option<String>,
    pub sheets: Vec<SheetTab>,
    pub active_sheet: u32,
    /// Protect Workbook is on (sheets can't be added, moved, renamed or deleted), and whether a
    /// password guards it.
    pub structure_locked: bool,
    pub structure_password: bool,
    /// Calculation Options: `automatic`, `automaticExceptTables` or `manual`.
    pub calc_mode: String,
}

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
        // The app opens private copies, all under one name. The engine would take the next one for
        // the workbook that is already open and keep showing this one.
        if let Some(document) = session.active_mut() {
            document.path = None;
        }
        Ok(())
    }

    /// A blank workbook in place of the one open now.
    pub fn new_workbook(&self) {
        let mut session = self.lock();
        for index in (0..session.documents().len()).rev() {
            session.close_document(index);
        }
        session.new_workbook();
    }

    /// The workbook's title, sheets, revision and undo state.
    pub fn info(&self) -> WorkbookInfo {
        info(&self.lock())
    }

    /// Show the sheet at `index`.
    pub fn activate_sheet(&self, index: u32) -> Result<(), EngineError> {
        run(&mut self.lock(), "sheet.activate", json!({ "sheet": index }))?;
        Ok(())
    }

    /// What the cell shows: its value in its number format.
    pub fn cell_text(&self, sheet: u32, row: u32, column: u32) -> Result<String, EngineError> {
        let session = self.lock();
        let workbook = &session.doc()?.wb;
        let cell = CellRef::new(row, column);
        let sheet_data = workbook.sheet(sheet as usize).filter(|_| cell.is_valid()).ok_or(EngineError::NoCell { sheet, row, column })?;
        Ok(display::cell_text(workbook, sheet_data, cell))
    }

    /// The workbook as a file called `name`, whose ending chooses the format: .xlsx, .xlsm, or
    /// the active sheet as .csv or .tsv. Only .xlsm keeps macros. The app writes the bytes.
    /// With `password`, only an Excel workbook, which then opens with that password.
    pub fn export_bytes(&self, name: String, password: Option<String>) -> Result<Vec<u8>, EngineError> {
        let (workbook, _, _) = self.snapshot().ok_or_else(|| EngineError::Save("No workbook is open.".into()))?;
        encode(&workbook, &name, password.as_deref())
    }

    /// [`Self::export_bytes`] for the workbook's own file: the workbook counts as saved from here,
    /// so an edit made while the app writes the bytes is unsaved again.
    pub fn save_bytes(&self, name: String, password: Option<String>) -> Result<Vec<u8>, EngineError> {
        let mut session = self.lock();
        let bytes = encode(&session.doc()?.wb, &name, password.as_deref())?;
        if let Some(document) = session.active_mut() {
            document.saved = document.wb.clone();
        }
        Ok(bytes)
    }
}

fn encode(workbook: &Workbook, name: &str, password: Option<&str>) -> Result<Vec<u8>, EngineError> {
    let bytes = match password {
        Some(password) => io::save_bytes_with_password(workbook, name, password),
        None => io::save_bytes(workbook, name),
    };
    bytes.map_err(|error| EngineError::Save(error.to_string()))
}

fn info(s: &Session) -> WorkbookInfo {
    let Some(d) = s.active() else {
        return WorkbookInfo {
            document_id: 0,
            revision: 0,
            title: String::new(),
            path: None,
            dirty: false,
            can_undo: false,
            can_redo: false,
            undo_label: None,
            redo_label: None,
            sheets: vec![],
            active_sheet: 0,
            structure_locked: false,
            structure_password: false,
            calc_mode: "automatic".into(),
        };
    };
    let theme = &d.wb.theme;
    WorkbookInfo {
        document_id: d.uid,
        revision: d.revision,
        title: d.display_title(),
        path: d.path.clone(),
        dirty: d.is_dirty(),
        can_undo: !d.undo.is_empty(),
        can_redo: !d.redo.is_empty(),
        undo_label: d.undo.last().map(|h| h.label.clone()),
        redo_label: d.redo.last().map(|h| h.label.clone()),
        sheets: d
            .wb
            .sheets
            .iter()
            .map(|sh| SheetTab {
                name: sh.name.clone(),
                hidden: sh.visibility != Visibility::Visible,
                protected: sh.is_protected(),
                password: sh.protection.as_ref().is_some_and(|p| p.password.is_some() || p.legacy_password_hash.is_some()),
                tab_color: sh.tab_color.and_then(|c| c.resolve(theme)).map(argb),
            })
            .collect(),
        active_sheet: u32::try_from(d.wb.active_sheet()).unwrap_or(0),
        structure_locked: d.wb.protected_structure,
        structure_password: d.wb.structure_password.is_some(),
        calc_mode: match d.wb.calc.mode {
            gridcraft_engine::model::CalcMode::Automatic => "automatic",
            gridcraft_engine::model::CalcMode::AutomaticExceptTables => "automaticExceptTables",
            gridcraft_engine::model::CalcMode::Manual => "manual",
        }
        .into(),
    }
}
