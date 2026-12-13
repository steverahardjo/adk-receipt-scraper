# Header, dock and the plus — implementation plan

Status: planned, not started.
Scope: `shared/src/designsystem/components` (`SakuDock.kt` (new), `SakuChrome.kt` — `SakuNavigationBar`
retired and `SakuTopBar` slimmed), `shared/src/feature/create/CreateSheet.kt` (new),
`shared/src/feature/commitment/AddCommitmentScreen.kt` (new), `shared/src/navigation/SakuRoute.kt`,
`shared/src/app/SakuApp.kt`, the three tab headers + Home's hero, `desktopApp/src/Screenshot.kt`.

The app is four destinations and no verbs. `AddRecord` is reached from a button inside Home's content;
Funds has an `Add` per lane; a bill and a booking have **no entry point at all**. That is the whole
reason this plan exists: the chrome has room for one action, and the thing it should offer first is the
thing that currently cannot be created — something with a date that is not a spend yet.

## What the chrome is now

| Piece | Cost | What it holds |
| --- | --- | --- |
| Header pill | ~50dp + 8dp margins, 12dp shadow, collapses on scroll | brand mark, `Saku`, a per-tab subtitle (`Net worth & pockets`, `Transactions`, `Liquid & illiquid`), theme toggle, notifications, (Home only) profile |
| Nav pill | ~52dp + 8dp margins, collapses on scroll | `Home`, `Funds`, `Expenses`, `AI Plan` in four equal slots |
| Content inset | `bottom = 72.dp` | clears the nav pill |
| Toast inset | `80.dp` | clears the nav pill and its margin |

### What is wrong with it

1. **It says "Saku" three times.** Brand mark plus the title `Saku` on Home, Expenses and Funds — identity
   repeated on the third screen a user opens. The one per-screen word (`Transactions`) is a subtitle, in
   the smallest type in the pill.
2. **Its actions are global.** Theme toggle and notifications are the same on every tab. The pill is a
   system bar wearing a screen's name.
3. **Nothing to do.** Four destinations, zero verbs. Everything that creates something is buried inside
   a page's content, and the two newest things this app can hold — a bill, a booking — can only be
   created by whoever writes the fixture.
4. **The pill hides.** Both bars ride `sakuChrome` and slide away on a downward scroll. For navigation
   that is a gift of 100dp; for a *primary action* it is a bug — the moment a reader is deep in the
   ledger and decides to add something is exactly the moment the button is gone.

## Decisions

