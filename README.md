# Movie Ticket Booking Service

A **monolithic** Java Spring Boot service for managing movie ticket bookings. All modules (movies, shows, bookings) run in a single deployable application.

## Documentation

All project docs live in [`docs/`](./docs/) except this file.

| Document | Purpose |
|----------|---------|
| [README.md](./README.md) | Setup, run, and project overview (you are here) |
| [DEVELOPMENT-MANDATE.md](./docs/DEVELOPMENT-MANDATE.md) | **Mandate checklist** — README, Agents, Skills, raw files |
| [AGENTS.md](./docs/AGENTS.md) | Cursor Agent instructions used during development |
| [SKILLS.md](./docs/SKILLS.md) | Cursor Agent Skills used during development |
| [DEVELOPMENT-RAW-FILES.md](./docs/DEVELOPMENT-RAW-FILES.md) | Inventory of all source artifacts |
| [REQUIREMENTS.md](./docs/REQUIREMENTS.md) | Business requirements, API scope, NFRs |
| [DESIGNDOCUMENTATION.md](./docs/DESIGNDOCUMENTATION.md) | Architecture, schema, patterns, booking workflow ([tradeoffs → TRADEOFFS.md](./docs/TRADEOFFS.md)) |
| [API-DOCUMENTATIONS.md](./docs/API-DOCUMENTATIONS.md) | API contracts, payloads, status codes, edge cases, race conditions |
| [ENTITIES.md](./docs/ENTITIES.md) | Database entities, PK/FK, indexes, constraints |
| [API-FLOWS.md](./docs/API-FLOWS.md) | When to use which API, step order, client journeys |
| [TRADEOFFS.md](./docs/TRADEOFFS.md) | Design tradeoffs — architecture, API, pricing, concurrency choices |
| [MOCK-DATA-SEED.md](./docs/MOCK-DATA-SEED.md) | One-time demo DB seed (theaters, movies, bookings) via mock APIs |

