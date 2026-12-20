# Saku backend & sync plan

System design for the Saku server that runs on the VPS: system of record, offline-first sync,
ingestion (email inbox + Android notification daemon), and cached external pulls (FX rates, market
prices).

Decisions locked in:

- **Single user now, multi-user schema** — one person on a private VPS, but every row carries
  `user_id` and every request is scoped to an authenticated `Principal` from day one.
- **Offline-first + delta sync** — SQLDelight on device is UI truth; writes go through an outbox;
  the server exposes a cursor-based change feed.
- **First ingests** — email inbox forwarding, Android notification daemon push, FX + market prices.
  (Receipt OCR and proof uploads come later; the seams are kept in the schema/API.)
- **Shared KMP domain module** — the pure domain code (`CommitmentLedger.settle`, `expanded`,
  portfolio/ledger aggregates) runs on both the Ktor server and the clients from one source of truth.

---

## 1. What the backend owns

Today the app is pure domain + fixtures (`shared/src/domain/`) with no persistence and no network.

The VPS takes over three jobs:

1. **System of record + multi-device sync** across Android, iOS and Desktop.
2. **Ingestion** — forwarded statements/receipts (email), payment notification events (Android),
   later proof uploads.
3. **Scheduled external pulls** — FX rates and asset prices, fetched once centrally and cached so
   no device ever hits an upstream provider.

The AI planner stays **BYOK**: provider key lives in the device keystore and the device calls the
provider directly; the server never sees it. Proofs/OCR are a later phase.

---

## 2. Topology (single VPS)

```
                       ┌──────────────────────── VPS ─────────────────────────┐
  Android ─┐           │  Caddy (TLS, reverse proxy, rate limit, body cap)    │
  iOS ─────┼── HTTPS ──┤    ├─ Ktor API  (auth, sync, ingest, rates/prices)  │
  Desktop ─┘           │    ├─ Worker   (FX, prices, EOD snapshots, pushes)   │
                       │    ├─ Postgres (system of record + change_log)       │
                       │    └─ Object store (proofs; Garage/MinIO or disk)    │
                       │       (Redis optional/none for v1)                   │
                       └──────────────────────────────────────────────────────┘
  Inbound-email provider ──signed webhook──▶ POST /webhooks/inbound-email
  (MX for in.saku.app; port 25 is typically blocked on VPS)
  External providers ◀──worker pulls── ECB / OXR (FX), market data (prices)
```

- One lean box: Ktor app + worker can start as a single process with an embedded scheduler and be
  split later. Caddy does automatic TLS. Postgres is the only hard dependency; Redis can be skipped
  for v1 (pg-based jobs or an in-process scheduler cover a single user).
- Container layout: `docker compose` with `postgres`, `app`, `caddy`, optional `garage`, plus a
  nightly off-box `pg_dump` + object-store snapshot (this is financial data — backups are not
  optional).

---

## 3. Data model

All money is `Int` cents (existing convention), dates are civil days, timestamps UTC. Every user
table has `user_id`, `id` (client-generated, opaque string), `created_at`, `updated_at`,
`deleted_at` (soft delete → tombstone).

| Table | Domain shape | Notes |
|---|---|---|
| `assets` | `Asset` | `amount_cents` signed (credit card negative). `delta_label` is **not** stored — it is derived from price history. |
| `goals` + `goal_funding` | `Goal` + `GoalFunding` | funding rows are small; child table keeps sums queryable. |
| `transactions` | `Transaction` | currency ISO code per row; `date`/`time` as entered. |
| `commitments` | `Commitment` | status stored as open/paid/cancelled + paying `transaction_id`; **occurrence expansion is never stored** (derived from rule + today). |
| `proofs` | `Proof` | metadata + object key; file bytes live in object store. |
| `budgets` | `PocketBudget` config | only caps per pocket/month + `rollover` flag; spent is derived from the ledger. |
| `preferences` | `SakuPreferences` | one document row per user, versioned. Includes timezone, currency, inbox address ref, watched apps, rate source, notification toggles. |
| `inbox_items` | ingest output | raw email/notification arrival, parsed draft, status (pending/filed/dismissed). |
| `devices` | — | device id, name, last seen, refresh token hash, revocation. |
| `net_worth_snapshots` | `NetWorthPoint` history | **server-derived** end-of-day row per user/day; read-only to clients. |
| `change_log` | — | per-user monotonic `seq` + entity + entity_id + op; the sync cursor source. |
| `fx_rates` | — | global, keyed `(source, base, quote, as_of_date)`; immutable history. |
| `price_quotes` | — | global, keyed `(source, symbol, as_of_date/at)`; historical closes immutable. |

