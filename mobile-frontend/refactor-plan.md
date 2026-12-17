# Refactor plan — duplicate code, shared modules, and wasted work

Status: proposed. Nothing in this plan has been applied yet.

Prepared with the Kotlin API-design, control-flow, Kotlin Toolchain, Compose performance and
Compose state-and-effects skills. The codebase is about 20,700 lines across `shared`, with
`designsystem`, `domain`, `feature/*`, `app` and `navigation` as packages inside one module.

Guiding rules:

- Every phase preserves behavior unless a change is called out as a deliberate consistency fix
  (those need a visual check before landing).
- Refactors land as small commits, each leaving `./kotlin test` and `./kotlin build` green.
- No new build modules in phases 1–4. "Module" here means a package-level shared owner; extracting
  `designsystem` / `domain` into separate Kotlin Toolchain modules is a later, optional phase.
- No visual redesign, no screenshot harness without asking, no dependency changes.

## 1. Duplicate code and misplaced ownership

### 1.1 Safe one-to-one dedupes

| # | Where | Duplication | Proposed owner |
| --- | --- | --- | --- |
| D1 | `feature/addrecord/AddRecordScreen.kt:450` `sanitizeAmount` | Byte-for-byte algorithm of `domain/Money.kt` `sanitizeUsdInput` | Delete the private copy; call `sanitizeUsdInput` (already imported in the other add forms). |
| D2 | `feature/budgets/BudgetsScreen.kt:536` `Divider()` | Repeats design-system `SakuHairline` (`SakuVault.kt:47`) | Use `SakuHairline`; delete the private composable. |
| D3 | `feature/budgets/BudgetsScreen.kt:133`, `feature/expenses/ExpensesScreen.kt:213`, `designsystem/components/SakuChatBlocks.kt:131` | The same 4-colour chart palette (`primaryContainer`, `primary`, `success`, `warning`) also present in `charts/SakuChartTheme.kt` | Expose one `SakuTheme.chartPalette` (or `rememberSakuChartPalette()`) and consume it in charts and screens. |
| D4 | `domain/Portfolio.kt:295-327`, `domain/Commitment.kt:280-360` | "replace by id or append" implemented four times (`plus(Asset)`, `plus(Goal)`, `plus(Commitment)`, `updating`) | One internal `upsertById` / `replaceById` helper in `domain`; keep the existing public operators as one-liners. |
| D5 | `feature/settings/SettingsScreen.kt:554` and `feature/settings/DaemonAppsScreen.kt:99` | Daemon status dot + wording (`Off`, `Waiting for notification access`, `Listening to …`) | A domain read (e.g. `DaemonStatus` / `daemonSummary`) plus one composable status row; fixes the subtle difference where Settings also says "No apps allowed". |
| D6 | `domain/Csv.kt:53` `decimalAmount` vs `domain/Money.kt:12` `formatUsd` | Both convert cents to a decimal dollar string | Internal `centsToDecimal(cents)` in `Money.kt` reused by CSV (grouping/symbol stay presentation). |
| D7 | `domain/ChatAnswer.kt:152-159` `wholeOrTenth` vs `domain/Money.kt:77` `formatThousandsCompact` vs `feature/funds/AddGoalScreen.kt:508` `plainAmount` | Three variants of one-decimal/plain number formatting | One small formatting helper in `Money.kt` (or a new `domain/AmountText.kt`) with separate presentation vs input forms. |
| D8 | `domain/Period.kt:203` `WeekdayShort` vs `domain/ExpenseStats.kt:123` `WeekdayLabels` | Two identical weekday lists | Expose one internal `weekdayLabel(index)` / list and reuse. |
| D9 | `feature/sources/Sources.kt:88` `String.initials()` vs `domain/Preferences.kt:132` `SakuUser.initials` | Two "first letters of a name" algorithms | One `domain` helper `initialsOf(name)` if both screens want the same rule; otherwise document why they differ. |
| D10 | `feature/expenses/TransactionDetailSheet.kt` `SectionHeader` vs `designsystem/components/SakuSpendStats.kt` `StatsSection` | Uppercase mono heading + hairline + optional trailing | Design-system `SakuRuleHeader` (or similar) used by both sheets and stats. |
| D11 | `feature/expenses/TransactionDetailSheet.kt:342` and `CommitmentDetailSheet.kt` `onAddProof` toast | Same "Not wired yet / document picker" toast text | Small shared helper for the pending-picker toast. |
| D12 | `feature/sources/Sources.kt:41` and `feature/funds/FundsScreen.kt:433` | `institution · mask` join repeated | `Asset.metaLabel` on the domain type (or an extension next to `Asset`). |

