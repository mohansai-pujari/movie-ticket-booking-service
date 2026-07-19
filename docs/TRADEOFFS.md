# Design Tradeoffs

This document captures deliberate engineering choices in the Movie Ticket Booking Service — what we chose, what we rejected, and why. For architecture and implementation detail, see [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md).

---

## Documentation map

| Document | Role |
|----------|------|
| [REQUIREMENTS.md](./REQUIREMENTS.md) | What the system must do |
| [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md) | How it is built |
| [TRADEOFFS.md](./TRADEOFFS.md) | **Why** we built it this way (you are here) |
| [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md) | API contracts |
| [API-FLOWS.md](./API-FLOWS.md) | Client call order |

---

## 1. Architecture

### 1.1 Monolith vs microservices

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | **Single Spring Boot deployable** | Simple ops, ACID transactions across booking saga steps, one codebase to test |
| ❌ | Separate catalog / booking / payment services | Better isolation and independent scaling, but distributed sagas, network failures, and deployment complexity for v1 |

**When to revisit:** If catalog read QPS or payment integration teams need independent release cycles.

### 1.2 Package-by-feature vs layer-only

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Domains: `movies/`, `theaters/`, `shows/`, `bookings/`, `pricing/`, `discounts/` | Changes stay local; aligns with SRP |
| ❌ | Single `controller/service/repository` tree | Familiar to small apps; becomes hard to navigate at ~50+ classes |

Shared cross-cutting code lives in `commonutil/`, `catalog/` (search criteria), and `config/`.

---

## 2. Booking workflow

### 2.1 Orchestration vs event choreography

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Central `BookingWorkflowRunner` with ordered steps + LIFO compensation | Easy to trace, debug, and log step-by-step in one process |
| ❌ | Domain events between services | Looser coupling; harder to reason about failure order in v1 monolith |

### 2.2 Split confirm vs invoice generation

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | `ConfirmBookingStep` confirms seats; `GenerateBookingInvoiceStep` writes invoice | Each step has one reason to change (SRP); invoice failure can be handled separately |
| ❌ | Single “confirm + invoice” step | Fewer classes; mixed responsibilities and harder unit testing |

### 2.3 `BookingFacade` thin wrapper

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Controller → `BookingService` → `BookingFacade` → workflow | Documents Facade pattern; isolates controller from workflow wiring |
| ❌ | Controller calls `BookingWorkflowRunner` directly | One less class; acceptable if team prefers minimal indirection |

---

## 3. Concurrency & seats

### 3.1 Pessimistic lock vs optimistic concurrency

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | `SELECT … FOR UPDATE` on `show_seats` during lock step | Strong consistency; no double-book on hot seats |
| ❌ | Version column + retry | Higher throughput under extreme contention; more client retries and UX complexity |

### 3.2 Dedicated `show_seats` table

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Per-show seat row with `HELD` / `BOOKED` / `AVAILABLE` + `hold_expires_at` | Explicit hold TTL, sweeper job, clearest availability model |
| ❌ | Infer availability only from `bookings` | Fewer tables; hold expiry and per-show state are awkward |

### 3.3 Hold TTL (default 5 minutes)

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Time-bound hold; background sweeper releases expired holds | Seats return to pool; user must complete payment in window |
| ❌ | Hold until payment completes or manual cancel | Simpler; seats blocked longer on abandoned checkouts |

---

## 4. Payments

### 4.1 Synchronous mock vs async webhooks

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Mock gateway returns success/failure in-process during saga | Simple demo and tests; booking reaches terminal state in one request |
| ❌ | Async webhook + `PAYMENT_PENDING` polling | Production-realistic; needs idempotent webhook handler and timeout jobs |

### 4.2 Strategy + Factory + Template Method

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | One strategy per gateway (`Razorpay`, `Paytm`, `BHIM`, `Stripe`) | Swap gateway via request param; shared mock flow in abstract base |
| ❌ | Single payment service with `switch (gateway)` | Less boilerplate; violates OCP when adding gateways |

### 4.3 `simulateFailure` in request body

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Optional field on `POST /v1/bookings` (gated by config) | Easy demo of all failure paths in integration tests |
| ❌ | Admin-only or profile-only failure injection | Safer in prod; harder for QA to exercise matrix |

**Mitigation:** `app.booking.mock-payment-failure-enabled=false` in production.

---

## 5. Pricing & discounts

### 5.1 Pricing pipeline (chain of steps)

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | `PricingPipeline`: ticket subtotal → discount → convenience → GST → total | Each step testable; easy to insert new fee rules |
| ❌ | One large `calculate()` method | Fewer files; becomes unmaintainable as rules grow |

Supporting rule classes: `WeekendSurgePolicy`, `SeatTicketPriceCalculator`, `PricingTierResolver`.

