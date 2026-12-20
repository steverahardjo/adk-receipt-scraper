# Instructions for Coding Agents

This project uses the [Kotlin Toolchain](https://kotlin-toolchain.org/) via `./kotlin`.
Run `./kotlin --help` or `./kotlin <command> --help` for commands and options.

## UI Development

Use the Compose Hot Reload MCP server to develop and validate UI changes. It gives faster feedback than an
emulator or simulator, with tools to interact with the app, capture screenshots, and inspect the composable
semantics tree. Configure it with `./kotlin compose-hot-reload-mcp-server --help`. Prefer headless mode.

Before changing UI code:

1. Start the app in the background:
   `./kotlin run -m <compose-hot-reloadable-module> --compose-hot-reload`
2. Call MCP `status` repeatedly until `connected: true`. The first build can take minutes. `status` is the only
   readiness signal — do not tail/grep logs or use sleep loops.
3. If startup fails, inspect `lastError` in `status` and MCP `get_logs`.
4. Edit UI, then apply changes with MCP `reload` (or `await_reload` with `buildContinuous: true`).

## Screenshots and Visual Review

`./kotlin run -m desktopApp -- --screenshot build/screenshots` renders every screen headlessly to PNGs. It is
slow and writes many files nobody asked for.

**Ask before running it.** State which captures you intend to render and wait for a yes.

If the answer is no — or no answer comes — run the app instead (`./kotlin run -m desktopApp`) and tell the human
what to look at: screen, sheet, theme, gesture. A preview the human drives beats PNGs they did not ask for.

Never consider a UI change verified because a build passed: a compile says nothing about what is on screen.

## Command Output

Capture test/build output instead of dumping it. On success report a one-line confirmation
(e.g. `Tests: successful` or `Build: successful`). On failure print only failing test name(s) or error lines with
minimal surrounding context — never the full log.
