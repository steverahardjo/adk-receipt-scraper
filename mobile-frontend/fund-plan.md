# Funds & statified Home — implementation plan

Status: shipped, in six commits — see *Delivered, and where it differs* for the handful of calls the
plan left open that the code answered differently.
Scope: `shared/src/domain/Portfolio.kt` (new), `shared/src/feature/funds`, `shared/src/feature/home`,
`shared/src/designsystem`, `tools/generate-saku-icons.py`, `desktopApp/src/Screenshot.kt`.

The Funds tab is currently a `FeaturePlaceholder`. This plan turns it into a real holdings page with a
liquid / illiquid switch and goals, moves the Sources & pockets deck there, and statifies Home so the
net-worth number is broken into tiers and category shares instead of sitting above a card deck.

## Decisions

| Question | Decision |
| --- | --- |
| What the dropdown switches | **Liquidity only.** Two entries, each carrying its total and account count. Categories render as inline groups inside the selected lane. |
| Wealth branding | **Vault ledger.** Hairlines instead of filled tiles, 12dp corners, uppercase Space Mono micro-labels, emerald holdings, and the only gradient on the liquidity bar. Same tokens as spending, different register. |
| Where goals live | **A "Goals" group at the end of the illiquid lane**, with its own funded/target subtotal and a Fund action per goal. |
| Sources & pockets rolodex | **Moves to Funds**, as the top of the liquid lane. Home keeps the stats and per-kind share rows. |

### Two lanes, one palette

| | Spending (Expenses, Budgets, Home spending sheet) | Wealth (Funds, Home wealth band) |
| --- | --- | --- |
| Container | filled `surfaceContainer*` cards, 24dp (`SakuShapes.lg`) | hairline rows on `surfaceContainerLowest`, 12dp |
| Accent | indigo `primary` / `primaryContainer` | emerald `semantic.positive` for holdings, indigo only on the composition bar |
| Labels | Geist `label-md` | uppercase `Space Mono` caption, tracked +1.2sp |
| Figures | `SakuHeadline` / `SakuTitle` | `SakuDisplay` + `SakuMono` (tabular) |
| Motion | state-change fades | crossfade on lane switch only, no bounces |

## Phase 0 — foundations

### `shared/src/domain/Portfolio.kt` (new)

Same style as `Budget.kt`: an immutable snapshot plus a fixture the screens read, so the UI is ready for a
real repository without touching the composables.

```kotlin
enum class Liquidity { Liquid, Illiquid }

/** One kind of holding. Order is presentation order inside a lane. */
enum class AssetKind(val label: String, val liquidity: Liquidity) {
    Debit("Debit", Liquidity.Liquid),
    Credit("Credit", Liquidity.Liquid),
    EWallet("E-wallet", Liquidity.Liquid),
    Property("Property", Liquidity.Illiquid),
    Vehicle("Vehicle", Liquidity.Illiquid),
    Metal("Gold", Liquidity.Illiquid),
    Equity("Stock", Liquidity.Illiquid),
    Fund("Index", Liquidity.Illiquid),
}

/**
 * One holding. [amountCents] is signed: a credit card carries what is owed as a negative figure, so
 * liquid totals are net of card debt and the hero number never overstates the position.
 */
data class Asset(
    val id: String,
    val kind: AssetKind,
    val name: String,
    val institution: String,
    val mask: String,            // "••••4821"
    val amountCents: Int,
    val deltaLabel: String = "", // "+8.6%" / "Owed"
    val deltaPositive: Boolean = true,
) {
    val isOwed: Boolean get() = amountCents < 0
}

/** Where a goal's money comes from: an earmarked holding, or a monthly sweep from a pocket. */
data class GoalFunding(val assetId: String?, val label: String, val amountCents: Int)

data class Goal(
    val id: String,
    val title: String,
    val targetCents: Int,
    val dueLabel: String,        // "Jun 2027"
    val funding: List<GoalFunding> = emptyList(),
) {
    val fundedCents: Int
    val remainingCents: Int
    val progress: Float          // 0f..1f, clamped
}

data class AssetGroup(val kind: AssetKind, val subtotalCents: Int, val assets: List<Asset>)

data class PortfolioSnapshot(
    val assets: List<Asset>,
    val goals: List<Goal> = emptyList(),
) {
    fun total(liquidity: Liquidity): Int
    fun count(liquidity: Liquidity): Int
    fun groups(liquidity: Liquidity): List<AssetGroup>   // fixed kind order, empty kinds omitted
    val liquidCents: Int
    val illiquidCents: Int
    val netWorthCents: Int
    val goalsFundedCents: Int
    val goalsTargetCents: Int
    val goalsProgress: Float
}

val samplePortfolio: PortfolioSnapshot
```

