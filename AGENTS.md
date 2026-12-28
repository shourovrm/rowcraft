# RowCraft

A spreadsheet editor for Android phones on the GridCraft Rust engine. Sister app of WriteCraft
(`~/repos/wordcraft-android`), with the same stack, layout and rules.

## Stack
android; profile copied from `~/.claude/stacks/android` (configs in repo root; do not edit), plus a
Rust library. House style: Kotlin, Jetpack Compose only, no XML layouts; coroutines, no RxJava.

## Commands (always use these, not raw tools)
- `just check`              lint + types + dead code + tests, Kotlin and Rust; before a commit
- `just engine <abi>`       build the Rust library into the app (needed before `just dev`)
- `just bindings`           regenerate the Kotlin bindings after changing the bridge's exports
- `just dev`                install the debug app
- `just release`            every release APK and checksums, in `dist/`

## Layout (where things go)
bridge/    Rust crate over the engine; its exported functions are the app's only way to it
bindgen/   generates the Kotlin bindings
app/       the Android app; under app/src/main/java/io/github/shourovrm/rowcraft/:
  app/       start screen
  document/  the controller every screen uses to reach the engine, and typing into cells
  files/     opening, saving, recovery copies and recent files
  grid/      the sheet: drawing, touch, selection, the formula bar
  ai/        Ask AI: the providers, the key storage and the panel; see docs/ask-ai.md
  tools/     toolbar, sheet tabs, and the sheets for formatting, data, comments and charts
  theme/     colours (values come from res/values/colors.xml and values-night)
app/src/main/uniffi/  generated bindings, committed; never edited by hand
docs/      scope, touch rules, and what WriteCraft taught us
hooks/     agent hook that protects lint and rule files
A new file goes in the directory whose role matches; a new directory is asked for.

## Project facts
- The engine is a git dependency on our fork, `shourovrm/gridcraft`, pinned to a commit of its
  branch `rowcraft/v0.20.0`: GridCraft's tag v0.20.0 with our few commits on top.
- Follow numbered releases, not nightlies. A new release gets a new branch with our commits moved
  onto it. The fork has its own `AGENTS.md`.
- The engine calculates, reads and writes workbooks. It does not draw the grid: the app does.
- `WorkbookSession.execute` runs any engine command by its id; ids and parameters are in
  `docs/engine-commands.txt`.
- Sheets, rows and columns count from 0 in the bridge; engine commands take `A1` names.
- User text lives in string resources.

## Notes
- Read `docs/lessons-from-writecraft.md` before designing files, saving, touch or typing.
- `docs/features.md` and `docs/interaction.md` are agreed. Ask before departing from them.
