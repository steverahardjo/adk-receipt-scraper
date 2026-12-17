# First-run onboarding — implementation plan

Status: planned, not started.
Scope: `shared/src/feature/onboarding` (rewritten as a wizard), `shared/src/feature/welcome`
(retired as a route), `shared/src/feature/splash`, `shared/src/navigation/SakuNavigation.kt`,
`shared/src/app/SakuApp.kt`, `shared/src/domain/Money.kt` (currency), `shared/src/domain/Preferences.kt`,
`shared/src/localization` + `shared/composeResources/values{,-id,-es}`, every screen that formats money,
`desktopApp/src/main.kt`, `desktopApp/src/Screenshot.kt`.

## What onboarding is now

Two steps and a mode choice:

1. **Welcome** — decorative hero with **Continue with GitHub** / **Continue with Google** buttons that are
   tap-through stubs (`SakuRoute.Welcome` → `SakuRoute.Onboarding`).
2. **Setup mode** — choose *Agentic onboarding* (opens the AI Plan chat) or *Normal onboarding* (opens
   Home), then `navigator.resetTo(Tab(AiPlanner or Home))`.

Nothing the user does is remembered: `SakuUser` is the hardcoded `SampleUser` (`Sara Rahmawati`), language
exists in `SakuPreferences`, but there is no currency preference, no shell-owned budget cap, and every
money figure is formatted by `formatUsd` as USD cents.

## What we want from the user

The wizard collects the minimum it needs to make Home, Funds, Expenses and Budgets show the user's own
numbers instead of all fixtures, then lands them on Home. Seven steps, one question per step, optional
steps skippable:

| # | Step | Asks | Writes | Skippable |
| --- | --- | --- | --- | --- |
| 1 | **Sign in & name** | GitHub or Google (still stubbed), then a display name | `SakuUser(name, email, plan = "Personal", memberSince = current month)` | no |
| 2 | **Language & region** | English / Bahasa Indonesia / Español | `preferences.language` (already exists) | no (default English) |
| 3 | **Base currency** | USD ($) / IDR (Rp) / EUR (€), each with a formatted preview | `preferences.currency` (new) | no (default USD) |
| 4 | **Monthly spend cap** | One figure in the chosen currency | Current-period `capCents` for Home and Budgets | yes — "Skip for now" |
| 5 | **First account** | Kind (Debit / Credit / E-wallet), name, institution, balance (or amount owed for Credit) | New `Asset` in the shell's `portfolio` | yes |
| 6 | **First goal** | Title, target, target month, cadence, monthly contribution | New `Goal` in the shell's `portfolio` | yes |
| 7 | **Coming up & reminders** | First bill: title, amount, due day, repeat; plus *Bill date alerts* and *Budget alerts* switches | New `Commitment` in the shell's `commitments`; `preferences.billDateAlerts`, `preferences.budgetAlerts` | yes |

The AI-guided vs direct **setup mode choice is removed**: the wizard always finishes at
`Tab(Home)`, and AI Plan stays a regular tab.

## Decisions

| Question | Decision |
| --- | --- |
| How much to ask | **Full seven-step wizard.** Identity, language, currency, cap, first account, first goal, first bill + reminders. Every financial step after the cap is optional and skippable; the app stays useful if the user skips all of them. |
| Base currency | **Ask USD / IDR / EUR.** Stored on `SakuPreferences`; every money surface and input field follows it. |
| Identity | **Keep the provider buttons as tap-throughs, then ask a display name.** No password or real auth yet. |
| Setup mode | **Drop the choice.** Finish lands on Home; AI Plan remains a tab. |
| Wizard shape | **One route (`SakuRoute.Onboarding`) with internal step state** (`OnboardingStep` 1..7) and a shared `OnboardingDraft` held in the shell. Back on steps 2–7 returns to the previous step; back on step 1 does nothing. Progress reads `Step N of 7`. |
| Step 1 visuals | **Reuse the existing Welcome hero** (breathing bar backdrop, watermark, Saku mark) as step 1's body. Provider tap swaps the button stack for a name field + Continue on the same step. |
| Skip behavior | **Skip leaves defaults untouched** and advances. A skipped optional step creates no asset/goal/bill and does not change its preference switches. |
| Where onboarding data lands | **Into the shell state that already exists** (`user`, `preferences`, `portfolio`, `commitments`, budget cap). The sample fixtures remain behind the screens they back; a clean-slate repository is out of scope. |
| Persistence | **None in this pass.** Like `SakuPreferences`, the wizard result lives for the session; until a store lands the app starts at onboarding on every launch. |
| Currency storage | **Money stays integer hundredths for every currency.** USD/EUR display 2 decimals; IDR displays whole rupiah (rounded to the nearest whole unit for display, parsed/sanitized with 0 decimals into hundredths). |
| Member since | **Current fixture month** (`Dec 2026`, matching `sampleToday`) so captures and tests stay deterministic. |

