# Config / Settings page — implementation plan

Screenshots reviewed: `build/screenshots-settings-review/settings-{light,dark,vampire-dark}.png`
(rendered with `./kotlin run -m desktopApp -- --screenshot ... --only settings`).

## What the page is now

One scrolling page under six top-level headings:

1. Profile card — avatar, name, email, plan, member since, net worth.
2. **Account & security** — signed-in row, App PIN, Biometric unlock, sign out.
3. **Automation** — statement parser (with inbox address, copy, auto-file, generate new address),
   mobile daemon, Saku AI (provider chips + API key form), automatic pricing.
4. **Preferences** — appearance, language & region, foreign exchange, amounts, budgeting.
5. **Notifications** — four switches.
6. **About** — version, design references, licences.

## What is wrong with it

- **It is four-plus screens long.** The 3500px capture still cuts off before About. The user has to
  scroll through configuration they rarely touch (inbox key, daemon, API key) to reach the things
  they change often (theme, language, notifications).
- **Everything is on one level visually.** A top-level section header + blurb, then a sub-block
  title, then a card, then more paragraph copy inside the card. There are three heading weights
  competing on the same page.
- **Long explanatory prose is embedded in cards.** Saku inbox, mobile daemon, Saku AI, FX and
  budgeting each carry 2-4 sentence paragraphs plus footnotes. Those are great on a focused setup
  page, but make the main settings page a wall of text.
- **Duplicated information.** The profile card carries name/email/net worth; Account & security
  repeats the email as "Signed in as"; net worth also lives on Home and Funds.
- **Automation is really four separate tools.** Inbox, daemon, AI provider and automatic pricing
  have different risk/consent moments and different scopes; none is "quick settings".
- **"Preferences" is a catch-all.** Appearance, language, FX, obfuscation and budgeting are
  different concerns under one heading.
- **Rare/destructive actions sit mid-page.** "Generate new address" and "Sign out" look like
  ordinary rows in the middle of the scroll.

## Decisions

| Decision | Choice | Why |
| --- | --- | --- |
| Page model | **Settings hub + focused subpages** | Keeps the most-used settings scannable on one or two screens while preserving every control. This matches how mobile OS settings and the existing `DaemonAppsScreen` already work. |
| Hub content | **Account, display, notifications, high-level automation rows, budgets, about** | These are the things people come to Settings to check or flip. Complex setup goes behind a row with a live status summary. |
| Automation on the hub | **Navigation rows with status summaries**, not inline forms | `Saku inbox · Active`, `Mobile daemon · Off`, `Saku AI · Bundled model`, `Automatic pricing · Rates on`. Each opens the full page. |
| Appearance & language | Keep **Theme and Colorway** as compact chips on the hub, move the language list to a subpage row (`Language & region · English (US)`) | Theme/colorway are frequently changed and short; language is a list with help text. |
| Profile card | Compact identity only: avatar, name, email, plan/member since; **remove net worth** and remove the duplicate "Signed in as" row | Net worth already has a home on Home/Funds. Email was printed twice. |
| Budgets / rates | Keep **Pocket caps** and **Roll over unused cap** on the hub; move base currency + rate source into a `Rates & automatic pricing` subpage | Budgeting is a settings group, but the rate details belong with the auto-fetch switch. |
| Prose | Move long explanations to their subpages; keep only short subtitles on hub rows | The hub should be skimmable; subpages can explain consent, addresses and keys fully. |
| Destructive actions | Sign out at the bottom of the hub (after About or in its own account section), with clear separation; Generate new address stays inside the Inbox subpage | Rare/destructive actions should not look like normal toggles in the middle of the scroll. |
| Existing behavior | All preference writes stay as they are; only layout/navigation/copy locations change | No domain changes needed. |

## Target structure

### Settings hub

1. **Profile card** — avatar, name, email, plan + member since (no net worth).
2. **Account & security**
   - App PIN (switch opens the existing inline PIN editor)
   - Biometric unlock
   - Change PIN (conditional row)
3. **Appearance**
   - Theme mode chips (System / Light / Dark)
   - Colorway chips (Indigo / Vampire) + current vibe line
   - `Language & region` row with current language -> Language subpage
   - `Obfuscate numbers` switch (privacy/display)
4. **Notifications**
   - Four switches in one card (Bill dates, Budget & limit, Daily reminder, Weekly check).
5. **Automation & data** (all navigation rows with status)
   - `Saku inbox` — Active · N documents read -> Inbox subpage
   - `Mobile daemon` — status from `daemonStatus(...)` -> existing `DaemonAppsScreen`
   - `Saku AI` — Bundled model / Connected · provider -> AI subpage
   - `Automatic pricing` — FX + asset refresh state -> Pricing subpage
6. **Money & budgets**
   - `Pocket caps` -> Budgets (existing)
   - `Roll over unused cap` switch
   - `Monthly cap` summary row (read-only, same as today)
   - `Foreign exchange` row -> Rates & pricing subpage (or show base currency/rate source here if no subpage)
7. **About**
   - Version, Design references, Licences (keep compact)
8. **Sign out** — separated at the bottom.

### Subpages to add

| Route | Screen | Contents |
| --- | --- | --- |
| `SakuRoute.SettingsInbox` | `InboxSettingsScreen` | Active status, inbox address + copy, documents read count, auto-file switch, generate new address + warning blurb. |
| `SakuRoute.SettingsAi` | `AiSettingsScreen` | Bundled/connected status, provider chips, API key field/visibility/connect, disconnect, key-storage blurb. |
| `SakuRoute.SettingsRates` | `RatesSettingsScreen` | Base currency, rate source, FX blurb, auto-fetch FX switch, auto-refresh asset prices switch + blurb. |
| `SakuRoute.SettingsLanguage` | `LanguageSettingsScreen` | Language help text and the three language rows. |