### 3.1 Delta sync

The one mechanical piece that makes offline-first work:

- Every mutation (client push or server ingest) writes a row to `change_log` **in the same
  transaction**, carrying a per-user monotonic `seq` (`bigserial` or per-user counter).
- **Pull** — `GET /v1/sync?since=<seq>&limit=500` returns `{cursor, hasMore, changed:{entity:
  [rows]}, deleted:{entity:[ids]}}`. Changed entities are returned in their current state; deletes
  as tombstones. A client whose cursor is older than the retained log gets `410 Gone` and does a
  full snapshot sync.
- **Push** — `POST /v1/sync/push` carries a batch of `{mutationId, entity, op, payload}`. Each
  `mutationId` (UUID) is unique per user; a retried push is idempotent and returns the prior
  result. Applied in one transaction; the response carries per-mutation status and the new cursor.
- **Conflicts** — single user, multi-device, so last-write-wins per entity using server-side apply
  order (server-assigned `seq`). Ledger and commitments are append-mostly, so real conflicts are
  rare; the server returns the winning row on any conflict so the client reconciles.
- **Derived reads stay derived** — recurring commitment expansion (`expanded`), settlement matching
  (`settle`), budget spent, goal progress, net worth are computed from raw synced rows by the shared
  domain module, on whichever side needs them. Nothing derived is stored as mutable truth (except
  EOD net-worth points, which are a cheap append-only time series the server can own).

### 3.2 Client local schema (SQLDelight)

Mirrors the server's user tables, plus:

- `sync_cursor` — last applied `seq` (per user; one user today).
- `outbox` — `mutation_id`, entity, op, payload, attempts, created_at. Writes go here first
  (optimistic UI), the sync loop drains it.
- Every write path in the UI writes locally + enqueues an outbox row; reads always hit local DB.
  No screen blocks on the network.

---

## 4. Caching & data-pulling mechanisms

### 4.1 Pull vs push split

| Flow | Direction | Trigger | Mechanism |
|---|---|---|---|
| User data mutations | device → server | user action | outbox batch → `POST /v1/sync/push` (idempotent) |
| User data changes | server → device | app foreground / after push / periodic | cursor delta `GET /v1/sync?since=` |
| Android notifications | device → server | notification posted | batched `POST /v1/ingest/notifications` |
| Inbound email | provider → server | email arrives | signed webhook `POST /webhooks/inbound-email` |
| FX rates | provider → server | schedule (ECB ~16:00 CET / OXR hourly) | worker fetch → Postgres → device pulls |
| Market prices | provider → server | schedule (daily close; optional intraday) | worker fetch → Postgres → device pulls |
| Net worth history | server → device | EOD job | appended to snapshots, pulled via sync |

The principle: **every external fact is fetched once by the VPS on its schedule and shared from
there**; devices only pull from the VPS. No device calls ECB, OXR or a market-data API.

### 4.2 Cache tiers

| Tier | Holds | Invalidation |
|---|---|---|
| Device SQLDelight | all user data + cursor + outbox | delta pull / local write |
| Device in-memory | Compose state derived from DB | recompute on DB change |
| Server Postgres | system of record + change log | — |
| Server hot cache | latest FX/prices, computed views | version-keyed or short TTL |
| HTTP layer | `/rates`, `/prices`, proof files, colorway JSON | `ETag`/`If-None-Match` → 304; long `max-age` for immutable historical data, short TTL for "today" |
| Upstream | ECB/OXR/market provider | fetched once per schedule, shared across devices (and future users) |

### 4.3 External pulls (server worker)

