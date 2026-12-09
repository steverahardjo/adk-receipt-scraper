# Calendar-first Expenses + spend stats — implementation plan

Status: shipped. The date primitives landed first (commit 2's content), because a transaction
cannot carry a date before dates exist; everything else shipped in the order below.
Scope: `shared/src/domain/Transaction.kt`, `shared/src/domain/Period.kt`, `shared/src/domain/ExpenseStats.kt`,
`shared/src/domain/Csv.kt` (new), `shared/src/feature/expenses`, `shared/src/designsystem/components`
(`SakuCalendar.kt`, `SakuSheet.kt`, `SakuSpendStats.kt`), `shared/src@jvm|android|ios/Export.*.kt`,
`desktopApp/src/Screenshot.kt`.

Expenses is one long column: search chips, two cashflow cards, three chart cards, then a ledger whose
dates exist only as display strings (`"Today · Dec 7"`). Nothing can be filtered, ranged, exported or
described by date. The page also re-plots the same bar/line/donut that Budgets already draws.

This plan gives the ledger a real date axis, leads the page with a read-only calendar, moves the
charts to where they already belong, adds a CSV export of what is on screen, and puts "where did the
money actually go" behind a slide-up stats sheet.

## Decisions

| Question | Decision |
| --- | --- |
| Page shape | **Calendar-first.** Period header + heat calendar, ledger for the selection below it. |
| Selection | **Day tap + drag range.** One `PeriodSelection` drives the ledger, the totals and the CSV. |
| CSV | **Current filtered view** — period ∩ search ∩ type chips — with the row count on the button. |
| Chart cards | **Leave Expenses.** Velocity and the 6-month trend go to Budgets. |
| Stats sheet | **Merchants + donut + rhythm**: ranked merchants, category donut, weekday bars. |
| Chart split | **Donut and weekday rhythm move into the sheet** (they answer "where"); velocity and trend stay in Budgets. |
| Sheet action | **A `Stats` chip on the period bar**, trailing the selection caption. |
| Sheet period | **Follows the calendar selection**, printed as its caption. |

### Stats sheet is not Budgets

| | Budgets | Spend stats |
| --- | --- | --- |
| Verb | Plan, cap, edit | Describe, rank, read |
| Period | Month/quarter with caps | Whatever the calendar shows |
| Controls | Steppers, save | None — drag or scrim to dismiss |
| Figures | spent / cap, remaining | total, per-day, share, count |

Nothing in the sheet needs an edit state, a cap, or a period-of-record, which is what keeps it a sheet
and not a second budget screen.

## Phase 0 — the date axis

### `shared/src/domain/Transaction.kt` (new)

Mirrors `Budget.kt`: an immutable record plus a fixture the screens read.

```kotlin
enum class TransactionKind(val label: String) { Expense("Expense"), Income("Income"), Transfer("Transfer") }

/** One ledger row. [date] is what the calendar, the CSV and the stats all key on. */
data class Transaction(
    val id: String,
    val date: CalendarDay,
    val time: String,          // "18:40", printed as-is
    val merchant: String,
    val pocket: String,        // Groceries / Dining / Transport / Subs
    val kind: TransactionKind,
    val amountCents: Int,      // signed: negative is money out
    val note: String = "",
) {
    val isSpend: Boolean get() = amountCents < 0
    val icon: ...              // no: icons stay in the UI, keyed by pocket
}

data class DaySpend(val day: CalendarDay, val netCents: Int, val transactions: List<Transaction>) {
    val spentCents: Int   // sum of negatives, as a positive figure
    val count: Int
}

data class TransactionLedger(val transactions: List<Transaction>) {
    fun inPeriod(selection: PeriodSelection): List<Transaction>
    fun days(selection: PeriodSelection): List<DaySpend>        // newest day first
    fun spentByDay(selection: PeriodSelection): Map<CalendarDay, Int>  // calendar heat
    fun netIn(selection: PeriodSelection): Int
    fun outflowIn(selection: PeriodSelection): Int
}

val sampleLedger: TransactionLedger   // ~40 rows spanning Nov and Dec 2026
```

Fixture rule: every day the calendar shows a tint on needs at least one row, and both months need
enough spread for the weekday rhythm to look like something. December's numbers must keep the
existing totals ($2,210 outflow, $5,400 inflow) so moving the charts to Budgets does not change them.

### `shared/src/domain/Period.kt` (new)

Hand-rolled date math, no `kotlinx-datetime`: the app's "today" is a fixture (`Dec 2026`) everywhere
else, and adding a clock dependency now would only move that fixture into a dependency.

```kotlin
data class CalendarDay(val year: Int, val month: Int, val day: Int) : Comparable<CalendarDay>

/** A month grid: the cells the calendar draws, blanks and all. */
data class CalendarMonth(val year: Int, val month: Int) {
    val daysInMonth: Int
    val leadingBlanks: Int      // cells before the 1st, week starts Monday
    fun days(): List<CalendarDay>
    val label: String           // "December 2026"
    fun previous(): CalendarMonth
    fun next(): CalendarMonth
    fun contains(day: CalendarDay): Boolean
}

/** What the calendar has selected — the one piece of state the page, totals and CSV share. */
sealed interface PeriodSelection {
    data class Day(val day: CalendarDay) : PeriodSelection
    data class Range(val start: CalendarDay, val end: CalendarDay) : PeriodSelection   // normalized
    data class Month(val month: CalendarMonth) : PeriodSelection
    val label: String           // "Sun 7 Dec" / "Dec 7 – 12" / "December 2026"
    operator fun contains(day: CalendarDay): Boolean
}

val sampleToday: CalendarDay    // 2026-12-13, the date the fixtures are written against
```

Tests: `daysInMonth` for February 2026/2028, `leadingBlanks` for a month starting on Sunday and one
starting on Monday, range normalization when dragged backwards, `contains` at both ends of a range,
`sampleToday` inside `sampleLedger`'s window.

## Phase 1 — components

### `SakuCalendar` — `components/SakuCalendar.kt` (new)

Read-only: it navigates, it never writes. Props are primitives so the design system keeps its "no
domain imports" rule:

```kotlin
enum class SakuCalendarIntensity { None, Low, Medium, High }   // 4 buckets from the month's max day

SakuCalendar(
    monthLabel = "December 2026",
    weeks: List<List<SakuCalendarDay?>>,   // null cells are the leading/trailing blanks
    selected: Set<Int>,                    // day-of-month numbers in the selection
    today: Int?,
    intensityOf: (Int) -> SakuCalendarIntensity,
    onDayTap: (Int) -> Unit,
    onDayDrag: (Int) -> Unit = {},
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
)
```

- Weekday header `M T W T F S S` in uppercase `Space Mono`; day numbers in Geist `label-lg`.
- Intensity fills the cell behind the number on a `surfaceContainer → primaryContainer` ramp; the
  selected day is filled and ringed in `primary`; today gets a ring only.
- Future days render muted and ignore taps (`enabled` per cell).
- Drag across days reports each crossed day through `onDayDrag`; the screen turns the start/end pair
  into `PeriodSelection.Range`.
- Month header has `‹ ›` chevrons; horizontal drags on the header only, so a sideways fling on the
  grid is a range, not a month change.

### `SakuSheet` — `components/SakuSheet.kt` (new)

The app has `SourceDetailOverlay` (centred popup, scrim, fade) but nothing that rises from the bottom.
Follow that pattern — `Popup(focusable, dismissOnClickOutside/BackPress)` + scrim + `animateFloatAsState`
on `surfaceEnter*` tokens — and add the drag:

- Handle 40×4dp; peek height ~60% of the host, drag to 92%, drag down past 25% dismisses.
- Scrim `colors.scrim.copy(alpha = 0.6f * progress)`; tap to dismiss.
- Content slot is a `ColumnScope`; the sheet itself owns padding and the rounded top (`SakuShapes.lg`).

### `SakuSpendStats` — `components/SakuSpendStats.kt` (new)

The sheet's body, props-only:

```kotlin
SakuSpendStats(
    periodLabel: String,
    totalLabel: String,
    summaryLabel: String,          // "6 days · $68/day"
    biggestDayLabel: String,       // "biggest day · Thu 11 · $132.00"
    merchants: List<SakuMerchantSpend>,   // rank, name, countLabel, amountLabel, share 0f..1f
    slices: List<SakuChartSlice>,         // category donut + legend
    rhythm: List<SakuChartDatum>,         // weekday bars
)
```

Merchant rows: rank in mono, name, `3×` count, mono amount, and a thin `SakuProgressBar` share rail
under it. Donut reuses `SakuDonutChart` + `SakuChartLegend`; rhythm reuses `SakuBarChart`.

## Phase 2 — stats domain

### `shared/src/domain/ExpenseStats.kt` (new)

```kotlin
data class MerchantSpend(val merchant: String, val pocket: String, val count: Int, val cents: Int, val share: Float)
data class CategorySpend(val pocket: String, val cents: Int, val share: Float)

data class ExpenseStats(
    val selection: PeriodSelection,
    val totalCents: Int,             // spend only (negatives, sign-flipped)
    val dayCount: Int,               // days in the selection that have at least one row
    val averagePerDayCents: Int,
    val biggestDay: DaySpend?,
    val categories: List<CategorySpend>,   // share desc
    val merchants: List<MerchantSpend>,    // cents desc, then count desc, then name
    val byWeekday: List<ChartPoint>,       // Mon..Sun spend
)

fun TransactionLedger.expenseStats(selection: PeriodSelection): ExpenseStats
```

Tests (`ExpenseStatsTest.kt`): merchant ranking order and its tie-break; shares sum to 1f (±0.001);
average is 0 rather than a divide-by-zero on an empty selection; biggest-day tie resolves to the
earlier date; weekday buckets put a Sunday row in the `Sun` slot; a range that spans two months still
buckets by weekday, not by month.

## Phase 3 — the page

`shared/src/feature/expenses/ExpensesScreen.kt` is rewritten around one state:

```
[search]                             [Download · 24 rows]
‹ Dec 2026 ›            [Today]      [◕ Stats]
M  T  W  T  F  S  S
·· ··  1  2  3  4  5
6  7  8  9 10 11 12          ← heat = spend, ring = today, fill = selection
13 14 15 16 17 18 19
20 21 22 23 24 25 26
27 28 29 30 31
────────────────────────────────────
Sun 7 · -$84.20 · 2 txs      ← period caption
[ ledger rows for Dec 7 ]
```

- `var month`, `var selection`, `var query`, `var filter` — the ledger is
  `sampleLedger.days(selection).filter(query, filter)`.
- Period caption under the grid always states what the ledger is showing; the type chips stay above
  the calendar so they read as a lens on the whole page.
- The two cashflow cards stay (labels become `${selection.label} inflow/outflow`) and are fed by
  `netIn`/`outflowIn`.
- The velocity, trend and donut cards leave. Budgets already plots velocity and the 6-month trend from
  its own fixture; the donut and weekday rhythm move to the stats sheet.
- Empty selection gets the existing "Nothing matches yet" card, reworded for the period.

Captures: `expenses-{dark,light}` (default: December, today selected), `expenses-range-{dark,light}`
(a dragged range), `expenses-stats-{dark,light}` (sheet open).

## Phase 4 — CSV

### `shared/src/domain/Csv.kt` (new)

```kotlin
/** RFC-4180 rows for the visible ledger: ISO dates, dot decimals, signed amounts. */
fun transactionsToCsv(rows: List<Transaction>): String

/** `saku-expenses-2026-12.csv` — period-scoped, so two exports never collide. */
fun csvFileName(selection: PeriodSelection): String
```

Columns: `date,time,merchant,pocket,type,amount,currency,note`. Amounts signed (`-84.20`), not split
into in/out columns, so the file can be re-imported. Quoting: wrap in `"` and double inner quotes when
a field contains `,` `"` or a newline; no BOM.

Tests (`CsvTest.kt`): a field with a comma, one with a quote, a negative amount, a blank note left
empty, header row exact, one row per transaction, and Windows line endings (`\r\n`) so Excel does not
fold the file into one row.

### File writing — platform seam

`expect fun saveExport(fileName: String, contents: String): Boolean` alongside the existing
`getPlatform()` patterns:

| Source set | Implementation |
| --- | --- |
| `shared/src@jvm` | Write to `~/Downloads/saku/` (creating it), print the path |
| `shared/src@android` | `ACTION_CREATE_DOCUMENT` intent (needs an Activity context — returns false until wired) |
| `shared/src@ios` | Temporary file + `UIActivityViewController` (same stub shape) |

Until the mobile actuals are wired, a `false` return raises the existing toast ("Could not save the
export") instead of pretending. The desktop path is enough for the screenshot harness and for
verifying the CSV by hand.

## Phase 5 — the stats sheet

`Stats` chip on the period bar → `SakuSheet` → `SakuSpendStats`, fed by
`sampleLedger.expenseStats(selection)` and mapped to the component's primitive props.

- Caption is the selection label, so a sheet opened on `Dec 7 – 12` never reports December.
- A 6-day range must not look empty: fixture days inside ranges carry enough rows for a top-3.
- Sheet state is local to the page (`var statsOpen by remember`); it closes on scrim tap, drag, or the
  selection changing.

## Commits

| # | Message | Contents |
| --- | --- | --- |
| 1 | `feat(domain): model a transaction with a real date` | `Transaction`, `TransactionKind`, `DaySpend`, `TransactionLedger`, Nov–Dec fixture + tests |
| 2 | `feat(domain): add calendar days, months and periods` | `CalendarDay`, `CalendarMonth`, `PeriodSelection`, `sampleToday` + tests |
| 3 | `feat(designsystem): add a read-only heat calendar` | `SakuCalendar` with intensities, states, drag range |
| 4 | `feat(designsystem): add the bottom sheet and stats layouts` | `SakuSheet` (detents, drag dismiss) + `SakuSpendStats` |
| 5 | `feat(domain): rank where the money went` | `ExpenseStats`, `expenseStats(selection)` + tests |
| 6 | `feat(expenses): lead with the calendar` | Calendar-first page, selection state, ledger by day, chart cards removed, captures |
| 7 | `feat(expenses): export the visible ledger as CSV` | `transactionsToCsv`, file name, `saveExport` actuals, download chip with row count + tests |
| 8 | `feat(expenses): open spend stats from the period bar` | `Stats` chip, sheet wiring, `expenses-stats-*` captures |

Each commit leaves the tree building: 1–2 are domain-only, 3–5 are components and domain the page has
not used yet, 6 flips the page, 7 and 8 are additive on top of it.

## Verification

- `./kotlin test -m shared -p jvm` after every commit; `./kotlin build -p jvm` before each.
- `./kotlin run -m desktopApp -- --screenshot build/screenshots`, then compare `expenses-*` against
  `design/screens/transaction_history_filter` — the calendar is new surface, so judge it against the
  design system's own rules (12dp corners, mono micro-labels, hairlines) rather than the mockup.
- Check both themes: intensity fills must stay legible in light mode (the ramp tops out at
  `primaryContainer`, not `primary`).
- Export a CSV in the desktop harness and open it: quoted fields, `\r\n` line endings, signed amounts.
- `./kotlin build` for Android still fails in this environment before compiling; note it, don't chase.

## Open points

- **Real clock.** `sampleToday` is a fixture. When the app gets a session/clock, `CalendarDay` should
  come from it and `sampleToday` should disappear — the components already take plain day numbers.
- **Month-only selection.** The `PeriodSelection.Month` case exists for the CSV name and the header
  caption, but nothing selects it yet. It becomes reachable when the calendar gets a "whole month"
  affordance (long-press the month label).
- **Budgets absorption.** Velocity and the trend chart are deleted from Expenses on the assumption
  that Budgets is their home; if Budgets starts feeling like two screens, they may want a summary
  header instead of three full cards.
- **Stats beyond the selection.** With the period following the calendar there is no way to compare
  June against July inside the sheet. If that is wanted, it is a second sheet mode, not a change to
  this one.