Existing screens reused: `DaemonAppsScreen` (mobile daemon), `BudgetsScreen` (pocket caps).

Each subpage uses the same pushed-route chrome pattern as `DaemonAppsScreen` (back button, theme toggle,
scroll driver, page margin) so they feel like one product.

## Subphases

Each subphase is one commit and leaves `./kotlin test` and `./kotlin build` green. Subphases
move one vertical slice at a time so the app never loses a preference while the page is rebuilt.

### Phase 1 — identity and hub cleanup

| Subphase | Contents | Files / notes |
| --- | --- | --- |
| 1.1 | Make `ProfileCard` identity-only: avatar, name, email, plan, member since. Remove the net-worth block and the duplicate `Signed in as` row. Move Sign out to the bottom of `SettingsScreen`, separated from the cards. | `ProfileAboutSection.kt`, `AccountSecuritySection.kt`, `SettingsScreen.kt` |
| 1.2 | Remove hub-level explanatory blurbs from `AccountSecuritySection`, `AutomationSection`, `PreferencesSection`, `NotificationsSection`; keep short row subtitles and move long copy to the subpage that owns it. | section files, strings |
| 1.3 | Rebuild `SettingsScreen` hub layout in the target order with `SakuListCard` groups and `SakuSectionHeader`; keep existing inline controls where no subpage exists yet. | `SettingsScreen.kt` |

### Phase 2 — extract automation subpages

| Subphase | Contents | Files / notes |
| --- | --- | --- |
| 2.1 | Extract `InboxSettingsScreen` from `StatementParserCard`. Add `SakuRoute.SettingsInbox`, shell handler, screenshot route parsing/capture. Replace the hub inbox card with a status row: `Saku inbox` / `Active · N documents read` / chevron. Remove empty `StatementParserCard` and its moved strings. | new `InboxSettingsScreen.kt`, `SakuNavigation.kt`, `SakuApp.kt`, `AutomationSection.kt`, `Screenshot.kt`, `main.kt` |
| 2.2 | Extract `AiSettingsScreen` from `AiCard`; add `SakuRoute.SettingsAi`. Hub row shows `Saku AI` / `Bundled model` or `Connected · provider` -> subpage. | new `AiSettingsScreen.kt`, route/shell/capture wiring |
| 2.3 | Extract `RatesSettingsScreen` combining automatic pricing and foreign exchange. Add `SakuRoute.SettingsRates`. Hub gets one `Automatic pricing` status row; remove `Automatic pricing` block from `AutomationSection` and `ForeignExchange` block from `PreferencesSection`. | new `RatesSettingsScreen.kt`, section files, routes |
| 2.4 | Point the hub `Mobile daemon` row at the existing `DaemonAppsScreen`. Remove `NotificationDaemonCard` and its hub-only helper copy. Keep daemon status derived from `daemonStatus(...)`. | `AutomationSection.kt`, `DaemonAppsScreen.kt` reuse |

### Phase 3 — display and language

| Subphase | Contents | Files / notes |
| --- | --- | --- |
| 3.1 | Extract `LanguageSettingsScreen` from `LanguageCard`; add `SakuRoute.SettingsLanguage`. Hub gets `Language & region` row showing the current language -> subpage. | new `LanguageSettingsScreen.kt`, `PreferencesSection.kt`, routes |
| 3.2 | Keep theme mode and colorway chips compact on the hub under `Appearance`; add obfuscate-numbers switch to the appearance/display group; move `Money & budgets` rows (pocket caps, rollover, monthly cap) into their own hub group. | `PreferencesSection.kt` -> remaining pieces, `SettingsScreen.kt` |
| 3.3 | Tidy `About`: keep version row; either wire design references/licences to a simple subpage or remove the chevrons and make them plain caption rows. | `ProfileAboutSection.kt` |

### Phase 4 — visual pass and verification

| Subphase | Contents | Files / notes |
| --- | --- | --- |
| 4.1 | Add captures for the slim hub and all subpages (dark/light, plus hub in Vampire). Render and review: confirm hub ends within ~1600dp, groups read cleanly, no clipped rows on 390dp width. | `desktopApp/src/Screenshot.kt` |
| 4.2 | Verify navigation/back behavior for every subpage, PIN enable/change/disable, daemon on/off path, language switch, theme/colorway switch, rate toggles, obfuscation, and sign out. Run `./kotlin test` and `./kotlin build`. | manual/visual + tests |

## Verification targets

- Hub fits in roughly two phone screens before About (about 1600dp at 390dp width).
- Every row either toggles, opens a subpage, or navigates to an existing screen; no dead chevrons.
- Every preference writes to the same `SakuPreferences` field exactly once and survives navigation.
- Back from each subpage returns to Settings, not home.
- All copy has English, Indonesian and Spanish resources.
- Light, dark and Vampire hub captures look correct.

## Open points for the owner

1. Hub + subpages (recommended) or keep a single page and only collapse/trim sections?
2. Should theme + colorway stay on the hub as chips, or move into an `Appearance` subpage too?
3. Is moving net worth out of the profile card acceptable? It still lives on Home and Funds.
4. Should Monthly cap remain a read-only summary here, or be editable in this page as well?
