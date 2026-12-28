# Touch and typing

Agreed on 27 December 2026. A file opens in view mode, and a double tap starts editing. These rules carry WriteCraft's rule that each touch has one meaning over to a grid.

## Moving around while editing

Google Sheets and Excel start editing a cell when the user only meant to move the sheet. This is one of the user's two main complaints about them, so these rules come before any other.

- A finger that moves only scrolls. It never selects a cell, starts an entry or opens the keyboard, in either mode.
- A single tap never starts an entry or opens the keyboard. Only the actions listed under Typing do.
- A touch that stops a moving sheet does nothing else.
- Scrolling during an entry keeps the entry open and unchanged, even when its cell leaves the screen. Typing brings the cell back into view.
- Test: during an entry, swipe 50 times in all directions, starting on cells. The selection and the entry must be unchanged.

## Touch

| Touch | View mode | Edit mode |
|---|---|---|
| Drag | Scrolls in one direction, or freely when it starts diagonally | Same; never changes the selection |
| Fling | Scrolls on; a touch stops it and does nothing else | Same |
| Pinch | Zooms | Zooms |
| Tap a cell | Selects it and shows its content in the formula bar | Selects it; the keyboard stays as it was |
| Tap the selected cell | Nothing | Nothing |
| Tap a checkbox | Selects its cell | Selects its cell and ticks or clears the box |
| Tap a cell with a link | Selects it and offers to open the link | Same |
| Double tap a cell | Starts edit mode on that cell | Edits its content and opens the keyboard |
| Long press a cell | Shows Copy | Selects it and shows Cut, Copy, Paste, Clear, Fill down, Fill right |
| Drag a selection handle | Changes the range | Same |
| Tap a row or column heading | Selects it | Selects it |
| Long press a heading | Shows Copy | Selects it and shows Insert, Delete, Hide, Resize |
| Drag a heading's edge | Nothing | Changes the width or height |

## Typing
- The keyboard opens only for a double tap, the formula bar, or a key on a physical keyboard.
- It starts with numbers for a number cell and letters for a text cell. An empty cell follows the cell above it. A button switches.
- Tapping another cell during an entry saves the entry, selects that cell and keeps the keyboard open. In a formula it inserts a reference instead.
- A row above it holds `= ( ) : , + - * / $`.
- On a physical keyboard, Ctrl works with A, B, C, F, I, S, U, V, X, Y and Z as on a computer.
- In a formula, tapping a cell inserts its name, and dragging that reference's handle extends it to a range. Any other drag still scrolls. Each reference has its own colour in the formula and on the grid.
- After `=` and a letter, matching functions are offered. Inside a function its arguments are shown.
- Enter confirms and moves down. Tab, or the next button, confirms and moves right.
- Back closes the keyboard first. A second Back asks before dropping a changed entry.
- Cancel in any dialog or sheet leaves the workbook unchanged.
- A half-typed entry survives the app going to the background.

## The place
- Frozen rows and columns stay in view, unless they would cover more than half the screen. They then scroll, and a note says so.
- The sheet, scroll position, zoom and selection are kept across rotation, the keyboard, changing sheets and a restart.
- When the keyboard opens, the view scrolls just enough to show the edited cell.