**Recommended reading order:** [REQUIREMENTS.md](./docs/REQUIREMENTS.md) → [DESIGNDOCUMENTATION.md](./docs/DESIGNDOCUMENTATION.md) → [TRADEOFFS.md](./docs/TRADEOFFS.md) → [API-DOCUMENTATIONS.md](./docs/API-DOCUMENTATIONS.md) → verify against [Design §17 checklist](./docs/DESIGNDOCUMENTATION.md#17-appendix--requirements-coverage-checklist).

## Prerequisites

- Java 17+
- Maven 3.9+
- Docker & Docker Compose (for MySQL)

## Database

The MySQL database name is **`ticketbooking`** (single combined word).

Default credentials (override via `.env` copied from `env.example`):

| Variable | Default |
|----------|---------|
| `MYSQL_USER` | `ticketuser` |
| `MYSQL_PASSWORD` | `ticketpass` |
| `MYSQL_ROOT_PASSWORD` | `rootpass` |

Create the database on a local MySQL instance:

```bash
mysql -u root -p < scripts/create-database.sql
```

## Getting Started

### Option 1: Docker Compose (recommended)

```bash
cp env.example .env
docker compose up -d --build
```

MySQL only (for local development):

```bash
docker compose up -d mysql
```

### Option 2: Local app + Docker MySQL

```bash
cp env.example .env
docker compose up -d mysql
mvn spring-boot:run
```

The service starts on `http://localhost:8080`.

## Architecture

**Monolithic** — single Spring Boot application:

```
Client → Controller → Service → Dao → MySQL
              ↓
         Application (Booking workflow, Payment strategies)
```

See [DESIGNDOCUMENTATION.md §3](./docs/DESIGNDOCUMENTATION.md#3-architecture-overview) for full design.

## API Documentation

| Resource | Description |
|----------|-------------|
| [API-FLOWS.md](./docs/API-FLOWS.md) | **When to call which API, in what order** (client journeys) |
| [API-DOCUMENTATIONS.md](./docs/API-DOCUMENTATIONS.md) | Full API reference with payloads, status codes, edge cases |
| `http://localhost:8080/swagger-ui.html` | Swagger UI — numbered tags `1. Movies` → `6. Mock (dev only)` |
| `http://localhost:8080/api-docs` | OpenAPI JSON spec |

### All endpoints (`/v1/`)

**Browse rule:** List/search APIs for movies, theaters, shows, and screens require **`?city=`** (e.g. `Mumbai`). **`date` defaults to today** when omitted — only today's showtimes are returned. Theater create requires **`city`** in the JSON body.

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/actuator/health` | Ops only (Spring Actuator, DB check) — **not** a `/v1/` business API |
| `POST` | `/v1/movies` | Create movie |
| `GET` | `/v1/movies?city=` | List movies in city (**city required**) |
| `GET` | `/v1/movies/{id}?city=` | Get movie; with `city`, includes showtimes |
| `POST` | `/v1/theaters` | Create theater + screens (`city` in body) |
| `GET` | `/v1/theaters?city=` | List theaters in city (**city required**) |
| `GET` | `/v1/theaters/{id}` | Theater + nested screens + `cancellation` |
| `GET` | `/v1/theaters/{id}/movies?city=` | Movies + showtimes at theater |
| `GET` | `/v1/theaters/{id}/schedule?city=&date=` | Schedule grouped by screen |
| `POST` | `/v1/theaters/.../seats/bulk` | Bulk seat creation (REGULAR/GOLD/PLATINUM) |
| `GET` | `/v1/screens?city=` | List screens in city |
| `POST` | `/v1/shows` | Create showtime |
| `PUT` | `/v1/shows/{id}` | Update showtime (schedule conflict check) |
| `GET` | `/v1/shows?city=&screenId=` | Search showtimes (filter by screen, theater, movie, date) |
| `GET` | `/v1/shows/{id}` | Show details + `showDate`, `dayOfWeek`, price range |
| `GET` | `/v1/shows/{id}/seats` | **Seat map — availability + pricing** |
| `POST` | `/v1/discount-codes` | Create discount coupon |
| `GET` | `/v1/discount-codes` | List coupons — admin (`?active=`, `?code=`) |
| `GET` | `/v1/discount-codes/catalog` | User coupon catalog (description, criteria, benefits) |
| `POST` | `/v1/mock/admin-configs/seed` | Demo seed: theaters, movies, shows, coupons *(dev only)* |
| `GET` | `/v1/mock/admin-configs/status` | Demo seed registry counts *(dev only)* |
| `POST` | `/v1/mock/user-flows/seed` | Demo seed: sample bookings/cancels *(dev only)* |
| `GET` | `/v1/bookings`, `/v1/bookings/{id}` | List (summary + all seat labels) / get booking (full detail + `tickets[]`) |
| `GET` | `/v1/bookings/{id}/payment?type=CHARGE\|REFUND` | Payment records |
| `GET` | `/v1/bookings/{id}/invoice` | Single invoice |
| `GET` | `/v1/bookings/{id}/invoices` | All invoices (audit) |
| `DELETE` | `/v1/bookings/{id}` | Cancel + partial refund |

**Payment gateways:** `RAZORPAY`, `PAYTM`, `BHIM`, `STRIPE` (mock). **Refund:** ticket + ticket GST only.

There is **no custom `/v1/health` API** and **no `health/` Java package** — the former custom health module was removed. Ops use Spring Boot Actuator only (below). **Actuator is not listed in Swagger**; mock seed APIs **are** (tag `6. Mock (dev only)`).

### Fail-safe errors

Every API failure returns the same **`ErrorResponse`** JSON (`timestamp`, `status`, `error`, `message`, `path`, `correlationId`) via `GlobalExceptionHandler` — no stack traces or Spring default error pages. Business rules throw domain exceptions (`ValidationException`, `ResourceNotFoundException`, etc.); unexpected failures return generic **500** messages while details are logged server-side. See [API-DOCUMENTATIONS.md — Error response shape](./docs/API-DOCUMENTATIONS.md#error-response-shape).

## Ops health (Actuator only)

Not part of `/v1/` business APIs or Swagger. Provided by Spring Boot for load balancers and Docker:

```bash
curl http://localhost:8080/actuator/health
```

## Build

```bash
mvn clean package
java -jar target/movie-ticket-booking-service-0.0.1-SNAPSHOT.jar
```

## Project Structure

```
docs/                          # Requirements, design, API reference, flows, tradeoffs, entities
mock-creations/                # JSON payloads for mock seed APIs
src/main/java/com/movieticket/booking/
├── MovieTicketBookingApplication.java
├── bookings/                  # Booking workflow, cancellation, idempotency
├── catalog/                   # Shared search criteria (MovieSearchCriteria, ShowSearchCriteria)
├── commonutil/                # Exceptions, enums, validators, ErrorResponse
├── config/                    # OpenAPI, JPA, correlation filter
├── discounts/                 # Discount strategies, admin + catalog APIs
├── invoice/                   # Payment/refund invoice generation
├── mock/                      # Demo seed services + controllers (app.mock.enabled)
├── movies/                    # Movie catalog + showtime-enriched detail
├── payment/                   # Gateway strategies (mock Razorpay/Paytm/BHIM/Stripe)
├── pricing/                   # Pricing pipeline, weekend surge, tier rules
├── seats/                     # Seat bulk create, show seat map
├── shows/                     # Show CRUD + search (canonical showtime hub)
└── theaters/                  # Theaters, screens, schedule
```

Layer rules: [.cursor/rules/layer-architecture.mdc](./.cursor/rules/layer-architecture.mdc)

## ORM / JPA

Hibernate auto-creates/updates tables via `spring.jpa.hibernate.ddl-auto=update`.

Phase 2–3 implemented with pricing pipeline, discount type strategies, multi-seat booking (`seatIds[]`, `tickets[]` on detail), separate CHARGE/REFUND payments, partial refunds, invoice audit, cancellation, user booking lists (comma-separated seat labels), discount catalog API, mock demo seed (in Swagger), show `showDate`/`dayOfWeek`, movie showtime discovery, fail-safe centralized error handling, and **screen schedule conflict validation** on show create/update. **135 tests** passing. See [DESIGNDOCUMENTATION.md §15](./docs/DESIGNDOCUMENTATION.md#15-implementation-phases).

## Configuration

Key settings in `application.properties` (override via environment):

| Property | Default | Description |
|----------|---------|-------------|
| `app.booking.hold-ttl-minutes` | `5` | Seat hold duration before expiry |
| `app.booking.mock-payment-failure-enabled` | `false` | Enable `simulateFailure` scenarios |
| `app.pricing.convenience-fee-per-ticket` | `18.50` | Platform fee per ticket (system-wide) |
| `app.pricing.gst-percent-on-ticket` | `18` | GST % on discounted ticket price |
| `app.pricing.gst-percent-on-convenience-fee` | `18` | GST % on convenience fee |
| `app.pricing.regular-seat-multiplier` | `1.0` | Standard seat tier multiplier |
| `app.pricing.premium-seat-multiplier` | `1.5` | Gold/Platinum seat tier multiplier |
| `app.pricing.weekend-surge-percent` | `50.0` | Weekend surge on GOLD/PLATINUM ticket price (Sat/Sun) |
| `app.booking.cancel-min-hours-before-show` | `4` | Minimum hours before show start to allow cancellation |
| `app.show.turnaround-buffer-minutes` | `10` | Gap after each show (runtime + buffer) before another show on same screen |
| `app.mock.enabled` | `true` | Enable mock seed APIs (set `false` in production) |

Weekend surge applies only when `theater.dynamicPricingEnabled = true`. Cancellation applies when theater `cancellation` is `AVAILABLE` and within the configured cutoff window. Refunds exclude convenience fee and its GST.

## Testing

```bash
mvn test
```

Tests use H2 — no MySQL required. **135 tests** covering:

| Suite | Coverage |
|-------|----------|
| `CatalogApiIntegrationTest` | Actuator health, movies, shows, seat map (city-scoped) |
| `CatalogDiscoveryIntegrationTest` | City mandatory, schedule, showDate/dayOfWeek, movie showtimes, multi-movie same screen |
| `AdminCatalogIntegrationTest` | Admin create: movie, show, discount; show schedule conflict + update |
| `BookingHappyPathIntegrationTest` | All gateways, gold pricing, GET booking, multi-seat `tickets[]` |
| `BookingValidationIntegrationTest` | Validation, 404, show started, wrong theater, double-book |
| `BookingPaymentFailureIntegrationTest` | All 8 mock payment failure scenarios |
| `BookingIdempotencyIntegrationTest` | Replay, mismatch, failed payment replay |
| `ConcurrentBookingIntegrationTest` | Race on same seat, lock seat, idempotency, parallel seats |
| `ShowSeatHoldIntegrationTest` | Hold sweeper, payment-pending skip, expiry |
| `DiscountTypesIntegrationTest` | Flat/percent/bill/free ticket discount types (strategy per type) |
| `PricingIntegrationTest` | Tiers, 50% weekend surge, discount, GST breakdown |
| `InvoiceIntegrationTest` | Payment and refund invoices |
| `BookingCancellationIntegrationTest` | Cancel with partial refund, separate payment records, theater flag |
| `RefundAmountCalculatorTest` | Refund excludes convenience fee |
| `UserBookingsIntegrationTest` | Ongoing vs upcoming filters; multi-seat `seatLabel` |
| `DiscountCodeServiceImplTest` | Unit tests for all discount type strategies |
| `PricingServiceImplTest` | Tier multipliers, weekend surge, discount validation |
| `MockPaymentScenarioResolverTest` | Unit tests for failure resolver |
| `TheaterBulkSeatIntegrationTest` | Bulk seats + theater detail price range |
| `ErrorHandlingIntegrationTest` | Fail-safe errors: invalid params, 404, 405, 415, correlation id |

## Docker Commands

```bash
docker compose up -d
docker compose logs -f app
docker compose down
docker compose down -v
```
