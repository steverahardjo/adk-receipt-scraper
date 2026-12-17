# Bills, bookings & what's coming — implementation plan

Status: shipped — the domain, design-system pieces, Expenses calendar markers and `Ledger`/`Scheduled`
switch, add/booking route, settlement and `committed` alongside `spent` in Budgets have all landed.
See *Delivered, and where it differs* for the calls the plan left open that the code answered
differently.
Scope: `shared/src/domain/Commitment.kt` (new), `shared/src/feature/expenses`,
`shared/src/feature/home`, `shared/src/feature/budgets`, `shared/src/designsystem/components`
(`SakuCalendar.kt`, `SakuCommitmentRow.kt` (new), `SakuDuePill.kt` (new)), `shared/src/navigation`,
`tools/generate-saku-icons.py`, `desktopApp/src/Screenshot.kt`.

Settings already ships a switch that promises this feature and cannot keep it: **Bill dates** — *"Three
days before a recurring charge"* (`Preferences.billDateAlerts`, `SettingsScreen.kt`). There is no bill
model, no due date, no reminder and no surface. At the same time the Expenses calendar renders every
day of the month and then makes the future untappable (`enabledOf = { it <= sampleToday }`): the grid
already knows about next Thursday and is told to ignore it.

There is also nowhere to put "the flight is on 14 February" — a thing with a date, a confirmation PDF
and no spend yet — so it either goes into a note nobody sees again or into a fake transaction that
pollutes the month it was typed in.

This plan gives future dates a register: one `Commitment` type for money to pay and for things to
attend, surfaced on the calendar that already draws the days, in the row detail that just learned to
show proofs, and on Home as the next three things due.

## Decisions

| Question | Decision |
| --- | --- |
| One register or two | **One `Commitment`.** A bill and a booking differ only in whether the amount is known, so the amount is nullable rather than the type being split. |
| Where it lives | **Expenses, on the calendar's future days.** Not a fifth tab: the four tabs answer "what do I have / what did I spend", and a commitment is a date. |
| Body switch | **`SakuSegmentedControl`: `Ledger` / `Scheduled`** under the period bar. One page, two halves of the same month. |
| Scheduled window | **Today forward 30 days**, whatever the calendar shows, with the window printed in mono. A due list scoped to a past week is empty by construction. |
| Amounts | **Cents or null.** `null` prints `Amount TBD` and is excluded from every total — a booking's price is not zero. |
| Future days | Tappable **only when something is scheduled there**, so the grid never invites an empty future. |
| Overdue | Negative day count, `semantic.negative`, sorted first, counted on its own line. |
| Paying it | **Converts, never duplicates.** Settlement links the transaction to the commitment; Budgets counts one or the other, never both. |
| Repeats | **A rule, expanded on read.** `Once` / `Monthly` / `Yearly` rolled forward in the domain, not by a scheduler. |
| Reminders | Preference, daemon watch list and inbox already exist. **No clock yet**, so this plan does not schedule anything — see the open point about the toggle. |
| Add flow | **Its own route** (`SakuRoute.AddCommitment`), not a third mode inside the expense form. |
| Home | **"Coming up"**: next three in seven days plus the total due, above Recent expenses. Omitted entirely when nothing is due. |
| Goals vs commitments | A `Goal` (Funds) is money saved *towards*; a `Commitment` is money going *out*. Two registers, two registers' words, never one merged list. |

### Why Expenses owns it

| | Budgets | Expenses | Funds |
| --- | --- | --- | --- |
| Verb | Cap, plan, edit | Date, find, prove | Hold, grow |
| Unit | A period and a pocket | A day | A holding |
| Owns | The cap | The calendar | The balance |
| Gets | `committed` per pocket | The schedule | Nothing from this plan |

A commitment needs a date, a proof and a "was this paid" answer. Budgets has none of those and would
have to grow a calendar to host them; Expenses has all three and an empty future.

## Phase 0 — the domain

### `shared/src/domain/Commitment.kt` (new)

Same shape as `Budget.kt` and `Portfolio.kt`: an immutable snapshot plus a fixture, so the screens map
a repository rather than carrying figures.

