//! Comments, notes and links.

use crate::WorkbookSession;

/// A note or a comment thread on the active cell: its first entry and the replies.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CommentView {
    pub author: String,
    pub text: String,
    pub replies: Vec<CommentReply>,
    /// A threaded comment (with replies); otherwise a note.
    pub threaded: bool,
    pub resolved: bool,
}

/// A reply in a comment thread.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CommentReply {
    pub author: String,
    pub text: String,
}

/// A comment or note on the active sheet, as the comments pane lists it.
#[derive(Debug, Clone, PartialEq, uniffi::Record)]
pub struct CommentItem {
    pub row: u32,
    pub col: u32,
    /// Its cell, `B4`.
    pub cell: String,
    pub author: String,
    pub text: String,
    pub replies: u32,
    pub threaded: bool,
    pub resolved: bool,
}

#[uniffi::export]
impl WorkbookSession {
    /// The note or comment thread on the active cell, if any.
    pub fn comment(&self) -> Option<CommentView> {
        let s = self.lock();
        let d = s.active()?;
        let c = d.wb.active()?.comments.get(&d.selection.active)?;
        Some(CommentView {
            author: c.author.clone(),
            text: c.text.clone(),
            replies: c.replies.iter().map(|(a, t)| CommentReply { author: a.clone(), text: t.clone() }).collect(),
            threaded: c.threaded,
            resolved: c.resolved,
        })
    }

    /// The comments and notes on the active sheet, in reading order (row by row).
    pub fn comments(&self) -> Vec<CommentItem> {
        let Some((wb, si, _)) = self.snapshot() else { return vec![] };
        let Some(sh) = wb.sheet(si) else { return vec![] };
        let mut out: Vec<CommentItem> = sh
            .comments
            .iter()
            .take(10_000)
            .map(|(c, m)| CommentItem {
                row: c.row,
                col: c.col,
                cell: c.a1(),
                author: m.author.clone(),
                text: m.text.chars().take(2_000).collect(),
                replies: u32::try_from(m.replies.len()).unwrap_or(u32::MAX),
                threaded: m.threaded,
                resolved: m.resolved,
            })
            .collect();
        out.sort_by_key(|i| (i.row, i.col));
        out
    }

    /// Where the link in the active cell goes, if it has one.
    pub fn link(&self) -> Option<String> {
        let s = self.lock();
        let d = s.active()?;
        Some(gridcraft_engine::links::cell_link(&d.wb, d.wb.active_sheet(), d.selection.active)?.target)
    }

    /// The name comments are signed with.
    pub fn set_author(&self, name: String) {
        let name = name.trim();
        if !name.is_empty() {
            self.lock().prefs.user_name = name.chars().take(64).collect();
        }
    }
}
