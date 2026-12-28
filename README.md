# RowCraft

A spreadsheet editor for Android phones, built on [GridCraft](https://github.com/storytold/gridcraft), an open-source engine in Rust, with [a few changes of our own](https://github.com/shourovrm/gridcraft/tree/rowcraft/v0.20.0). It is the sister app of [WriteCraft](https://github.com/shourovrm/writecraft).

RowCraft opens, edits, recalculates and saves `.xlsx` workbooks and `.csv` files. It draws formats, tables, charts and conditional formats, and it sorts, filters, converts text to numbers and dates, and exports to PDF. There is no release yet.

- Swiping always scrolls. A cell opens for typing on a double tap, and a half-typed entry stays open while you scroll.
- Every edit, and every half-typed entry, is copied to the app's private storage when you leave the app. After Android ends the app, it opens at the same place with the entry still open.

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
