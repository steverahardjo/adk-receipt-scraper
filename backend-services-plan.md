# Saku backend microservices plan (Go)

Service decomposition for the Saku server. This supersedes [`backend-plan.md`](./backend-plan.md) where
they conflict; the older doc stays the reference for domain rules, sync semantics and API intent.

Decisions locked in for this plan:

- **Go 1.26 + huma v2** (already scaffolded in `backend/go.mod`) — the Ktor/KMP-server plan is off.
- **True microservices** — one container per service, each owning its own database/schema, talking over
  internal gRPC + NATS JetStream events.
- **Server stays dumb** — services validate shape, store raw rows per user and emit changes. Derived
  values (`settle`, `expanded`, budget spent, goal progress, net worth, `deltaLabel`) stay computed on
  device from synced rows by the shared KMP module.
- **Offline-first delta sync kept** — SQLDelight on device is UI truth, writes go through an outbox,
  server exposes a cursor-based change feed.
- **Single user now, multi-user schema** — every row carries `user_id`; every request is scoped to an
  authenticated `Principal` from day one.

---

## 1. What changes vs. the monolith plan

| Monolith plan | Microservices plan |
|---|---|
| Ktor + shared KMP `:core:domain`/`:core:wire` | Go services; OpenAPI is the client wire contract; Kotlin DTOs are generated from / verified against it |
| Server calls shared domain functions for derived values | Server never computes derived values; KMP shared module is device-only |
| One process: API + embedded worker | One container per service; `scheduler` triggers jobs over NATS |
| One Postgres schema | One Postgres instance, one database + role per service |
| `change_log` written in the same tx as the mutation | Owning service writes an **outbox** row in the same tx; relay → NATS → `sync` assigns `seq` and appends `change_log` |
| `net_worth_snapshots` EOD job | Dropped/deferred — server can't derive net worth without duplicating domain rules |
| Server-side due-bill / budget alerts (Phase 2) | Client-derived local notifications; server `notifier` only sends raw-event nudges |

Two rules that make the split safe:

1. **Services never import each other's `internal/<service>` packages** — only `internal/platform` and
   generated contract packages. Enforced by a CI import check.
2. **No cross-database joins or foreign keys.** Cross-service IDs are opaque strings; dangling
   references are tolerated and reconciled on device (client already treats missing refs gracefully).

---

## 2. Service catalog

### 2.1 Domain services

| Service | Responsibility | Owns (DB) | Public routes (via gateway) | Phase |
|---|---|---|---|---|
| `auth` | Device pairing, access/refresh tokens, device revocation, JWKS | `devices`, `refresh_tokens`, `pairing_tokens` | `POST /v1/auth/device`, `POST /v1/auth/refresh`, `GET /v1/auth/devices`, `DELETE /v1/auth/devices/{id}`, `GET /v1/auth/.well-known/jwks.json` | 0 |
| `sync` | Delta pull/push/full snapshot, per-user `seq`, change feed retention | `change_log`, `sync_retention` | `GET /v1/sync?since=`, `POST /v1/sync/push`, `POST /v1/sync/full` | 1 |
| `preferences` | One preferences document per user (tz, currency, rate source, toggles, watched apps) | `preferences` | none (only via sync) | 1 |
| `portfolio` | Assets/pockets/sources, manual valuations history | `assets`, `asset_valuations` | none (only via sync) | 1 |
| `ledger` | Transactions/expenses (the ledger) | `transactions` | none (only via sync; internal apply used by ingest) | 1 |
| `commitments` | Bills/bookings, status + paying transaction ref | `commitments` | none (only via sync) | 1 |
| `budgets` | Per-pocket/month caps + rollover flag (spent is derived on device) | `budgets` | none (only via sync) | 1 |
| `goals` | Goals + funding rows | `goals`, `goal_funding` | none (only via sync) | 1 |
| `marketdata` | FX + quote pullers and cached read API | `fx_rates`, `price_quotes` | `GET /v1/rates`, `GET /v1/prices` | 2 |
| `ingest` | Notification batches, inbound email webhook, parsers, inbox items, forwarding addresses | `inbox_items`, `inbox_addresses`, `notification_events`, `inbound_messages` | `POST /v1/ingest/notifications`, `POST /webhooks/inbound-email`, `GET/POST /v1/inbox/address/rotate` | 3 |
| `scheduler` | Cron ticks that publish job events; no state of its own | — | none | 2 |
| `proofs` | Presigned uploads, proof metadata, OCR job | `proofs`, object store keys | `POST /v1/proofs/presign`, `POST /v1/proofs`, `POST /v1/ocr` | 4 |
| `notifier` | Device push tokens, data-silent nudges on new ingest/change events | `push_tokens` | `POST /v1/push/register` | 4 |

