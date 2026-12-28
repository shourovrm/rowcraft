# Lessons from WriteCraft

WriteCraft is the Word document editor in `~/repos/wordcraft-android` (package `io.github.shourovrm.writecraft`). It uses the WordCraft engine through the same kind of bridge. Each point below is a decision or a bug from that project. Paths are inside its `app/src/main/java/io/github/shourovrm/writecraft/` unless they start with another folder.

## Keeping the user's work

Losing edits when the app goes to the background was the user's main complaint about Google Sheets and Docs on phones. It is the first thing to get right here.

- **Recovery copy.** Every edit is followed by a copy in private storage, with the file's name and address beside it. The start screen offers the copy after a crash. See `files/RecoveryStore.kt`.
- **Power cuts.** A file renamed into place before its bytes reached the disk was empty after a power cut, and the app then crashed at every launch. The copy is now synced with `fd.sync()` before the rename, and an empty copy is skipped.
- **Saving to the user's file.** `files/ContentFileAccess.kt` opens the file with mode `wt`, syncs it, and reads the length back. The recovery copy is deleted only after that.
- **When to save.** The app saves a few seconds after the last edit and in `onPause`. `onStop` is too late: opening Recents only pauses an app, and swiping it away there ends it.
- **Coming back.** After Android ends the app, it reopens the same document at the same place, in the same mode, with the unsaved edits. For a workbook the place is the sheet, the scroll position, the selected range and any half-typed cell entry.
- **How it was tested.** The process was killed 0.2 and 1.5 seconds after Home, and the app was swiped away from Recents. Repeat both here.

## Files

- Files arrive as `content://` addresses. The app copies the file into its own folder and opens that copy, because the engine needs a path.
- `takePersistableUriPermission` keeps access after a restart. Some senders do not allow it, so the recent list must cope with an address that no longer opens.
- WriteCraft does not appear for files that other apps send as `application/octet-stream`. Decide here whether to accept that type and check the name.
- Another format is saved as a new file beside the original. GridCraft reads .xls, .xlsb and .ods but cannot write them.
- GridCraft 0.20.0 saves a password-protected workbook without its password. Our fork saves it with the password.
- A .csv file holds one sheet of plain values. Saving an edited workbook as .csv loses formulas, formats and other sheets, so ask first.
- A workbook with a password to modify is refused with the text in `io::MODIFY_PASSWORD_REQUIRED`. The bridge passes this on as a plain `Open` error for now.

## The engine

- One thread talks to the engine, with a 16 MB stack because nested content recurses deeply. See `WriteCraftApplication.kt`. The main thread never calls the engine.
- `document/DocumentController.kt` queues every call and publishes the state that screens read.
- Typing never waits for the engine. The keyboard edits a local copy at once, and the change is sent afterwards.
- A Rust panic is not turned into an error message in WriteCraft. GridCraft reports one as `EngineError::Internal` for commands; calls made outside commands are not covered.
- GridCraft workbooks sit behind an `Arc`. A screen can take a snapshot under the lock, release it, and read cells while the next edit runs.
- Macros and Python cells come from files other people made. GridCraft marks such a workbook `Trust::FromFile` and asks before running its code. The app should not offer to run it.
- The engine sends requests to show desktop dialogs. The bridge drops them, so the app has to ask its own questions, for example before overwriting cells.

## Touch and place

- A drag only scrolls. It never moves the selection or opens the keyboard. See `docs/interaction.md` in WriteCraft and `page/GestureMachine.kt`.
- View mode and edit mode are separate, and the place on screen is kept across both, across rotation, and when the keyboard opens.
- A wide table once appeared squeezed in the first file opened after launch, because the engine did not know the screen width yet. Lay out only once the size is known.
- Dragging sideways and up at once made wide tables hard to read. WriteCraft locks a drag to one direction.
- Pictures wider than the screen are shown smaller, with a button for a full-screen view. Charts on a sheet have the same problem.

## The keyboard

- A phone keyboard edits text through an input connection and may change any part of the word. Letters from a physical keyboard come another way and were once ignored. Test both.
- Android's own number keyboard has no `=`, `(` or `:`. A formula row above it is needed.

## Interface

- Snackbars can hide behind bottom sheets.
- Numbers typed in dialogs may use a comma or Bangla digits. See `tools/DecimalInput.kt`.
- Text offsets passed to the engine are UTF-16 units, as Kotlin counts them. Bangla letters show a mistake here quickly, so keep a Bangla test file.

## Build and release

- Copy the engine's `[patch.crates-io]` entries if a crate the bridge uses needs one. GridCraft 0.20.0 needs none: its patches are for the desktop interface.
- One debug `target` folder grew to 15 GB. Delete `target/debug` when the disk fills.
- The library for each kind of phone is built separately. An APK without its engine still installs and then crashes, so check that each APK contains `librowcraft.so`.
- A release needs its own signing key and `.env` with the `ROWCRAFT_*` names from `app/build.gradle.kts`. Neither goes into git. Back both up before the first release: updates must be signed with the same key.
- A debug build and a release build have different keys. Changing between them on a phone means uninstalling, which deletes recovery copies.
- When the engine is forked, update `NOTICE` and the notice shown in the app together. WriteCraft forgot the second one.

## Sending changes to GridCraft

GridCraft's contributor rules do not allow code from an agent that has operated a competing closed product. The sessions that wrote these documents used Google Sheets to describe its behaviour. A fix offered to GridCraft should come from a session that has not, and the user is asked first.