## Step details

### 1 — Sign in & name

- Hero: today's `WelcomeScreen` content (logo badge, right-aligned display headline, backdrop).
- Providers: GitHub and Google rows unchanged. Tapping one records the stub provider; the provider stack is
  replaced by a "What should we call you?" field and **Continue**.
- Name trimmed, non-blank required. Stub email derived from the name slug and chosen provider
  (`<slug>@users.noreply.github.com` / `<slug>@gmail.com`), marked as a placeholder until real auth.
- Back from the name phase returns to the provider buttons.

### 2 — Language & region

- The same three rows as `LanguageSettingsScreen` (`SakuLanguage.entries`), selection highlighted, live
  preview of a heading in the chosen language if it reads cleanly. Changing it swaps `SakuStrings`
  immediately so steps 3–7 render in the chosen language.
- Region stays the language's `regionCode`; it is not asked separately.

### 3 — Base currency

- Three option cards: `USD — US Dollar ($)`, `IDR — Indonesian Rupiah (Rp)`, `EUR — Euro (€)`.
- Each card shows a preview figure formatted in that currency (e.g. `$1,250.00`, `Rp 1,250`,
  `€1,250.00`) so the grouping/decimals difference is visible before choosing.
- Choice updates `LocalSakuCurrency` immediately; step 4's amount field then uses the right decimals and
  placeholder.

### 4 — Monthly spend cap

- One amount field in the chosen currency, hint with a realistic placeholder per currency
  (`$3,000` / `Rp 5,000,000` / `€2,500`).
- `Skip for now` leaves the fixture cap in place.
- Continue requires a parsed value > 0.

### 5 — First account

- Kind chips limited to liquid kinds (`AssetKind.Debit`, `E-wallet`, `Credit`), name, institution,
  amount; Credit gets an *owed* direction and stores a negative `amountCents` like `AddAssetScreen`.
- No mask, NFC tag or delta fields here.
- Builds an `Asset` with `id = portfolio.nextId(name)` and appends it to the shell's `portfolio`.

### 6 — First goal

- Title, target amount, target month (default 12 months from `sampleToday`), cadence (default
  `GoalCadence.Monthly`), contribution per tick.
- Builds a `Goal` with `id = portfolio.nextGoalId(title)`, `release = GoalRelease.Keep`, empty `funding`
  (an unfunded plan); the pace arithmetic already lives on `Goal`.

### 7 — Coming up & reminders

- First bill: title, amount, due day (default a few days from `sampleToday` like `AddCommitmentScreen`),
  repeat (`Once` / `Monthly` / `Yearly`). Repeat != `Once` stores `CommitmentKind.Subscription`, `Once`
  stores `CommitmentKind.Bill`, matching `AddCommitmentScreen`. Pocket defaults to `"Utilities"`.
- Reminder switches: *Bill date alerts* (`billDateAlerts`, default off) and *Budget alerts*
  (`budgetAlerts`, default on).
- Saving the bill appends it to the shell's `commitments`; switches write straight to `preferences`.

## Currency foundation

The app formats money in 26 files through `formatUsd` / `parseUsdToCents` / `sanitizeUsdInput`, and
several domain types carry their own labels (`Asset.amountLabel`, `Goal.fundingLabel`,
`Commitment.amountLabel`, `Transaction.amountLabel`, `NetWorthTrend.changeLabel`,
`BudgetSnapshot.spentShort`). Onboarding cannot honestly ask for a currency until those follow it.

1. **Money primitives** — add `SakuCurrency` in `domain/Money.kt`:

   | Currency | Code | Symbol | Decimals |
   | --- | --- | --- | --- |
   | Usd | `USD` | `$` | 2 |
   | Idr | `IDR` | `Rp` | 0 |
   | Eur | `EUR` | `€` | 2 |

   - `formatMoney(cents, currency, compact)` — grouping commas, symbol prefix (`$1,250.00`, `Rp 1,250`,
     `€1,250.00`); IDR rounds to the nearest whole rupiah for display; `compact` drops a zero fraction.
   - `parseMoneyToCents(input, currency)` / `sanitizeMoneyInput(input, currency)` — 2 decimals for
     USD/EUR, 0 for IDR (stored as whole rupiah × 100).
   - Keep `formatUsd` / `parseUsdToCents` / `sanitizeUsdInput` as thin USD wrappers during migration so
     intermediate commits stay green; remove them once everything is migrated.

2. **UI plumbing** — provide `LocalSakuCurrency` from the shell (reading `preferences.currency`) and a
   small composable money helper so screens/tests format with the active currency. Domain label
   properties become functions taking `SakuCurrency` (or move to UI formatting); the shell passes the
   active currency down. Update all 26 files, input fields (placeholders/decimals), CSV export decimals
   and unit tests (`MoneyTest`, `PortfolioTest`, `CommitmentTest`, `NetWorthTest`, `CsvTest`).