**FX rates** — if source = ECB, cron right after the ~16:00 CET publish (retry hourly until it
lands) and backfill 90 days on first boot; if source = OpenExchangeRates, hourly. Store immutable
`(source, base, quote, as_of_date)` rows. Endpoint:
`GET /v1/rates?base=USD&date=YYYY-MM-DD` → historical dates get `Cache-Control: public,
max-age=86400` + strong `ETag`; today gets ~1h TTL. Only the supported set (USD/IDR/EUR) is
fetched — a handful of pairs. Client keeps a local rates table so conversion works offline.

**Market prices** — a `PriceSource` interface keeps the provider swappable. Cadence by asset kind:

- `Equity` / `Fund` — daily close after market close; optional intraday (≈15 min) only for symbols
  actually held while the market is open.
- `Metal` — daily (or 15 min if the provider is cheap).
- `Property` / `Vehicle` — no feed; manual valuation history.
- `Debit` / `Credit` / `EWallet` — balances come from statements/notifications, not a price feed.

The worker builds the union of held symbols from holdings (honouring `autoRefreshAssets`),
batches provider calls, writes `price_quotes`. Historical closes are immutable → cached forever on
device and HTTP layer; today's quote gets a 15-min TTL. `Asset.deltaLabel` ("+8.6% 30d") is
computed on read from this series rather than stored.