```kotlin
enum class CommitmentKind(val label: String, val icon: String) {
    Bill("Bill", "receipt_long"),          // utilities, statements, rent
    Subscription("Subscription", "replay"), // Netflix, AI tools — repeats by nature
    Booking("Booking", "event"),           // flights, hotels, tickets, appointments
}

/** How it comes back. `Once` is the default, so a one-off never pretends to be a series. */
enum class Repeat { Once, Monthly, Yearly }

sealed interface CommitmentStatus {
    data object Due : CommitmentStatus
    data object Overdue : CommitmentStatus
    data class Paid(val transactionId: String) : CommitmentStatus
    data object Cancelled : CommitmentStatus
}

/**
 * One thing with a date: money to pay, or something to attend.
 *
 * [amountCents] is null for a booking whose price is not known yet — never 0, because 0 is a figure
 * and "not known" is not. [proofs] reuses [Proof], so a confirmation PDF or a photographed invoice
 * rides with the item the same way a receipt rides with a transaction.
 */
data class Commitment(
    val id: String,
    val title: String,
    val kind: CommitmentKind,
    val dueDay: CalendarDay,
    val amountCents: Int?,
    val pocket: String,
    val repeat: Repeat = Repeat.Once,
    val status: CommitmentStatus = CommitmentStatus.Due,
    val note: String = "",
    val proofs: List<Proof> = emptyList(),
) {
    val hasAmount: Boolean get() = amountCents != null
    /** `$180.00` / `Amount TBD`. */
    val amountLabel: String
    /** `in 5 days` / `today` / `3 days ago`, from a [today] the caller supplies. */
    fun dueLabel(today: CalendarDay): String
    val isOpen: Boolean          // due or overdue — still owed
}

data class CommitmentLedger(val commitments: List<Commitment>) {
    /** Still owed, soonest first; overdue items sort before anything in the future. */
    fun upcoming(today: CalendarDay, days: Int = 30): List<Commitment>
    fun overdue(today: CalendarDay): List<Commitment>
    fun on(day: CalendarDay): List<Commitment>
    /** Every open item in one month — the calendar's marker dots. */
    fun daysWithCommitments(month: CalendarMonth, today: CalendarDay): Set<CalendarDay>
    /** Amount due in a window; `null` amounts contribute nothing. */
    fun dueCents(today: CalendarDay, days: Int = 30): Int
    /** Bucket by pocket, for Budgets' committed figures. */
    fun committedByPocket(month: CalendarMonth): Map<String, Int>
    /** Roll a repeating item forward to the occurrence that falls after [today]. */
    fun expanded(today: CalendarDay): CommitmentLedger
    /**
     * Match open items against the ledger and hand back both sides marked settled.
     * A transaction is only claimed once, and a commitment only takes one.
     */
    fun settle(ledger: TransactionLedger, today: CalendarDay): CommitmentLedger
}

val sampleCommitments: CommitmentLedger
```

**Fixture rules, because they are what make the feature arguable rather than decorative:**

- Every open commitment's amount is a figure the ledger already contains, so `settle` really matches:
  *Netflix* monthly, due `Dec 4`, `$18.60` ↔ `t09`; *AI Research Pro* monthly, due `Dec 5`, `$20.00`
  ↔ `t11`.
- *Electricity* bill due `Dec 18`, `$180.00`, no match — the one overdue row after the 13th.
- *Flight to Singapore*, `Feb 14 2027`, amount `null`, one PDF proof — the booking case, in the future
  enough that it never settles during a demo.
- *Hotel deposit* `Jan 3 2027`, `$120.00`, already `Paid("t30")`-style linked to nothing in range: a row
  that shows what a settled commitment looks like without needing a live match.
- Nothing repeats on a 31st: the expander has to clamp a monthly item onto the last day of a short
  month, and a test says so.

### `shared/test/CommitmentTest.kt` (new)

- `upcoming` sorts overdue first, then by date; `Cancelled` and `Paid` never appear.
- A `null` amount contributes `0` to `dueCents` and prints `Amount TBD`.
- `settle` claims a transaction once and only inside a tolerance (`±2 days`, equal amount, same pocket);
  a second commitment with the same figure does not steal it.