### 5.2 Discount type Strategy + Factory

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | One strategy class per `DiscountType` (6 types) | SRP; new discount types don’t touch existing strategies |
| ❌ | `switch (discountType)` in one service | Faster to write initially; high change risk |

### 5.3 Weekend surge scope

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Surge applies to **GOLD/PLATINUM ticket price only** on **Sat/Sun** when `theater.dynamicPricingEnabled=true` | Matches “premium weekend pricing” narrative; REGULAR unchanged |
| ❌ | Surge on all seats or on convenience fee | Simpler math; misaligns with tiered product positioning |

Default: `app.pricing.weekend-surge-percent=50.0` (configurable).

### 5.4 Convenience fee never discounted

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Discounts cap at ticket subtotal; convenience fee always full per ticket | Platform revenue protected; common in ticketing |
| ❌ | Allow coupons on total bill including fees | More aggressive promotions; harder refund math |

### 5.5 Partial refund on cancel

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Refund ticket (after discount) + GST on ticket only | Convenience fee + its GST retained |
| ❌ | Full refund including convenience | Better UX; lower platform revenue |

---

## 6. API & catalog design

### 6.1 Mandatory `city` on browse APIs

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | `GET /v1/movies`, `/theaters`, `/shows`, `/screens` require `?city=` | Bounded catalog (BookMyShow-style); avoids unbounded scans |
| ❌ | Optional city | Simpler clients; unusable at scale |

### 6.2 `date` defaults to today

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Omitting `date` on show search returns **today’s** showtimes only | Predictable mobile “today” tab behavior |
| ❌ | Omitting `date` returns all future shows | One call for full schedule; heavier payloads |

Use `GET /v1/movies/{id}?city=` **`upcomingShows`** or `ShowService.searchShowsFrom()` for future days.

### 6.3 Canonical show search vs convenience endpoints

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | **One hub:** `GET /v1/shows?city=&screenId=&theaterId=&movieId=&date=` | Single query implementation (`ShowService.executeSearch`); less duplication |
| ❌ | Keep `/v1/screens/{id}/shows` and duplicate filters | Slightly nicer URL for screen-first UX; duplicated controller/service paths |

**Removed duplicates (use canonical API):**

| Removed | Replacement |
|---------|-------------|
| `GET /v1/health` + entire `health/` package | **None in `/v1/`** — ops use `GET /actuator/health` (Spring Boot only) |
| `GET /v1/screens/{screenId}/shows` | `GET /v1/shows?city=&screenId=&date=` |
| `GET /v1/theaters/{id}/screens` | `GET /v1/theaters/{id}` (nested `screens[]`) or `GET /v1/screens?city=&theaterId=` |

**Kept (different response shape, same underlying search):**

- `GET /v1/theaters/{id}/schedule` — screen-grouped day board
- `GET /v1/theaters/{id}/movies` — movie-grouped showtimes
- `GET /v1/movies/{id}?city=` — movie detail + `todayShows` / `upcomingShows`

### 6.4 `showDate` + `dayOfWeek` on every show response

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Derived from `startTime` in API layer | Clients spot Sat/Sun for surge testing without parsing timestamps |
| ❌ | Client computes day | Smaller payload; repeated client logic |

### 6.5 Admin list vs user catalog for coupons

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | `GET /v1/discount-codes` (raw admin) + `GET /v1/discount-codes/catalog` (enriched UX) | Admin CRUD vs user-facing labels, criteria, benefit summary |
| ❌ | Single endpoint | Simpler surface; leaks admin fields or loses display metadata |

### 6.6 Show screen schedule (no overlap)

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Block screen for `runtime + turnaround buffer` (`ShowScheduleValidator`) | Prevents double-booking a physical screen; configurable via `app.show.turnaround-buffer-minutes` |
| ❌ | Allow any start time; rely on ops | Simpler API; real theaters need cleaning/turnover time between shows |

Create and update (`PUT /v1/shows/{id}`) both validate; update excludes the show being edited. Conflict → `409 SCREEN_SCHEDULE_CONFLICT`.

---

## 7. Mock demo seeding

### 7.1 JSON + code-generated layouts

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Static JSON for movies/theaters/coupons; Java generators for seats/shows | Flexible seat layouts; show schedules always relative to “today” |
| ❌ | All JSON including every showtime | Easy to edit; stale dates, huge files |

### 7.2 Multiple movies per screen per day in seed

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | 4 movies tomorrow same screen (10:00–21:00) + Sat/Sun slots | Tests schedule board and screen-day queries realistically |
| ❌ | One movie per screen per day | Faster seed; doesn’t exercise multi-title schedule |