Explicitly **not** services:

- **AI planner** — stays BYOK on device; the server never sees provider keys.
- **Analytics / search / net-worth** — all derived on device from synced rows.
- **Outbox relay** — a shared Go library (`internal/platform/outbox`) run inside every writer service, not
  a separate deployment.

### 2.2 Infrastructure containers

| Container | Purpose |
|---|---|
| `caddy` (gateway) | TLS, path-based routing, body caps, coarse IP rate limit. No business logic and no auth. |
| `postgres` | One instance; one database + least-privilege role per service (see §3). |
| `nats` | JetStream: `CHANGES` stream (`saku.changes.>`) and `JOBS` stream (`saku.jobs.>`). |
| `garage` or `minio` | Object store for proofs (Phase 4). |

---

## 3. Data ownership & conventions

Every write-capable service has, alongside its domain tables:

- `applied_mutations (user_id, mutation_id, result jsonb, created_at)` — unique on `(user_id, mutation_id)`.
  Makes sync retries and ingest retries idempotent: a replay returns the stored result and emits **no**
  second event.
- `outbox (id bigserial, event_id uuid, subject text, payload jsonb, published_at timestamptz null)` —
  written in the **same transaction** as the state change; the in-process relay publishes to NATS and
  marks the row sent (at-least-once).

Row conventions (unchanged from the monolith plan): money as `Int` cents, dates as civil days,
timestamps UTC, every table has `user_id`, client-generated opaque `id`, `created_at`, `updated_at`,
`deleted_at` (soft delete → tombstone).

DB layout: `saku_auth`, `saku_sync`, `saku_preferences`, `saku_portfolio`, `saku_ledger`,
`saku_commitments`, `saku_budgets`, `saku_goals`, `saku_marketdata`, `saku_ingest`, `saku_proofs`,
`saku_notifier` — each with a role that can only touch its own database. Connection string is injected
as `DATABASE_URL` per container.

Entity → owning service registry (lives in `sync` config):

| Entity | Owner |
|---|---|
| `preferences` | `preferences` |
| `assets`, `asset_valuations` | `portfolio` |
| `transactions` | `ledger` |
| `commitments` | `commitments` |
| `budgets` | `budgets` |
| `goals`, `goal_funding` | `goals` |
| `inbox_items`, `inbox_addresses` | `ingest` |
| `proofs` | `proofs` (Phase 4) |

`inbox_items` / `inbox_addresses` are server-originated but client-visible: they flow through the same
change feed, and the client may push status updates (e.g. mark filed/dismissed) back through `sync` to
`ingest`. `fx_rates` and `price_quotes` are **not** synced entities — devices pull them from `/v1/rates`
and `/v1/prices` and cache locally.

---

## 4. Topology

```
                         ┌──────────────────────── VPS ─────────────────────────┐
  Android ─┐             │  caddy :80/:443 (TLS, routing, body cap, rate limit)  │
  iOS ─────┼── HTTPS ───▶│    ├─ /v1/auth/*        → auth                        │
  Desktop ─┘             │    ├─ /v1/sync/*        → sync                        │
                         │    ├─ /v1/rates|prices  → marketdata                  │
                         │    ├─ /v1/ingest/*, /webhooks/*, /v1/inbox/* → ingest │
                         │    ├─ /v1/proofs/*, /v1/ocr → proofs                  │
                         │    └─ /v1/push/*        → notifier                    │
                         │                                                       │
                         │  internal docker network (not published):             │
                         │    auth      sync ──gRPC──▶ preferences/portfolio/    │
                         │    ledger commitments budgets goals ingest(update)    │
                         │    marketdata   scheduler   proofs   notifier         │
                         │      │  │          │                                   │
                         │      ▼  ▼          ▼ publish jobs                      │
                         │    NATS JetStream  ◀── outbox relays (every writer)   │
                         │      ▲                                                │
                         │      └── sync consumes saku.changes.> → change_log    │
                         │                                                       │
                         │  postgres: one database + role per service            │
                         │  garage/minio: proof objects (Phase 4)                │
                         └───────────────────────────────────────────────────────┘
  Inbound-email provider ──signed webhook──▶ /webhooks/inbound-email (ingest)
  External providers ◀──marketdata/scheduler pull── ECB/OXR, market data
```

