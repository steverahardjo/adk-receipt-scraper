# Opening a goal — implementation plan

Status: planned, not started.
Scope: `shared/src/domain/Portfolio.kt` (a pace value object), `shared/src/feature/funds`
(`GoalDetailSheet.kt` (new), `FundsScreen.kt`), `shared/src/feature/home/HomeScreen.kt`,
`shared/src/designsystem/components` (`SakuIndicators.kt` — a new `SakuPaceRail` beside the progress and
stratified bars; `SakuVault.kt`, which now holds `SakuGoalCard`), `desktopApp/src/Screenshot.kt`.

A goal on the Funds page is a card you can look at and one chip you can press: `Fund`, which shows a
toast. Everything the goal is actually made of — the two funding rows behind `$12,000`, the six ticks
left, the four hundred dollars a month that lands it a month late — exists in `Goal` and is printed
nowhere. The card says `Mar 2027 · 1 mo late` and the reader has no way to find out *why*, or what it
would take to stop being late.

This plan gives a goal a detail sheet: the ratio drawn, the plan drawn as a distance in time, and the
money drawn as the holdings it is earmarked from. Read-only in the first pass — funding is still a
toast, so the sheet must not pretend otherwise.

## The sheet, drawn

```
┌──────────────────────────────────────────────┐
│                    ▁▁▁▁▁                     │  handle (drag to close)
│  GOAL · ILLIQUID                            │
│  House down payment                          │
│  $12,000 of $40,000                      30% │
│  ████████████░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░  │  the ratio: 8dp, emerald, on the rail's own track
│                                              │
│  THE PLAN                                    │
│  now                                          │
│  ●━━━━━━━━━━━━━━━━━━━━━━━━━━━━━○───┐ Jun 2027 │  today → landing → deadline
│  Dec 2026        lands Jun 2027     deadline │
│                                              │
│  Every month             $4,700              │
│  ───────────────────────────────────────────  │  hairline
│  Needs to land on time   $4,675/mo           │
│  Ticks left              6                   │
│  ───────────────────────────────────────────  │
│  At maturity             Keep as holding     │
│                                              │
│  WHERE IT COMES FROM                         │
│  ██████████████████░░░░░░░░░░░░░░░░░░░░░░░   │  stacked: 2 rows + unfunded
│  ● Index fund sweep              $8,200  68% │
│  ● Swept since Mar 2026          $3,800  32% │
│  ○ Not funded yet                $28,000     │
│                                              │
│  [      Add money      ]   [ Adjust plan ]   │
└──────────────────────────────────────────────┘
```

## Decisions

| Question | Decision |
| --- | --- |
| Sheet or page | **Sheet.** A goal is read far more often than it is changed, the card already carries the summary, and `SakuSheet` exists with the drag-to-dismiss gesture people reach for. |
| What is the hero | **The ratio, not the figure.** `$12,000` alone answers nothing; `$12,000 of $40,000` with the rail answers the only question a goal is asked. |
| How pace is shown | **A distance in time, not a sentence.** The space between *lands* and *deadline* is the argument; `1 mo late` is the same fact with the arithmetic taken out. |
| Where the funding goes | **A stacked composition bar**, one segment per funding row plus one for what is not funded, with a legend. Same component the lane switch uses (`SakuStratifiedBar`), so a goal's shares read like the vault's. |
| Editable here? | **No, not in this pass.** Editing reuses `AddGoalScreen`, which is a create form today; a second mode is its own change. The sheet names the numbers that would move. |
| The `Fund` action | **`Add money`, and it still says what it cannot do.** Funding needs a transfer rail; until then the button raises a toast that names the rail, rather than being hidden and leaving the sheet with no action at all. |
| Home's goal rails | **Open the same sheet**, hosted by the screen that drew the rail, not routed through Funds. Same `rememberGoalDetailState()` pattern the transaction detail uses. |
| History | **Not drawn.** There is no contribution ledger — a goal's funded figure is the sum of its current funding rows. A sparkline of one point is decoration; see open points. |

### What this sheet is not

- **Not a chart screen.** One goal is one ratio and one date. A donut of a single share, or a bar chart
  of two funding rows, is a chart of the card that opened it.
- **Not an inbox.** No notes, no proof attachments, no comments. A goal has none of those in the domain,
  and the sheet is not the place to invent them.
- **No celebration at 100%.** The rail fills, the pill says `funded`, the action changes. Confetti in a
  register that prints `+1.8% 90d` in Space Mono would be a different app's voice.

## Phase 0 — the pace as a value

`Goal` already answers every question separately: `paceLabel`, `projectedMonth`, `requiredPerTickCents`,
`ticksLeft`. The sheet needs them *together*, and as numbers rather than as a sentence, so they get one
value object that the sheet, the card and a test can all read.