### 1.2 Chart point type

`domain/Budget.kt` declares `ChartPoint(label, value)` and `designsystem/.../SakuChartTheme.kt`
declares an identical `SakuChartDatum(label, value)`. Four screens convert between them:
`ExpensesScreen.kt:476`, `BudgetsScreen.kt:158`, `HomeTrend.kt:125`,
`AiPlannerScreen.kt:439`.

Options:

1. One type: move the chart datum to `domain` (it is already `ChartPoint`) and let the chart
   components accept it; delete `SakuChartDatum` and all four mappings. Trade-off: the design
   system starts importing a domain type.
2. Keep both types and add one mapping helper in a single feature-level owner.

Recommendation: option 1. Both types are plain presentational data with no domain rules, and the
alternative is a mapping layer with no owner repeated at four call sites. If we want the design
system to stay domain-free, keep `SakuChartDatum` and introduce a single `toChartData()` helper in
a shared `feature` utility instead of mapping inline.

### 1.3 Hardcoded figures that now have domain owners

| Where | Literal | Real source |
| --- | --- | --- |
| `feature/home/HomeScreen.kt:219` | `"$42,850.00"` | `portfolio.netWorthCents` via `formatUsd` |
| `feature/home/HomeScreen.kt:221` | `"+3.4% 30d"` | `sampleNetWorth.changePercent(NetWorthRange.Week)` (currently `+1.0% 7d`; see note) |
| `feature/settings/SettingsScreen.kt:1116` | `"$42,850.00"` | `portfolio.netWorthCents`; pass `portfolio` into `SettingsScreen` from the shell |
| `feature/settings/SettingsScreen.kt:975` | `"$3,000.00"` | `sampleBudget(BudgetPeriod.December).capCents` |
| `feature/aiplanner/AiPlannerScreen.kt:163` | `"Context: 4 sources · $42,850"` | `portfolio` from the shell (`assets.size` / net worth) |

`feature/funds/FundsScreen.kt:483` already computes the weekly delta from `sampleNetWorth`, which is
why Home's `+3.4% 30d` and Funds' `+1.0% 7d` disagree today. Fixing this changes visible copy on
Home, Settings and the AI context strip, so it needs a visual check and a product decision on
whether Home wants a 7-day or 30-day window.

### 1.4 Repeated UI scaffolding

- Header actions `SakuThemeToggle()` + `SakuIconButton(Notifications, onClick = {})` are repeated in
  `HomeScreen.kt:187`, `ExpensesScreen.kt:231`, `FundsScreen.kt:149`, `BudgetsScreen.kt:177`, and
  partly `SettingsScreen.kt:125`. Extract a `SakuTopBarActions` / `SakuNotificationsAction`
  composable in the design system (and keep the not-wired notification behavior explicit in one
  place).
- Header + chrome modifier + `Column` + `verticalScroll` + page padding is repeated in every tab
  root and every add/settings flow with two different bottom insets (`88.dp` for the dock,
  `spacing.xl` for pushed routes). A `SakuScreen` / `SakuScaffold` wrapper taking `chrome`, header
  slot and bottom inset would remove the boilerplate without hiding the layout. It must keep the
  header outside the scroll container where the current screens need that.
- `Liquidity.entries.map { SakuStratum(...) }` is identical in `HomeScreen.kt:244` and
  `FundsScreen.kt:214`. Extract a `LiquidityStrata` composable or a domain/UI helper so Home and
  Funds cannot render different labels or colours.
- `AddRecordScreen`, `AddCommitmentScreen`, `AddGoalScreen`, `AddAssetScreen` and `AddGoalScreen`'s
  pickers repeat the same `FlowRow` of filter chips (category, repeats, pockets, cadence). A small
  `SakuChipPicker` in the design system could own the label + row spacing; keep the individual
  value shapes in the forms.
- `feature/funds/AddAssetScreen.kt:301` and `feature/commitment/AddCommitmentScreen.kt:289` both
  define a `KindPicker`; they pick different enums, so only the segmented-control shape is shared
  (see D4-style small helper, not a forced common type).

### 1.5 File size / package organisation

Screens that are large mostly because they hold several independent sections or private helpers:

