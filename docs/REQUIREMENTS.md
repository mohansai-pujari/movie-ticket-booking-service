# Movie Ticket Booking Service — Requirements

## Documentation

| Document | Purpose |
|----------|---------|
| [README.md](../README.md) | Setup, run commands, project structure |
| [REQUIREMENTS.md](./REQUIREMENTS.md) | Business requirements (you are here) |
| [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md) | Technical design, schema, patterns, tradeoffs |
| [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md) | Full API contracts (canonical reference) |
| [API-FLOWS.md](./API-FLOWS.md) | Client journeys — when to call which API |
| [TRADEOFFS.md](./TRADEOFFS.md) | Design tradeoffs — why we chose each approach |
| [ENTITIES.md](./ENTITIES.md) | Entity catalog, PK/FK, indexes, constraints |

**Traceability:** Each requirement below is implemented per [DESIGNDOCUMENTATION.md §2 — Requirements Traceability](./DESIGNDOCUMENTATION.md#2-requirements-traceability).

---

## Overview

This service manages movie ticket bookings: browsing movies and showtimes, selecting seats, and confirming reservations.

## Goals

- Provide a REST API for movie ticket booking operations
- Support concurrent seat selection with consistent availability
- Support tiered pricing (Regular/Gold/Platinum seats), optional discount codes, platform fees, and GST on bookings
- Generate payment invoices on confirmation and refund invoices on cancellation; retain all invoices for audit
- Support city-scoped catalog browsing (BookMyShow-style discovery) with **mandatory `city`** on list/search APIs
- Provide admin create/update APIs for movies, theaters (with city), shows, and discount coupons
- Enforce **screen schedule availability** on show create/update (movie runtime + configurable turnaround buffer)
- Support show discovery with **calendar date and day-of-week** on showtimes (weekend surge testing)
- Provide **movie detail with today and upcoming showtimes** when city is supplied
- Optional **mock demo seed** for local presentations (theaters, multi-movie schedules, sample bookings)

## High-Level Architecture

**Monolithic** — single deployable Spring Boot application.

```
Client → REST API → Service Layer → Repository Layer → Database (MySQL)
```

→ Detailed design: [DESIGNDOCUMENTATION.md §3 — Architecture Overview](./DESIGNDOCUMENTATION.md#3-architecture-overview)

## Core Domain Entities (planned)

| Entity  | Description                                      |
| ------- | ------------------------------------------------ |
| Movie   | Title, duration, genre, rating                   |
| Theater | Name, **city**, address, screen count, dynamic pricing flag, cancellation flag |
| Show    | Movie, theater, start time, base price             |
| Seat    | Row, number, category (REGULAR/GOLD/PLATINUM)    |
| Booking | User reference, show, seat(s), ticket count, status, pricing snapshot, total price |
| DiscountCode | Code, discount type, percent/flat/thresholds, validity |

→ Schema details: [DESIGNDOCUMENTATION.md §4 — Database Schema](./DESIGNDOCUMENTATION.md#4-database-schema)

## API Endpoints

Canonical contracts: [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md). Base path: **`/v1/`**.

**Location scoping:** `GET /v1/movies`, `/v1/theaters`, `/v1/shows`, and `/v1/screens` require **`?city=`**. `POST /v1/theaters` requires **`city`** in the body. **`date` defaults to today** when omitted on browse APIs.

| Method | Path | Description |
| ------ | ---- | ----------- |
| GET | `/actuator/health` | Ops health (Spring Actuator) — **no** `/v1/health` business API |
| POST | `/v1/movies` | Create movie |
| GET | `/v1/movies?city=` | Movies in city (city required) |
| GET | `/v1/movies/{id}?city=` | Movie by id; with `city`, includes showtimes |
| POST | `/v1/theaters` | Create theater + screens (`city` in body) |
| GET | `/v1/theaters?city=` | Theaters in city (city required) |
| GET | `/v1/theaters/{id}` | Theater details + nested screens; `cancellation`: `AVAILABLE` \| `NOT_AVAILABLE` |
| GET | `/v1/theaters/{id}/movies?city=` | Movies + showtimes at theater |
| GET | `/v1/theaters/{id}/schedule?city=&date=` | Schedule grouped by screen |
| POST | `/v1/theaters/{theaterId}/screens/{screenId}/seats/bulk` | Bulk-create seats (REGULAR/GOLD/PLATINUM) |
| GET | `/v1/screens?city=` | Screens in city |
| POST | `/v1/shows` | Create showtime (screen schedule validation) |
| PUT | `/v1/shows/{id}` | Update showtime (conflict check excludes current show) |
| GET | `/v1/shows?city=&screenId=` | Search showtimes in city |
| GET | `/v1/shows/{id}` | Show details + `showDate`, `dayOfWeek` |
| GET | `/v1/shows/{id}/seats` | Seat map — availability + pricing |
| POST | `/v1/discount-codes` | Create discount coupon |
| GET | `/v1/discount-codes` | List discount coupons (`?active=`, `?code=`) |
| GET | `/v1/discount-codes/catalog` | Full coupon catalog (description, criteria, voucher type) |
| POST | `/v1/bookings` | Create booking (lock → pay → confirm) |
| GET | `/v1/bookings` | List user bookings — summary with comma-separated seat labels (`ongoing` / `upcomingevents`) |
| GET | `/v1/bookings/{id}` | Booking detail + payment summary + `tickets[]` for all seats |
| GET | `/v1/bookings/{id}/payment` | Payment record (`type=CHARGE` \| `REFUND`) |
| GET | `/v1/bookings/{id}/invoice` | Single invoice (`type=PAYMENT` \| `REFUND`) |
| GET | `/v1/bookings/{id}/invoices` | All invoices for audit |
| DELETE | `/v1/bookings/{id}` | Cancel + partial refund |
| POST | `/v1/mock/admin-configs/seed` | Demo seed catalog *(requires `app.mock.enabled=true`)* |
| GET | `/v1/mock/admin-configs/status` | Demo seed registry counts |
| POST | `/v1/mock/user-flows/seed` | Demo seed bookings/cancellations |

**Swagger:** Business APIs and mock seed endpoints are in Swagger UI (`/swagger-ui.html`) under tags `1. Movies` → `6. Mock (dev only)`. Actuator is excluded.

**Removed (no replacement in `/v1/`):** ~~`GET /v1/health`~~ and entire `health/` module — use **`GET /actuator/health`** for ops only.

**Removed duplicate browse endpoints:** ~~`GET /v1/theaters/{id}/screens`~~ → theater detail or `GET /v1/screens`; ~~`GET /v1/screens/{id}/shows`~~ → `GET /v1/shows?screenId=`. See [TRADEOFFS.md §6.3](./TRADEOFFS.md#63-canonical-show-search-vs-convenience-endpoints).

**Payment gateways (mock):** `RAZORPAY`, `PAYTM`, `BHIM`, `STRIPE`.

→ API design overview: [DESIGNDOCUMENTATION.md §9 — API Design](./DESIGNDOCUMENTATION.md#9-api-design)

## Technology Stack

- **Language:** Java 17
- **Framework:** Spring Boot 3.3
- **Build:** Maven
- **Database:** MySQL (`ticketbooking`)
- **Testing:** JUnit 5, Spring Boot Test

→ Setup: [README.md — Getting Started](../README.md#getting-started)

## Non-Functional Requirements

| NFR | Design reference |
|-----|------------------|
| Handle concurrent seat booking without double-booking | [§8 — Concurrency & Race Conditions](./DESIGNDOCUMENTATION.md#8-concurrency--race-conditions) |
| City-scoped catalog (mandatory `city` on browse APIs) | [§9 — API Design](./DESIGNDOCUMENTATION.md#9-api-design), [ENTITIES.md — theaters](./ENTITIES.md#2-theaters) |
| Authenticate and authorize booking operations | [§12 — Security (v1 Baseline)](./DESIGNDOCUMENTATION.md#12-security-v1-baseline) |
| Structured logging and health check endpoints | [§13 — Observability](./DESIGNDOCUMENTATION.md#13-observability) |
| Consistent, fail-safe API error responses | [§10 — Error Handling](./DESIGNDOCUMENTATION.md#10-error-handling) |
| Show screen schedule (no overlapping blocked windows) | [§9 — API Design](./DESIGNDOCUMENTATION.md#9-api-design), `app.show.turnaround-buffer-minutes` |

## Related Design Topics

| Topic | Link |
|-------|------|
| Booking workflow & compensation | [§6 — Booking Workflow](./DESIGNDOCUMENTATION.md#6-booking-workflow-orchestration--monolith) |
| Mock payment (Razorpay, Paytm, BHIM, Stripe) | [§7.3 — Mock Payment Gateways](./DESIGNDOCUMENTATION.md#73-mock-payment-gateways) |
| Error handling | [§10 — Error Handling](./DESIGNDOCUMENTATION.md#10-error-handling) |
| Pricing & fees | [§5.3 — Pricing Rules](./DESIGNDOCUMENTATION.md#53-pricing-rules) |
| Edge cases | [§11 — Edge Cases](./DESIGNDOCUMENTATION.md#11-edge-cases) |
| Design tradeoffs | [TRADEOFFS.md](./TRADEOFFS.md) |
| Mock demo seed | [MOCK-DATA-SEED.md](./MOCK-DATA-SEED.md) |
| Implementation phases | [§15 — Implementation Phases](./DESIGNDOCUMENTATION.md#15-implementation-phases) |