Fixture: Bank Jago (debit, $1,850.00), BCA Savings (debit, $12,400.00), a credit card (−$420.50 owed),
GoPay (e-wallet, $420.50); a house ($22,000.00 equity), a car ($4,800.00), gold ($1,200.00), stock
($2,400.00), an index fund ($28,179.50); goals *House down payment* ($12,000 of $40,000, funded by the
index fund sweep) and *New car* ($6,400 of $20,000, funded by gold + monthly sweep).

### Design system additions

| Piece | File | Notes |
| --- | --- | --- |
| `SakuDropdown` | `components/SakuDropdown.kt` | Pill trigger with label, mono summary and a chevron, over a `DropdownMenu` of options (`title`, `summary`). `role = Button`, expanded state exposed. Reusable beyond Funds. |
| `SakuStratifiedBar` + `SakuStratum` | `components/SakuStratifiedBar.kt` | Stacked horizontal rail (liquid → indigo, illiquid → emerald), 4dp gaps, rounded ends, plus a legend row of dot / label / mono amount / percent. Optional `onSelect` so Home can jump into a lane. The only gradient in the register. |
| `SakuStatTile` | `components/SakuStatTile.kt` | Extracted from HomeScreen's private `HomeStat`: label, mono or headline value, optional caption, tone, optional `onClick`. Home and Funds both use it. |
| `SakuGroupHeader` | `components/SakuGroupHeader.kt` | Uppercase mono caption + hairline rule + mono total; the vault lane's section header. |
| `SakuGoalCard` | `components/SakuGoalCard.kt` | Title, funded/target mono pair, `SakuProgressBar`, due + pace caption, tonal Fund chip. |
| `SakuHairline`, `SakuVaultShape` | `components/SakuVault.kt` | 12dp corner token, 1dp `outlineVariant` divider, and a `SakuVaultRow` (badge, name, mono meta, mono amount, optional delta) so lanes are rows not cards. |
| `MonoLevel.Caption` | `SakuTypography.kt` | 11sp / +1.2sp tracking uppercase, so tracking is a type token rather than a call-site hack. |
| Icons | `tools/generate-saku-icons.py` | `CreditCard`, `Savings`, `DirectionsCar`, `Diamond`, `ShowChart`, `AccountBalance` (reuse `Home`, `Wallet`). Regenerate `SakuIcons.kt`. |

### `shared/test/PortfolioTest.kt` (new)

- Liquid total is net of the credit-card debt; `netWorthCents` equals liquid + illiquid.
- `groups(Liquid)` returns kinds in declaration order and omits empty kinds; subtotals equal the sum of
  their assets.
- `Goal.progress` clamps at 1f when funded ≥ target, `remainingCents` floors at 0.
- `goalsFundedCents` only counts funding rows; a goal with no funding is 0% funded.

## Phase 1 — Funds screen

Rewrite `shared/src/feature/funds/FundsScreen.kt`.

1. `SakuTopBar("Funds", "Liquid & illiquid")` with a notifications action, riding `rememberSakuChrome()`.
2. **Hero** on `surfaceContainerLowest`: uppercase mono "Total holdings", `SakuDisplay` figure,
   `SakuDeltaBadge("+3.4% 30d")`, and a mono caption line `Liquid $14,250 · Illiquid $28,600`.
3. **Lane control**: `SakuDropdown` (`Liquid ▾ $14,250 · 3`) followed by `SakuStratifiedBar` for the same
   two totals. Both drive one `var lane by remember { mutableStateOf(Liquidity.Liquid) }`; switching
   crossfades the body only.
4. **Liquid lane**: the Sources & pockets deck first (`SourceRolodex` fed from `samplePortfolio` liquid
   assets mapped to `SakuSource`, so there is one fixture), long-press detail overlay preserved; then
   `Debit` / `Credit` / `E-wallet` groups as `SakuGroupHeader` + `SakuVaultRow`s. Credit rows print
   `−$420.50` in `semantic.negative` with the "Owed" caption.
5. **Illiquid lane**: `Property` / `Vehicle` / `Gold` / `Stock` / `Index` groups, then a **Goals** group —
   header reads `$18,400 of $60,000 funded` — with one `SakuGoalCard` per goal and a trailing
   "New goal" row.
6. **Footer**: tonal "Add asset" button and a text "Add goal" action; both raise the existing toast
   ("Coming with the portfolio sync").
7. Asset rows are clickable placeholders (no-op) with `onLongClick` reserved for a future detail overlay;
   the deck keeps its overlay today.

Target height roughly 1,300dp; add `funds-liquid-{dark,light}` and `funds-illiquid-{dark,light}` captures
at `height = 1300`.