| File | Lines | Suggested split (same package) |
| --- | --- | --- |
| `feature/settings/SettingsScreen.kt` | 1202 | `SettingsScreen.kt`, `AccountSecuritySection.kt`, `AutomationSection.kt`, `PreferencesSection.kt`, `NotificationsSection.kt`, `ProfileAboutSection.kt`, `SettingsRows.kt` |
| `feature/home/HomeScreen.kt` | 756 | `HomeScreen.kt`, `HomeWidgets.kt` (`HomeWidget`, `ThisMonthWidget`, `ComingUpWidget`, `GoalsWidget`, `GoalRail`) |
| `feature/expenses/ExpensesScreen.kt` | 711 | `ExpensesScreen.kt`, `ScheduledBody.kt`, `ExpenseFilters.kt` (`TxFilter`, `filtered`, `intensity`), `CashflowCard.kt` |
| `feature/aiplanner/AiPlannerScreen.kt` | 665 | `AiPlannerScreen.kt`, `ChatBlockContent.kt`, `SampleThread.kt`, `ChatMarkdown.kt` (`annotated`) |
| `feature/funds/FundsScreen.kt` | 490 | `FundsScreen.kt`, `FundsLanes.kt`, `FundsFormat.kt` (`AssetKind.icon`, `Liquidity.option`, delta label) |
| `feature/funds/AddGoalScreen.kt` | 516 | form file + `GoalTemplates.kt` / pickers if the move stays behavior-neutral |

File splits are pure moves and should be separate commits from behavior changes so a regression is
easy to locate.

### 1.6 Optional later work: real modules

`shared` currently contains the design system, domain, features and app shell. Moving
`designsystem` and `domain` into separate Kotlin Toolchain modules (new `designsystem/` and
`domain/` directories with `module.yaml`, dependencies declared in `shared/module.yaml`) would
enforce the boundaries the comments already describe. Cost: new build files, dependency rewiring,
and a `compose` settings block for the design-system module. Benefit is architectural rather than
performance. Recommendation: decide after phases 1–4; do not mix it into the cleanup.

## 2. Inefficient or wasted work

These are ordered by expected impact, not by file order.

### P1 — Ledger rescans and sorts the same rows for every read

`TransactionLedger.inPeriod` filters and sorts (`domain/Transaction.kt:63-67`). On one Expenses
recomposition/selection change the code runs it repeatedly:

- `ExpensesScreen.kt:167` `spentByDay(month)` — month heat.
- `ExpensesScreen.kt:172` `days(selection)` — ledger groups.
- `ExpensesScreen.kt:173-174` `incomeIn` / `outflowIn` — two more scans.
- `ExpensesScreen.kt:175` `expenseStats(selection)` — calls `inPeriod` (`ExpenseStats.kt:52`), then
  calls `days(selection)` (`ExpenseStats.kt:67`), which calls `inPeriod` again.
- `ExpenseStats.kt:80-95` groups merchants and, inside the `maxWithOrNull` comparator, re-sums the
  same pocket rows on every comparison.

Fix shape:

- Add a single period read on `TransactionLedger` that returns the filtered, sorted rows once, and
  derive `days`, `spentByDay`, `income`, `outflow` and `expenseStats` from those rows.
- Let `expenseStats` group the already-selected spends instead of calling `inPeriod`/`days` again.
- Precompute each merchant's pocket totals before choosing the dominant pocket; the comparator
  should compare two already-computed ints.
- `DaySpend.spentCents` and `netCents` (`Transaction.kt:47-51`) are recomputed on every access;
  compute them once when the day groups are built (or make them `val` initialized from
  `transactions`).
- Test: keep `ExpenseStatsTest` results identical and add a test that the single-pass reads agree
  with the current per-call results.

### P2 — Chart data rebuilt on every recomposition, including drag frames

`SakuLineChart` and `SakuBarChart` run `LaunchedEffect(modelProducer, data)`
(`SakuLineChart.kt:102`, `SakuBarChart.kt:76`) — a new list identity restarts the model transaction
and animation.

- `feature/home/HomeTrend.kt:125` maps `points` to `SakuChartDatum` inside composition, while
  `scrubIndex` changes on every drag frame (`HomeScreen.kt:143`). Scrub therefore rebuilds the
  chart model and animation at frame rate.
- `feature/expenses/ExpensesScreen.kt:476` passes `stats.byWeekday.map { SakuChartDatum(...) }`
  unremembered, so every recomposition re-fires the bar-chart model.
- `feature/aiplanner/AiPlannerScreen.kt:439` (and options/sources at lines 231–280) maps inside
  `ChatBlockContent` on every recomposition; `annotated(answer.body)` (line 431) rebuilds the
  annotated string each time.

