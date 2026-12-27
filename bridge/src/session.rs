//! The open workbook and the lock every call takes.

use std::sync::{Arc, Mutex, MutexGuard, PoisonError};

use gridcraft_engine::Session;
use serde_json::Value;

use crate::EngineError;

#[derive(uniffi::Object)]
pub struct WorkbookSession {
    session: Mutex<Session>,
}

impl WorkbookSession {
    /// The session, even after a call panicked while holding it: the engine stays consistent
    /// between commands, and losing the open workbook would be worse.
    pub(crate) fn lock(&self) -> MutexGuard<'_, Session> {
        self.session.lock().unwrap_or_else(PoisonError::into_inner)
    }
}

#[uniffi::export]
impl WorkbookSession {
    /// A session holding a blank workbook.
    #[uniffi::constructor]
    pub fn new() -> Arc<Self> {
        #[cfg(target_os = "android")]
        android_logger::init_once(android_logger::Config::default().with_max_level(log::LevelFilter::Warn));
        let mut session = Session::new();
        session.new_workbook();
        Arc::new(Self { session: Mutex::new(session) })
    }

    /// Run the engine command `id` with `params`, a JSON object. Returns its result as JSON.
    pub fn execute(&self, id: String, params: String) -> Result<String, EngineError> {
        let params: Value = serde_json::from_str(&params).map_err(|error| EngineError::Command(format!("{id}: not JSON: {error}")))?;
        let mut session = self.lock();
        let result = session.execute(&id, params);
        // Requests to show the desktop app's dialogs; this app shows its own.
        session.take_ui_requests();
        Ok(result?.to_string())
    }
}
