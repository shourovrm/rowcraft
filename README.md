# RowCraft

A spreadsheet editor for Android phones, built on [GridCraft](https://github.com/storytold/gridcraft), an open-source engine in Rust. It is the sister app of [WriteCraft](https://github.com/shourovrm/writecraft).

The project is at its start. The app opens to a screen with its name and the engine's version. The Rust bridge can open, edit, recalculate and save a workbook, and has tests for this. The app cannot open a file yet.

## Building

You need the Android SDK (platform 37), NDK 28.2.13676358, JDK 21, Rust 1.95, [just](https://just.systems) and `cargo install cargo-ndk --version 4.1.2 --locked`. Set `ANDROID_HOME`, then:

```
just engine arm64-v8a   # build the Rust engine for one kind of phone
just dev                # install the debug app on the connected phone
just check              # lint and all tests
```

## Documents

- [docs/features.md](docs/features.md): the proposed scope, and what Google Sheets, Excel and two other GridCraft ports do
- [docs/interaction.md](docs/interaction.md): the proposed touch and typing rules
- [docs/lessons-from-writecraft.md](docs/lessons-from-writecraft.md): problems WriteCraft met and how it solved them

## Licence

MIT or Apache-2.0, at your option. [NOTICE](NOTICE) lists the work RowCraft builds on. RowCraft is an independent app, not made or endorsed by the makers of GridCraft.