## Phase 2 — statified Home

`shared/src/feature/home/HomeScreen.kt`:

1. Hero: "Total net worth" label, `SakuDisplay` figure, `SakuDeltaBadge`. No change to the float header.
2. `SakuStratifiedBar` directly under the hero (liquid / illiquid, tap a segment to open Funds in that
   lane).
3. Four `SakuStatTile`s in a 2×2 grid: **Liquid**, **Illiquid**, **Goals funded**, **30d delta** (the
   December-cap tile moves to Budgets; it already has a hero there).
4. **Where it sits** — one row per `AssetKind`: mono label, share-of-net-worth rail (`SakuProgressBar`,
   thin), mono amount. Tap → Funds pre-filtered to that lane and kind.
5. Sources & pockets section leaves Home (it is now the top of the Funds liquid lane); the recent
   expenses section stays exactly as it is — Home's spending surface keeps the soft register.
6. Shell wiring: hoist `data class FundsFilter(val liquidity: Liquidity, val kind: AssetKind? = null)` in
   `SakuApp`, pass `initialFilter` into `FundsScreen` and `onOpenFunds(FundsFilter)` into `HomeScreen`.
   Tabs stay stateless; the filter is consumed once via `LaunchedEffect`.

## Phase 3 — verification & capture

- `./kotlin build -m shared -p jvm` and `./kotlin test`.
- `./kotlin run -m desktopApp -- --screenshot build/screenshots`, then read
  `funds-*`, `home-*` and compare against `design/screens/home_net_worth_overview`.
- Check both themes: hairlines must stay visible on `surfaceContainerLowest` in light mode (use
  `outlineVariant`, not `outline`).
- `./kotlin build` for the Android target fails in this environment before compiling (Gradle
  `DirectoryOrJarReader Check failed` in `:androidApp:prepareAndroidDebug`); note it, don't chase it.

## Commits

| # | Message |
| --- | --- |
| 1 | `feat(domain): model liquid and illiquid holdings with goals` |
| 2 | `feat(designsystem): add the vault register — dropdown, stratified bar, goal card` |
| 3 | `feat(funds): switch between liquid and illiquid holdings` |
| 4 | `feat(home): stratify net worth into tiers and category shares` |

Each commit leaves the tree building: phase 0 ships domain + design system + tests, phase 1 the Funds
page, phase 2 the Home rework, phase 3 is verification folded into the matching commit (screenshots and
capture list travel with the screen they capture).

## Delivered, and where it differs

| The plan said | The code does | Why |
| --- | --- | --- |
| Asset rows are clickable placeholders | Rows are inert; only the deck keeps a gesture | A row that ripples and then does nothing is worse than one that does not invite the tap. The long-press slot is there for the detail overlay when it exists. |
| The deck is fed from `samplePortfolio` liquid assets | Same, minus anything owed | A card you owe money on is not a pocket you can spend from; it stays in the Credit group, where its negative figure belongs. |
| The kind filter "scrolls to and highlights a group" | The group is lifted to the top of the lane and its caption turns `primary` | Ordering answers the ask without scroll plumbing, and it never hides the rest of a vault — a balance sheet that silently filters is a lie. |
| Footer: tonal "Add asset", text "Add goal" | Both are tonal buttons, each at the end of its own lane | "Add goal" belongs under the goals it adds to, not two sections away in a shared footer. |
| Icons: CreditCard, Savings, DirectionsCar, Diamond, ShowChart, AccountBalance | Only CreditCard and Diamond were missing; the rest were already generated | — |
| Captures at `height = 1300` | `1700` for both lanes, `1000` for the pocket overlay | The deck and five holding groups do not fit in 1300dp, and a screenshot that cuts a page in half verifies nothing. |
| The December cap tile leaves Home | It left, and the recent-expenses header gained a plain **Budgets** action | Removing the last path to the caps page would have been a poor trade for one tile. |

## Open points

- **Goal funding model**: today a goal lists funding rows (earmarked assets + monthly sweeps). If goals
  should instead be *accounts* with their own balance, the domain changes shape before phase 1 — cheaper
  to settle now than after the fixtures.
- **Credit cards**: modelled as negative holdings inside Liquid. The alternative is a separate
  "Liabilities" lane, which would break the two-entry dropdown decision.
- **Grid toggle**: `SourceGrid` exists behind the Rolodex/Grid chips. The plan keeps the toggle in the
  Funds deck; drop it if the lane list below already covers scanning.
- **Kind → lane filter**: "Where it sits" rows open Funds with a kind selected. That needs the lane body
  to optionally scroll to and highlight a group; if it reads as noise, the filter degrades to
  lane-only.