| Question | Decision |
| --- | --- |
| Shape | **Slim header pill + a dock with a raised `+`.** The dock keeps four tabs; the `+` is a disc overlapping the pill's top edge, centred over the seam between `Funds` and `Expenses`. |
| Does the dock collapse | **No.** The header still collapses on scroll; the dock stays. A primary action that hides is a primary action that is not there. |
| Header identity | **The brand mark goes.** The splash and welcome pages own the mark; a tab root does not need to introduce the app again. |
| Header title | **The tab's own name** (`Home`, `Funds`, `Expenses`, `AI Plan`), single line, so the pill loses the 2-line subtitle's height (~50dp → 44dp). |
| Header actions | **Theme toggle + notifications.** `SakuProfileButton` moves into Home's hero row, next to the greeting — a face belongs with the person, not with the system. |
| The `+` verb | **A chooser sheet**, three cards: `Expense` (what you paid) · `Bill` (what repeats) · `Booking` (what's coming). Not a fifth tab, not a long-press. |
| Where each choice goes | `Expense` → the existing `SakuRoute.AddRecord`. `Bill` / `Booking` → one new `SakuRoute.AddCommitment(kind)`. |
| One form or two | **One.** A booking and a bill differ in whether the amount is known, not in how they are filed — the plan that modelled them already said so (`commitments-plan.md`). |
| Subscription | **Not a card.** It is what a bill becomes when `Repeats` is not `Once`, so kind is derived: a `Booking` stays a booking, anything repeating is a `Subscription`, anything else a `Bill`. |
| Content inset | `72.dp` → `88.dp` (the disc protrudes 14dp above the pill), and the toast inset `80.dp` → `96.dp` so a toast never sits under the disc. |

### Why the `+` is not a fifth tab

A tab is a place you can stay in. The chooser is a question you answer in four seconds and leave. Behind
a tab, `+` would compete with `Expenses` for the reader's attention and lose — and the tab bar would
finally be a menu of five things where one of them is not a place.

### Why the chooser and not a kind switch inside the record form

`commitments-plan.md` already refused to make a booking a third mode of the expense form, and this plan
keeps that. The chooser asks the question *before* a form exists, in words a person uses ("what
repeats?", "what's coming?"), and then hands over to two forms that each have the fields their answer
needs. A switch inside one form would have to show a date field to somebody logging lunch.

## Phase 1 — the dock

### `SakuDock` — `shared/src/designsystem/components/SakuDock.kt` (new)

The nav bar plus one slot above it. Same geometry as today (`surfaceContainerHigh` capsule, 4dp inner
padding, `secondaryContainer` pill for the selected slot), with:

- `items: List<SakuDockItem>` — `label`, `icon`, `selected`.
- `onSelect: (Int) -> Unit`, `onCreate: () -> Unit`.
- The disc: 52dp circle, `primary` fill, `onPrimary` glyph, its own 8dp shadow, offset `(-14).dp` on the
  y axis so it sits a third proud of the pill's top edge without growing the pill's measured height.
- `SakuDock` draws in a `Box` with `clipToBounds = false`; the shell keeps 14dp of clearance above it.
- Collapse is not wired. `SakuChromeEdge.Bottom` and the `sakuChrome` modifier stay for the header; the
  dock simply stops taking them.

`SakuNavigationBar` and `SakuNavSlot` are deleted from `SakuChrome.kt` rather than kept as a sibling:
one nav bar, and the Dock is it. `SakuNavItem` becomes `SakuDockItem` with the same fields.

## Phase 2 — the form

### `AddCommitmentScreen` — `shared/src/feature/commitment/AddCommitmentScreen.kt` (new)

`SakuFloatingHeader` (back, title, save action) over a form in the order a commitment is thought about:

| Field | Control | Note |
| --- | --- | --- |
| What | `SakuTextField` | required; the row's title |
| When | day stepper + `SakuMono` day-of-month, `+1 day` / `+1 week` / `+1 month` | a date picker is a later pass; the fixture's today is fixed anyway |
| Kind | `SakuSegmentedControl` — `Bill` / `Booking`, pre-set by the route | the third kind is derived, never chosen |
| Repeats | chips — `Once` / `Monthly` / `Yearly` | `Booking` offers `Once` only |
| Amount | `SakuTextField` (numeric) with an `Amount TBD` toggle | empty **is** TBD: an empty amount stores `null`, never `0` |
| Pocket | chips of the pockets the ledger already uses | `Subs`, `Utilities`, `Travel` |
| Note | multiline `SakuTextField` | optional |

- Save builds a `Commitment` with `id = ledger.nextId(title)` and hands it to `onSave(commitment)`; the
  screen owns no ledger, exactly like the sheet that settles one.
- The primary action reads `Add booking` / `Add bill`, and the toast on save names the target:
  `Flight to Singapore · 14 Feb 2027`, with `View` landing on the commitment's sheet.
- `SakuRoute.AddCommitment(val kind: CommitmentKind)` carries the kind; the shell holds the ledger it
  already owns (`commitments` + `onCommitmentsChange` from the Home work).

## Phase 3 — the chooser

### `CreateSheet` — `shared/src/feature/create/CreateSheet.kt` (new)

A `SakuSheet` with a `SakuSectionHeader("Add something")` and three `SakuActionCard`s — icon tile, title,
one line of what it is for, and a trailing chevron:

| Card | Line | Lands on |
| --- | --- | --- |
| `Expense` | what you paid | `SakuRoute.AddRecord` |
| `Bill` | what repeats | `SakuRoute.AddCommitment(Bill)` |
| `Booking` | what's coming | `SakuRoute.AddCommitment(Booking)` |

State is a `rememberCreateSheetState()` in the shell beside the navigator; the dock's `onCreate` opens it,
a card closes it and navigates.

## Phase 4 — the headers

- `SakuTopBar` loses `leading`'s default brand mark and its `subtitle` (kept as an optional param for
  flows that want one), and its padding tightens to a single line: ~44dp.
- Home, Expenses, Funds pass their own tab name; the `SakuThemeToggle` and notifications buttons stay.
- `SampleUser` profile button moves into Home's hero row, right of the greeting, so settings stays one
  tap from the top of the app.

## Phase 5 (optional) — Home invites it

`Coming up` gains a trailing `Plan` action on its header and, when the schedule is empty, one line —
`Nothing scheduled. Add a bill or a booking.` — that opens the same chooser. Cutting this phase costs
only discoverability of the new form; phases 1–4 are the feature.

## Verification

- `./kotlin test -m shared -p jvm` and `./kotlin build -m shared -p jvm` after every commit.
- The disc must not be clipped by the dock's shadow, and the last list row must clear 88dp.
- Both themes: the `primary` disc on `surfaceContainerHigh` in light mode is the pair most likely to
  read as a disabled button; check it is the loudest thing on the dock.
- **Screenshots only with permission** (see `AGENTS.md`). Captures wanted, if you say yes:
  `dock-{dark,light}`, `create-sheet-{dark,light}`, `add-booking-{dark,light}` at 1500dp — plus one of
  Expenses scrolled to the bottom, to prove the last row clears the disc.
- Not verifiable by build: whether a per-tab title above a dock that already names the tab reads as
  duplication. That is the first thing to look at in the render.

## Commits

| # | Message | Contents |
| --- | --- | --- |
| 1 | `feat(designsystem): dock the tabs behind a raised plus` | `SakuDock`, `SakuDockItem`, `SakuNavigationBar` retired, shell switched over with `+` → `AddRecord`, insets |
| 2 | `feat(commitment): add a bill or a booking` | `SakuRoute.AddCommitment`, `AddCommitmentScreen`, shell write + toast |
| 3 | `feat(app): ask what you are adding` | `CreateSheet`, chooser state, the three routes |
| 4 | `feat(app): say where you are once` | slim `SakuTopBar`, profile into Home's hero, call sites |
| 5 | *(optional)* `feat(home): invite a booking from Coming up` | `Plan` action, empty sentence |

Each commit leaves the tree building. 1 is visible and already useful (the `+` logs an expense); 2 makes
bookings creatable but only from code; 3 turns the `+` into the chooser; 4 is the chrome cleanup.

## Open points

- **A title above a dock that names the tab.** If the render shows two "Expenses" on one screen, the
  header's title slot becomes a status line instead (`Dec 2026 · 34 records`, `5 holdings · $42,850`) —
  which is the `status strip` variant this plan did not take, applied only to the subtitle slot.
- **The dock gets busy.** Four tabs, a raised disc, and `AI Plan` wearing the Gemini brand mark among
  outline icons. If it reads as five unrelated things, the `AI Plan` glyph becomes an outline sparkle.
- **Subscriptions as a kind people look for.** This plan derives `Subscription` from `Repeats`, so the
  chooser has no card for it. If "where do I add Netflix?" gets asked, the fourth card is the answer.
- **Two ways to log an expense.** Home's `Log expense` button and the dock's `+` now do the same thing.
  A page with a global verb probably does not need a local one; wait for the render before deleting it.
- **`AddRecord` ignores what it is told.** It takes no initial values, so `Expense` from the chooser opens
  the same empty form — fine today, and the reason `AddCommitment` takes its kind as a route parameter.
- **Desktop has no long-press.** With no touch target for a shortcut, the disc is the only affordance; a
  keyboard accelerator (`Cmd/Ctrl+N`) is worth adding when the desktop app stops being a preview.
