# Saku

Saku is an AI-assisted personal finance, fund and net-worth tracker built with
[Kotlin Multiplatform](https://kotlinlang.org/docs/multiplatform.html) and
[Compose Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/compose-multiplatform.html),
targeting Android, iOS and Desktop. It is built with the
[Kotlin Toolchain](https://kotlin-toolchain.org/latest/).

## What the app does

- **Home** — net worth, pockets and sources, the weekly move, and what is coming up.
- **Funds** — liquid and illiquid holdings, goals, and funding progress.
- **Expenses** — calendar-first ledger, scheduled bills and bookings, spend stats, filters and CSV export.
- **AI Plan** — a chat planner over the user's pockets, funds and budget context.
- **Budgets** — spending analytics, monthly cap and pocket caps.
- **Add record** — expense entry (manual or OCR), plus bills, bookings, assets and goals.
- **Settings** — profile, account & security, Saku inbox, Saku AI, rates & pricing, language, appearance,
  notifications and about, with subpages per area.

The app ships in English, Indonesian and Spanish (`shared/composeResources/values*`).
The visual language is documented in [`design/README.md`](./design/README.md) and
[`design/design-system.md`](./design/design-system.md).

## Project layout

- [`/androidApp`](./androidApp) — the Android application.
- [`/desktopApp`](./desktopApp) — the desktop (JVM) application, including the screenshot harness.
- [`/iosApp`](./iosApp) — the iOS application.
- [`/shared`](./shared) — the shared Compose UI, domain, navigation and localization code.
  `shared/src` holds common code; sibling `src@<platform>` folders (e.g. `src@android`, `src@ios`,
  `src@jvm`) hold platform-specific implementations. Test sources mirror this in `test` / `test@<platform>`.
- [`/design`](./design) — static design reference (design system tokens, brand mark, screen mockups).
- [`/tools`](./tools) — generator scripts for brand assets, icons and proof samples.
- [`/goal-detail-plan.md`](./goal-detail-plan.md) — implementation plan for the goal detail sheet
  (planned, not started).
- [`/onboarding-plan.md`](./onboarding-plan.md) — implementation plan for the seven-step first-run
  onboarding wizard (planned, not started).
- [`/optimization-plan.md`](./optimization-plan.md) — dead-code cleanup status and pending
  recomposition/allocation optimizations.
- [`/web-plan.md`](./web-plan.md) — plan for the desktop-only web version: feature scope, Compose/Wasm
  stack, desktop shell and layout (§2.1), browser auth, hosting and build order.

The `kotlin` (macOS/Linux) and `kotlin.bat` (Windows) scripts in the project root are self-bootstrapping
wrappers for the Kotlin Toolchain: they download the pinned toolchain version on first use, so no separate
installation is required.

## Building, running and testing

Build the whole project with `./kotlin build` (or a single module with `-m <module>`).

Run a module from the command line:

- Android app: `./kotlin run -m androidApp`
- Desktop app: `./kotlin run -m desktopApp`
- iOS app: `./kotlin run -m iosApp`

Run tests with `./kotlin test`, or `./kotlin test -m <module>` for a single module.

Run `./kotlin --help` for the full command list.

### Compose Hot Reload

For fast UI iteration, start the app with Compose Hot Reload and connect via the Compose Hot Reload MCP
server:

```bash
./kotlin run -m desktopApp --compose-hot-reload
./kotlin compose-hot-reload-mcp-server --help
```

### Desktop preview and screenshots

The desktop entry point accepts flags for jumping straight to a screen and for headless captures:

```bash
# Open the desktop app directly on a route / appearance / colorway / language
# Colorways: indigo, vampire, emerald (files in shared/composeResources/files/colorways)
./kotlin run -m desktopApp -- --route settings --appearance dark --colorway vampire --language en

# Render headless captures to PNG (narrow with --only; `--language` and `--colorway` also apply)
./kotlin run -m desktopApp -- --screenshot build/screenshots --only home,settings
```

Ask before running the full screenshot harness — it touches every screen and writes many files.

## Docs

- [`AGENTS.md`](./AGENTS.md) — instructions for coding agents working in this repo.
- [`design/README.md`](./design/README.md) — design reference index.
- [`design/design-system.md`](./design/design-system.md) — colours, typography, spacing, shapes, voice.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html),
[Kotlin Toolchain](https://kotlin-toolchain.org/latest/), [Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/),
[Ktor](https://ktor.io/).
