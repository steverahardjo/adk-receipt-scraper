# Instructions for Coding Agents

This project uses the [Kotlin Toolchain](https://kotlin-toolchain.org/) (a dedicated build tool for Kotlin) through
the `./kotlin` wrapper.
Run `./kotlin --help` to see the available commands, or `./kotlin <command> --help` to see command-specific options.

## UI Development

Use the Compose Hot Reload MCP server to develop and validate UI changes. It significantly shortens the feedback loop
and is much faster than running the app in an emulator or simulator.
It provides tools for interacting with the app, capturing screenshots, and inspecting the composable semantic tree.
Run `./kotlin compose-hot-reload-mcp-server --help` to learn how to configure the MCP server.
Prefer headless mode when available.
To use MCP server make sure that the app is running in `--compose-hot-reload` mode. Use `./kotlin run --help` to learn
more.

Before making any changes in the UI code, start the app first in the background
(`./kotlin run -m <compose-hot-reloadable-module> --compose-hot-reload`), then immediately call the MCP `status` tool.
Repeat `status` until it reports `connected: true` (the first build can take minutes). `status` is the only readiness
signal: do NOT tail/grep the run log or write sleep loops. If startup fails, check `lastError` in `status` and the MCP
`get_logs` tool.

Once connected, edit the UI and apply changes with MCP `reload` (or `await_reload` if `buildContinuous: true`).

## Screenshots and visual review

The screenshot harness (`./kotlin run -m desktopApp -- --screenshot build/screenshots`) renders every screen
headlessly, one PNG per capture. It is slow, it touches every screen, and it writes dozens of files nobody asked
for.

**Ask before running it.** State which captures you intend to render and wait for a yes.

If the answer is no — or if no answer comes — run the app instead (`./kotlin run -m desktopApp`) and let the human
look at it. Say what to look at: the screen, the sheet, the theme, the gesture. A preview the human drives is worth
more than a PNG they did not ask for.

Either way, never call a UI change verified on the strength of a build passing: a successful compile says nothing
about what is on screen.

## Command output

Capture test/build output instead of dumping it. On success report only a one-line confirmation (e.g.
`Tests: successful` or `Build: successful`). If something fails, print only the failing test name(s) or
error lines with the minimal surrounding context — never the full log.
