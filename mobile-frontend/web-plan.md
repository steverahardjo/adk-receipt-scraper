# Saku web version plan

Plan for shipping a first-class web client for Saku: what it should do, how it is built, how it
authenticates and stores data, how it is hosted, and in what order it lands. Companion to
[`../backend-services-plan.md`](../backend-services-plan.md).

## 1. Decision

**Build the web client with Compose Multiplatform for Web (Kotlin/Wasm, `wasmJs`) reusing the
existing `shared` module, served as a static PWA by Caddy on the same origin as the API.**

- One UI, one design system, one set of derived domain rules (`settle`, `expanded`, budget spend,
  goal progress, net worth, `deltaLabel`) across Android, iOS, Desktop and Web.
- The web client is **online-first in v1**: durable offline SQLite on web is not ready yet (see §6).
  The app shell is installable/offline via a service worker; accepted writes and the delta cursor
  survive a reload via IndexedDB/OPFS JSON.
- No Node server in production: Caddy serves the built static bundle and reverse-proxies `/v1/*`
  and `/webhooks/*` to the Go services. Same origin means no CORS and `SameSite` cookies.
- Server stays dumb: derived figures, alerts and reports remain client-side.
- Single user, private VPS: not a public SaaS; registration is disabled after the first user and
  login is rate-limited at Caddy + the auth service.

Status today (Dec 2026): Compose Multiplatform Web is **Beta** (Beta since 1.9.0, through 1.12);
Android/iOS/Desktop are Stable. Kotlin/Wasm reached target maturity with broad QA; the Kotlin
Toolchain (repo wrapper v0.14.1) supports `wasm-js/app` modules since 0.12.

## 2. What the web version ships

Web parity baseline is the app's existing feature set, adapted to a browser:

| Feature | Priority | Notes |
|---|---|---|
| Home dashboard: net worth, pockets/sources, weekly move, upcoming | P1 | Wide layout adds net-worth history/sparkline and breakdown beside the hero |
| Funds: holdings, goals, funding progress, filters | P1 | Multi-column lanes + detail pane instead of modal sheets |
| Expenses ledger: calendar, list, stats, filters, search | P1 | Resizable split view, keyboard navigation, search |
| Budgets analytics and pocket caps | P1 | More chart room; print/export-friendly |
| Commitments: bills, subscriptions, bookings, settlement | P1 | In-app reminders computed from cached rows; optional Web Push nudges |
| Add record manual entry | P1 | Quick-add plus full forms |
| Add record OCR / document extraction | P2 | File upload and drag-drop (image/PDF) instead of camera |
| AI Plan chat (BYOK) | P2 | Session-only or WebCrypto-encrypted key; never sent to server |
| Saku inbox review queue + forwarding address | P1 | Copy/rotate address, review/dismiss drafts, file upload to inbox |
| Settings: profile, appearance/colorway, language, money, rates, notifications | P1 | Include session list/revoke and web density/window settings |
| Onboarding | P1 | Same wizard, keyboard-friendly |
| Sync: device pairing, delta sync, outbox, conflict reconcile | P1 | Browser auth/session differs; see §5 |
| CSV export of ledger | P1 | Browser Blob download |
| Responsive desktop-class layout: sidebar, wide ledger tables, multi-column dashboards, tablet breakpoints | P1 | A phone-shaped web app on desktop is a wasted target |
| Self-hosted static app + PWA install + offline app shell | P1 | Zero-install access; matches private-VPS single-user model |
| Web auth: passkey / e-mail-less single-user login or pairing code approved from a paired phone; HttpOnly session cookies + CSRF; session list & revoke | P1 | Needs new `auth` service endpoints |
| Offline data cache: IndexedDB/OPFS local store + outbox + same delta sync cursor | P1 | Online-first v1; full SQLite later (§6) |
| File upload & drag-drop to Inbox (statements, receipts, PDFs) | P1 | Web equivalent of camera/share sheet |
| Import wizard: CSV column mapper with preview/dedupe, OFX/QIF, statement PDF extraction | P2 | Largest onboarding unlock for existing data |
| Bulk editing: multi-select transactions, bulk pocket/category change, bulk delete, undo | P2 | High-value web workflow |
| Spreadsheet paste & copy: paste TSV/CSV rows into the ledger; copy rows/summaries | P2 | Clipboard API |
| Reports page: net-worth history, cashflow, category/pocket spend, goal progress; print-friendly views + CSV/PDF download | P2 | Browser print-to-PDF covers most reporting |
| Richer charts: interactive net-worth history, allocation donut, cashflow bars, hover detail, range selector | P2 | Wide canvas, data already synced |
| Rule engine (local): merchant match → auto-assign pocket/category, auto-file inbox items, recurring detection suggestions | P2 | Firefly/Actual pattern; rules stay client-side |
| Multi-tab consistency (BroadcastChannel + cursor reconcile) | P2 | Avoid two tabs fighting over the same local store |
| Browser extension / bookmarklet: quick capture of a receipt page or selected text → Saku inbox | P2 | Web-native capture path replacing the Android daemon |
| Web Push notifications (VAPID) for raw-event nudges; in-app due-bill reminders from cached data | P2 | Push payloads limited to raw events ("new inbox item", "sync available") |
| Read-only share link with expiry (optional) | P3 | Only if sharing a report is wanted; off by default |
| Full offline SQLite via OPFS-backed driver | Later | Behind the repository interface once a stable driver lands (§6) |
| Portfolio performance: cost basis, simple returns/IRR | P3 | Only if Saku leans into investment tracking |

