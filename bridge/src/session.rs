//! The open workbook and the locks every call takes.

use std::ops::{Deref, DerefMut};
use std::sync::{Arc, Mutex, MutexGuard, PoisonError};

use gridcraft_engine::Session;
use gridcraft_engine::model::Workbook;
use serde_json::Value;

use crate::EngineError;

/// The workbook, its active sheet's index and its revision.
pub(crate) type Snapshot = (Arc<Workbook>, usize, u64);

/// An engine command and its parameters, a JSON object.
#[derive(Debug, Clone, uniffi::Record)]
pub struct CommandCall {
    pub id: String,
    pub params: String,
}

#[derive(uniffi::Object)]
pub struct WorkbookSession {
    session: Mutex<Session>,
    /// The workbook after the last call that held the session. The grid reads this, so it can
    /// scroll while a long calculation holds the session.
    published: Mutex<Option<Snapshot>>,
}

/// The session while a call holds it. Letting go publishes the workbook for the grid.
pub(crate) struct Held<'a> {
    session: MutexGuard<'a, Session>,
    published: &'a Mutex<Option<Snapshot>>,
}

impl Deref for Held<'_> {
    type Target = Session;
    fn deref(&self) -> &Session {
        &self.session
    }
}

impl DerefMut for Held<'_> {
    fn deref_mut(&mut self) -> &mut Session {
        &mut self.session
    }
}

impl Drop for Held<'_> {
    fn drop(&mut self) {
        let snapshot = self.session.active().map(|document| (document.wb.clone(), document.wb.active_sheet(), document.revision));
        *self.published.lock().unwrap_or_else(PoisonError::into_inner) = snapshot;
    }
}

impl WorkbookSession {
    /// The session, even after a call panicked while holding it: the engine stays consistent
    /// between commands, and losing the open workbook would be worse.
    pub(crate) fn lock(&self) -> Held<'_> {
        Held { session: self.session.lock().unwrap_or_else(PoisonError::into_inner), published: &self.published }
    }

    fn reading(snapshot: Option<Snapshot>) -> Arc<Self> {
        Arc::new(Self { session: Mutex::new(Session::new()), published: Mutex::new(snapshot) })
    }

    pub(crate) fn snapshot(&self) -> Option<Snapshot> {
        self.published.lock().unwrap_or_else(PoisonError::into_inner).clone()
    }
}

/// Run a command and drop the engine's requests to show the desktop app's dialogs.
pub(crate) fn run(session: &mut Session, id: &str, params: Value) -> Result<Value, EngineError> {
    let result = session.execute(id, params);
    session.take_ui_requests();
    Ok(result?)
}

#[uniffi::export]
impl WorkbookSession {
    /// A session holding a blank workbook.
    #[uniffi::constructor]
    pub fn new() -> Arc<Self> {
        #[cfg(target_os = "android")]
        android_logger::init_once(android_logger::Config::default().with_max_level(log::LevelFilter::Warn));
        let created = Self { session: Mutex::new(Session::new()), published: Mutex::new(None) };
        created.lock().new_workbook();
        // Signs comments until the user sets a name of their own.
        created.lock().prefs.user_name = "RowCraft user".into();
        Arc::new(created)
    }

    /// A session for reading the grid as it is now, whatever changes in this one afterwards.
    pub fn frozen(&self) -> Arc<Self> {
        Self::reading(self.snapshot())
    }

    /// Like [`Self::frozen`], with another sheet as the active one.
    pub fn frozen_sheet(&self, sheet: u32) -> Arc<Self> {
        Self::reading(self.snapshot().map(|(workbook, _, revision)| (workbook, sheet as usize, revision)))
    }

    /// Run the engine command `id` with `params`, a JSON object. Returns its result as JSON.
    pub fn execute(&self, id: String, params: String) -> Result<String, EngineError> {
        let params: Value = serde_json::from_str(&params).map_err(|error| EngineError::Command(format!("{id}: not JSON: {error}")))?;
        Ok(run(&mut self.lock(), &id, params)?.to_string())
    }

    /// Run several commands as one undo step. When one fails, none of them has happened.
    pub fn execute_together(&self, commands: Vec<CommandCall>) -> Result<(), EngineError> {
        let mut calls = Vec::new();
        for CommandCall { id, params } in commands {
            let params: Value = serde_json::from_str(&params).map_err(|error| EngineError::Command(format!("{id}: not JSON: {error}")))?;
            calls.push((id, params));
        }
        let mut session = self.lock();
        let label = calls.first().and_then(|(id, _)| gridcraft_engine::find_command(id)).map_or("", |command| command.label);
        let result = session.grouped(label, |session| {
            for (id, params) in calls {
                session.execute(&id, params)?;
            }
            Ok(())
        });
        session.take_ui_requests();
        Ok(result?)
    }

    /// Why the command `id` cannot run now, or nothing when it can.
    pub fn disabled_reason(&self, id: String) -> Option<String> {
        match gridcraft_engine::find_command(&id) {
            Some(command) => (command.enabled)(&self.lock()).err(),
            None => Some(format!("unknown command {id}")),
        }
    }
}
