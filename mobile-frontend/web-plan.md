# Saku web plan — React + TanStack Start + shadcn/ui

Plan for shipping a desktop-only web client for Saku in React with TanStack Start and shadcn/ui.
This supersedes the earlier Compose Multiplatform/Wasm proposal: the web client is now a separate
TypeScript app in [`../web`](../web) that talks to the same Go backend and keeps the same visual
language, wording and derived financial rules as the Kotlin mobile app.

The stage-by-stage breakdown lives in [`web-stages/`](./web-stages/README.md) (18 stages).

## 1. Decision

- **Desktop-only, first-class browser workspace.** The web app is built for laptop/desktop browsers
  with a pointer and keyboard (`1024×720` floor; target `1280×800`, `1440×900`, `1920×1080`). Below
  the floor it shows a short "open on desktop" gate — it never renders a phone layout. Android/iOS
  remain the mobile clients.
- **Stack:** React 19 + strict TypeScript, [TanStack Start](https://tanstack.com/start) (Vite-based)
  for the app shell, file routes and build, [shadcn/ui](https://ui.shadcn.com/) (Radix primitives +
  Tailwind CSS v4) for the component layer, and the wider TanStack ecosystem for data, tables,
  forms, virtualization and persistence.
- **Server stays dumb.** Domain rules (`settle`, `expanded`, budget spend, goal progress, net worth,
  `deltaLabel`, CSV) are derived client-side in a TypeScript port of `shared/src/domain`, verified
  against golden fixtures from the Kotlin tests. The Go services own storage and sync only.
- **Same visual system.** The existing palette, colorways (indigo, vampire, emerald), typography
  (Space Grotesk / Geist / Space Mono, `tabular-nums`), 4/8dp grid, tonal layering, 12/16/24/28dp
  shapes and copy from [`design/design-system.md`](./design/design-system.md) carry over through CSS
  variables and shadcn theme tokens. Colorway JSON under `shared/composeResources/files/colorways`
  remains the single source of truth via a small generator script.
- **No Node server in production.** TanStack Start runs in SPA/shell-prerender mode; the build is
  static assets served by Caddy on the same origin as `/v1/*` and `/webhooks/*`. Browser auth uses
  HttpOnly session cookies + CSRF (same model as the backend auth plan), with passkeys/pairing.

### Why React/TanStack replaces the earlier Compose/Wasm proposal

The owner chose the React/TanStack/shadcn stack. It gives real DOM accessibility, browser
find-in-page, hover/focus/testing ergonomics, a mature component ecosystem and the TanStack tools
we need for dense desktop tables/forms. The cost is a second UI implementation and porting derived
domain logic from Kotlin to TypeScript; the plan mitigates that with a shared design-token pipeline,
a pure-TS domain package with parity tests, and a fixture-based regression suite. The Kotlin
mobile/desktop apps and the Go backend are unchanged.

## 2. Stack

| Layer | Choice | Notes |
|---|---|---|
| App / runtime | React 19, TypeScript strict, Vite + TanStack Start | SPA/shell rendering (`ssr: false` or shell prerender); static build for Caddy; Node used only for build/CI |
| Routing / URLs | **TanStack Router** (file-based routes) | History API URLs, typed params/search via Zod, `beforeLoad` auth guards, `loader`/`pendingComponent`/`errorComponent`/`notFoundComponent` |
| Server state | **TanStack Query** v5 | Query key factory, loaders + `ensureQueryData`, optimistic mutations with rollback, `invalidateQueries`, retries, devtools |
| Tables | **TanStack Table** v8 + **TanStack Virtual** | Headless sorting/filtering/column visibility/row selection; virtualized ledger/holdings/commitments tables with sticky headers and keyboard row navigation |
| Forms | **TanStack Form** + Zod | All create/edit forms, field arrays (funding rows/proofs), dirty/touched state, shared schema with API DTOs |
| Cache / offline (v1) | TanStack Query persistence + IndexedDB (`idb-keyval` or custom storage) + outbox | Online-first; snapshot cache, delta cursor, mutation outbox, `BroadcastChannel` multi-tab coordination; swap in SQLite/OPFS later |
| Components | **shadcn/ui** (`components.json`, copied into `src/components/ui`) + Radix primitives + CVA | Sidebar, Command, Dialog, Sheet, Popover, Dropdown, Tooltip, Table, Calendar, Tabs, ToggleGroup, Sonner, Resizable, Chart, etc. |
| Styling | Tailwind CSS v4 + CSS custom properties | Colorway JSON → generated CSS vars; dark/light via `.dark`; density via `data-density`; font faces bundled locally |
| Charts | shadcn Chart/Recharts | Line (net worth/trend), bar (daily velocity/cashflow), donut (categories), hover tooltips/crosshairs |
| Icons | `lucide-react` + brand SVGs from `design/brand` | Existing `SakuIcons`/`SakuBrandIcons` mapped to Lucide; custom logo mark as React component |
| Auth (web) | Go `auth` endpoints: passkey or pairing-code login; HttpOnly refresh cookie; CSRF token | TanStack Router `beforeLoad` guards, TanStack Query session key, silent refresh; no long-lived tokens in JS storage |
| Testing | Vitest + React Testing Library + MSW; Playwright (desktop viewports); axe checks | Domain parity unit tests; component tests; e2e against built app + MSW or staging backend |
| Devtools / quality | TanStack Router/Query Devtools, ESLint, Prettier, `tsc --noEmit`, Knip | Devtools dev-only; TypeScript strict; no `any` in domain/API code |
| Hosting | Caddy serves `web/dist` and proxies `/v1/*`, `/webhooks/*` | Immutable hashed asset cache, `index.html` no-cache, same-origin cookies, CSP |

### Repository layout

```
web/                                  # new sibling to backend/ and mobile-frontend/
  package.json  vite.config.ts  tsconfig.json  components.json
  scripts/generate-colorways.mjs      # reads mobile-frontend/shared/.../colorways/*.json
  public/                             # manifest.webmanifest, icons, service worker assets
  src/
    routes/                           # TanStack Router file routes (see stage 05)
    components/
      ui/                             # shadcn-generated primitives (owned in-repo)
      shell/                          # AppSidebar, TopBar, PageHeader, InspectorPane, CommandPalette…
      ledger/ funds/ home/ budgets/ settings/ inbox/ ai/ onboarding/ forms/ charts/ ...
    domain/                           # pure TypeScript port of shared/src/domain + parity tests
    lib/                              # api client, query keys, auth, storage, format, shortcuts, csv
    styles/                           # globals.css, theme tokens, typography
    test/                             # MSW handlers, fixtures, test utils
  e2e/                                # Playwright specs
  dist/                               # build output (gitignored)
```

## 3. Desktop-only product contract

The full desktop UX was defined in the previous iteration of this plan and is preserved in the
stage docs. Non-negotiables for every route:

- **Viewport:** usable at `1024×720`; below `1024×640` show `<DesktopGate>`. Collapse the sidebar to
  a 64px icon rail below 1200px; main grids fold from 3 columns to 2; the inspector overlays.
- **Shell:** 232px sidebar (Home, Funds, Expenses, Budgets, AI Plan; secondary Inbox/Settings),
  56px top bar with breadcrumb/search/actions, 12-column main canvas (24px gutters, 24–32px page
  padding), 380–400px resizable right inspector, centered 560–720px dialogs, bottom-right toasts.
- **No mobile mechanics on web:** no bottom nav/dock, floating create disc, swipe pager, bottom
  sheets, drag-to-dismiss, long-press-only actions or camera assumptions. Every action has a
  pointer + keyboard path.
- **Density:** control height 36px (32 compact), table row 40px (32 compact), sticky headers,
  hover/focus-visible states, `tabular-nums` on all money.
- **Keyboard:** command palette (`Ctrl/Cmd+K`), quick add (`Ctrl/Cmd+N`), `G` go-to sequences,
  `/` search, `[`/`]` periods, `J`/`K`/arrows row navigation, `Enter` open, `Esc` close, `?`
  shortcut sheet, `Ctrl/Cmd+Enter` save. Focus is trapped in dialogs/palette and restored on close.
- **URLs:** `/home`, `/funds`, `/expenses`, `/expenses/scheduled`, `/budgets`, `/ai`, `/inbox`,
  `/settings/$section`, `/auth`, `/welcome-back`, `/onboarding/$step`, `/add/expense`,
  `/add/holding`, `/add/goal`, `/add/bill`, `/add/booking`, `/reports` (P2). Deep links survive
  refresh and auth redirect; filters/period live in validated search params.
- **Accessibility:** real DOM elements via Radix/shadcn, semantic headings/landmarks/labels,
  keyboard-only smoke paths, visible focus ring (2px `primary`, 2px offset), 4.5:1 text contrast,
  `prefers-reduced-motion` respected.

## 4. Design-token and component mapping

### Tokens

- `scripts/generate-colorways.mjs` reads the three JSON colorway files and emits CSS custom
  properties for `[data-colorway="indigo|vampire|emerald"]` in light and dark, mapping Material/
  semantic tokens onto shadcn variables: `--background`, `--foreground`, `--card`,
  `--card-foreground`, `--popover`, `--popover-foreground`, `--primary`, `--primary-foreground`,
  `--secondary`, `--muted`, `--muted-foreground`, `--accent`, `--destructive`, `--border`,
  `--input`, `--ring`, `--sidebar-*`, plus custom `--positive`, `--negative`, `--warning`,
  `--pending`, `--surface-lowest/low/container/high/highest`.
- Radii: `--radius: 0.75rem` (12px) with `--radius-md: 1rem`, `--radius-lg: 1.5rem`,
  `--radius-xl: 1.75rem`, `--radius-full: 9999px`.
- Typography: local `@font-face` for Space Grotesk (headline), Geist (UI), Space Mono (money/code);
  `font-display`, `font-sans`, `font-mono` utilities; `.tabular` class (`font-variant-numeric:
  tabular-nums`).
- Desktop dimensions: `--sidebar-width: 14.5rem` (232px), `--sidebar-rail: 4rem`,
  `--topbar-height: 3.5rem`, `--inspector-width: 23.75rem` (380px), `--page-padding: 2rem`,
  `--grid-gutter: 1.5rem`, `--row-height: 2.5rem`; compact overrides under `[data-density=compact]`.
- Theme bootstrap: inline script in `index.html` sets `.dark` and `data-colorway`/`data-density`
  from `localStorage` + `prefers-color-scheme` before paint; `ThemeProvider` keeps them in sync.

### Component map (existing Compose → web)

| Existing shared component / feature | Web implementation |
|---|---|
| `SakuButton`, `SakuIconButton`, `SakuChip` | shadcn `Button` variants + `ToggleGroup`/`Badge` chips; CVA variants matching pill/states |
| `SakuCard`, `SakuContainers`, `SakuSectionHeader` | shadcn `Card`, `Separator`, custom `SectionHeader` |
| `SakuTextField`, `SakuDropdown`, inputs | shadcn `Input`, `Textarea`, `Label`, `Select`, `Popover`+`Command` combobox, `Form` wrapper over TanStack Form |
| `SakuSheet`, `TransactionDetailSheet`, `CommitmentDetailSheet`, `SourceDetailOverlay` | `Sheet`/custom `InspectorPane` (right pane, resizable, keyboard navigable), never bottom sheet on desktop |
| `SakuDialog`/create flows | shadcn `Dialog`/`AlertDialog` with sticky footer; anchored `DropdownMenu`/`Command` create chooser |
| `SakuTopBar`, `SakuFloatingHeader`, `SakuChromeScaffold` | `TopBar` + `PageHeader` + `AppShell` (sticky/hairline, no scroll-fade mobile header) |
| `SakuDock`, `CreateDisc`, `CreateSheet` | `AppSidebar` + additive `Add record` menu/dialog + Command palette; dock removed on web |
| `SakuCalendar` | shadcn `Calendar` (react-day-picker) styled with heat/markers, keyboard nav, Shift+click range |
| `SakuProgressBar`, `SakuStratifiedBar`, `SakuIndicators` | shadcn `Progress` + custom segmented bar/meter components |
| `SakuLineChart`, `SakuBarChart`, `SakuDonutChart`, `SakuSpendStats` | shadcn `Chart`/Recharts with tooltip/crosshair, legend, empty state |
| `SakuVaultRow`, `SourceRolodex`, `SourceGrid`, `SakuGoalCard` | `HoldingsTable`/`GoalsTable` on TanStack Table, optional card/grid view, `GoalCard` |
| `SakuCalendar` ledger rows, `ExpenseList` | `LedgerTable` on TanStack Table + Virtual; day group rows, sticky headers |
| `SakuToast` | `Sonner` toaster with actions/durations |
| `SakuProof`, OCR panel | `DropZone` + `ProofViewer` (`Dialog`/`Sheet`), file upload |
| `SakuChatBlocks`, `ChatBlockContent`, markdown | Chat thread components + markdown renderer with safe HTML/code copy |
| `SakuPaymentCard`, `SakuSchedule` | `GoalCard`/`CommitmentTable`/`UpcomingTable` components |
| `SakuLogo`, `SakuLogoMark`, icons | React SVG components from `design/brand` + `lucide-react` mapping |
| `LocalSakuCurrency`, `SakuStrings` localization | `Intl.NumberFormat` currency helpers + typed `messages` dictionaries (`en`, `id`, `es`) with parity checks |

## 5. Data, domain and auth architecture

- **Domain parity package (`web/src/domain`)** — direct TypeScript port of `Money`, `Period`,
  `Portfolio`, `Transaction`, `Commitment`, `Budget`, `NetWorth`, `ExpenseStats`, `Csv`, `Inbox`,
  `Proof`, `ChatAnswer`, `OnboardingDraft`, `Preferences`, `Security` and `AiConfig`. Money remains
  integer cents; every derived getter is pure and unit-tested. Golden fixtures are exported from the
  Kotlin fixture set/tests and replayed by Vitest so the two implementations cannot drift silently.
- **API client** — `src/lib/api` uses typed `openapi-typescript` output from the Go OpenAPI docs,
  `fetch` with `credentials: "include"`, `X-CSRF-Token` on mutations, normalized errors
  (`ApiError`), request cancellation, and an idempotency key on outbox pushes.
- **TanStack Query** — one `queryKeys` factory per resource; route loaders call
  `queryClient.ensureQueryData`; mutations apply optimistic updates and roll back on error;
  successful writes invalidate the affected domain keys and enqueue outbox entries when offline;
  devtools enabled only in development.
- **Sync/outbox** — persisted query cache + last snapshot + delta cursor in IndexedDB; periodic and
  focus-triggered `GET /v1/sync?since=` pulls; idempotent outbox push; `BroadcastChannel` informs
  other tabs and drains once; UI shows sync/offline state in the top bar. No beta SQL driver in v1.
- **Auth flow** — `/auth` submits to the Go auth service; session lives in HttpOnly cookie; CSRF
  token from readable cookie; `beforeLoad` on the `_app` layout checks the session query and
  redirects unauthenticated users to `/auth?returnTo=...`; logout clears Query cache/IndexedDB and
  calls revoke; session list/revoke lives in Settings.

## 6. Stage index

Every stage is a separate plan in [`web-stages/`](./web-stages/README.md), each intended to land as
its own commit(s) and leave the app buildable. Stages 01–18 are ordered so foundations and shared
primitives land before screens.

| # | Stage | Main deliverables |
|---|---|---|
| 01 | [Foundations & tooling](./web-stages/01-foundations.md) | TanStack Start + React 19 scaffold, Tailwind v4, shadcn init, lint/test/e2e config, dev proxy, DesktopGate, app providers |
| 02 | [Design tokens & themes](./web-stages/02-design-tokens.md) | Colorway generator, CSS vars → shadcn mapping, fonts, density, ThemeProvider, theme bootstrap, token tests |
| 03 | [Domain parity in TypeScript](./web-stages/03-domain-parity.md) | Port all `shared/src/domain` rules to pure TS, Zod schemas, parity fixtures/tests, localized formatting |
| 04 | [Data layer & offline cache](./web-stages/04-data-layer.md) | OpenAPI client, QueryClient/keys, resource hooks, optimistic mutations, IndexedDB persistence/outbox, MSW handlers, broadcast sync |
| 05 | [Desktop shell & navigation](./web-stages/05-shell-navigation.md) | File routes + URLs, Sidebar/TopBar/PageHeader, Inspector host, Command palette, shortcut system, route guards/states |
| 06 | [shadcn primitives & composites](./web-stages/06-primitives.md) | shadcn components + Saku wrappers: DataTable/Virtual, charts, calendar, forms, DropZone, meters, badges, toasts |
| 07 | [Auth, splash & onboarding](./web-stages/07-auth-onboarding.md) | Passkey/pairing login, splash, welcome back, 7-step two-column onboarding wizard, session guards |
| 08 | [Home workspace](./web-stages/08-home.md) | Net-worth hero + range chart, liquidity strata, this-month, upcoming, goals, recent ledger, AI card |
| 09 | [Funds](./web-stages/09-funds.md) | Lane tabs, holdings/sources/goals tables, filters/view toggle, add dialogs, source/goal inspectors |
| 10 | [Expenses & commitments](./web-stages/10-expenses.md) | Calendar/filter pane, virtualized ledger table, transaction/commitment inspectors, stats, scheduled, CSV |
| 11 | [Budgets & analytics](./web-stages/11-budgets.md) | Period summary, progress, daily velocity, trend, category donut, pocket cap editor, committed-outside |
| 12 | [Add record & create dialogs](./web-stages/12-add-record.md) | Manual/OCR split view with dropzone, create chooser, asset/goal/bill/booking forms |
| 13 | [AI Plan](./web-stages/13-ai-planner.md) | Thread + markdown + composer, conversation list, context panel, BYOK key handling, streaming states |
| 14 | [Saku Inbox](./web-stages/14-inbox.md) | Review queue list + draft pane, forwarding address card, upload dropzone, approve/dismiss |
| 15 | [Settings & web preferences](./web-stages/15-settings.md) | Sectioned settings routes, sessions/passkeys, desktop preferences, language, notifications, mobile-only explanations |
| 16 | [Reports & print/export](./web-stages/16-reports.md) | Reports page, net-worth/cashflow/category/goal report views, print stylesheet, PDF/CSV export |
| 17 | [Power workflows & PWA](./web-stages/17-power-and-pwa.md) | Multi-select bulk edit/undo, TSV copy/paste, local rules/recurring suggestions, PWA + Web Push + multi-tab |
| 18 | [Testing, accessibility & release](./web-stages/18-testing-release.md) | Unit/component/e2e matrices, a11y audits, performance budgets, Caddy deploy, rollout checklist |

## 7. Risks and mitigations

| Risk | Mitigation |
|---|---|
| Kotlin/TS domain drift | Pure-TS port + golden fixture parity suite in stage 03; no domain logic in components; backend stays dumb |
| Second UI implementation diverges visually | Colorways generated from the shared JSON; token/component map in §4; screenshot review across themes/colorways |
| TanStack Start server assumptions creep in | SPA/shell-prerender build served statically by Caddy; server functions limited to build/dev proxy; no production Node server |
| Large ledger/table performance | TanStack Table + Virtual from stage 06; server-side pagination-free delta cache; memoized row components and column defs |
| Offline writes lost | IndexedDB outbox with idempotency keys, persisted Query cache, cursor reconcile and multi-tab BroadcastChannel; swap to OPFS SQLite later behind repository |
| Browser auth surface | HttpOnly cookies + CSRF + passkey/pairing code per backend auth plan; no tokens in local/session storage; session revoke in Settings |
| Scope creep into mobile responsiveness | Strict desktop viewport contract; `<DesktopGate>` below floor; no touch-only features; Playwright only desktop viewports |

## 8. Out of scope for v1

- Mobile/tablet layouts in the browser or native wrappers.
- Bank aggregation/open banking, double-entry accounting, household collaboration, server-derived
  alerts/reports, brokerage trading/tax/payroll.
- Full offline SQLite (OPFS driver), read-only share links, portfolio IRR/performance (P3).

## 9. Reference docs

- [Design system](./design/design-system.md) · [Design reference index](./design/README.md)
- [Backend services plan](../backend-services-plan.md) · [Backend plan](../backend-plan.md)
- [Onboarding plan](./onboarding-plan.md) · [Goal detail plan](./goal-detail-plan.md)
- [Staged component plans](./web-stages/README.md)
