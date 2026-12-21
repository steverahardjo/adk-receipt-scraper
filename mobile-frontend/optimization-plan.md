# Optimization & dead-code cleanup plan

Status: dead-code phase committed; optimization phase in progress (Batches A–B done).

This is the working plan from the codebase audit. It tracks what was already removed, what was
deliberately left alone, and the remaining recomposition/allocation fixes.

## 1. Dead code — completed

The dead-code cleanup is committed in `mobile-frontend` as seven commits:

- `d6e3b36` `chore(designsystem): remove unused placeholder, tokens and icons`
- `a444ee6` `chore(shared): remove unused platform greeting scaffolding`
- `97eec5d` `chore(sources): remove unused source detail fields`
- `1a17bd7` `chore(localization): remove unused string fields and resources`
- `7e3b243` `chore(domain): remove unreferenced helper methods`
- `e4fc097` `fix(app): use localized toast titles for bills and bookings`
- `2eae516` `chore: remove unused imports`

Removed:

- `FeaturePlaceholder`, the template `compose-multiplatform.xml` drawable, unused design tokens/icons,
  `SakuMoney.money()`, `SakuSpacing.screen`, `SakuTheme.shapes`/`typography`, and `SakuToastState.queuedCount`.
- `Greeting.kt`, `Platform.kt` actuals, and their tests.
- Unused source detail fields (`capOverrun`, `activity`, `SourceActivity`) and the unreachable activity
  branch in `SourceDetailOverlay`.
- 16 dead localization fields / 48 string resources in the three languages.
- Unreferenced domain helpers (`Commitment.isOverdue`, `CommitmentLedger.on`,
  `SakuAppearanceState.selectMode`).
- Unused imports across eight files.
- Fixed the bill/booking toast titles to use the already-declared localized strings.

### Remaining dead-code candidates (deferred)

These were reported but intentionally not removed in the dead-code pass:

- Test-only domain formatting/helper APIs that duplicate `SakuStringOps`:
  `Goal.fundingLabel`/`paceLabel`/`planLabel`, `PortfolioSnapshot.fundingAssets`,
  `TransactionLedger.incomeIn`/`outflowIn`, `DaySpend.netCents`,
  `Commitment.amountLabel`/`dueLabel`/`metaLabel`/`dueSentence`/`overdue`,
  `NetWorthTrend.currentCents`/`lowCents`/`highCents`/`changePercentLabel`,
  `CalendarDay.longLabel`, `SakuInbox.localPart`, `ChatAnswer.hasRichContent`,
  `ColorwayMath.toHex`, `NotificationDaemon.watchSummary`, `AiProvider.model`.
- Unused `SakuSemanticColors` fields: `onSuccess`, `onWarning`, `pending`.
- `ColorwayCatalog.byId` (test-only), `loaded`, and `failures` (never surfaced).
- Remaining localization bypasses in the shell: `commitment.dueDay.monthLabel`,
  `asset.kind.label`, and `goal.dueLabel` in `SakuApp.kt` toast messages.

## 2. Optimization plan — pending

Each batch should compile and run tests before the next, with logical commits per area.

### Batch A — Localization hot path

- [x] Pre-split the pipe-delimited label lists once instead of on every access.
  `SakuStringOps.monthsLong`/`monthsShort`/`weekdaysShort`/`weekdayInitials` currently call
  `csv.split('|')` in computed getters; store parsed `List<String>` values on `LabelStrings`
  (or memoize by CSV).
- [x] Replace the 19 sequential `.replace(...)` passes in `LabelStrings.localizeDateText` with a
  single-pass token replacement; remember results where used in `HomeTrend.kt` and `BudgetsScreen.kt`.
- [x] Stop rebuilding `SakuStrings` on every shell recomposition. `SakuStringsProvider` calls
  `SakuStringsFactory.create()` (~590 `stringResource` lookups) unconditionally whenever the
  state-holding `SakuDestination` recomposes (notably onboarding keystrokes and route changes).
  Cache the adapter per language/environment or hoist the provider above the state-holding shell.
- [x] Stop keying `remember(...)` blocks on the whole `SakuStrings`/`LabelStrings` instance when
  only language matters (`FundsScreen`, `ExpensesScreen`, `BudgetsScreen`, `LiquidityStrata`,
  `HomeTrend`).
- [x] Revisit `SakuStringsProvider` keying on `dark`/density: the resources have no night/density
  variants (`values`, `values-es`, `values-id` only), so theme toggles currently rebuild strings
  for nothing.

### Batch B — Home recomposition and derived work

- [x] Keep `scrubIndex` inside the hero/chart subtree (or use a deferred-read State/`derivedStateOf`)
  so dragging the net-worth chart does not recompose all of `HomeScreen`.
- [x] `remember(schedule)` the widget derivations: `owedIn`, `upcoming(...).take`, and the
  `dueCents` total in `HomeWidgets.kt`; compute the upcoming list once and derive the total from it
  instead of filtering/sorting the schedule twice.
- [x] Remove the duplicate `schedule.upcoming(...)` + `schedule.dueCents(...)` computation between
  `HomeWidgets.kt` and `ExpensesScreen.kt`.
- [x] Remember chart point/date-label mappings in `HomeTrend.kt`.

### Batch C — AI planner input responsiveness

- [ ] Isolate composer draft state from the message `LazyColumn` in `AiPlannerScreen.kt` so each
  keystroke does not recompose the whole thread.
- [ ] `remember(answer.body) { annotated(answer.body) }` for markdown parsing.
- [ ] Remember mapped source/option/slice/legend lists keyed by their inputs
  (`AiPlannerScreen`, `ChatBlockContent`, `SakuChatBlocks`).

### Batch D — Per-composition allocations

- [ ] Hoist/remember static lists and sample objects built on every composition:
  `TabbedDestination` (`sampleBudget`, dock `items`, `createActions()`), `AddRecordScreen`
  (`recordTypes`, `categories`), `AddAssetScreen` (filtered `AssetKind.entries`),
  `AddGoalScreen` (money parsing / `Goal` / templates), `AddCommitmentScreen` (mapped segments).
- [ ] Make `SakuTheme.chartPalette` a stable remembered list instead of allocating a list on every
  read.
- [ ] Fix `rememberSakuTypography()`: memoize `sakuFontFamilies()` (3 `FontFamily` + 9 `Font`
  objects and resource lookups) instead of only remembering the type scale.
- [ ] Make `String.fill` scan the template once rather than once per placeholder occurrence.

### Batch E — Domain repeated/eager work

- [ ] Make `TransactionPeriod.spentByDay` lazy/derived (currently eagerly grouped in the
  constructor even though production never reads it).
- [ ] Deduplicate `CommitmentLedger.dueCents`/`upcoming` filtering and sorting.
- [ ] Replace the three chained `filter` passes in `CommitmentLedger.matchIn` with a single pass
  (`firstOrNull`/loop).
- [ ] Consider a cheaper grouping path in `Money.formatMoney` if profiling shows it is hot in
  ledger lists.

## 3. Verification

- Run `./kotlin build` and `./kotlin test` after each batch; capture output and report only the
  success line or failing names/error lines.
- Keep changes behavior-preserving; verify localized copy and screens manually when a visible
  screen path changes. Follow `AGENTS.md` for any UI validation (ask before running the full
  screenshot harness).