Fix: remember the chart data list by its semantic key (`trend`/`range`, `stats.byWeekday`,
`block.points`) and keep scrub state out of the data key. Then check that scrubbing no longer
restarts the chart animation. `SakuLineChart` also computes min/max twice (`span` and
`rangeProvider`, `SakuLineChart.kt:172-198`) and keys `rangeProvider` only on `data`, so
`tightRange` changes leave a stale range; combine the bounds into one remembered value keyed on
`data` and `tightRange`.

### P3 — `SakuCalendar` drag closure captures stale callbacks

`SakuSchedule.kt:178` keys `pointerInput(daysInMonth, leadingBlanks, rows)` and captures
`enabledOf`, `onRangeStart`, `onRangeExtend`, `onRangeEnd` once. In `ExpensesScreen.kt:296`,
`enabledOf` reads `markedDays`, which changes when the month or schedule changes. Dragging after a
month switch can therefore still consult the old `markedDays` closure. Use `rememberUpdatedState`
for the callbacks/lambdas, or key the gesture on the values it reads. This is a correctness fix as
well as an allocation cleanup.

### P4 — Calendar cell callbacks allocate dates and recompute lookups per cell

`ExpensesScreen.kt:279-300` builds a fresh `CalendarDay(month.year, month.month, day)` inside each
of `intensityOf`, `markerOf` and `enabledOf`, and the calendar calls them per cell during
composition. `heat`, `markedDays` and `scheduledByDay` are already keyed by date; build small maps
of `day-of-month -> value` once in `remember(month, heat, ...)` and have the callbacks index them
with the `Int` the calendar already provides. `selectedDays` (`ExpensesScreen.kt:169`) also builds
`month.days()` and filters it just to extract day numbers; compute it directly from the selection
or keep the existing helper if clarity matters more.

### P5 — Unremembered derived values in screens

- `ExpensesScreen.kt:173-174` `income`/`outflow` are recomputed every recomposition.
- `HomeScreen.kt` `ComingUpWidget` calls `schedule.upcoming` and `schedule.dueCents` (which calls
  `upcoming` again) without `remember`; `ThisMonthWidget` recomputes `owedIn`. Cheap with today's
  fixtures, but they are per-recomposition list filters and the schedule is the kind of input that
  grows.
- `FundsScreen.kt:206,214` rebuild dropdown options and strata on every recomposition; derive them
  once per `portfolio`.
- `HomeTrend`/`NetWorthTrend` helpers (`changeCents`, `changePercent`, `lowCents`, `highCents`)
  each call `series(range)`; `HeroStats` and `FundsScreen` call them several times for the same
  range. A small remembered reading (or computing once per page) avoids repeated scans of a short
  list; worth doing only alongside P2, not on its own.

### P6 — Measurement candidates (do not change without evidence)

- `SakuSwitch` reads `offset` from `animateFloatAsState` in composition and turns it into `Dp`
  (`.offset(x = ThumbInset + offset.dp)`, `SakuInputs.kt:303`), so the switch recomposes on every
  animation frame instead of deferring to layout. The same pattern exists in `SakuProgressBar`
  (`SakuIndicators.kt:144-160`). These are small and short animations; measure before spending
  effort. If touched, the repair is `Modifier.offset { IntOffset(...) }` / `graphicsLayer`, not a
  redesign.
- `SakuCalendar.DayCell` animates a colour per cell (`SakuSchedule.kt:233`); 31 cells per month is
  expected work, not wasted work.
- `SakuChromeScrollDriver` already uses `snapshotFlow` and `Modifier.sakuChrome` reads its
  animated value inside `graphicsLayer`, so scrolling does not recompose the screen. Leave it alone.
- `SakuTheme` / `rememberSakuVicoTheme` use `remember` correctly; do not add redundant remembers.

### P7 — One-off allocation hot spots worth folding into other work

- `SakuChatBlocks.kt:131-145` rebuilds the donut palette, slices and legend items on every
  composition; `SakuSpendStats.kt:120-128` rebuilds legend items too. Remember them by `data`/
  `slices`.
- `AiPlannerScreen.kt:352` `receiptThumbnail()` is already remembered; keep it.
- `ExpensesScreen.kt:279-300` calendar lambdas are addressed in P4.

## 3. Subphases

Each subphase is one commit and leaves `./kotlin test` and `./kotlin build` green.

### Phase 1 — safe dedupes