- `expanded` rolls a `Monthly` item from Dec 4 into Jan 4, and a 31st onto Feb 28.
- `committedByPocket` ignores paid, cancelled and `null` amounts, and never double-counts a settled row.
- `daysWithCommitments` returns only days inside the month given.

## Phase 1 — design system

| Piece | File | Notes |
| --- | --- | --- |
| `SakuCalendar` markers | `SakuCalendar.kt` | New `markerOf: (Int) -> SakuCalendarMarker`, a 3dp dot under the day number: `Scheduled` (emerald) and `Overdue` (coral). The marker is drawn inside the cell's existing padding so the 42dp grid does not grow. |
| `SakuCommitmentRow` | `components/SakuCommitmentRow.kt` | A day cell (number over month short, `surfaceContainerHigh`), title, mono meta (`Subscription · in 5 days`), mono amount or `Amount TBD`, and a trailing `SakuDuePill`. Tappable; the hairline comes from the same `outlineVariant` as `SakuListRow`. |
| `SakuDuePill` | `components/SakuDuePill.kt` | `Due` / `Overdue` / `Paid` / `Cancelled` as a mono pill: neutral, `semantic.negative`, `semantic.positive`, `onSurfaceVariant`. Same geometry as `SakuTag`, so a row's pills line up with the ledger's. |
| `SakuSectionHeader` | existing | Reused for "Coming up" and "Scheduled" with a mono total in the action slot. |
| Icons | `tools/generate-saku-icons.py` | `Event` (calendar day), `Flight` (booking), `Receipt` (bill). Reuse `Replay`, `CalendarMonth`, `Description`. Regenerate `SakuIcons.kt`. |

The register looks like the ledger, not like the vault: filled rows, 24dp card container, Geist labels.
A commitment is a *plan*, which is spending's register — the vault's hairlines and mono captions are for
things you already hold.

## Phase 2 — Expenses: the calendar carries what's coming

1. **Future days open up, selectively.** `enabledOf` becomes
   `day <= today || daysWithCommitments(month, today).contains(day)`, so a tap on the 18th works because
   the electricity bill is there and a tap on the 19th still does nothing.
2. **Markers.** `markerOf` reads the same set: overdue (before today, still open) draws coral, anything
   scheduled draws emerald. The heat ramp (spent per day) and the markers are different layers — a past
   day can carry both, and does, on `Dec 4`.
3. **Body switch.** `SakuSegmentedControl(["Ledger", "Scheduled"])` sits under the calendar's caption
   row. `Scheduled` replaces the day groups with the commitment list for *today forward 30 days*, and
   the caption row says so: `Scheduled · next 30 days · $180.00 due`.
4. **Rows.** `SakuCommitmentRow` per item, grouped under a mono heading per week (`THIS WEEK`,
   `NEXT WEEK`, `LATER`) rather than per day — a schedule is read in the future tense, and a day header
   over a single row is three lines of chrome for one line of content.
5. **Tap → commitment detail** (`CommitmentDetailSheet`, `SakuSheet`): title, amount or `Amount TBD`,
   due line, pocket, repeat, note, and the same proof thumbnails and viewer the expense detail just
   got. Footer: `Mark as paid` (tonal) and `Edit` (text). Both read-only until phase 4 lands settlement.
6. **Empty state.** `Nothing scheduled in the next 30 days` plus a `New` chip. Not an illustration, not
   a card: one line and the way out.
7. **Add.** A `New` chip in the `Scheduled` header opens `SakuRoute.AddCommitment` (phase 3).

Capture list: `expenses-scheduled-{dark,light}`, `expenses-commitment-{dark,light}`,
`expenses-commitment-booking-{dark,light}` (the `null` amount and a PDF proof).

## Phase 3 — `AddCommitment`

New route, mirroring `AddRecordScreen`'s frame (top bar, back, one primary action):