There are **no synchronous service-to-service chains** except `sync → owning service` (and `ingest →
ledger` for auto-filing). Everything else propagates asynchronously through NATS.

---

## 5. Request flows

### 5.1 Auth

- `POST /v1/auth/device` exchanges the one-time bootstrap pairing token (server env) for a device
  credential: `{device_id, refresh_token}` + short-lived access JWT. Refresh tokens are opaque, hashed at
  rest, rotated on use with reuse detection.
- Access tokens are EdDSA JWTs (`user_id`, `device_id`, ~15 min). Every service verifies locally against
  `auth`'s JWKS (cached public key, refreshed every few minutes) — no per-request call to `auth`.
- Revoking a device blocks its refresh; existing access tokens die within one TTL.

### 5.2 Push (`POST /v1/sync/push`)

1. Client sends a batch of `{mutationId (UUID), entity, op, payload}`.
2. `sync` validates the JWT, groups mutations by owning service from the entity registry, and calls each
   service's internal gRPC `Apply`.
3. Owning service, in **one transaction**: checks `applied_mutations` (duplicate → return stored result,
   no event), validates shape, applies LWW upsert/soft-delete, writes `outbox` event, stores the result
   in `applied_mutations`, commits.
4. `sync` returns `{results: [{mutationId, status: applied|duplicate|conflict|rejected, entity, id,
   error?}], cursor}`. `cursor` is the last assigned `seq` at response time.
5. The outbox relay publishes the event; `sync` consumes it, assigns the next `seq` and appends to
   `change_log` (see §5.5). The client's next delta pull sees the row and advances its cursor.

Mutations are atomic **per owning service**, not across the whole batch: a batch touching two entities
can partially apply, and the per-mutation status tells the client exactly what happened. This is the
price of true microservices; the client outbox already tracks per-mutation state.

If the client wants confirmation before dropping an outbox row, `sync` can optionally wait up to ~2 s for
the matching events to land in `change_log` and return the advanced cursor; default is immediate return.

### 5.3 Delta pull (`GET /v1/sync?since=<seq>&limit=500`)

- Returns `{cursor, hasMore, changed: {entity: [rows]}, deleted: {entity: [ids]}}` from `change_log`,
  ordered by `seq`.
- If `since` is older than the retained log, returns `410 Gone`; the client does a full snapshot sync.

### 5.4 Full snapshot (`POST /v1/sync/full`)

- `sync` captures the current `cursor` first, then calls each owning service's gRPC `Export` and
  assembles `{cursor, entities: {entity: [rows]}}` from all rows (soft-deleted rows excluded).
- The client replaces all local tables wholesale and stores the cursor, then calls delta pull to catch
  anything that arrived during the fan-out. No tombstones are needed for deletes at or before the
  snapshot cursor because the snapshot is a full replace.

### 5.5 Outbox → NATS → change_log

- Event envelope (JSON):

  ```json
  {
    "event_id": "uuid",
    "service": "ledger",
    "user_id": "u_…",
    "entity": "transactions",
    "entity_id": "tx_…",
    "op": "upsert",
    "row": { …full row snapshot, omitted for deletes… },
    "mutation_id": "uuid-or-null",
    "occurred_at": "2025-01-01T00:00:00Z"
  }
  ```
- Subjects: `saku.changes.<service>` (single user today). `CHANGES` stream keeps events ~7 days; `sync`
  is the only durable consumer and is the system of record for the feed.
- `sync` assigns `seq` from a global `bigserial` in `change_log` and inserts inside one transaction.
  Seqs are globally monotonic but sparse per user — that is fine for a cursor, and avoids a per-user
  counter row.
- At-least-once delivery: dedupe at `sync` on unique `(service, event_id)` (replayed events are skipped,
  no new `seq`).
- Ordering: the `sync` consumer processes events sequentially (single durable consumer), so `seq` order
  equals processing order. Per-entity LWW is decided in the owning service at apply time, before events
  are emitted, so the feed never carries two competing versions of the same entity out of order.

### 5.6 Push contract vs. events

- LWW conflicts: the owning service applies by server apply order and returns the **winning row** in the
  conflict result so the client reconciles immediately; the corresponding event carries that same row.
- Deletes: soft delete + `op:"delete"` event; `change_log` stores `(entity, entity_id, op)` with no row
  payload for deletes; pull returns them under `deleted`.

### 5.7 Ingest → auto-file

1. Android daemon batches events to `POST /v1/ingest/notifications`; email provider posts a signed
   payload to `POST /webhooks/inbound-email`.