`shared/src/domain/Portfolio.kt`:

```kotlin
/**
 * Where a goal's plan lands, and what it costs to move the landing earlier.
 *
 * Every figure here is derived from [today]; nothing is stored, because a plan is not a fact about
 * the past. A goal with no contribution has no landing ([landed] is null), which is a different
 * statement from landing today.
 */
data class GoalPace(
    val plannedPerTickCents: Int,        // what the plan puts aside, 0 when there is no plan
    val requiredPerTickCents: Int?,      // what would land it on the due month; null with no date
    val ticksLeft: Int,
    val landed: CalendarMonth?,          // projected landing, null when there is no plan
    val due: CalendarMonth?,             // null for an open-ended goal
    val lateMonths: Int,                 // > 0 late, 0 on pace, < 0 early or funded
    val onTime: Boolean,                 // a plan exists and lands on or before the due month
)

fun Goal.pace(today: CalendarMonth): GoalPace
```

`paceLabel` becomes a rendering of `pace` (`on pace` / `1 mo late` / `no plan` / `no date` / `funded`)
rather than a second set of the same branches, so the card's words and the sheet's markers cannot
disagree.

Tests (`shared/test/PortfolioTest.kt`): a late goal has `lateMonths > 0` and its `landed` is after `due`;
an on-pace goal lands on or before; a goal with no contribution has `landed == null` and `!onTime`; a
funded goal lands today whatever the cadence says; a goal with no due month has `requiredPerTickCents`
null and `lateMonths == 0`.

## Phase 1 — the pace rail

New `SakuPaceRail` in `shared/src/designsystem/components/SakuIndicators.kt`, beside `SakuProgressBar` and
`SakuStratifiedBar` because it is the third way this app draws a distance:

```kotlin
@Composable
fun SakuPaceRail(
    nowLabel: String,          // "Dec 2026"
    landingLabel: String,      // "Jun 2027", or null when there is no plan
    dueLabel: String?,         // "Jun 2027", or null for an open-ended goal
    fractionToLanding: Float?, // 0f..1f along the rail, null when there is no plan
    fractionToDue: Float?,     // where the deadline sits; null when there is no date
    late: Boolean,
    modifier: Modifier = Modifier,
)
```

- A 2dp track from `now` to whichever is further: the landing or the deadline. `surfaceContainerHighest`
  behind, `semantic.positive` filled to the landing marker, `semantic.negative` for the segment that runs
  past the deadline.
- Three markers on the rail: a filled 8dp dot at *now*, a 10dp ring at *lands*, and a 2dp vertical tick
  at the deadline with its label under it. The deadline is drawn as a rule, not a dot, because it is a
  limit rather than an event.
- Labels under the rail: `now` left, `lands Jun 2027` under the landing marker, `deadline` right. When
  lands and deadline are the same month the labels collapse into one (`lands Jun 2027, on time`).
- No plan: the track is dashed to the deadline with no fill and one marker at the deadline. No date: the
  rail collapses to a single line with `now` and nothing else — the sheet drops the rail entirely and
  prints only the arithmetic rows.

Colour is the only thing that carries the verdict, plus the caption. No red text on a rail; the coral
segment is already the sentence.

## Phase 2 — the sheet

New `shared/src/feature/funds/GoalDetailSheet.kt`, drawn inside `SakuSheet`:

