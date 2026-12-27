# Touch and typing (proposal)

These rules are a proposal and need the user's agreement before the grid is built. They carry WriteCraft's rule that each touch has one meaning over to a grid.

## Touch

| Touch | View mode | Edit mode |
|---|---|---|
| Drag | Scrolls in one direction, or freely when it starts diagonally | Same; never changes the selection |
| Fling | Scrolls on; a touch stops it and does nothing else | Same |
| Pinch | Zooms | Zooms |
| Tap a cell | Selects it and shows its content in the formula bar | Selects it; the keyboard stays closed |
| Tap the selected cell | Nothing | Shows Cut, Copy, Paste, Clear |
| Double tap a cell | Starts edit mode on that cell | Edits its content and opens the keyboard |
| Long press a cell | Shows Copy | Selects it and shows the same menu |
| Drag a selection handle | Changes the range | Same |
| Tap a row or column heading | Selects it | Selects it |
| Drag a heading's edge | Nothing | Changes the width or height |

## Typing
- The keyboard opens only for a double tap, the formula bar, or a key on a physical keyboard.
- It starts with numbers for a number cell and letters for a text cell. A button switches.
- A row above it holds `= ( ) : , + - * / $`.
- In a formula, tapping a cell inserts its name and dragging inserts a range. Each reference has its own colour in the formula and on the grid.
- After `=` and a letter, matching functions are offered. Inside a function its arguments are shown.
- Enter confirms and moves down. Tab, or the next button, confirms and moves right.
- Back closes the keyboard first. A second Back asks before dropping a changed entry.
- A half-typed entry survives the app going to the background.

## The place
- Frozen rows and columns stay in view, unless they would cover more than half the screen. They then scroll, and a note says so.
- The sheet, scroll position, zoom and selection are kept across rotation, the keyboard, changing sheets and a restart.
- When the keyboard opens, the view scrolls just enough to show the edited cell.