### What stays mobile-only

These stay mobile-only; desktop/web explain their absence rather than fake them:

- Android notification listener daemon (a watched-app ingestor is web-native alternative capture,
  not a replacement).
- NFC tag scanning.
- Biometric/PIN device unlock — web gets its own auth gate (§5).
- Home-screen widgets.

## 3. Platform constraints

- **Browser storage**: quotas, no long-lived secret storage, no background process, no camera or
  daemon assumptions. Persist access via an HttpOnly refresh cookie; keep session cookies behind CSRF
  protection; pair/approve a browser from a trusted device.
- **Compose/Wasm**: Canvas-rendered Skia UI has no real DOM (weaker screen-reader support, no
  browser find-in-page, no SEO). Acceptable for a private finance tool; add Compose `semantics`
  labels and accept reduced a11y in v1.
- **Server stays dumb**: due-bill alerts, budget warnings and net-worth history stay client-side on
  every platform. Web Push from the server is limited to raw event nudges, not derived alerts —
  unless rule duplication in Go is revisited.
- **Shared large-screen layouts**: build once in `shared`, use on both Desktop (JVM) and Web (Wasm),
  rather than web-only screens.

## 4. Stack

| Layer | Choice | Notes |
|---|---|---|
| Language / target | Kotlin Multiplatform + Kotlin/Wasm (`wasmJs`), Kotlin 2.4.x via the pinned Kotlin Toolchain | Add `wasmJs` to `shared/module.yaml` platforms; new `webApp` module |
| Web app module | `webApp/` with `product: wasm-js/app`, depends on `//shared` + `$compose.ui` | `webApp/src/main.kt` is the entry point; `webApp/resources/index.html` customizes the shell (Toolchain template variables `{{kotlin.scripts}}` etc.) |
| UI | Existing `shared` Compose UI, `designsystem` colorway JSON, `composeResources` fonts/strings, `SakuNavigator` | Large-screen layouts shared with Desktop |
| State | Existing Compose state holders / lifecycle viewmodels | No new state framework needed |
| Networking | Ktor Client 3.x (`wasmJs` JS/fetch engine) + `kotlinx.serialization` + OpenAPI-generated DTOs from the Go services | Same-origin relative URLs (`/v1/...`), no CORS config |
| Auth (web) | HttpOnly + Secure + SameSite session cookie issued by `auth`; CSRF double-submit header; passkey or pairing code approved from a trusted device; session list & revoke | Different from mobile device Bearer tokens; add endpoints to the `auth` service |
| Local data (v1) | Online-first: in-memory state + delta cursor + last-snapshot cache in OPFS/Cache API; outbox in IndexedDB/OPFS serialized JSON | Avoids beta/alpha web SQL drivers in v1 |
| Local data (later) | Full offline SQLite once a durable driver is stable: OPFS-backed SQLite Wasm worker (`SQLDelight` upstream PR #6311 or `eygraber/sqldelight-androidx-driver-opfs` while alpha) behind a client repository interface | Keep the sync/data layer behind an interface so the web store can be swapped |
| Routing / deep links | `expect/actual` browser History API bridge from `SakuRoute` (URL paths like `/expenses`, `/funds`, `/settings`) | Compose has no built-in browser router; small JS interop file |
| Platform hooks | `src@wasmJs` actuals for `Clipboard` (`navigator.clipboard`), `Export` (Blob + download link), `Platform`; file picker via hidden `<input type=file>`; NFC no-op; notifications via Web Notifications/Web Push | Matches existing `expect/actual` pattern (`src@android`, `src@ios`, `src@jvm`) |
| AI BYOK | Web: session-only or WebCrypto-encrypted with a user passphrase; never sent to server | Decide before building AI settings for web |
| PWA | `manifest.json` + Workbox service worker precaching only the app shell (`.wasm`, `.mjs`, Skiko runtime, resources) with a startup update gate; data cache kept separate | `wasm-js/app` does not support `package`/direct npm deps yet → small post-build script in the web build pipeline |
| Hosting | Caddy serves `webApp` build output (immutable hashed assets cached long, `index.html` no-cache) and proxies `/v1/*`, `/webhooks/*` to Go services | Same-origin cookies; no separate static host |
| Browser support | Current evergreen Chrome/Edge/Firefox/Safari with WebAssembly GC | Old browsers unsupported; acceptable for private single-user app |
| Testing | Common Kotlin tests for domain (JVM at minimum); Playwright browser e2e against built bundle; manual browser checks for UI | Kotlin Toolchain does not support Wasm JS target tests yet |

### Module layout

```
mobile-frontend/
  shared/module.yaml        # platforms: [android, iosArm64, iosSimulatorArm64, jvm, wasmJs]
  shared/src@wasmJs/        # Clipboard, Export, Platform, file picker, history bridge, PWA bridge
  webApp/
    module.yaml             # product: wasm-js/app, depends: //shared, $compose.ui
    resources/index.html    # shell using {{kotlin.scripts}}; manifest + SW registration
    resources/manifest.json
    resources/service-worker.js   # generated/copied post-build (Workbox)
    src/main.kt             # Compose entry point
```

- Compose resources (colorways, fonts, strings) travel with `shared` automatically on `wasmJs`.
- `kotlin run -m webApp` starts a dev server and opens the browser (Toolchain >= 0.12).

## 5. Auth and session model for browsers

Browser storage cannot safely hold long-lived refresh tokens, so web does not reuse the mobile
"pair once, store device refresh token in keystore" model:

1. User opens the web app → passkey (WebAuthn) login, or enters a short pairing code / scans a QR
   generated on an already-paired mobile or desktop device, approved there.
2. `auth` issues a short-lived access JWT in memory (or just a server-side session cookie) plus a
   rotating refresh cookie: `HttpOnly; Secure; SameSite=Lax` (or `Strict`), path-scoped to `/v1/auth`.
3. Mutating API calls carry a CSRF token (double-submit or `X-CSRF-Token` from a readable cookie).
4. Session list and "revoke this browser" live in Settings; revoking kills refresh.

Same-origin hosting under one domain makes cookies work without CORS and keeps CSP tight.

## 6. Offline data: why not durable SQLDelight on web in v1

- SQLDelight's official web worker driver uses **sql.js, which is in-memory** — reloading the page
  loses the DB unless you serialize it yourself.
- Durable browser SQLite (OPFS VFS) is not stable yet: upstream SQLDelight OPFS worker PR #6311 is
  open; the community `sqldelight-androidx-driver-opfs` is alpha; multi-tab OPFS writes need
  busylock/busy-timeout handling.
- The Go backend already provides an idempotent push + cursor delta feed. A web client can hold the
  last-applied cursor and outbox in IndexedDB/OPFS JSON and refetch deltas on boot, which delivers
  "refreshing doesn't lose accepted writes" without a beta driver.
- Domain parity is unaffected: derived calculations still run in the shared KMP domain module.

Once a stable OPFS-backed SQLDelight/SQLite driver lands (or the community driver proves out), plug
it in behind the same repository interface for full offline parity with mobile/desktop.

## 7. Risks and mitigations

| Risk | Mitigation |
|---|---|
| Compose Multiplatform Web is Beta; rough edges in fonts, DOM interop, rendering | UI is simple Canvas widgets; verify keyboard/focus and text-input flows early in a spike; keep web-specific `expect/actual` small |
| Canvas/skia UI has no real DOM: weaker a11y, no browser find-in-page, no SEO | Private finance tool: SEO irrelevant; add Compose `semantics` labels; accept reduced a11y in v1 |
| First-load bundle includes Skiko Wasm runtime (several MB) | PWA precache + long-lived immutable asset caching; served from own VPS; fine on broadband |
| Toolchain `wasm-js/app` lacks npm deps + `package` command + Wasm JS tests | Keep `index.html`/manifest/SW as resources + small post-build script; rely on common tests + Playwright e2e |
| SQLDelight web durability immature | Online-first web v1 (§6) behind repository interface |
| `wasmJs` platform not yet in `shared/module.yaml` | First task of the web phase: add target, fix `expect/actual` actuals (`src@wasmJs`), compile `webApp` |

## 8. Rejected alternatives

| Option | Why not now |
|---|---|
| Separate TS/React SPA | Must re-create 73 Compose screens, design system, colorways, localization and port/compile all derived domain rules (`settle`, `expanded`, budget/goal/net worth) to TS — permanent drift risk and months of duplicated work. Only justified if web becomes a public, SEO-driven product or Compose Web blocks on a hard requirement. |
| Go-rendered server-side web (templates + HTMX) | Would move derived logic into Go (violates "server stays dumb") and loses offline-first; only reasonable as admin/read-only report page. |
| Kotlin/JS (Compose HTML) | Compose HTML is not the same UI toolkit; would be a second UI implementation. |
| Flutter web / other cross-platform | Abandons the existing KMP + Compose shared UI and domain investment. |

## 9. Explicitly not worth building (v1)

- Bank aggregation / open-banking connections (Plaid-style) — conflicts with the notification +
  email + manual-ingest model and adds per-country provider dependencies.
- Double-entry bookkeeping (Firefly III territory) — Saku's model is net worth + expense ledger,
  not general-ledger accounting.
- Household/partner collaboration — schema allows multi-user, but auth/UX/sharing is out of scope
  while the instance is single-user.
- Server-derived alerts/reports — duplicates domain rules in Go and breaks "server stays dumb".
- Mobile-only mechanics on web (notification daemon, NFC, biometrics, home-screen widgets).
- Brokerage trading, tax filing, payroll.

## 10. Build order

1. **Spike**: add `wasmJs` to `shared`, create `webApp` (`wasm-js/app`), render the existing Home
   screen in a browser via `./kotlin run -m webApp`, implement `src@wasmJs` actuals (Clipboard,
   Export, Platform) and the History-API bridge. Measure bundle size and input behaviour.
2. **Backend auth for browsers**: passkey / pairing-code login, cookie session + CSRF, session
   revoke endpoints in the `auth` service; Caddy same-origin serving of the web build.
3. **Networking + sync**: Ktor wasm client, OpenAPI DTOs, login flow, cursor pull + idempotent push
   with IndexedDB/OPFS outbox and snapshot cache (online-first).
4. **Parity screens**: Home, Funds, Expenses, Budgets, Commitments, Add record (file upload),
   Inbox review, Settings, Onboarding — using shared large-screen layouts with Desktop.
5. **PWA polish**: manifest, Workbox precache, startup update gate, install prompt; Web Push raw
   nudges + in-app due-bill reminders later.
6. **Power features**: reports/print/PDF, richer charts, local rule engine + recurring detection,
   browser extension quick-capture, multi-tab consistency, import wizard, bulk edit, spreadsheet
   paste.
7. **Later**: full offline SQLite (OPFS driver), read-only share links, portfolio performance.

## 11. Reference benchmarks

Market expectations behind the web feature set:

- **Quicken / Monarch / YNAB** (web-first cloud + mobile): dashboards, budgets, goals, reports,
  net-worth and investment tracking, cross-device sync.
- **Actual Budget** (local-first web + desktop + mobile PWA): offline local database, encrypted
  sync, envelope budgeting, rule-based import, reports, self-hostable.
- **Firefly III** (self-hosted web): import from any source (CSV), rule engine, budgets/categories/
  tags, multi-currency, reports, API.
- **Portfolio Performance** (desktop): CSV/PDF statement import, TTWROR/IRR, rebalancing, CSV/JSON
  export.
- **GnuCash / HomeBank** (desktop): local file database, scheduled transactions, reports,
  import/export, multi-currency.

Recurring themes that define a serious web edition: large-format analytics/reports, import/export
and backups, bulk/keyboard workflows, local data ownership/self-hosting, automation, and
cross-device sync without blocking on the network.

### Sources

- PCMag, *The Best Personal Finance and Budgeting Apps for 2026* — https://uk.pcmag.com/personal-finance/15448/the-best-personal-finance-services
- Firefly III features — https://www.firefly-iii.org/features/ and docs introduction — https://docs.firefly-iii.org/explanation/firefly-iii/about/introduction/
- Portfolio Performance manual: import — https://help.portfolio-performance.info/en/reference/file/import/ ; CSV import — https://help.portfolio-performance.info/en/reference/file/import/csv-import/ ; PDF import — https://help.portfolio-performance.info/en/reference/file/import/pdf-import/
- Portfolio Performance overview — https://www.portfolio-performance.info/en/
- Actual Budget documentation — https://actualbudget.org/docs/
- Monarch vs Quicken Simplifi/Classic (2026) — https://candor.money/monarch-vs-quicken
- TechRadar, *Best personal finance software of 2026* — https://www.techradar.com/best/best-personal-finance-software
- Saku repo: `mobile-frontend/README.md`, `shared/src/navigation/SakuNavigation.kt`, `desktopApp/src/main.kt`, `backend-services-plan.md`