| Subphase | Contents | Notes |
| --- | --- | --- |
| 1.1 | Delete `AddRecordScreen.sanitizeAmount`; call `domain.sanitizeUsdInput`. | D1 |
| 1.2 | Replace `BudgetsScreen.Divider()` with `SakuHairline`. | D2 |
| 1.3 | Expose one `SakuTheme.chartPalette`; use it in `SakuChartTheme`, Budgets, Expenses, Chat blocks. | D3 |
| 1.4 | Extract domain `upsertById` / `replaceById`; keep `plus` and `updating` as one-liners. | D4 |
| 1.5 | Share decimal and one-decimal formatting between `Money`, `Csv` and `AddGoalScreen.plainAmount`. | D6, D7 |
| 1.6 | Expose one weekday label list from `Period.kt`; reuse in `ExpenseStats`. | D8 |
| 1.7 | Extract daemon status read; share the status dot/wording between Settings and DaemonApps. | D5 |
| 1.8 | Add `Asset.metaLabel`; reuse in `Sources` and `FundsScreen`. | D12 |
| 1.9 | Add design-system `SakuRuleHeader`; use in detail sheet and spend stats. | D10 |
| 1.10 | Share the pending-document-picker toast between the two detail hosts. | D11 |
| 1.11 | Collapse `ChartPoint` and `SakuChartDatum` into one type. | D-chart |

### Phase 2 — domain efficiency

| Subphase | Contents | Notes |
| --- | --- | --- |
| 2.1 | Add one period read on `TransactionLedger`; derive `days`, `spentByDay`, `incomeIn`, `outflowIn` and `expenseStats` from it. | P1 |
| 2.2 | Cache `DaySpend` totals; precompute merchant pocket totals before comparing. | P1 |

### Phase 3 — Compose efficiency and calendar correctness

| Subphase | Contents | Notes |
| --- | --- | --- |
| 3.1 | Combine `SakuLineChart` bounds into one remembered value keyed on data and `tightRange`. | P2 |
| 3.2 | Remember chart data in HomeTrend, Expenses and AI planner; keep scrub out of the key. | P2 |
| 3.3 | Use `rememberUpdatedState` for `SakuCalendar` drag callbacks. | P3 |
| 3.4 | Remember Expenses' income/outflow; index calendar callbacks by day-of-month maps. | P4, P5 |
| 3.5 | Remember Home/Funds derived schedule and portfolio values; small chart legend remembers. | P5, P7 |

### Phase 4 — shared UI seams

| Subphase | Contents | Notes |
| --- | --- | --- |
| 4.1 | Extract the repeated header actions (theme toggle + notifications); migrate tab roots and settings. | 1.4 |
| 4.2 | Extract the shared liquidity stratified bar used by Home and Funds. | 1.4 |
| 4.3 | Extract the shared chip picker used by the add forms. | 1.4 |

### Phase 5 — file splits (pure moves)

| Subphase | Contents |
| --- | --- |
| 5.1 | Split `SettingsScreen.kt` into section files. |
| 5.2 | Split `HomeScreen.kt` widgets into `HomeWidgets.kt`. |
| 5.3 | Split `ExpensesScreen.kt` schedule/filter/card helpers into files. |
| 5.4 | Split `AiPlannerScreen.kt` blocks, sample thread and markdown helper. |
| 5.5 | Split `FundsScreen.kt` lanes and format helpers. |

### Phase 6 — figure ownership

| Subphase | Contents | Notes |
| --- | --- | --- |
| 6.1 | Compute the net-worth delta once; use real portfolio net worth and delta on Home; reuse in Funds. | Visible copy changes from `+3.4% 30d` to the computed weekly delta; needs a visual check. |
| 6.2 | Pass `portfolio`/`budget` into Settings and AI planner; replace hardcoded net worth, cap and context figures. | Visible check needed. |

### Phase 7 — deferred

| Subphase | Contents |
| --- | --- |
| 7.x | Extract `designsystem` / `domain` into separate Kotlin Toolchain modules. Decided separately; not part of this refactor. |

## 4. Open questions for the owner

1. Home delta: should Home show the 7-day move computed from `sampleNetWorth` (matches Funds today,
   copy becomes `+1.0% 7d`) or should the fixture gain a 30-day window so `+3.4% 30d` becomes real?
2. Chart datum: collapse `ChartPoint` / `SakuChartDatum` to one type (design system imports domain)
   or keep the boundary and add one mapping helper?
3. Should `SettingsScreen` and `AiPlannerScreen` receive `portfolio`/`budget` from the shell now, or
   stay on fixture imports until those screens are wired to real data?
4. Phase 4's shared scaffold: is unifying the tab/form page header padding and bottom insets wanted
   now, or should screens keep their own layout until the next visual pass?
