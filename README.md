# RowCraft

A spreadsheet editor for Android phones, built on [GridCraft](https://github.com/storytold/gridcraft), an open-source engine in Rust, with [a few changes of our own](https://github.com/shourovrm/gridcraft/tree/rowcraft/v0.20.0). It is the sister app of [WriteCraft](https://github.com/shourovrm/writecraft).

RowCraft opens, edits, recalculates and saves `.xlsx` workbooks and `.csv` files. It draws formats, tables, charts and conditional formats, and it sorts, filters, converts text to numbers and dates, and exports to PDF. Installable files are on the [releases page](https://github.com/shourovrm/rowcraft/releases).

- Swiping always scrolls. A cell opens for typing on a double tap, and a half-typed entry stays open while you scroll.
- Every edit, and every half-typed entry, is copied to the app's private storage when you leave the app. After Android ends the app, it opens at the same place with the entry still open.
- A workbook with a password is saved with it, and so is its private copy. You can set, change or remove the password; it is never stored.
- Copies made for sharing or printing are deleted after a day.

## Ask AI

Ask AI helps with formulas and with untidy columns. It is the only part of RowCraft that uses the internet, and it is off until you connect an AI account of your own (Cloudflare, OpenAI, Anthropic or OpenRouter) in Settings.

- Nothing is sent without a tap on Send, and "See what is sent" shows the exact text first.
- To write, explain or fix a formula, or to answer a question, it sends your request, and each visible sheet's name, data rows, column letters, headings and kinds. Of the sheet you are on, it also sends which cells you selected and the formulas in each column. It sends no value from the data; explaining or fixing also sends the error the cell shows.
- To tidy a column, it sends your request and that column's different texts. This is the only task that sends cell contents.
- The file's name, author, comments and pictures are never sent. Columns marked private are never sent, phone, ID and account numbers, e-mail addresses and words on your list are replaced by labels (both can be switched off), and a workbook can be closed to AI altogether.
- Requests go from your phone straight to the company you pick. Your key is encrypted on the phone.

## Building

You need the Android SDK (platform 37), NDK 28.2.13676358, JDK 21, Rust 1.95, [just](https://just.systems) and `cargo install cargo-ndk --version 4.1.2 --locked`. Set `ANDROID_HOME`, then:

```
just engine arm64-v8a   # build the Rust engine for one kind of phone
just dev                # install the debug app on the connected phone
just check              # lint and all tests
```

## Documents

- [docs/features.md](docs/features.md): the agreed scope, and what Google Sheets, Excel and two other GridCraft ports do
- [docs/interaction.md](docs/interaction.md): the agreed touch and typing rules
- [docs/lessons-from-writecraft.md](docs/lessons-from-writecraft.md): problems WriteCraft met and how it solved them

## Licence

MIT or Apache-2.0, at your option. [NOTICE](NOTICE) lists the work RowCraft builds on. RowCraft is an independent app, not made or endorsed by the makers of GridCraft.
