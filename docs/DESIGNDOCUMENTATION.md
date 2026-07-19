# Movie Ticket Booking Service — Design Documentation

> **Version:** 1.0  
> **Architecture:** Monolithic Spring Boot  
> **Status:** Design baseline for implementation  
> **Aligned to:** [REQUIREMENTS.md](./REQUIREMENTS.md)

## Documentation

| Document | Purpose |
|----------|---------|
| [README.md](../README.md) | Setup, run commands, project structure |
| [REQUIREMENTS.md](./REQUIREMENTS.md) | Business requirements, API scope, NFRs |
| [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md) | Technical design (you are here) |
| [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md) | Canonical API contracts (`/v1/`) |
| [API-FLOWS.md](./API-FLOWS.md) | Client journeys and call order |
| [TRADEOFFS.md](./TRADEOFFS.md) | Design tradeoffs — rationale for key decisions |
| [ENTITIES.md](./ENTITIES.md) | Entity catalog, PK/FK, indexes |

## Table of Contents

1. [Purpose & Scope](#1-purpose--scope)
2. [Requirements Traceability](#2-requirements-traceability)
3. [Architecture Overview](#3-architecture-overview)
4. [Database Schema](#4-database-schema)
5. [Domain Model](#5-domain-model)
6. [Booking Workflow](#6-booking-workflow-orchestration--monolith)
7. [Design Patterns](#7-design-patterns)
8. [Concurrency & Race Conditions](#8-concurrency--race-conditions)
9. [API Design](#9-api-design)
10. [Error Handling](#10-error-handling)
11. [Edge Cases](#11-edge-cases)
12. [Security (v1 Baseline)](#12-security-v1-baseline)
13. [Observability](#13-observability)
14. [Design Tradeoffs](#14-design-tradeoffs)
15. [Implementation Phases](#15-implementation-phases)
16. [Open Items (Post-v1)](#16-open-items-post-v1)
17. [Appendix — Requirements Coverage Checklist](#17-appendix--requirements-coverage-checklist)

---

## 1. Purpose & Scope

This document defines the technical design for a **monolithic** movie ticket booking platform. It covers architecture, database schema, design patterns, booking workflow orchestration, mock payment integration, concurrency controls, error handling, edge cases, and tradeoffs.

**In scope**

- Browse movies, showtimes, and seat availability
- Book seats with payment (mocked gateways)
- Cancel bookings with compensation
- Prevent double-booking under concurrency
- Demonstrate failure scenarios for payments

**Out of scope (v1)**

- Real payment gateway integration
- User authentication (placeholder `userReference` only)
- Email/SMS notifications
- Admin UI

---

## 2. Requirements Traceability

Source: [REQUIREMENTS.md](./REQUIREMENTS.md)

| Requirement | Design Response |
|-------------|-----------------|
| REST API for booking operations | Layered REST controllers per domain |
| Concurrent seat selection | `show_seats` row lock + unique constraint + hold TTL |
| Modular & extensible | Package-by-feature + Strategy/Factory for payments |
| No double-booking | Pessimistic lock + workflow compensation |
| Health & observability | Actuator `/actuator/health` only (custom `health/` package removed) + structured logs |
| MySQL persistence | JPA entities + explicit schema constraints |

---

## 3. Architecture Overview

### 3.1 Style

**Modular monolith** — one deployable unit, logically separated packages following **Single Responsibility Principle (SRP)**.

```
┌─────────────────────────────────────────────────────────────────┐
│                     Movie Ticket Booking App                    │
├─────────────────────────────────────────────────────────────────┤
│  API Layer          │  Controllers, DTOs, Exception handlers    │
├─────────────────────┼───────────────────────────────────────────┤
│  Application Layer  │  Workflow runner, facades, use cases      │
├─────────────────────┼───────────────────────────────────────────┤
│  Domain Layer       │  Entities, enums, domain rules, states    │
├─────────────────────┼───────────────────────────────────────────┤
│  Infrastructure     │  JPA repos, payment mocks, schedulers     │
└─────────────────────────────────────────────────────────────────┘
                              │
                              ▼
                        MySQL (ticketbooking)
```

### 3.2 Request Flow (Happy Path)

```
Client
  → BookingController
  → BookingFacade
  → BookingWorkflowRunner
       Step 1: ValidateBookingStep     (validate + PricingService.calculatePrice)
       Step 2: LockSeatAndCreateBookingStep  (pessimistic lock + persist booking)
       Step 3: ProcessPaymentStep    (Strategy: Razorpay/Paytm/BHIM)
       Step 4: ConfirmBookingStep
  → Response (booking + pricing breakdown + payment receipt)
```

### 3.3 Package Structure (SRP)

```
com.movieticket.booking
├── config/                 # OpenAPI, JPA, scheduling
├── controller/             # REST endpoints (thin)
├── dto/                    # Request/response objects
├── exception/              # Domain + global exception handling
├── domain/
│   ├── catalog/            # Movie, Theater (read-heavy)
│   ├── show/               # Show, seat layout
│   ├── booking/            # Booking, saga, seat hold
│   └── payment/            # Payment, gateway abstractions
├── application/
│   ├── facade/             # BookingFacade — coordinates use cases
│   └── saga/               # Orchestrator + step commands
├── infrastructure/
│   ├── persistence/        # JPA repositories
│   ├── payment/
│   │   ├── mock/           # Razorpay, Paytm, BHIM mock impls
│   │   └── factory/        # PaymentGatewayFactory
│   └── scheduler/          # Hold expiry job
└── MovieTicketBookingApplication.java
```

Each package owns one reason to change:

| Package | Responsibility |
|---------|----------------|
| `catalog` | Movie & theater catalog |
| `show` | Showtimes & per-show seat map |
| `booking` | Reservation lifecycle |
| `payment` | Payment initiation & status |
| `saga` | Multi-step workflow orchestration |

---

## 4. Database Schema

### 4.1 ER Diagram

```mermaid
erDiagram
    MOVIES ||--o{ SHOWS : has
    THEATERS ||--o{ SHOWS : hosts
    THEATERS ||--o{ SEATS : contains
    SHOWS ||--o{ SHOW_SEATS : maps
    SEATS ||--o{ SHOW_SEATS : mapped_to
    SHOWS ||--o{ BOOKINGS : receives
    SEATS ||--o{ BOOKINGS : reserved_in
    BOOKINGS ||--o| PAYMENTS : paid_by
    BOOKINGS ||--o{ SAGA_STEP_LOGS : tracks

    MOVIES {
        bigint id PK
        varchar title
        int duration_minutes
        varchar genre
        varchar rating
        datetime created_at
        datetime updated_at
    }

    THEATERS {
        bigint id PK
        varchar name
        varchar location
        int screen_count
        boolean dynamic_pricing_enabled
        boolean cancellation_enabled
        datetime created_at
        datetime updated_at
    }

    SHOWS {
        bigint id PK
        bigint movie_id FK
        bigint theater_id FK
        datetime start_time
        decimal price
        datetime created_at
        datetime updated_at
    }

    SEATS {
        bigint id PK
        bigint theater_id FK
        varchar row_label
        int seat_number
        varchar seat_type
        datetime created_at
        datetime updated_at
    }

    SHOW_SEATS {
        bigint id PK
        bigint show_id FK
        bigint seat_id FK
        varchar status
        datetime hold_expires_at
        bigint booking_id FK
        int version
        datetime created_at
        datetime updated_at
    }

    BOOKINGS {
        bigint id PK
        varchar user_reference
        bigint show_id FK
        bigint seat_id FK
        varchar status
        decimal total_price
        decimal ticket_price_before_discount
        decimal ticket_price_after_discount
        decimal convenience_fee
        decimal gst_on_ticket
        decimal gst_on_convenience_fee
        decimal discount_amount
        varchar discount_code
        varchar pricing_tier
        boolean weekend_surge_applied
        varchar idempotency_key UK
        datetime created_at
        datetime updated_at
    }

    DISCOUNT_CODES {
        bigint id PK
        varchar code UK
        decimal discount_percent
        boolean active
        datetime valid_from
        datetime valid_to
        datetime created_at
        datetime updated_at
    }

    PAYMENTS {
        bigint id PK
        bigint booking_id FK
        varchar gateway
        varchar status
        decimal amount
        varchar gateway_txn_id
        varchar failure_code
        varchar failure_message
        datetime created_at
        datetime updated_at
    }

    SAGA_STEP_LOGS {
        bigint id PK
        bigint booking_id FK
        varchar saga_id
        varchar step_name
        varchar status
        varchar payload_json
        datetime created_at
    }
```

### 4.2 Table Definitions

#### `movies`, `theaters`, `seats`

Existing entities remain. `seats` are **theater-level** physical seats (reused across shows).

**Theaters** — additional columns:

| Column | Type | Notes |
|--------|------|-------|
| `city` | VARCHAR | Required at create; used for location-scoped catalog (`GET ?city=`) |
| `dynamic_pricing_enabled` | BOOLEAN | Default `false`. When `true`, weekend shows (Sat/Sun) get ticket surge |
| `cancellation_enabled` | BOOLEAN | Default `false`. When `true`, confirmed bookings can be cancelled with refund (subject to time policy) |

#### `discount_codes`

Promotional codes with typed discount rules. Applied during `ValidateBookingStep` pricing.

| Column | Type | Notes |
|--------|------|-------|
| `code` | VARCHAR | Unique, case-insensitive lookup |
| `discount_type` | ENUM | See types below |
| `discount_percent` | DECIMAL | For percent-based types |
| `flat_amount` | DECIMAL | For flat-off types |
| `min_tickets` | INT | Minimum tickets (default 2 for min-ticket types) |
| `min_bill_amount` | DECIMAL | Ticket subtotal threshold for bill-based types (excludes convenience fee) |
| `free_ticket_count` | INT | Number of cheapest tickets waived (`FREE_TICKETS`, default 2) |
| `active` | BOOLEAN | Inactive codes rejected |
| `valid_from` / `valid_to` | DATETIME | Optional validity window |
| `description` | VARCHAR(500) | Marketing copy for catalog UI |
| `criteria` | VARCHAR(1000) | Human-readable eligibility; auto-generated on create if omitted |

**Discount types:** `PERCENT_ON_TICKET`, `FLAT_MIN_TICKETS`, `PERCENT_MIN_TICKETS`, `FLAT_ON_TOTAL_BILL`, `PERCENT_ON_TOTAL_BILL`, `FREE_TICKETS`

#### `booking_seats`

Join table linking a booking to all reserved seats (supports multi-ticket bookings).

| Column | Type | Notes |
|--------|------|-------|
| `booking_id` | FK → bookings | Required |
| `seat_id` | FK → seats | Required |

Unique constraint: `(booking_id, seat_id)`

#### `shows`

| Column | Type | Notes |
|--------|------|-------|
| `movie_id` | FK → movies | Required |
| `theater_id` | FK → theaters | Required |
| `start_time` | DATETIME | Must be in future at creation |
| `price` | DECIMAL(10,2) | Base price; premium multiplier applied in service |

**Index:** `(movie_id, start_time)`, `(theater_id, start_time)`

#### `show_seats` (critical for concurrency)

Per-show seat availability — **one row per (show, seat)**.

| Column | Type | Notes |
|--------|------|-------|
| `show_id` | FK | |
| `seat_id` | FK | |
| `status` | ENUM | `AVAILABLE`, `HELD`, `BOOKED` |
| `hold_expires_at` | DATETIME | Nullable; set when HELD |
| `booking_id` | FK | Nullable; set when HELD/BOOKED |
| `version` | INT | Optimistic lock fallback |

**Constraints**

```sql
UNIQUE (show_id, seat_id)
```

**Indexes**

```sql
INDEX idx_show_seats_show_status (show_id, status)
INDEX idx_show_seats_hold_expiry (hold_expires_at)
```

#### `bookings`

| Column | Type | Notes |
|--------|------|-------|
| `user_reference` | VARCHAR(100) | External user id (no auth v1) |
| `show_id` | FK | |
| `seat_id` | FK | |
| `status` | ENUM | See state machine §5.2 |
| `total_price` | DECIMAL(10,2) | Grand total (ticket + fees + GST) |
| `ticket_price_before_discount` | DECIMAL(10,2) | After tier + weekend surge |
| `ticket_price_after_discount` | DECIMAL(10,2) | After discount code |
| `convenience_fee` | DECIMAL(10,2) | Platform fee per ticket |
| `gst_on_ticket` | DECIMAL(10,2) | GST on discounted ticket |
| `gst_on_convenience_fee` | DECIMAL(10,2) | GST on convenience fee |
| `discount_amount` | DECIMAL(10,2) | Nullable when no code |
| `discount_code` | VARCHAR | Nullable |
| `pricing_tier` | ENUM | `REGULAR`, `GOLD`, `PLATINUM` |
| `weekend_surge_applied` | BOOLEAN | Whether weekend surge was applied |
| `idempotency_key` | VARCHAR(64) | Unique per client retry |

**Constraint**

```sql
UNIQUE (idempotency_key)
```

#### `payments`

| Column | Type | Notes |
|--------|------|-------|
| `booking_id` | FK | One active payment per booking (v1) |
| `gateway` | ENUM | `RAZORPAY`, `PAYTM`, `BHIM`, `STRIPE` |
| `status` | ENUM | `INITIATED`, `SUCCESS`, `FAILED`, `REFUNDED` |
| `amount` | DECIMAL(10,2) | |
| `gateway_txn_id` | VARCHAR(100) | Mock transaction id |
| `failure_code` | VARCHAR(50) | Nullable |
| `failure_message` | VARCHAR(255) | Nullable |

#### `saga_step_logs`

Append-only audit of saga execution (supports debugging & replay analysis).

| Column | Type | Notes |
|--------|------|-------|
| `saga_id` | VARCHAR(36) | UUID per booking attempt |
| `step_name` | VARCHAR(50) | e.g. `LOCK_SEAT` |
| `status` | ENUM | `STARTED`, `COMPLETED`, `FAILED`, `COMPENSATED` |
| `payload_json` | JSON | Step input/output snapshot |

---

## 5. Domain Model

### 5.1 Seat Availability State (`show_seats.status`)

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE
    AVAILABLE --> HELD : holdSeat()
    HELD --> BOOKED : confirmBooking()
    HELD --> AVAILABLE : holdExpired() / compensate()
    BOOKED --> AVAILABLE : cancelBooking() [if allowed]
```

### 5.2 Booking State

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> SEAT_HELD : lockSeat success
    SEAT_HELD --> PAYMENT_PENDING : initiatePayment
    PAYMENT_PENDING --> CONFIRMED : payment success
    PAYMENT_PENDING --> PAYMENT_FAILED : payment failed
    PAYMENT_FAILED --> CANCELLED : compensate (release seat)
    SEAT_HELD --> EXPIRED : hold TTL exceeded
    CONFIRMED --> CANCELLED : user cancel [future: refund]
    PENDING --> FAILED : validation/lock failure
```

| Status | Meaning |
|--------|---------|
| `PENDING` | Saga started |
| `SEAT_HELD` | Seat locked, awaiting payment |
| `PAYMENT_PENDING` | Payment request sent to gateway |
| `CONFIRMED` | Paid & ticket issued |
| `PAYMENT_FAILED` | Gateway declined/timeout |
| `CANCELLED` | Released; terminal |
| `EXPIRED` | Hold timed out; terminal |
| `FAILED` | Pre-payment failure; terminal |

### 5.3 Pricing Rules

Implemented in `PricingServiceImpl` orchestrating `PricingPipeline` steps (`TicketSubtotalPipelineStep`, discount, convenience, GST, total). Configuration is **system-wide** via `app.pricing.*` in `application.properties`.

**Calculation order** (ticket portion first, then fees/taxes):

```
1. ticket_after_tier   = show.price × tier_multiplier
   tier_multiplier: REGULAR = 1.0 (config), GOLD/PLATINUM = 1.5 (config)

2. ticket_before_discount = ticket_after_tier
   IF theater.dynamic_pricing_enabled AND show.start_time is Saturday or Sunday:
     ticket_before_discount = ticket_after_tier × (1 + weekend_surge_percent / 100)
     weekend_surge_percent default = 50.0% (GOLD/PLATINUM only; REGULAR unchanged)

3. discount_amount = per discount type, **capped at ticket subtotal** (never reduces convenience fee)
4. ticket_after_discount = ticket_subtotal - discount_amount
5. convenience_fee = flat per ticket × ticket_count (**always full, never discounted**)

6. gst_on_ticket = ticket_after_discount × gst_percent_on_ticket / 100   (default 18%)
   gst_on_convenience = convenience_fee × gst_percent_on_convenience_fee / 100  (default 18%)

7. total_price = ticket_after_discount + convenience_fee + gst_on_ticket + gst_on_convenience
```

**Notes**

- Weekend surge applies to **ticket price only**, not convenience fee or GST base (GST is computed on post-discount ticket).
- Discount codes are validated in `DiscountCodeService` (active, not expired, eligibility by type).
- Multi-seat bookings via `seatIds[]`; each seat priced individually by category; convenience fee and pricing scale per ticket.
- Mixed-tier bookings (e.g. REGULAR + GOLD in one request): ticket subtotal is the **sum** of per-seat prices; persisted `pricing.tier` is the **dominant (highest) tier**; `minSeatPrice` / `maxSeatPrice` in API when tiers differ.
- Multi-seat seat list resolved from `booking_seats` join table; API detail returns `tickets[]` with per-seat `seatCategory`.
- Pricing snapshot is persisted on `bookings` and returned in API `pricing` object.
- Idempotency replay includes `discountCode` in payload match validation.

**Example** (show ₹200, regular seat, no discount, convenience ₹18.50): total **₹257.83**

### 5.4 Invoices

Two invoice types persisted in `invoices` table:

| Type | Generated when | Invoice number pattern |
|------|----------------|------------------------|
| `PAYMENT` | Booking confirmed (payment success) | `INV-{bookingId}-PAYMENT` |
| `REFUND` | Booking cancelled with refund | `INV-{bookingId}-REFUND` |

Each invoice captures full billing snapshot: movie/theater/show/seat, pricing breakdown, payment gateway txn id, and refund txn id (for REFUND).

### 5.5 Cancellation Policy

- **Theater flag:** `theater.cancellationEnabled` (default `false`) — must be set per theater in DB/admin.
- **Time window:** Config `app.booking.cancel-min-hours-before-show` (default **4**). Cancellation allowed only when `now <= show.startTime - N hours`.
- **Refund:** Mock refund via `PaymentService`; seat released from `BOOKED` → `AVAILABLE`; booking → `CANCELLED`.
- **Invoice:** Separate `REFUND` invoice generated on cancel.

### 5.6 User Booking Lists

`GET /v1/bookings?userReference=...&eventFilter=...`

| Filter | Behavior |
|--------|----------|
| *(default / omitted)* | **Ongoing** — `CONFIRMED` bookings where show has started but not ended (`startTime <= now < startTime + duration`) |
| `upcomingevents` | **Upcoming** — `CONFIRMED` bookings where `show.startTime > now` |

**Response shape (summary):** movie, theater, show times, comma-separated `seatLabel` (all seats), dominant `pricingTier`, `totalPrice`. Does **not** include `tickets[]` or payment — use `GET /v1/bookings/{id}` for full detail.

---

## 6. Booking Workflow (Orchestration — Monolith)

Uses **orchestration-based workflow** (saga pattern) inside a single service. Each step is a **Command** with an optional **Compensation**. Implementation packages: `bookings/workflow/` (`BookingWorkflowRunner`, `BookingWorkflowStep`, `booking_workflow_step_logs` table).

### 6.1 Saga Steps

| Step | Command | Action | Compensation |
|------|---------|--------|--------------|
| 1 | `ValidateBookingStep` | Show exists, not started, seat belongs to theater; compute `PriceBreakdown` | None |
| 2 | `LockSeatAndCreateBookingStep` | Pessimistic lock `show_seats`, set HELD + expiry; insert booking with pricing | `ReleaseSeatCommand` + mark booking failed |
| 3 | `ProcessPaymentStep` | Call gateway strategy (outside long DB TX where applicable) | `RecordPaymentFailureCommand` |
| 4 | `ConfirmBookingStep` | Set BOOKED + CONFIRMED (via `BookingConfirmationService`) | `RefundPaymentCommand` (mock refund) |
| 5 | `GenerateBookingInvoiceStep` | Generate PAYMENT invoice (via `BookingInvoiceGenerationService`) | None |

### 6.2 Workflow Runner

```java
// Pseudocode — Template Method + Command pattern
class BookingWorkflowRunner {
    BookingResult execute(BookingRequest request) {
        BookingWorkflowContext ctx = new BookingWorkflowContext(request);
        try {
            runStep(validateStep, ctx);
            runStep(lockSeatStep, ctx);
            runStep(createBookingStep, ctx);
            runStep(processPaymentStep, ctx);
            runStep(confirmBookingStep, ctx);
            return success(ctx);
        } catch (BookingWorkflowException ex) {
            compensate(ctx, ex.getCompletedSteps());
            throw ex;
        }
    }
}
```

### 6.3 Compensation Order (LIFO)

```
Payment failed  → release seat → mark booking CANCELLED
Lock failed     → no compensation needed
Confirm failed  → mock refund → release seat → mark FAILED
```

### 6.4 Hold Expiry (Background)

Scheduled job every 30s:

1. Find `show_seats` where `status = HELD` and `hold_expires_at < now()`
2. Release seat → `AVAILABLE`
3. Update linked booking → `EXPIRED`
4. Log workflow compensation event

**Default hold TTL:** 5 minutes

---

## 7. Design Patterns

### 7.1 Pattern Map

| Pattern | Where | Why |
|---------|-------|-----|
| **Single Responsibility** | Package-per-domain, one service per aggregate | Isolated change impact |
| **Strategy** | `PaymentGatewayStrategy`, `DiscountTypeStrategy` | Swap payment gateway or discount algorithm at runtime |
| **Factory** | `PaymentGatewayFactory`, `DiscountTypeStrategyFactory` | Create gateway/strategy by type |
| **Chain of Responsibility** | `PricingPipeline` + steps | Ordered pricing calculation pipeline |
| **Template Method** | `AbstractMockPaymentGateway` | Shared mock payment flow |
| **Command** | `BookingWorkflowStep` implementations | Each workflow step is executable + compensatable |
| **Orchestrator** | `BookingWorkflowRunner` | Central workflow control in monolith |
| **Facade** | `BookingFacade` | Simplify controller → workflow + reads |
| **Repository** | Spring Data JPA | Persistence abstraction |
| **State** | Booking & seat enums + transition validator | Guard invalid transitions |
| **DTO** | Request/response objects | Decouple API from entities |

### 7.2 Payment — Strategy + Factory + Template Method

```
                    ┌─────────────────────────┐
                    │ PaymentGatewayStrategy  │  ← Strategy (interface)
                    └───────────┬─────────────┘
                                │
              ┌─────────────────┼─────────────────┐
              ▼                 ▼                 ▼
   AbstractMockPaymentGateway (Template Method)
              │
   ┌──────────┼──────────┐
   ▼          ▼          ▼
Razorpay   Paytm      Bhim
Mock       Mock       Mock

PaymentGatewayFactory.create(PaymentGatewayType)  ← Factory
```

#### Interface

```java
public interface PaymentGatewayStrategy {
    PaymentGatewayType getType();
    PaymentResult process(PaymentRequest request);
    RefundResult refund(RefundRequest request);
}
```

#### Template Method (abstract base)

```java
public abstract class AbstractMockPaymentGateway implements PaymentGatewayStrategy {
    public final PaymentResult process(PaymentRequest request) {
        validate(request);
        simulateNetworkLatency();
        return doProcess(request);  // subclass implements
    }
    protected abstract PaymentResult doProcess(PaymentRequest request);
}
```

### 7.3 Mock Payment Gateways

No real API calls. Responses driven by **deterministic rules** for demo & testing.

#### Gateway Selection

```
POST /v1/bookings
{
  "userReference": "user-123",
  "showId": 1,
  "seatId": 10,
  "paymentGateway": "RAZORPAY",   // RAZORPAY | PAYTM | BHIM
  "simulateFailure": "NONE"       // optional — see failure matrix
}
```

#### Simulated Latency

| Gateway | Latency |
|---------|---------|
| Razorpay | 200–400 ms |
| Paytm | 300–600 ms |
| BHIM | 400–800 ms (UPI) |

#### Failure Simulation Matrix

Controlled via `simulateFailure` field or test-only header `X-Mock-Payment-Scenario`.

| Scenario | Code | Razorpay | Paytm | BHIM | Booking Outcome |
|----------|------|----------|-------|------|-----------------|
| Success | `NONE` | ✅ | ✅ | ✅ | CONFIRMED |
| Declined | `DECLINED` | `CARD_DECLINED` | `WALLET_DECLINED` | `UPI_DECLINED` | CANCELLED |
| Timeout | `TIMEOUT` | Gateway timeout | Gateway timeout | Gateway timeout | CANCELLED |
| Insufficient funds | `INSUFFICIENT_FUNDS` | ✅ | `LOW_BALANCE` | `INSUFFICIENT_BALANCE` | CANCELLED |
| Gateway down | `GATEWAY_DOWN` | `503` | `503` | `503` | CANCELLED |
| Invalid VPA | `INVALID_VPA` | N/A | N/A | `INVALID_VPA` | CANCELLED |
| Limit exceeded | `LIMIT_EXCEEDED` | N/A | `TXN_LIMIT_EXCEEDED` | N/A | CANCELLED |
| Duplicate txn | `DUPLICATE` | `DUPLICATE_PAYMENT` | Same | Same | Idempotent return |

#### Mock Response Shape

```json
{
  "gateway": "RAZORPAY",
  "status": "FAILED",
  "gatewayTxnId": "rzp_mock_abc123",
  "failureCode": "CARD_DECLINED",
  "failureMessage": "Mock: card was declined by issuer"
}
```

#### Refund (Compensation)

On cancel after success (future) or confirm-step failure:

- Mock refund returns `REFUNDED` with `refund_txn_id`
- No external call

---

## 8. Concurrency & Race Conditions

### 8.1 Problem

Two users selecting the same seat for the same show at the same time.

### 8.2 Solution: Layered Defense

```
Layer 1: Application idempotency key (client retries)
Layer 2: DB pessimistic write lock on show_seats row
Layer 3: UNIQUE(show_id, seat_id) — only one availability row
Layer 4: Status check — only AVAILABLE → HELD allowed
Layer 5: Hold TTL + sweeper — stale holds released
```

### 8.3 Lock Seat (Critical Section)

```sql
-- Step 1: Pessimistic lock
SELECT * FROM show_seats
WHERE show_id = ? AND seat_id = ?
FOR UPDATE;

-- Step 2: Conditional update (in same transaction)
UPDATE show_seats
SET status = 'HELD',
    hold_expires_at = NOW() + INTERVAL 5 MINUTE,
    booking_id = ?,
    version = version + 1
WHERE show_id = ?
  AND seat_id = ?
  AND status = 'AVAILABLE';
-- affected_rows must = 1, else SeatUnavailableException
```

JPA equivalent:

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
Optional<ShowSeat> findByShowIdAndSeatId(Long showId, Long seatId);
```

### 8.4 Idempotency

- Client sends `Idempotency-Key` header on `POST /v1/bookings`
- If key exists and booking exists → return existing booking (200/201)
- Prevents duplicate bookings on network retry

### 8.5 Transaction Boundaries

| Operation | Transaction Scope |
|-----------|-------------------|
| Lock seat + create booking | Single `@Transactional` |
| Payment call | Outside DB transaction (avoid long locks) |
| Confirm booking | New short transaction |

**Flow**

```
TX1: lock + create booking (SEAT_HELD)
     ↓ commit
Payment: mock gateway (no TX)
     ↓
TX2: confirm seat + booking OR compensate
```

### 8.6 Edge Cases — Concurrency

| Case | Handling |
|------|----------|
| Two users, same seat | Second gets `409 SEAT_UNAVAILABLE` |
| User retries same request | Idempotency key returns original |
| Hold expires during payment | Payment success → confirm fails → auto refund (mock) |
| Payment slow, hold expires | Sweeper releases; confirm fails gracefully |
| DB deadlock | Retry up to 3 times with backoff |

---

## 9. API Design

> **Canonical reference:** [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md) — all paths use **`/v1/`** prefix.

### 9.1 Catalog, Theater & Show

**Location scoping:** Browse/list endpoints for movies, theaters, shows, and screens require **`city`** as a query parameter. Theater create requires **`city`** in the request body. Case-insensitive match on `theaters.city`. **`date` defaults to today** when omitted.

| Method | Path | Description |
|--------|------|-------------|
| GET | `/actuator/health` | Ops health (Actuator) — no `/v1/health` |
| POST | `/v1/movies` | Create movie |
| GET | `/v1/movies?city=` | Movies in city (city required); optional `date`, `theaterId`, `genre`, `title`, `upcoming` |
| GET | `/v1/movies/{id}?city=` | Movie by id; with `city`, includes showtimes |
| POST | `/v1/theaters` | Create theater + screens (`city` in body) |
| GET | `/v1/theaters?city=` | Theaters in city; optional `movieId`, `date`, `name` |
| GET | `/v1/theaters/{id}` | Theater details + nested screens; `cancellation`: `AVAILABLE` \| `NOT_AVAILABLE` |
| GET | `/v1/theaters/{id}/movies?city=` | Movies + showtimes at theater |
| GET | `/v1/theaters/{id}/schedule?city=&date=` | Schedule grouped by screen |
| POST | `/v1/theaters/{theaterId}/screens/{screenId}/seats/bulk` | Bulk-create seats (REGULAR/GOLD/PLATINUM) |
| GET | `/v1/screens?city=` | Screens in city; optional `theaterId` |
| POST | `/v1/shows` | Create showtime (screen schedule conflict check) |
| PUT | `/v1/shows/{id}` | Update showtime (same validation; excludes self) |
| GET | `/v1/shows?city=&screenId=` | Search showtimes; optional `movieId`, `theaterId`, `date`, `genre`, `title`, `upcoming` |
| GET | `/v1/shows/{id}` | Show details + `showDate`, `dayOfWeek`, price range |
| GET | `/v1/shows/{id}/seats` | Seat map with availability + pricing |
| POST | `/v1/discount-codes` | Create discount coupon |
| GET | `/v1/discount-codes` | List coupons (`?active=`, `?code=`) |
| GET | `/v1/discount-codes/catalog` | Coupon catalog with description, criteria, voucher metadata |

**Show screen scheduling:** On create/update, `ShowScheduleValidator` ensures no overlap on the same screen. Blocked window = `[startTime, startTime + movie.durationMinutes + app.show.turnaround-buffer-minutes]`. Conflict → `409 SCREEN_SCHEDULE_CONFLICT`.

### 9.2 Booking, Payment & Invoices

| Method | Path | Description |
|--------|------|-------------|
| POST | `/v1/bookings` | Start booking workflow |
| GET | `/v1/bookings` | List user bookings (`eventFilter`) |
| GET | `/v1/bookings/{id}` | Booking + payment summary |
| GET | `/v1/bookings/{id}/payment` | Payment record (`type=CHARGE` \| `REFUND`) |
| GET | `/v1/bookings/{id}/invoice` | Single invoice |
| GET | `/v1/bookings/{id}/invoices` | All invoices (audit) |
| DELETE | `/v1/bookings/{id}` | Cancel + partial refund |

**Payment gateways (mock):** `RAZORPAY`, `PAYTM`, `BHIM`, `STRIPE`.

**Refund policy:** ticket + ticket GST only; convenience fee and its GST are not refunded.

#### POST `/v1/bookings` Request

```json
{
  "userReference": "user-42",
  "showId": 10,
  "seatId": 55,
  "paymentGateway": "PAYTM",
  "simulateFailure": "NONE",
  "discountCode": "SAVE10"
}
```

Headers: `Idempotency-Key: uuid`

#### POST `/v1/bookings` Response (201)

```json
{
  "bookingId": 1001,
  "status": "CONFIRMED",
  "showId": 10,
  "seatId": 55,
  "seatIds": [55, 56],
  "ticketCount": 2,
  "totalPrice": 515.66,
  "tickets": [
    {
      "seatId": 55,
      "rowLabel": "A",
      "seatNumber": 1,
      "seatLabel": "A1",
      "seatCategory": "REGULAR",
      "basePrice": 200.00
    },
    {
      "seatId": 56,
      "rowLabel": "A",
      "seatNumber": 2,
      "seatLabel": "A2",
      "seatCategory": "GOLD",
      "basePrice": 300.00
    }
  ],
  "pricing": {
    "baseShowPrice": 200.00,
    "tier": "GOLD",
    "tierMultiplier": 1.5,
    "minSeatPrice": 200.00,
    "maxSeatPrice": 300.00,
    "weekendSurgeApplied": false,
    "weekendSurgePercent": 0.00,
    "ticketCount": 2,
    "ticketPriceBeforeDiscount": 500.00,
    "discountCode": null,
    "discountAmount": 0.00,
    "ticketPriceAfterDiscount": 500.00,
    "convenienceFee": 37.00,
    "gstOnTicket": 90.00,
    "gstOnConvenienceFee": 6.66,
    "totalPrice": 515.66
  },
  "payment": {
    "gateway": "PAYTM",
    "status": "SUCCESS",
    "gatewayTxnId": "paytm_mock_xyz"
  }
}
```

→ Full API reference: [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md)

---

## 10. Error Handling

### 10.1 Exception Hierarchy

```
BookingException (abstract)
├── ValidationException              → 400
├── InvalidDiscountCodeException     → 400
├── InvalidSeatForShowException      → 400
├── InvalidPaymentGatewayException   → 400
├── ResourceNotFoundException        → 404
├── SeatUnavailableException         → 409
├── ShowScheduleConflictException    → 409
├── ShowAlreadyStartedException      → 422
├── CancellationNotEnabledException  → 422
├── CancellationWindowClosedException → 422
├── PaymentFailedException           → 402
├── PaymentGatewayException          → 502
├── UnauthorizedBookingAccessException → 403
├── BookingNotCancellableException   → 400
├── InvoiceNotAvailableException     → 400
└── BookingWorkflowException         → 500 (generic client message)
```

Non-domain Spring MVC failures are also normalized by the same handler (type mismatch, missing params, malformed JSON, wrong HTTP method, unsupported media type, unknown route, optimistic lock conflict, data integrity violation).

### 10.2 Standard Error Response

```json
{
  "timestamp": "2026-07-18T12:00:00Z",
  "status": 409,
  "error": "SEAT_UNAVAILABLE",
  "message": "Seat is already held or booked",
  "path": "/v1/bookings",
  "correlationId": "req-uuid",
  "details": {
    "userReference": "must not be blank"
  }
}
```

### 10.3 Global Handler (`@RestControllerAdvice`)

All API failures flow through **`GlobalExceptionHandler`**. Controllers never build error bodies manually.

| Source | HTTP | `error` code | Client message |
|--------|------|--------------|----------------|
| `BookingException` subclasses | per domain | respective code | Specific, actionable |
| `MethodArgumentNotValidException` | 400 | `VALIDATION_ERROR` | First field error + `details` map |
| `MethodArgumentTypeMismatchException` | 400 | `VALIDATION_ERROR` | Invalid path/query param type |
| `MissingServletRequestParameterException` | 400 | `VALIDATION_ERROR` | Missing required query param |
| `HttpMessageNotReadableException` | 400 | `VALIDATION_ERROR` | Malformed JSON / invalid enum |
| `HttpRequestMethodNotSupportedException` | 405 | `METHOD_NOT_ALLOWED` | Method not supported |
| `HttpMediaTypeNotSupportedException` | 415 | `UNSUPPORTED_MEDIA_TYPE` | Use `application/json` |
| `NoResourceFoundException` | 404 | `RESOURCE_NOT_FOUND` | Unknown API path |
| `DataIntegrityViolationException` | 409 | `DUPLICATE_REQUEST` | Duplicate or conflict |
| `ObjectOptimisticLockingFailureException` | 409 | `SEAT_UNAVAILABLE` | Retry guidance |
| `DataAccessException` | 500 | `INTERNAL_ERROR` | Generic (logged server-side) |
| `BookingWorkflowException` | 500 | `BOOKING_WORKFLOW_ERROR` | Generic booking failure |
| Unhandled `Exception` | 500 | `INTERNAL_ERROR` | Generic (logged server-side) |

### 10.4 Rules

- Never expose internal stack traces, SQL, or class names to clients
- Always include `correlationId` (from `X-Correlation-Id` header or generated; echoed on response via `CorrelationIdFilter`)
- **5xx responses** use generic user-safe messages; log full exception server-side
- Business/domain failures use **specific** human-readable messages with relevant ids
- Payment failures are **business outcomes** (`402 PAYMENT_FAILED`), not 500 errors
- Mock seed failures when disabled return **`400 VALIDATION_ERROR`** with clear reason

---

## 11. Edge Cases

### 11.1 Booking

| # | Edge Case | Expected Behavior |
|---|-----------|-------------------|
| 1 | Show already started | `422 SHOW_ALREADY_STARTED` |
| 2 | Seat not in show's theater | `400 INVALID_SEAT_FOR_SHOW` |
| 3 | Book same seat twice (same user) | Second request → `409` |
| 4 | Duplicate idempotency key | Return existing booking |
| 5 | Unknown show/seat id | `404` |
| 6 | Payment fails after hold | Release seat, `402 PAYMENT_FAILED` |
| 7 | Hold expires before payment completes | Confirm fails, mock refund if paid |
| 8 | Cancel confirmed booking | v1: allowed if show not started; release seat |
| 9 | Cancel pending booking | Release hold immediately |
| 10 | Invalid gateway name | `400 INVALID_PAYMENT_GATEWAY` |
| 11 | Invalid/inactive/expired discount code | `400 INVALID_DISCOUNT_CODE` |
| 13 | Overlapping show on same screen | `409 SCREEN_SCHEDULE_CONFLICT` on POST/PUT `/v1/shows` |
| 14 | Update show into another show's blocked window | `409 SCREEN_SCHEDULE_CONFLICT` |

### 11.2 Payment Mock

| # | Edge Case | Expected Behavior |
|---|-----------|-------------------|
| 1 | `simulateFailure=TIMEOUT` | Saga compensates, seat released |
| 2 | BHIM + `INVALID_VPA` | BHIM-specific error code |
| 3 | Paytm + `LIMIT_EXCEEDED` | Paytm-specific error code |
| 4 | Amount = 0 | `400 INVALID_AMOUNT` |
| 5 | Retry payment on failed booking | New booking required (v1) |

### 11.3 Data

| # | Edge Case | Expected Behavior |
|---|-----------|-------------------|
| 1 | Show with no show_seats seeded | Lazy-init on first seat query |
| 2 | Orphan HELD seat (crash) | Sweeper cleans by TTL |
| 3 | Concurrent cancel + confirm | Transaction isolation prevents conflict |

---

## 12. Security (v1 Baseline)

| Concern | v1 Approach |
|---------|-------------|
| Authentication | `userReference` string only; JWT deferred |
| Authorization | User can only view/cancel own bookings (by reference) |
| Input validation | Bean Validation on all DTOs |
| SQL injection | JPA parameterized queries only |
| Rate limiting | Future: bucket on `POST /v1/bookings` |
| Mock failure header | Disabled in production profile |

---

## 13. Observability

| Signal | Implementation |
|--------|----------------|
| Health | `/actuator/health` only — custom `health/` package and `/v1/health` **removed** |
| Metrics | Actuator metrics: bookings, payment failures, lock conflicts |
| Logging | Structured logs with `correlationId`, workflow step id |
| Audit | `booking_workflow_step_logs` table |

No business health controller remains in the codebase. Swagger documents **`/v1/*` business APIs** including mock seed (tag **`6. Mock (dev only)`**). Actuator (`/actuator/health`) is ops-only and not in Swagger.

---

## 14. Design Tradeoffs

Full rationale for architecture, API, pricing, concurrency, mock seed, and security choices: **[TRADEOFFS.md](./TRADEOFFS.md)**.

Brief index:

| Topic | Selected | See |
|-------|----------|-----|
| Deployment | Monolith | [TRADEOFFS §1](./TRADEOFFS.md#1-architecture) |
| Booking saga | Orchestration | [TRADEOFFS §2](./TRADEOFFS.md#2-booking-workflow) |
| Seat locking | Pessimistic + `show_seats` | [TRADEOFFS §3](./TRADEOFFS.md#3-concurrency--seats) |
| Payment | Sync mock strategies | [TRADEOFFS §4](./TRADEOFFS.md#4-payments) |
| Pricing/discounts | Pipeline + strategy per type | [TRADEOFFS §5](./TRADEOFFS.md#5-pricing--discounts) |
| Catalog API | Canonical `GET /v1/shows` | [TRADEOFFS §6](./TRADEOFFS.md#6-api--catalog-design) |
| Demo seed | JSON + generated schedules | [TRADEOFFS §7](./TRADEOFFS.md#7-mock-demo-seeding) |
| Auth | None in v1 | [TRADEOFFS §9](./TRADEOFFS.md#9-security--observability-v1-baseline) |

---

## 15. Implementation Phases

| Phase | Deliverables | Status |
|-------|-------------|--------|
| **P1** | Schema migration, `show_seats`, repositories | ✅ Done |
| **P2** | Catalog & show read APIs | ✅ Done |
| **P3** | Workflow runner + seat locking + pricing engine | ✅ Done |
| **P4** | Mock payment (Strategy + Factory) | ✅ Done |
| **P5** | Error handling, idempotency, hold sweeper | ✅ Done |
| **P6** | Integration tests for race + payment failures + pricing | ✅ Done |
| **P7** | Cancel booking, partial refund, invoices + audit list, user booking lists, STRIPE | ✅ Done |
| **P7b** | Admin create APIs; city-scoped discovery; seat categories | ✅ Done |
| **P8** | Discount strategy + factory; pricing pipeline; discount catalog API | ✅ Done |
| **P9** | Mock demo seed; show `showDate`/`dayOfWeek`; movie showtimes; API deduplication | ✅ Done |
| **P10** | Mock APIs in Swagger; fail-safe centralized error handling | ✅ Done |
| **P11** | Show screen schedule validation; `PUT /v1/shows/{id}` | ✅ Done (135 tests) |
| **P10** | Dedicated payment GET polish, JWT auth | 🔲 Planned |

---

## 16. Open Items (Post-v1)

- JWT authentication & RBAC
- Real Razorpay/Paytm/BHIM/Stripe integration (replace mock strategies)
- Async payment confirmation via webhook
- Redis distributed lock (if horizontal scaling needed)
- Email ticket confirmation

---

## 17. Appendix — Requirements Coverage Checklist

Verify implementation against [REQUIREMENTS.md](./REQUIREMENTS.md) and [README.md — Project Structure](../README.md#project-structure).

- [x] REST API for movies, shows, seats, bookings
- [x] City-scoped catalog browse (mandatory `city` on list/search APIs)
- [x] Admin create/update APIs: movies, theaters (with city), shows (schedule validation), discount codes
- [x] Discovery: theater schedule, movie showtimes (`todayShows`/`upcomingShows`), canonical show search with `showDate`/`dayOfWeek`
- [x] Pricing: pipeline + tiers, 50% weekend surge on premium seats, discount strategies (6 types), convenience fee, GST
- [x] Discount catalog API for user-facing coupon browse
- [x] Mock demo seed (multi-movie same screen/day, Sat/Sun slots for surge testing)
- [x] Fail-safe error handling — all failures return consistent `ErrorResponse` via `GlobalExceptionHandler`
- [x] Mock seed APIs documented in Swagger (tag `6. Mock (dev only)`)
- [x] Show screen schedule conflict validation (`ShowScheduleValidator`, `app.show.turnaround-buffer-minutes`)
- [x] API deduplication: removed custom health module; Actuator only; canonical `GET /v1/shows` for screen showtimes
- [x] Payment and refund invoices; audit list via `GET /v1/bookings/{id}/invoices`
- [x] Theater-level cancellation (`AVAILABLE` / `NOT_AVAILABLE`) with configurable cutoff window
- [x] Partial refund: ticket + ticket GST only
- [x] User booking lists (ongoing / upcomingevents)
- [x] Concurrent seat booking without double-booking
- [x] Modular monolith (SRP packages)
- [x] MySQL schema with constraints
- [x] Orchestrated booking workflow (in-process saga pattern)
- [x] Strategy + Factory + Template Method for payments
- [x] Mock Razorpay, Paytm, BHIM, Stripe with failure scenarios
- [x] Error handling & edge cases documented
- [x] Tradeoffs documented
- [x] Race condition strategy documented