3. **Strings** — per-currency examples/hints and currency names in `values`, `values-id`, `values-es`.
   User-facing copy must not hardcode `$`.

## Shell wiring

`SakuDestination` in `SakuApp.kt` already owns `preferences`, `portfolio`, `commitments` and the
navigator. Add:

- `var user by remember { mutableStateOf(SampleUser) }`, passed to `HomeScreen` (greeting initials
  currently read `SampleUser` directly) and `SettingsScreen` (already takes `user`, shell currently
  omits it).
- `preferences.currency` (new) and `LocalSakuCurrency` provider around `SakuStringsProvider`.
- `var monthlyCapCents by remember { mutableStateOf<Int?>(null) }`, threaded into `BudgetsScreen`
  (starting override for the current period) and `HomeScreen`'s `budget` snapshot so Home's "This
  month" reads the same cap. Existing per-period cap editing stays.
- `OnboardingScreen` callbacks apply `OnboardingDraft` atomically on finish, then
  `navigator.resetTo(Tab(Home))`; `SplashScreen.onFinished` and sign-out reset to
  `SakuRoute.Onboarding` (Welcome route retired or kept as an alias to step 1 for previews).
- Preview/screenshot harness: parse step routes (`--route onboarding` / step flag), add captures for
  every step in dark/light plus a non-USD/non-English capture.

## Phases

Each subphase is one commit and leaves `./kotlin test` and `./kotlin build` green.

| Phase | Commit | Contents |
| --- | --- | --- |
| 1 | `feat(domain): add currency-aware money formatting and parsing` | `SakuCurrency`, `formatMoney`, `parseMoneyToCents`, `sanitizeMoneyInput`, tests; legacy USD functions become wrappers. |
| 2 | `refactor(ui): format money in the active currency` | `LocalSakuCurrency` + helper, migrate domain labels and all 26 formatting/parsing files, CSV, currency strings in en/id/es, tests updated. |
| 3 | `feat(onboarding): carry the wizard choices in a draft` | `OnboardingDraft`, `OnboardingStep`, builders (`toAsset`, `toGoal`, `toCommitment`), validation rules, unit tests. |
| 4 | `feat(onboarding): ask the seven setup questions` | Rewrite `OnboardingScreen` as the 7-step wizard reusing the Welcome hero for step 1; step composables, progress indicator, skip links, back handling, new strings in all three languages; drop the setup-mode choice and retire `WelcomeScreen` as a route. |
| 5 | `feat(app): apply onboarding answers to the shell` | Shell-owned `user`, `monthlyCapCents`, currency provider; pass `user` into Home/Settings; apply draft on finish; splash/sign-out targets; harness routes and captures. |

## Verification targets

- Fresh launch: Splash → Step 1 → … → Step 7 → Home, with no way to reach the old setup-mode screen.
- Back from any step returns to the previous step with every answer preserved; back on step 1 does
  nothing.
- Skipping steps 4–7 leaves Home/Budgets on their existing fixture values and settings switches at
  their defaults.
- Completing all steps: Home greeting shows the new initials; Settings profile card shows the new name
  and placeholder email; Home/Budgets show the entered cap; Funds shows the first account and goal;
  Expenses/Scheduled shows the first bill.
- Switching currency in step 3 changes the amount field's decimals/hints and, after finishing, every
  money surface matches the chosen currency (USD, IDR without decimals, EUR).
- Language chosen in step 2 renders steps 3–7 and the finished app in that language; all new copy
  exists in English, Indonesian and Spanish.
- `./kotlin test` and `./kotlin build` pass.

## Open points for the owner

1. **Fixtures vs clean slate.** The plan appends the first account/goal/bill to the shell's fixture
   snapshots, so Home/Funds still show sample holdings alongside the user's. A clean-slate first run
   needs the repository work that replaces `samplePortfolio`/`sampleCommitments`/`sampleBudget`.
2. **Persistence of completion.** Without a store, onboarding runs every launch and answers reset on
   restart. A persisted `onboarded` flag and preference storage is its own plan.
3. **Stub email shape.** `<slug>@users.noreply.github.com` / `<slug>@gmail.com` is a placeholder until
   real provider auth exists; confirm whether the profile card should show it or hide it.
4. **IDR rounding.** Display rounds to whole rupiah while storage stays in hundredths; confirm no
   existing IDR figures need exact fractional display.
5. **AI-led setup.** Dropping the mode choice removes the conversational onboarding entry point; if it
   should return later, it can be an optional final step or an AI Plan starter prompt rather than a fork
   of the whole flow.
