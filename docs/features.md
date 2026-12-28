# Scope of the first version

Agreed on 27 December 2026. The first release holds everything in this list. The stages at the end give the order of work.

## Two promises
Google Sheets and Excel fail at both of these on the user's phone. Neither may be traded for another feature.

1. Moving around the sheet never starts an edit. The rules are in `docs/interaction.md`.
2. Leaving the app never loses work, however short the time away. Every finished edit goes into the recovery copy at once, and a half-typed entry is stored as it is typed. After Android ends the app, it reopens the same workbook at the same place with both.

## Files
- Create a blank workbook.
- Open .xlsx, .xlsm, .xls, .xlsb, .ods, .csv and .tsv.
- Save .xlsx as .xlsx and .xlsm as .xlsm. The engine keeps an .xlsm file's macros without running them, and drops them when it writes .xlsx.
- Treat .xlsb and .ods as imports. The engine reads only their data and last calculated values, so a formula arrives as a fixed value. The app says so on opening.
- Save edits to .xls, .xlsb and .ods files as a new .xlsx file beside the original.
- Export .csv and PDF, print, set up the page, and make a copy.
- Before a print or a PDF, choose the print area, the selection, the whole sheet or all sheets, and for that one time the size, orientation, gridlines and headings.
- Save automatically, with a recovery copy, as in WriteCraft.
- Keep a workbook's password when saving, in its recovery copy too, and set, change or remove it. The password itself is never stored.

## Grid and editing
- A grid that scrolls smoothly in both directions, with zoom and frozen rows and columns.
- Type values and formulas, with function suggestions and references picked by tapping.
- Undo, redo, cut, copy, paste, paste values, clear, fill down and right.
- Insert, delete, hide, resize and group rows and columns.
- Find and replace.
- Sum, average, count, smallest and largest of the selection.
- Sheets: add, rename, duplicate, delete, hide, reorder, colour, and a list of all sheets.

## Formatting
- Font, size, bold, italic, underline, strikethrough, text and fill colour.
- Horizontal and vertical alignment, wrapping, clipping, rotation, merging.
- Borders: each side, inner, outer, all or none, with a colour and line style.
- Number formats: number, currency with a choice of currency, accounting, percent, scientific, date, time, text, decimals.
- Clear formatting.

## Data
- Sort by value or colour. Filter by value, condition or colour, with a search over the values.
- A new filter covers the whole block of data around the selected cell.
- Convert the selected cells to numbers, dates or text, and split a column of text into several.
- Conditional formatting: show, create and edit rules, including colour scales.
- Data validation: show, create and edit rules, including drop-down lists.
- Named ranges, links, notes and comments.
- Tables, and one row shown as a form for wide tables.
- Pivot tables: view and refresh.

## Charts
- Show the charts a file already holds, with a full-screen view.
- Create column, bar, line and pie charts, and set the type, legend, titles and colours.
- Place a new chart beside the data, not over it, and no wider than the screen.

## Left out
Macros, Python cells, live collaboration, solver, what-if tools and external data. What a file already holds of these should be kept when it is saved. Test this for each kind before promising it.

## Stages
Each stage ends with an app that can be installed and tried on the phone.

1. Grid: open a file, scroll, zoom, freeze. Test with a large workbook and a Bangla one.
2. Safe editing: blank workbook, typing, formulas, undo, saving, recovery. Kill the app 0.2 and 1.5 seconds after Home, and swipe it away from Recents, both with a finished edit and with a half-typed entry.
3. Everyday tools: formatting, rows, columns, sheets, copy and paste, fill.
4. Data: sort, filter, find, conditional formatting, data validation, named ranges, links, notes and comments.
5. Charts, tables, the row form and pivot tables.
6. Export, printing and page setup, then the release.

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

A second look on the same day added these points.

- The ⋮ menu also offered to create a filter once a cell was selected. With an empty cell selected, the filter covered that one cell.
- The filter panel held sorting both ways and by colour, filtering by condition and by colour, and a search.
- The formatting sheet also held conditional formatting, clear formatting, and a page with ten border choices and a border style.
- A conditional format was a single colour or a colour scale. Closing the rule screen with ✕ still applied the rule.
- Data validation could be created, with a list of items, a drop-down in the cell and help text.
- A column's menu held cut, copy, paste, auto-fill, clear, delete, sort both ways, freeze, hide, resize and group.
- Selecting several cells replaced the formula bar with their sum, average, largest and smallest values.
- The chart screen held type, legend, titles and colour. Leaving it with ✕ still placed the chart, over the data.
- Share and export held send a copy, save as and print.

## Excel on the phone
Version 16.0.20806 on the phone asked for a sign-in before it would open a local file, so nothing beyond that screen was seen. These points come from Microsoft's pages, which are thin and may be out of date.

- [Touch guide](https://support.microsoft.com/en-us/office/excel-for-android-touch-guide-aef977da-6adf-4724-b054-8ca4bb1d7afb): drag a handle to select a range, double tap or use the formula bar to edit, drag a heading's edge to resize.
- [What's new on mobile](https://support.microsoft.com/en-us/topic/what-s-new-in-excel-on-mobile-platforms-1192b7d5-0d63-4d93-ab0e-4d33b3a20c81): conditional formatting, data validation and pivot tables can be viewed. Comments can be added.
- [Cards View](https://support.microsoft.com/en-us/excel/use-cards-view-to-work-with-table-data-on-your-phone) shows each row of a table as a card.
- Users [report](https://learn.microsoft.com/en-us/answers/questions/5172498/missing-key-features-in-excel-like-defining-a-prin) that print areas and drop-down lists are missing.

RowCraft can be better than Excel in needing no account and in creating conditional formats and drop-down lists on the phone. It can be better than both in dependable saving, and in a Cancel button that leaves the workbook unchanged.

## Other Android ports of GridCraft
Both are MIT or Apache-2.0, so their code may be reused with credit in `NOTICE`. Neither has been run.

- [bearcraft-studios/gridcraft-android](https://github.com/bearcraft-studios/gridcraft-android) uses the same design as this project: a Rust bridge through UniFFI and a Kotlin Compose interface. RowCraft adapts its `viewport` code and does not fork it. It holds its own changed copy of GridCraft 0.10.0, has no recovery copy, and keeps its grid in one file of 2,520 lines. Compiling its bridge against GridCraft 0.20.0 gave 11 errors, all in chart and picture code.
- [kanaaka/gridcraft-android](https://github.com/kanaaka/gridcraft-android) packs the desktop interface into an app. It is built on GridCraft 0.5.0 and was last changed on 13 October 2026.