**Server-derived jobs** — end-of-day net-worth snapshot per user (prices + holdings at their day),
and later due-bill / budget alerts via FCM/APNs. A data-silent push nudge after ingest ("new rows,
pull now") is Phase 2; v1 syncs on foreground + periodic timer and that is enough for a personal
ledger.

### 4.4 Inbound ingestion

**Android notification daemon**

- Device-side parser (the shared KMP module can hold the per-package parse rules) turns a posted
  bank/e-wallet notification into a draft `Transaction` with `source=notification`, plus posts the
  raw event to `POST /v1/ingest/notifications` in batches.
- Dedupe key: `sha256(packageName + title + text + postedAtBucket)` (or the notification key) with
  a unique index per user; the same notification delivered twice, or a retried batch, never
  double-books.
- Batching: coalesce for a few seconds / until network is available, cap batch size, retry with the
  same idempotency keys. `autoFileStatements` / watched-app consent decide whether an event files a
  transaction directly or waits in `inbox_items` for review.

**Email inbox forwarding**

- ⚠️ Most VPS providers block inbound port 25, so don't run your own MX. Point the MX for
  `in.saku.app` at an inbound-email provider (Cloudflare Email Routing → Email Worker, or
  SendGrid/Mailgun Inbound Parse) that POSTs a signed payload to `POST /webhooks/inbound-email`.
- Verify the provider signature; dedupe by `Message-ID` (+ provider id) — providers retry.
- Address table: `inbox_addresses(address, user_id, active, created_at)`. Mint server-side (or
  accept the client's `saku-<hex>@in.saku.app` and register it) — bump the random suffix from 8 hex
  to 16 hex (64 bits) now that the address is a route credential. Rotating the inbox = revoking the
  old row; mail to a revoked address is dropped (it must stop routing — that is why regenerate
  exists).
- Store the raw message reference + create an `inbox_items` row; the parser registry tries to
  extract a draft transaction / proof metadata; auto-file if `autoFileStatements`, otherwise the
  item lands in the review queue the app already models as "Saku inbox".

**Proofs / OCR (later)** — `POST /v1/proofs/presign` returns a presigned PUT to object storage;
`POST /v1/proofs` registers metadata; object keys are immutable and served with long-lived
`ETag`/immutable URLs. OCR drafts a transaction from the uploaded image.

---

## 5. API surface (v1 sketch)

```
POST /v1/auth/device            pair a device with the one-time bootstrap token
POST /v1/auth/refresh           rotate access/refresh token

GET  /v1/sync?since=<seq>       cursor delta (changed rows + tombstones + cursor)
POST /v1/sync/push              idempotent mutation batch
POST /v1/sync/full              full snapshot (or first sync without a cursor)

GET  /v1/rates?base=&date=      cached FX (ETag / max-age)
GET  /v1/prices?symbols=&since= cached quotes (ETag / max-age)

POST /v1/ingest/notifications   batched parsed notification events
POST /webhooks/inbound-email    provider-signed inbound mail
POST /v1/inbox/address/rotate   mint a new forwarding address, revoke the old one

# phase 2
POST /v1/proofs/presign
POST /v1/proofs
POST /v1/ocr
```

All `/v1/*` requests: `Authorization: Bearer <access token>`, TLS only, scoped to the
authenticated `user_id`. Single-user bootstrap: the deploy prints/sets one pairing token in the
server env; the first device exchanges it for its own device credentials, so revoking a lost
device doesn't break the others.

---

## 6. Shared KMP module layout

The current `shared` module carries Compose UI, so the server should not depend on it whole.
Slice out the pure part:

- **`:core:domain`** — pure Kotlin/KMP (no Compose): `domain/*.kt` today (`Portfolio`,
  `Transaction`, `Commitment`, `Budget`, `NetWorth`, `Money`, `Period`, `Proof`, `Inbox`,
  `NotificationDaemon`, …) including the derived rules (`settle`, `expanded`, aggregates).
- **`:core:wire`** — `kotlinx.serialization` DTOs + mappers to/from domain models, shared by
  server and clients so the wire contract can't drift.
- **`:shared`** (existing) depends on `:core:domain`; **`:backend`** (new Ktor module) depends on
  `:core:domain` + `:core:wire`.

Server stack: Ktor (CIO engine), Postgres via Exposed (or plain SQL) with Flyway migrations,
kotlinx.serialization, in-process scheduler for the worker. Tests: pure domain tests stay where
they are; sync endpoint tests against a throwaway Postgres.

One rule worth stating: the server validates and stores; it does **not** reimplement settlement,
recurrence or rollup logic. If a derived figure is needed server-side (e.g. EOD net worth), it
calls the shared module's functions.

---

## 7. Security & operations

- TLS via Caddy (automatic certs), HSTS; JSON body caps; per-device rate limits on ingest/auth.
- Every repository/query takes `user_id` from the authenticated principal; add isolation tests even
  with one user so the multi-user promise stays honest.
- BYOK AI keys never touch the server. PIN/biometric stay device-local (existing `AppPin` →
  salted hash in platform keystore later).
- Secrets in env/secret file, never in the repo; webhook signature verification; inbox address =
  credential, rotate on leak.
- Backups: nightly `pg_dump` + object-store snapshot shipped off-box. Restore test is part of
  deploy acceptance.
- Timezone: store the user's timezone in preferences; "today" for recurring expansion / settlement
  is the user's local date (device computes offline; server uses the same tz for its jobs).

---

## 8. Build order

1. **Sync spine** — extract `:core:domain` + add `:core:wire`; Postgres schema + Flyway; Ktor
   skeleton + device auth; `sync/push`, `sync`, `sync/full`; client SQLDelight + outbox + cursor.
   Deliverable: two clients stay consistent through an offline edit.
2. **External pulls** — worker + `fx_rates` / `price_quotes` + `/rates` + `/prices` + client local
   rate/price cache + derived `deltaLabel` and net-worth points.
3. **Notification daemon ingest** — Android listener → shared parser → batched idempotent POST →
   `inbox_items` / auto-file.
4. **Email inbox** — provider + MX for `in.saku.app`, signed webhook, address table + rotation,
   parser registry, review queue.
5. **Later** — EOD snapshot + alert pushes, proof presign/upload, OCR, and (if ever wanted)
   opening the instance to more users (the schema and auth already allow it).

## 9. Open points to revisit during build

- Market-data provider choice (free/cheap source with gold + IDX + US symbols) — behind the
  `PriceSource` interface.
- Whether notification parse rules live on device only or also server-side as a second pass; start
  device-side (it has package + notification text and the shared module).
- Intraday price cadence: probably unnecessary for a daily-close app; pick daily first.
- Whether `sync` should also push a lightweight change notification (FCM/APNs data message) in v1
  or stay foreground/periodic — only matters for multi-device immediacy.