1. **Header** — `GOAL · ILLIQUID` mono caption (the vault's register, since a goal lives in the vault),
   the title in `SakuTitle`, the pair `$12,000 of $40,000` with the percentage right-aligned, and an 8dp
   `SakuProgressBar` in emerald. Above 100% the rail clamps and the header adds one mono word: `over by
   $1,200` — the only place an over-funded goal is allowed to look different.
2. **The plan** — `SakuPaceRail` then a hairline table of three or four rows, label left in mono caption,
   figure right in mono:
   - `Every month` → `$4,700` (cadence's own unit: `Every week` → `$1,100/wk`)
   - `Needs to land on time` → `$4,675/mo`, or `—` with no date
   - `Ticks left` → `6`
   - `At maturity` → `Keep as holding` / `Move to pocket` / `Pay out`
3. **Where it comes from** — `SakuStratifiedBar` with one stratum per funding row (`Index fund sweep
   $8,200`, `Swept since Mar 2026 $3,800`) plus a `Not funded yet $28,000` stratum in a muted tone. Legend
   is the bar's own. Rows are inert: an earmarked holding is a Funds row, and the way there is Funds, not
   a second copy of the vault inside a sheet. More than four rows collapse to three plus `+2 more`.
4. **Footer** — `Add money` (tonal) and `Adjust plan` (text). `Add money` raises the toast with the same
   honest message the card does today; `Adjust plan` is disabled until an edit route exists, and says so
   through the button's disabled state rather than by being missing.

### States, and what the sheet says in each

| Goal | Rail | Plan rows | Footer |
| --- | --- | --- | --- |
| On pace | emerald to `lands`, deadline after it | all four | `Add money` · `Adjust plan` |
| Late | emerald to `lands`, coral past the deadline, caption `+1 mo` | all four | same |
| No plan (`$0` contribution) | no fill, both markers, caption `no plan yet` | `Every month —`, `Needs $4,675/mo`, `Ticks left 6` | `Set a pace` (text) instead of `Add money` |
| No due month | no rail | `Every month $4,700`, `Ticks left 1`, `At maturity …` | same as on pace |
| Funded | full rail, marker at `now` | `Needs —`, caption `funded` | `Add money` becomes `Release` (disabled until release flow exists) |
| Matured, unfunded | rail unchanged, caption `deadline passed` | all four | `Adjust plan` only |
| No funding rows | composition section replaced by one line: `Nothing earmarked yet` | — | — |

## Phase 3 — opening it

- `SakuGoalCard` gains `onClick: (() -> Unit)? = null` on the card, with the `Fund` chip keeping its own
  tap (Compose's nested clickables already stop the bubble; the chip must not open the sheet *and* toast).
- `FundsScreen` holds `var detailGoal by remember { mutableStateOf<Goal?>(null) }` and renders
  `GoalDetailSheet` **outside** its scroll column, the way `SourceDetailOverlay` already is.
- `rememberGoalDetailState()` / `GoalDetailHost` mirror `rememberTransactionDetailState()` /
  `TransactionDetailHost`, so Home can host the same sheet over its own goal rails without a route.
- Home's `GoalRail` gains the same tap; the card there and the card here are the same goal, so they must
  open the same thing.

## Commits

| # | Message | Contents |
| --- | --- | --- |
| 1 | `feat(domain): say where a goal's plan lands` | `GoalPace`, `Goal.pace`, `paceLabel` re-expressed through it, tests |
| 2 | `feat(designsystem): draw a goal's pace as a rail` | `SakuPaceRail`, colour states, no-plan / no-date degradations |
| 3 | `feat(funds): open a goal` | `GoalDetailSheet`, header, plan table, composition bar, states, `SakuGoalCard.onClick` |
| 4 | `feat(home): open a goal from the dashboard` | `rememberGoalDetailState`, `GoalDetailHost`, Home rail tap |

Each commit leaves the tree building. 1–2 are invisible to the app; 3 makes the card tappable; 4 is the
second caller of the same host.

## Verification

- `./kotlin test -m shared -p jvm` and `./kotlin build -m shared -p jvm` after every commit.
- Live, through Compose Hot Reload: open the illiquid lane, tap *House down payment*, then *New car* —
  the first is on pace and the second is a month late, so the coral segment and the `+1 mo` caption are
  both seen in one sitting. Check both themes; the coral segment on `surfaceContainerLowest` in light mode
  is the one most likely to read as an error state rather than as a measurement.
- The `Add money` toast, the disabled `Adjust plan`, and the sheet's drag-to-dismiss.
- Screenshots only with permission (`AGENTS.md`): `funds-goal-house-{dark,light}`,
  `funds-goal-car-{dark,light}` (late), and one open-ended or unfunded goal to prove the degraded rail.

## Open points

- **`Add money` has nothing behind it.** The sheet's primary action is a toast until goal funding exists
  (earmark a holding, or sweep from a pocket on a `Commitment`-like schedule). Decide whether the sheet
  ships with the toast or waits for the rail — a button that explains itself is better than none, but it
  is still a button that does not do the thing it says.
- **`Adjust plan` needs an edit route.** `AddGoalScreen` creates; editing means `SakuRoute.EditGoal(id)`
  plus a form that starts from a goal. That form also has to answer what happens to existing funding rows
  when a target moves.
- **Contributions are a plan, not a ledger.** `fundedCents` is the sum of current funding rows, so there
  is no "saved $300 in November" to show. The moment contributions are recorded, this sheet wants a
  second visual — a per-month strip — and the composition bar becomes a balance.
- **The rail assumes a constant tick.** A plan that pays unevenly (`$0` some months, double in others)
  has no single landing month; the rail would be a straight lie. Fine while contributions are a plan.
- **Goals and commitments will look alike.** Both have a target, a date and a rail. The copy has to keep
  them apart — Funds says `saved so far` and `lands`, Expenses says `due` and `overdue` — or a user will
  read a bill as a goal. See the same open point in `commitments-plan.md`.
- **Where the goal's money ends up** (`GoalRelease`) is printed but not executable. `Release` is the
  first thing this sheet should be able to *do* once holdings can be added and moved, and it is the
  natural end of the funding story rather than a separate feature.