### 7.3 Runtime flag vs `@ConditionalOnProperty` for mock controllers

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | `app.mock.enabled` checked at call time; endpoints in Swagger tag `6. Mock (dev only)` | Controllers always registered; clear error when disabled; discoverable in Swagger |
| ❌ | Exclude mock beans when disabled | Cleaner prod classpath; requires conditional configuration |

### 7.4 Re-seed on non-empty DB

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Document “fresh DB recommended”; no automatic truncate | Safe default; no accidental data loss |
| ❌ | Idempotent upsert seed | Easier repeat demos; complex merge logic |

---

## 8. Persistence & schema

### 8.1 `ddl-auto=update`

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Hibernate updates schema in dev/demo | Fast iteration; no migration runner required for v1 |
| ❌ | Flyway/Liquibase only | Production-safe; more ceremony for schema changes |

### 8.2 Pricing snapshot on booking

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Persist full breakdown on `bookings` at confirm time | Historical accuracy if config changes later |
| ❌ | Recompute from current config on read | Always “current” pricing; wrong for past tickets |

---

## 9. Security & observability (v1 baseline)

### 9.1 No authentication

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Open APIs for demo and integration tests | Fast development |
| ❌ | JWT from day one | Secure; slows initial catalog/booking demos |

**Planned:** JWT + RBAC (see [DESIGNDOCUMENTATION.md §16](./DESIGNDOCUMENTATION.md#16-open-items-post-v1)).

### 9.2 Actuator-only health (custom module removed)

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | **`GET /actuator/health`** (Spring Boot) | Standard ops; includes DB check; zero custom code to maintain |
| ❌ | Custom `/v1/health` + `health/` package | Removed — duplicated Actuator, always returned UP without DB check |

Deleted: `HealthController`, `HealthService`, `HealthResponse`, `HealthConstants`, and empty `health/` directories. Actuator not in Swagger; mock seed **is** in Swagger (tag `6. Mock (dev only)`).

### 9.3 Fail-safe centralized error handling

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | Single `GlobalExceptionHandler` for domain + Spring MVC failures | Every client always gets `ErrorResponse` JSON; no whitelabel pages |
| ❌ | Per-controller try/catch or Spring default errors | Inconsistent shapes; risk of leaking stack traces |

**Covers:** validation, type mismatch, wrong method/media type, unknown routes, DB conflict, optimistic lock, generic 5xx with sanitized messages.

---

## 10. Testing

### 10.1 H2 for tests, MySQL for dev/prod

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | `@SpringBootTest` with H2 in CI | No Docker required for `mvn test`; fast feedback |
| ❌ | Testcontainers MySQL only | Perfect dialect parity; slower CI |

### 10.2 Integration-heavy suite (~135 tests)

| | Choice | Tradeoff |
|---|--------|----------|
| ✅ | MockMvc tests for booking, pricing, catalog, concurrency, error handling, **show schedule conflicts** | High confidence in HTTP contracts and fail-safe error shape |
| ❌ | Mostly unit tests | Faster; misses wiring and transaction boundaries |

---

## 11. Code quality refactors (recent)

| Refactor | Benefit | Cost |
|----------|---------|------|
| `ScreenResponseMapper` shared by theater + screen catalog | DRY screen DTO mapping | One more `@Component` |
| `ShowServiceImpl.executeSearch()` | Single DAO path for date-range and “from date” queries | Slightly more indirection |
| `MovieServiceImpl.populateMovieFields()` | One place for movie → response mapping | — |
| Discount strategies (6 classes) | OCP for new coupon types | More classes vs one switch |
| Pricing pipeline steps | Testable fee pipeline | More files vs one service method |

---

## Summary matrix

| Area | Selected approach | Main cost |
|------|-------------------|-----------|
| Deployment | Monolith | Scale limits per process |
| Booking | Orchestrated saga | In-process only |
| Seats | Pessimistic lock + `show_seats` | Throughput under extreme load |
| Payment | Sync mock strategies | Not production-realistic |
| Pricing | Pipeline + surge policy | More classes |
| Discounts | Strategy per type | More classes |
| Catalog | City-scoped + canonical `/v1/shows` | Clients must pass `city` |
| Show scheduling | Runtime + buffer overlap check | Admin must space showtimes |
| Health | Actuator `/actuator/health` only (no custom health API) |
| Errors | Central `GlobalExceptionHandler`, consistent `ErrorResponse` |
| Auth | None in v1 | Not production-ready |
| Schema | Hibernate `update` | Risky for prod migrations |

---

## Related reading

- [API-FLOWS.md](./API-FLOWS.md) — practical client journeys using these APIs
- [MOCK-DATA-SEED.md](./MOCK-DATA-SEED.md) — demo data and weekend surge testing
- [DESIGNDOCUMENTATION.md §14](./DESIGNDOCUMENTATION.md#14-design-tradeoffs) — short index (links here)