| Field | Control | Rule |
| --- | --- | --- |
| Title | `SakuTextField` | Required, the only required text |
| Kind | `SakuSegmentedControl` (`Bill` / `Subscription` / `Booking`) | Defaults to `Bill` |
| Due day | Day stepper over the current month, `‹ 18 Dec 2026 ›` | Required; may be in the past (a bill you missed) |
| Amount | `SakuTextField` numeric, prefixed `$` | Optional; empty saves `null` and prints `Amount TBD` |
| Repeat | Chips `Once` / `Monthly` / `Yearly` | `Booking` defaults to `Once`, `Subscription` to `Monthly` |
| Pocket | Existing pocket chips | Defaults to the last used |
| Note | `SakuTextField`, multi-line | Optional |
| Proof | `Add proof` chip | Raises the same "picker not wired" toast as the detail sheet |

Save → back to `Expenses` on the `Scheduled` segment with a success toast. No validation theatre: a
missing title disables the button and says nothing else.

## Phase 4 — settlement

`CommitmentLedger.settle(ledger, today)` runs on read, not on a write path: the ledger is a fixture
today, and a settlement that has to be *stored* would be the first piece of state the app cannot
rebuild.

- **Match rule**: amount equal, pocket equal, transaction date within `±2 days` of the due day, one
  transaction per commitment and one commitment per transaction, oldest claim first.
- **Result**: `Paid(transactionId)`, the row prints `Paid · Dec 4` with the transaction's own figure, and
  the day cell loses its dot.
- **Override**: `Mark as paid` on an unmatched item sets `Paid("")` — a settlement the user asserts. It
  never creates a transaction; the money is either in the ledger or it is not.
- **Guard, tested**: `committedByPocket` excludes anything `Paid`, so Budgets' `committed + spent` never
  counts the same rupiah twice.

## Phase 5 — Home: coming up

1. **Section** in the sheet, above *Recent expenses*: `SakuSectionHeader("Coming up")` with a mono total
   in the action slot (`$180.00 due`) and a `See all` that opens `Expenses` on `Scheduled`.
2. **Content**: the three nearest open items as `SakuCommitmentRow`s, overdue first. Amount-less
   bookings show `Amount TBD` and are allowed in — "the flight is in three weeks" is the point.
3. **Omission**: nothing due in seven days means no section at all, not an empty card. Home's job is the
   figure at the top; a schedule is only worth a row when there is a row to read.

Capture list: `home-upcoming-{dark,light}` (a capture with something due) and the existing `home-*`
captures prove the omitted case.

## Phase 6 — Budgets: committed alongside spent

Per pocket, the cap header gains one mono line: `$412 spent · $180 committed · $500 cap`, and the rail
draws spent solid with committed appended as a `surfaceContainerHighest` segment. Only phase 4's settled
rows are excluded, so the two figures are disjoint by construction.

This is the last phase on purpose: it is the only one that can be wrong in a way that costs trust
(the same money counted twice), and it depends on settlement being right.

## Verification

- `./kotlin test -m shared -p jvm` and `./kotlin build -m shared -p jvm` after every commit.
- `./kotlin build` for Android still fails in this environment before compiling
  (`DirectoryOrJarReader Check failed` in `:androidApp:prepareAndroidDebug`); note it, don't chase it.
- **Screenshots only with permission** (see `AGENTS.md`): ask before
  `./kotlin run -m desktopApp -- --screenshot build/screenshots`, otherwise run
  `./kotlin run -m desktopApp` and hand the window over. Say which captures are wanted:
  `expenses-scheduled-*`, `expenses-commitment-*`, `home-upcoming-*`.
- Both themes: the marker dot must survive `surfaceContainerLowest` in light mode (it is 3dp of
  `semantic.positive` on porcelain — check it is a dot and not a dust speck), and the overdue pill's
  coral must not read as a button.
- Read `design/screens/transaction_history_filter` for the calendar's own rules; there is no mockup for
  a schedule, so judge this against the design system rather than an invented screen.

## Commits