2. `ingest` verifies the JWT (notifications) or provider signature (email), dedupes by
   `sha256(packageName + title + text + postedAtBucket)` or `(provider, message_id)` into
   `notification_events` / `inbound_messages`.
3. Parser registry extracts a draft transaction / proof metadata. If the user's
   `autoFileStatements` preference (read from `preferences`' internal API, cached briefly) is on, `ingest`
   calls `ledger`'s `Apply` with a deterministic `mutation_id` derived from the dedupe key — ledger's
   `applied_mutations` makes replay harmless and its outbox event flows into the change feed. Otherwise
   an `inbox_items` row is created for review (also emitted as an event so devices see it).
4. Inbox address rotation is local to `ingest`: mint a new `saku-<16 hex>@in.saku.app` row, revoke the old
   one (mail to a revoked address is dropped). The address is a route credential — no user auth on that
   path, which is why the suffix is 64 bits.

### 5.8 Market data

- `scheduler` publishes job ticks: `saku.jobs.marketdata.fx` (after the ECB publish, hourly retry) and
  `saku.jobs.marketdata.prices` (daily close; optional 15-min intraday later), plus
  `saku.jobs.sync.prune` for change-log retention.
- `marketdata` consumes jobs, builds the symbol union from... nothing it owns — holdings live in
  `portfolio`, so the job tick carries the held-symbol list fetched from `portfolio`'s internal read API,
  or `marketdata` reads `portfolio`'s exported holdings; provider calls are batched and rows written
  immutable to `fx_rates` / `price_quotes`.
- Reads: `GET /v1/rates?base=&date=` and `GET /v1/prices?symbols=&since=` return cached rows with strong
  `ETag`/`If-None-Match`; historical dates immutable (`max-age=86400`+), today short TTL (~1 h / 15 min).
- `PriceSource` / `FxSource` are Go interfaces inside `marketdata` so the provider stays swappable.

---

## 6. Contracts

- **Client wire contract**: each service generates its OpenAPI 3 spec from huma handlers; CI merges them
  into `backend/api/openapi/saku.v1.yaml`. Since there is no shared KMP wire module anymore, the Kotlin
  client either generates DTOs from this spec (openapi-generator) or keeps hand-written DTOs checked by a
  contract test against the spec. Pick one before Phase 1; the spec is committed and diffed in review.
- **Internal service contract**: one generic proto implemented by every record service
  (`api/proto/record/v1/record.proto`):

  ```proto
  service RecordService {
    rpc Apply(ApplyRequest) returns (ApplyResult);          // idempotent by mutation_id
    rpc Export(ExportRequest) returns (stream Record);      // full snapshot rows for sync/full
    rpc Get(GetRequest) returns (Record);                   // internal reads (e.g. ingest → preferences)
  }
  message ApplyRequest  { string user_id = 1; string mutation_id = 2; string entity = 3;
                          string entity_id = 4; string op = 5; bytes payload_json = 6; }
  message ApplyResult   { Status status = 1; bytes row_json = 2; string error = 3; }
  message Record        { string entity = 1; string id = 2; bytes row_json = 3; }
  ```

  gRPC runs over the internal docker network; v1 authenticates with a shared internal header/token, mTLS
  can be added later without changing the contract.
- **Events**: envelope documented in `api/events/` with a versioned JSON schema; services publish, only
  `sync` (and Phase 4 `notifier`) consume.
- **Jobs**: `saku.jobs.<service>.<job>` NATS messages; payload is small JSON.

---

## 7. Repo layout & build

Matches the existing scaffold:

```
backend/
  cmd/<svc>/main.go          # one small main per service (auth, sync, portfolio, …)
  internal/platform/         # shared Go library: config, zap logging, pgx pool,
                             #   migrations, huma server, JWT/JWKS middleware,
                             #   outbox relay, NATS client, idempotency, /healthz
  internal/<svc>/            # domain repo, handlers, RecordService gRPC impl
  api/proto/record/v1/       # internal contract
  api/openapi/               # generated + merged public spec (committed)
  api/events/                # event envelope schema
  migrations/<svc>/          # 0001_init.sql … owned per service
  deployments/               # docker-compose.yml, Caddyfile, postgres/init
  tests/                     # cross-service integration, tenant isolation, contract, e2e
```

- One multi-stage `Dockerfile`, `SERVICE=<svc>` build arg → one image per service in compose. No code
  sharing beyond `platform` and generated contracts; CI enforces no cross-service `internal` imports and
  no cross-database access.
- Each service runs its own migrations at start (advisory lock) or via a `--migrate` flag used by an
  init step in compose; goose or golang-migrate.
- Compose services: `postgres`, `nats`, `caddy`, one per backend service, plus `garage` (Phase 4).
  Only `caddy` publishes ports; everything else sits on the internal network.
- Backups: nightly `pg_dump` of every service DB + object-store snapshot shipped off-box; restore test is
  part of deploy acceptance (financial data).
- Health/metrics: every service exposes `/healthz`, `/readyz` and `/metrics` (internal only); structured
  zap JSON logs to stdout with request IDs. Prometheus optional later — not a v1 dependency.

---

## 8. Security

- TLS only at Caddy; HSTS; JSON body caps; coarse IP rate limit at Caddy, per-device token-bucket rate
  limits inside `auth`/`sync`/`ingest` keyed on `device_id`.
- Every query takes `user_id` from the authenticated principal; isolation tests per service even with one
  user so the multi-user promise stays honest.
- `BYOK` AI keys and PIN/biometric stay device-local, never sent to any service.
- Webhook signature verification in `ingest`; inbox address = credential, rotate on leak.
- Secrets via env/secret files, never in the repo. Bootstrap pairing token comes from server env and is
  single-use.
- Services never publish ports to the host; per-service Postgres roles prevent lateral reads even if a
  service is compromised.

---

## 9. Build order

0. **Platform skeleton** — layout, `internal/platform` (config, pgx, migrations, huma server, auth
   middleware, outbox relay, NATS), compose with postgres/nats/caddy, `auth` service, gateway routing, CI
   (unit, import check, OpenAPI diff). Deliverable: pair a device, get a JWT, another service verifies it
   via JWKS.
1. **Sync spine + core record services** — `preferences`, `portfolio`, `ledger`, `commitments`, `budgets`,
   `goals` (Apply/Export/Get + outbox + DBs), `sync` (push/pull/full, `change_log`, retention + 410),
   client SQLDelight + outbox + cursor wiring. Deliverable: two clients stay consistent through an offline
   edit across all core entities.
2. **Market data** — `scheduler` + `marketdata` (FX/prices pullers, backfill, ETag/TTL), client local
   rate/price cache, derived `deltaLabel`.
3. **Ingest** — Android notification daemon → shared parser → batched idempotent POST; email provider
   webhook + `in.saku.app` routing; address table + rotation; parser registry; auto-file or review queue.
   Deliverable: a notification or forwarded email becomes a draft transaction / inbox item on all devices.
4. **Later (Phase 4)** — `proofs` (presign, metadata, OCR) and `notifier` (push tokens, data-silent
   nudges on new ingest/change events). Opening the instance to more users needs no schema change.

---

## 10. Risks & open questions

- **Container count vs. a single-user VPS.** ~13 tiny Go binaries (~20 MB RSS each) + Postgres + NATS fit
  a 2 GB box, but ops surface is real. Mitigation: the record services share one contract and one image
  pattern, so they can be co-located into one binary later without changing `sync`'s gRPC calls or the
  event feed — the split stays deploy-level, not code-level.
- **Push → change-feed window.** A push can be `applied` before its event gets a `seq`. The client keeps
  the outbox row until the delta pull shows the row (or uses the optional short ack-wait). Decide whether
  v1 needs the ack-wait.
- **Non-atomic batch across services.** Per-mutation statuses are mandatory; the client must not assume a
  push batch all-or-nothing.
- **No server-derived logic.** No EOD net-worth snapshots and no server-side due-bill/budget alerts unless
  rules are duplicated in Go (rejected for now). Alerts stay on-device; `notifier` only sends raw-event
  nudges.
- **OpenAPI ↔ Kotlin client drift.** Choose codegen (openapi-generator) vs. hand-written DTOs + spec
  contract test before Phase 1.
- **Market-data provider** still open (free/cheap source covering gold, IDX, US symbols) — hidden behind
  `PriceSource`.
- **Change-log retention window** (e.g. 30 days or N events) and a cap on snapshot size need concrete
  numbers during Phase 1.
- **One Postgres instance vs. per-service instances** — plan picks one instance with per-service DB/role
  for footprint; revisit if isolation matters more than memory later.
- **Proofs embed vs. reference.** The client domain embeds `Proof` in `Transaction`/`Commitment`; Phase 4
  needs to decide whether proofs remain a separate synced entity referenced by ID, or are denormalized
  onto the owning entity's row.
