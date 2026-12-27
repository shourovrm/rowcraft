# Scope (proposal)

This list is a proposal. The user has not agreed to it yet.

## First version
- Open .xlsx, .xlsm, .xls, .xlsb, .ods, .csv and .tsv. Save .xlsx and export .csv and PDF.
- Save automatically, with a recovery copy, as in WriteCraft.
- A grid that scrolls smoothly in both directions, with zoom and frozen rows and columns.
- Type values and formulas, with function suggestions and references picked by tapping.
- Undo, redo, cut, copy, paste, paste values, clear, fill down and right.
- Insert, delete, hide and resize rows and columns.
- Bold, italic, underline, font, size, text and fill colour, borders, alignment, wrapping, merging.
- Number formats: number, currency, percent, date, time, text, decimals.
- Sort, filter, find and replace.
- Sheets: add, rename, duplicate, delete, hide, reorder, colour.
- Sum, average and count of the selection.

## Later
- Column, bar, line and pie charts, with a full-screen view.
- Tables, and one row shown as a form for wide tables.
- Conditional formatting, data validation with drop-down lists, notes and comments.
- Named ranges, printing, page setup.
- Pivot tables: view and refresh first.

## Left out
Macros, Python cells, live collaboration, solver, what-if tools and external data. What a file already holds of these should be kept when it is saved. Test this for each kind before promising it.

## Google Sheets on the phone
Seen on 27 December 2026 in version 1.26.511, with a sample .xlsx file opened from the phone's storage.

- The file opened without being uploaded. The title said "On device".
- It opened for reading, with the sheet tabs at the bottom. A tap on a cell started editing and replaced the tabs with the formula bar and a formatting row.
- A second tap on the same cell showed Cut, Copy, Paste, Clear and Note.
- The formatting sheet held font, size, bold, italic, underline, strikethrough, text and fill colour, alignment, wrapping, rotation, currency, percent, decimals and more number formats.
- The + menu held link, chart, and a row or column on each side.
- The ⋮ menu held find and replace, remove filter, data validation, named ranges, make a copy, and share and export.
- A sheet's tab menu held duplicate, delete, rename, hide and tab colour.
- A number cell opened a number keyboard with a row of `= ( ) : - / * , + $ .` above it and an ABC button.
- Typing `=SU` offered SUM, SUMIF, SUMSQ and others. Inside `=SUM(` the arguments were shown, and a tap on a cell added its coloured reference.
- Back during an entry closed the keyboard, then asked whether to discard the change.
- A long press on a column heading selected the column, with a handle for its width and a menu.
- The chart was wider than the space beside the data and had to be scrolled to.

## Excel on the phone
Version 16.0.20806 on the phone asked for a sign-in before it would open a local file, so nothing beyond that screen was seen. These points come from Microsoft's pages, which are thin and may be out of date.

- [Touch guide](https://support.microsoft.com/en-us/office/excel-for-android-touch-guide-aef977da-6adf-4724-b054-8ca4bb1d7afb): drag a handle to select a range, double tap or use the formula bar to edit, drag a heading's edge to resize.
- [What's new on mobile](https://support.microsoft.com/en-us/topic/what-s-new-in-excel-on-mobile-platforms-1192b7d5-0d63-4d93-ab0e-4d33b3a20c81): conditional formatting, data validation and pivot tables can be viewed. Comments can be added.
- [Cards View](https://support.microsoft.com/en-us/excel/use-cards-view-to-work-with-table-data-on-your-phone) shows each row of a table as a card.
- Users [report](https://learn.microsoft.com/en-us/answers/questions/5172498/missing-key-features-in-excel-like-defining-a-prin) that print areas and drop-down lists are missing.

RowCraft can be better in three places: no account, dependable saving, and creating conditional formats and drop-down lists on the phone.

## Other Android ports of GridCraft
Both are MIT or Apache-2.0, so their code may be reused with credit in `NOTICE`. Neither has been run.

- [bearcraft-studios/gridcraft-android](https://github.com/bearcraft-studios/gridcraft-android) uses the same design as this project: a Rust bridge through UniFFI and a Kotlin Compose interface. It has about 11,700 lines of Kotlin and a 3,000-line bridge. It covers formats, charts, tables, filters, pivot tables, comments and drawing. Its last push was on 8 November 2026, with one beta release. Read its `viewport` function in `apps/gridcraft-android/src/lib.rs` and its `GridView.kt` before writing the grid.
- [kanaaka/gridcraft-android](https://github.com/kanaaka/gridcraft-android) packs the desktop interface into an app. It is built on GridCraft 0.5.0 and was last changed on 13 October 2026.