| # | Message | Contents |
| --- | --- | --- |
| 1 | `feat(domain): model bills, bookings and what settles them` | `Commitment`, statuses, `CommitmentLedger`, fixture + `CommitmentTest` |
| 2 | `feat(designsystem): mark due dates and print a schedule row` | Calendar markers, `SakuCommitmentRow`, `SakuDuePill`, three icons |
| 3 | `feat(expenses): let the calendar carry what is coming` | Future-day enabling, `Ledger`/`Scheduled` switch, week groups, commitment detail sheet, captures |
| 4 | `feat(expenses): add a bill or a booking` | `SakuRoute.AddCommitment`, the form, the toast |
| 5 | `feat(expenses): settle what the ledger already paid` | `settle`, match rule, `Mark as paid`, the double-count guard + tests |
| 6 | `feat(home): show the next three things due` | Coming-up section, `See all`, captures |
| 7 | `feat(budgets): count committed alongside spent` | Cap header line, two-segment rail, tests |

Each commit leaves the tree building. 1–2 are invisible to the app, 3 flips the page, 4–5 make it
writable, 6–7 are the surfaces that consume it. Actually landed, in this order:
`feat(domain): model bills…` (1), `feat(designsystem): draw a schedule row, a due pill and a day cell`
(part of 2 — markers still pending), `refactor(domain): say how far off a commitment is…`,
`feat(expenses): draw a commitment from the domain`, `feat(expenses): open a bill or a booking` (the
sheet from 3), `feat(home): stack the dashboard into widgets` (6). If the slice has to shrink, cut 7 first, then 6: 1–5 are
the feature, 6–7 are where it gets loud.

## Delivered, and where it differs

| The plan said | The code does | Why |
| --- | --- | --- |
| `CommitmentStatus` with `Due`, `Overdue`, `Paid`, `Cancelled` | Stored status is `Open`, `Paid`, `Cancelled`; `Commitment.stateOn(today)` derives `Due` / `Overdue` | Late is a fact about today, not about the record. A fixture that stored `Overdue` would be right on the day it was written and wrong the next morning. |
| `Paid("")` for a settlement the user asserts | `Paid(transactionId = null)` | An empty id claims to be transaction `""`. `null` says the settlement exists and the row does not. |
| `CommitmentKind.label, icon` | `label` only; the row maps the kind to an icon | `AssetKind` already maps to `SakuIcons` at the call site, so the domain stays free of drawable names. |
| `daysWithCommitments(month, today)` | `daysWithCommitments(month)` | The markers are open items in the month; the date added nothing once `Overdue` is derived. |
| `settle` matches on amount, pocket and ±2 days | Same, plus `date <= today`, and the nearest figure wins a tie | A row dated after today has not paid anything yet. |
| `expanded` rolls every repeating item | Only open ones roll; a paid row stays on the day it was paid | December's Netflix being settled says nothing about January's, but a record that moves is not a record. |
| — | `CalendarDay.plusDays`, `daysUntil`, `plusMonths` | The tolerance, the due sentence and the roll-forward are all date arithmetic; it belongs in `Period.kt` with the rest. |
| — | `sampleBookingProof` in `Proof.kt` | A confirmation PDF that no transaction owns is the proof viewer's second caller and the reason a commitment can carry evidence without a figure. |
| One due label, `in 63 days` | `dueLabel` on the row, `dueSentence` in the sheet — days inside a fortnight, weeks inside a quarter, months beyond | `in 63 days` is true and tells nobody anything. A flight is thought about in months; the row keeps the precise count because a row is scanned, a sheet is read. |
| The sheet as a second surface to build later | Landed with the row: a bill leads with its figure and `Mark as paid`; a booking leads with its day and `Add confirmation` | The row was opening nothing, and a booking's whole reason to exist is the confirmation it carries. The two kinds were one file cheaper than two. |
| `ProofsSection` private to the receipt sheet | Internal, with `label` and `emptyMessage` | `Confirmation` for a booking, `Proofs` for a bill: a missing gate document is a different worry from a missing receipt, and two near-identical sections would drift. |
| — | `SakuDayCell(day, month, large)` promoted out of the row | The sheet opens with the same cell 16sp taller. A date the row advertised must not return in a third style once the row is open. |
| `commitments + x` | `CommitmentLedger.updating(replacement)` | A sheet hands back a status; the screen writing it down should not need an operator import. |
| Phase 6 "Coming up … above Recent expenses" | Landed early, as a widget in the Home stack (`This month` / `Coming up` / `Goals`) | The widget stack was already being built; a section that had to be re-housed a week later was the wasteful version. |
| Future-day tap opens a sheet or switches the body | A future day selects normally; the Ledger body shows that day's open commitments (`SelectedSchedule`) instead of "nothing was recorded" | The calendar already owns one selection; switching halves under the finger would make the same tap mean two things. |
| Scheduled week groups are calendar weeks | `THIS WEEK` is today..+6, `NEXT WEEK` +7..+13, `LATER` the rest of the 30-day window; `OVERDUE` sorts first in coral and is counted on its own line | A forward schedule is read from today, not from Monday — on a Sunday a calendar week would empty "this week" and hide the bill that is five days out. |
| `New` on the schedule opens `AddCommitment` directly | It opens the same create chooser the dock disc and Home's `Plan` open | There is one create verb; a bill and a booking are both valid answers to what the schedule needs. |
| Saving a bill returns to the tab the form came from | Saving lands on `Expenses` on the `Scheduled` half; Home's `Coming up` header and `See all` open the same half | A dated thing just written belongs on the page that now holds it, and the toast's `View` opens the new item's sheet there. |
| Budgets maps commitment pockets by name | `Subs` maps to the fixture's `subscriptions` id; pockets with no cap yet (`Utilities`, `Travel`) are printed in a "Committed outside a pocket cap" card; Q4 sums October–December | The fixture already disagreed on the spelling and the cap list has no utilities or travel pocket — silently dropping $180 would make the total unverifiable. |
| Per-pocket rail gains a committed segment | `SakuProgressBar` takes an optional `secondaryProgress` segment appended after the solid fill; spent + committed are disjoint because the schedule is settled before counting | The 120ms animation and geometry stay in the design system; callers still supply only fractions and colours. |

