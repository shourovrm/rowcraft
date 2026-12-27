//! What can go wrong, as messages the user can act on.

use gridcraft_engine::io::{PASSWORD_REQUIRED, WRONG_PASSWORD};

#[derive(Debug, thiserror::Error, uniffi::Error)]
#[uniffi(flat_error)]
pub enum EngineError {
    /// The engine refused or failed a command.
    #[error("{0}")]
    Command(String),
    #[error("{0}")]
    Open(String),
    #[error("This workbook is protected with a password.")]
    NeedsPassword,
    #[error("The password isn't correct.")]
    WrongPassword,
    #[error("{0}")]
    Save(String),
    #[error("There is no cell at row {row}, column {column} of sheet {sheet}.")]
    NoCell { sheet: u32, row: u32, column: u32 },
}

impl EngineError {
    /// The engine tells the password cases apart only by their text.
    pub(crate) fn opening(error: &gridcraft_engine::EngineError) -> Self {
        let message = error.to_string();
        if message.contains(PASSWORD_REQUIRED) {
            EngineError::NeedsPassword
        } else if message.contains(WRONG_PASSWORD) {
            EngineError::WrongPassword
        } else {
            EngineError::Open(message)
        }
    }
}

impl From<gridcraft_engine::EngineError> for EngineError {
    fn from(error: gridcraft_engine::EngineError) -> Self {
        EngineError::Command(error.to_string())
    }
}