### Fixture pockets

The fixture files commitments under `Subs`, `Utilities` and `Travel`. `Subs` is what the ledger's
rows use, so settlement really matches; `Utilities` and `Travel` are pockets no cap covers yet, which
phase 6 will have to answer for rather than paper over. The ledger and the add-record form already
disagree (`Subs` vs `Subscriptions`), and a settlement that matches on pocket ignores the difference at
its peril — see the open point below.

## Open points

- **The switch that started this.** `billDateAlerts` says "three days before a recurring charge" and
  there is no clock to fire it. Either the toggle is hidden until notifications are wired, or it is
  labelled as pending. Shipping a switch that does nothing is the specific failure this plan exists to
  fix, so it would be strange to leave a second one.
- **Occurrences vs rules.** This plan stores the rule and expands it on read. The moment a user edits one
  occurrence ("skip January") the rule has to become rows. That is a later migration, and the fixture
  should keep repeats boring until it exists.
- **Bookings that never cost money.** A dentist appointment is a commitment with no amount and no
  ledger row, forever. If those turn out to be the common case, the register is really a calendar and
  the money column should be the optional one — worth watching before phase 6 hardens the shape.
- **Goals and commitments will look alike.** Both say "target", both have dates, both have a rail. The
  copy has to keep them apart (Funds: "saved so far"; Expenses: "due") or users will earmark the same
  money twice.
- **Multi-currency due dates.** `Transaction` gained a `currency` field with the expense detail. A
  commitment in another currency needs a rate at the due day, not at the day it was entered — out of
  scope until a rate source exists.
- **Proofs are still fixtures.** A booking confirmation is the second caller of the fixture-backed
  `Proof` viewer. The document picker (phase 5 of the expense work) is a platform seam on three targets
  and should land before this register asks people to keep paperwork in it.
- **Pocket vocabulary.** Settling matches on the pocket string, and the app already spells the same
  pocket two ways: the ledger and schedule say `Subs`, the budget fixture and add-record form say
  `Subscriptions`. Budgets now bridges the alias and surfaces `Utilities`/`Travel` as unbudgeted, but
  one shared constant is still the right cleanup before commitment pockets become free text.
