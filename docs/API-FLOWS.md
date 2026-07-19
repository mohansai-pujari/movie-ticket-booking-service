# API Flows — When to Use Which API

Step-by-step guides for common client journeys. For request/response contracts, field definitions, and error codes, see [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md).

## Documentation

| Document | Purpose |
|----------|---------|
| [README.md](../README.md) | Setup, run, Docker, project structure |
| [REQUIREMENTS.md](./REQUIREMENTS.md) | Business requirements, API scope, NFRs |
| [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md) | Architecture, schema, patterns, booking workflow, tradeoffs |
| [TRADEOFFS.md](./TRADEOFFS.md) | Design tradeoffs — architecture, API, pricing choices |
| [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md) | API contracts, payloads, status codes, edge cases |
| [API-FLOWS.md](./API-FLOWS.md) | **When to call which API, in what order** (you are here) |
| [ENTITIES.md](./ENTITIES.md) | Database entities, PK/FK, indexes |

**Base URL:** `http://localhost:8080`

---

## Quick reference — which API when?

| Goal | APIs to use (in order) | Flow |
|------|------------------------|------|
| **Admin: seed catalog** | Movie → Theater+city → Bulk seats → Show → Discount | [§0 Admin catalog setup](#0-admin-catalog-setup) |
| **Movie detail + showtimes** | `GET /v1/movies/{id}?city=` → Seats → Book | [§1b Movie-first browse](#1b-movie-first-browse-with-showtimes) |
| **Screen showtimes on a day** | `GET /v1/shows?city=&screenId=&date=` | [§1c Screen-day schedule](#1c-screen-day-schedule) |
| **Weekend surge testing** | Check `dayOfWeek` on shows → book GOLD on Sat/Sun | [§1d Weekend surge demo](#1d-weekend-surge-demo) |
| **Browse coupon catalog** | `GET /v1/discount-codes/catalog` | [§11 Discount catalog](#11-discount-catalog-browse) |
| **Demo seed (local)** | Mock admin seed → mock user-flow seed | [§12 Mock demo seed](#12-mock-demo-seed) |
| Book a ticket (first time) | Movies (**city**) → Shows (**city**) → **Seats** → **POST booking** → Invoice | [§1 Happy-path booking](#1-happy-path-booking-new-ticket) |
| Browse by theater schedule | Theaters (**city**) → Schedule (**city+date**) → Seats | [§1a Theater-first browse](#1a-theater-first-browse) |
| Check if theater allows cancel | **GET theater** (`cancellation: AVAILABLE`) | [§1](#1-happy-path-booking-new-ticket) |
| Book multiple seats (mixed tiers OK) | Same as above; use `seatIds[]` on POST → `tickets[]` on GET detail | [§1](#1-happy-path-booking-new-ticket) |
| Retry after network timeout | **POST booking** with same `Idempotency-Key` | [§2 Idempotent retry](#2-idempotent-retry-after-timeout) |
| Seat taken — pick another | **GET seats** again → **POST booking** | [§3 Seat unavailable recovery](#3-seat-unavailable-recovery) |
| Payment failed — try again | **GET booking** (optional) → **POST booking** (new seat/key) | [§4 Payment failure recovery](#4-payment-failure-recovery) |
| Check booking after purchase | **GET booking by id** | [§5 View booking details](#5-view-booking-details) |
| Payment / refund records | **GET .../payment** (`type=CHARGE` or `REFUND`) | [§5a Payment records](#5a-payment-records) |
| Download receipt | **GET invoice** (`type=PAYMENT`) | [§6 Payment invoice](#6-payment-invoice-receipt) |
| Audit all invoices | **GET .../invoices** | [§6a Invoice audit](#6a-invoice-audit-list) |
| My tickets — happening now | **GET bookings** (default filter) | [§7 User bookings — ongoing](#7-user-bookings--ongoing-default) |
| My tickets — upcoming | **GET bookings** + `eventFilter=upcomingevents` | [§8 User bookings — upcoming](#8-user-bookings--upcoming) |
| Cancel and refund | **DELETE booking** → **GET invoice** (`type=REFUND`) | [§9 Cancel booking](#9-cancel-booking-with-refund) |
| Health / smoke test | **GET /actuator/health** | [§10 Ops & health](#10-ops--health) |

---

## API dependency map

```mermaid
flowchart TD
    subgraph browse["Browse (read-only)"]
        H[GET /actuator/health]
        M["GET /v1/movies?city="]
        MD[GET /v1/movies/id]
        TL["GET /v1/theaters?city="]
        T[GET /v1/theaters/id]
        SCH["GET /v1/theaters/id/schedule?city=&date="]
        S["GET /v1/shows?city=&movieId="]
        SD[GET /v1/shows/id]
        ST[GET /v1/shows/id/seats]
    end

    subgraph admin["Admin setup"]
        PM[POST /v1/movies]
        PT[POST /v1/theaters]
        PB[POST bulk seats]
        PS[POST /v1/shows]
        PD[POST /v1/discount-codes]
    end

    subgraph book["Book (write)"]
        B[POST /v1/bookings]
    end

    subgraph after["After booking"]
        BG[GET /v1/bookings/id]
        BL[GET /v1/bookings?userReference=]
        PAY[GET /v1/bookings/id/payment]
        INV[GET /v1/bookings/id/invoice]
        INVS[GET /v1/bookings/id/invoices]
        CAN[DELETE /v1/bookings/id]
    end

    PM --> PT --> PB --> PS
    M --> S
    TL --> SCH --> SD
    MD --> S
    T --> S
    S --> SD
    SD --> ST
    ST --> B
    B --> BG
    B --> INV
    B --> BL
    BG --> PAY
    BG --> INV
    BG --> INVS
    BG --> CAN
    CAN --> INV
    CAN --> PAY
```

**Rule of thumb:** Always pass **`city`** on catalog list APIs. Complete the **browse chain** (movie → show → seats, or theater schedule → show → seats) before `POST /v1/bookings`. Never book without checking the seat map first — status can change due to other users or expired holds.

---

## 0. Admin catalog setup

**Use when:** Seeding or extending the catalog (no auth in v1 — treat as admin-only in production).

### Step order

| Step | API | Why |
|------|-----|-----|
| 1 | `POST /v1/movies` | Create movie; note auto-generated `id` |
| 2 | `POST /v1/theaters` | Create theater with **`city`**, screens auto-provisioned |
| 3 | `POST /v1/theaters/{id}/screens/{screenId}/seats/bulk` | Seat layout (REGULAR/GOLD/PLATINUM) |
| 4 | `POST /v1/shows` | Schedule showtime (movie + theater + screen); **screen must be free** for runtime + buffer |
| 4b | `PUT /v1/shows/{id}` | Reschedule or change movie/screen (same conflict rules) |
| 5 | `POST /v1/discount-codes` | Optional promotional codes |

```bash
curl -X POST http://localhost:8080/v1/movies -H "Content-Type: application/json" \
  -d '{"title":"Inception","durationMinutes":148,"genre":"Sci-Fi"}'

curl -X POST http://localhost:8080/v1/theaters -H "Content-Type: application/json" \
  -d '{"name":"PVR Phoenix","address":"Lower Parel","city":"Mumbai","theaterType":"MULTIPLEX","screenCount":2}'

curl -X POST http://localhost:8080/v1/shows -H "Content-Type: application/json" \
  -d '{"movieId":1,"theaterId":1,"screenId":1,"startTime":"2026-08-01T18:00:00"}'
```

**Schedule rule:** Each show blocks the screen for `startTime + movie.durationMinutes + app.show.turnaround-buffer-minutes` (default **10** min). Overlap → `409 SCREEN_SCHEDULE_CONFLICT`. Example: 120 min movie at 10:00 blocks until 12:10; next show may start at 12:10.

---

## 1. Happy-path booking (new ticket)

**Use when:** User wants to buy one or more tickets for a future show.

### Step order

| Step | API | Why |
|------|-----|-----|
| 0 | *(Client picks city)* | All catalog lists require `city` (e.g. `Mumbai`); **date defaults to today** |
| 1 | `GET /v1/movies?city={city}` | List movies playing in that city |
| 2 | `GET /v1/shows?city={city}&movieId={movieId}` | List showtimes for that movie |
| 3 | `GET /v1/shows/{showId}` | *(Optional)* Confirm show details (time, price, theater) |
| 4 | `GET /v1/shows/{showId}/seats` | **Required before booking** — see `AVAILABLE` seats, categories, and per-seat pricing |
| 5 | `POST /v1/bookings` | Lock seat(s), pay (mock: RAZORPAY/PAYTM/BHIM/STRIPE), confirm |
| 6 | `GET /v1/bookings/{id}/invoice?userReference=...` | *(Optional)* Fetch formal payment receipt |

### Flow diagram

```mermaid
sequenceDiagram
    participant U as Client
    participant API as Booking Service

    U->>API: GET /v1/movies?city=Mumbai
    API-->>U: movie list

    U->>API: GET /v1/shows?city=Mumbai&movieId=1
    API-->>U: showtimes

    U->>API: GET /v1/shows/1/seats
    API-->>U: seat map (AVAILABLE / HELD / BOOKED)

    Note over U: User selects seat(s), gateway, optional discountCode

    U->>API: POST /v1/bookings (+ Idempotency-Key)
    API-->>U: 201 CONFIRMED + bookingId + pricing

    U->>API: GET /v1/bookings/10/invoice?userReference=user-42
    API-->>U: 200 PAYMENT invoice
```

### Example sequence

```bash
# 0: User selects city Mumbai
# 1–2: Browse
curl "http://localhost:8080/v1/movies?city=Mumbai"
curl "http://localhost:8080/v1/shows?city=Mumbai&movieId=1"

# 3–4: Pick show and seats
curl http://localhost:8080/v1/shows/1/seats

# 5: Book (single seat)
curl -X POST http://localhost:8080/v1/bookings \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: booking-001" \
  -d '{
    "userReference": "user-42",
    "showId": 1,
    "seatId": 1,
    "paymentGateway": "PAYTM",
    "discountCode": "SAVE10"
  }'

# Multi-seat: use seatIds instead of seatId
# "seatIds": [1, 2, 3]

# 6: Receipt (optional)
curl "http://localhost:8080/v1/bookings/10/invoice?userReference=user-42"
```

### What happens on POST (internal, single call)

The client sends **one** `POST /v1/bookings`. The server runs the full booking workflow internally:

1. Validate show, seat(s), discount, pricing
2. Lock seat(s) (`HELD`)
3. Create booking record
4. Process mock payment
5. Confirm booking (`CONFIRMED`), mark seats `BOOKED`, generate payment invoice

You do **not** call separate lock/pay/confirm APIs — they are not exposed.

---

## 1a. Theater-first browse

**Use when:** User picks a city and browses theaters or a daily schedule (BookMyShow-style).

| Step | API | Why |
|------|-----|-----|
| 1 | `GET /v1/theaters?city={city}` | List theaters; optional `movieId`, `date`, `name` |
| 2 | `GET /v1/theaters/{id}/schedule?city={city}` | Screens + showtimes for **today** (or pass `date=`) |
| 3 | `GET /v1/shows/{showId}/seats` | Pick seats, then `POST /v1/bookings` |

Alternative paths:

- `GET /v1/theaters/{id}/movies?city={city}` — movies at one theater
- `GET /v1/shows?city={city}&screenId={id}&date=` — showtimes on one screen

---

## 1b. Movie-first browse with showtimes

**Use when:** User opens a movie detail page and needs today's and upcoming showtimes in one call.

| Step | API | Why |
|------|-----|-----|
| 1 | `GET /v1/movies?city={city}` | List movies playing in city |
| 2 | `GET /v1/movies/{id}?city={city}&date=&screenId=&theaterId=` | Movie metadata + **`todayShows`** + **`upcomingShows`** |
| 3 | `GET /v1/shows/{showId}/seats` | Seat map + pricing preview |
| 4 | `POST /v1/bookings` | Book selected seat(s) |

Optional filters on step 2:

- `screenId` — only showtimes on that screen
- `theaterId` — only showtimes at that theater
- `date` — calendar day for `todayShows` (defaults to today); `upcomingShows` starts from next day

```bash
curl "http://localhost:8080/v1/movies/5?city=Mumbai"
curl "http://localhost:8080/v1/movies/5?city=Mumbai&screenId=12&date=2026-07-26"
```

---

## 1c. Screen-day schedule

**Use when:** You know the screen and date and want all movies playing that day (multi-movie same screen).

| Step | API | Why |
|------|-----|-----|
| 1 | `GET /v1/screens?city={city}&theaterId={id}` | Resolve `screenId` |
| 2 | `GET /v1/shows?city={city}&screenId={id}&date=YYYY-MM-DD` | All showtimes on that screen for the day |

Each show includes **`showDate`** and **`dayOfWeek`** (e.g. `SATURDAY`) for surge testing.

Alternative: `GET /v1/theaters/{id}/schedule?city={city}&date=` groups by screen with nested shows.

---

## 1d. Weekend surge demo

**Use when:** Testing dynamic pricing on Saturday/Sunday at theaters with `dynamicPricingEnabled=true`.

| Step | Action |
|------|--------|
| 1 | Seed or find a show where response `dayOfWeek` is `SATURDAY` or `SUNDAY` |
| 2 | Confirm theater has dynamic pricing (multiplex in mock seed) |
| 3 | `GET /v1/shows/{id}/seats` — compare GOLD/PLATINUM preview vs weekday |
| 4 | `POST /v1/bookings` with GOLD seat — verify `weekendSurgeApplied: true` in pricing |

Mock seed creates **next Saturday/Sunday** slots per screen. Use:

```bash
curl "http://localhost:8080/v1/shows?city=Mumbai&screenId=3" | jq '.[] | {id, showDate, dayOfWeek, startTime}'
```

Surge formula: `ticket × tier_multiplier × (1 + weekend_surge_percent/100)` — default **50%** on premium tiers only.

---

## 2. Idempotent retry after timeout

**Use when:** Client sent `POST /v1/bookings` but got no response (network drop, timeout). Unsure if booking succeeded.

### Step order

| Step | API | Why |
|------|-----|-----|
| 1 | `POST /v1/bookings` | **Same** `Idempotency-Key` and **same** request body as the original attempt |
| 2 | `GET /v1/bookings/{id}` | *(If needed)* Inspect status if response is ambiguous |

### Rules

- Reuse the **exact** `Idempotency-Key` from the first attempt.
- Request body must match (including `discountCode`, `seatIds`, etc.).
- Server returns the **existing** booking without re-locking or double-charging.
- Works for `CONFIRMED`, `PAYMENT_FAILED`, or other terminal/persisted states from the first run.

### Do not

- Generate a new `Idempotency-Key` for a retry — that creates a **second** booking attempt.
- Change seats or discount on retry with the same key — returns validation/idempotency mismatch error.

```bash
# Retry with SAME key and SAME body
curl -X POST http://localhost:8080/v1/bookings \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: booking-001" \
  -d '{ ... same payload ... }'
```

---

## 3. Seat unavailable recovery

**Use when:** `POST /v1/bookings` returns `409 SEAT_UNAVAILABLE` (seat already `HELD` or `BOOKED`).

### Step order

| Step | API | Why |
|------|-----|-----|
| 1 | `GET /v1/shows/{showId}/seats` | Refresh seat map — pick another `AVAILABLE` seat |
| 2 | `POST /v1/bookings` | New attempt with **new** `Idempotency-Key` and different seat(s) |

### Notes

- `HELD` seats may become `AVAILABLE` after hold TTL (default 5 minutes) if payment never completed.
- Always refresh the seat map; do not assume the previous read is still valid.

---

## 4. Payment failure recovery

**Use when:** `POST /v1/bookings` returns `402 PAYMENT_FAILED`. Seat is released; booking may be stored as `PAYMENT_FAILED`.

### Step order

| Step | API | Why |
|------|-----|-----|
| 1 | `GET /v1/shows/{showId}/seats` | Confirm seat is `AVAILABLE` again |
| 2 | `POST /v1/bookings` | New booking with **new** `Idempotency-Key`, fix payment issue or change gateway |

### Do not

- Retry with the same `Idempotency-Key` expecting a re-payment — idempotency returns the failed booking as-is.

Optional: `GET /v1/bookings/{id}` to inspect `payment.failureCode` before retrying.

---

## 5. View booking details

**Use when:** User or support needs full booking + payment + pricing snapshot.

| Step | API | When |
|------|-----|------|
| 1 | `GET /v1/bookings/{id}` | Anytime after booking id is known — includes `tickets[]` for all seats |

No `userReference` required on this endpoint (v1 — no auth). Returns same shape as POST success response.

Optional: `GET /v1/bookings/{id}/payment?type=CHARGE` for full payment record with amount and timestamps.

```bash
curl http://localhost:8080/v1/bookings/10
curl "http://localhost:8080/v1/bookings/10/payment"
```

---

## 5a. Payment records

**Use when:** Need dedicated charge or refund payment row (separate from nested `payment` on booking).

| Step | API | When |
|------|-----|------|
| 1 | `GET /v1/bookings/{id}/payment` | Default `type=CHARGE` — original payment |
| 2 | `GET /v1/bookings/{id}/payment?type=REFUND` | After cancellation — refund record |

Charge and refund are **separate DB rows**. Cancelling does not modify the charge record.

```bash
curl "http://localhost:8080/v1/bookings/10/payment"
curl "http://localhost:8080/v1/bookings/10/payment?type=REFUND"
```

---

## 6. Payment invoice (receipt)

**Use when:** User needs a downloadable/printable bill after successful booking.

### Prerequisites

- Booking status is `CONFIRMED`
- Payment invoice is auto-created on confirmation (no separate “generate invoice” call)

| Step | API | When |
|------|-----|------|
| 1 | `GET /v1/bookings/{id}/invoice?userReference=...` | After `CONFIRMED`; default `type=PAYMENT` |

```bash
curl "http://localhost:8080/v1/bookings/10/invoice?userReference=user-42"
# explicit: &type=PAYMENT
```

**403** if `userReference` does not match booking owner.

---

## 6a. Invoice audit (list all)

**Use when:** Support or audit needs both PAYMENT and REFUND invoices for a booking.

| Step | API | When |
|------|-----|------|
| 1 | `GET /v1/bookings/{id}/invoices?userReference=...` | After booking; returns all persisted invoices ordered by issue time |

```bash
curl "http://localhost:8080/v1/bookings/10/invoices?userReference=user-42"
```

## 7. User bookings — ongoing (default)

**Use when:** “My tickets for shows that have **started** but not ended yet” (e.g. user is at the theater).

| Step | API | When |
|------|-----|------|
| 1 | `GET /v1/bookings?userReference=...` | Omit `eventFilter` — defaults to **ongoing** |

```bash
curl "http://localhost:8080/v1/bookings?userReference=user-42"
```

Returns summary list: movie, theater, comma-separated seat labels (all seats in booking), show times, dominant pricing tier, total price. For per-seat category and full pricing, use `GET /v1/bookings/{id}`.

---

## 8. User bookings — upcoming

**Use when:** “My future tickets” — shows that have **not started** yet.

| Step | API | When |
|------|-----|------|
| 1 | `GET /v1/bookings?userReference=...&eventFilter=upcomingevents` | Before show start time |

```bash
curl "http://localhost:8080/v1/bookings?userReference=user-42&eventFilter=upcomingevents"
```

### Ongoing vs upcoming

| Filter | Show timing |
|--------|-------------|
| *(default / ongoing)* | `showStartTime <= now < showEndTime` |
| `upcomingevents` | `showStartTime > now` |

Only **CONFIRMED** bookings appear in these lists.

---

## 9. Cancel booking with refund

**Use when:** User wants to cancel a confirmed booking and receive a refund (mock).

### Prerequisites (all required)

1. Booking status = `CONFIRMED`
2. `userReference` matches booking owner
3. Theater `cancellation` = **`AVAILABLE`** (`GET /v1/theaters/{id}` — from `cancellationEnabled`)
4. Current time is at least **4 hours** before show start (`app.booking.cancel-min-hours-before-show`)

### Refund amount

Only **ticket + ticket GST** is refunded. Convenience fee and its GST are kept.

Example: paid ₹257.83 → refund ₹236.00.

### Step order

| Step | API | Why |
|------|-----|-----|
| 1 | `GET /v1/theaters/{theaterId}` | *(Optional)* Confirm `cancellation: AVAILABLE` |
| 2 | `GET /v1/bookings/{id}` | *(Optional)* Verify `CONFIRMED` and show time |
| 3 | `DELETE /v1/bookings/{id}?userReference=...` | Cancel; creates REFUND payment + invoice; `refundAmount` in response |
| 4 | `GET /v1/bookings/{id}/invoice?userReference=...&type=REFUND` | Full refund invoice |
| 5 | `GET /v1/bookings/{id}/invoices?userReference=...` | *(Optional)* Audit — both PAYMENT and REFUND invoices |

```bash
curl -X DELETE "http://localhost:8080/v1/bookings/10?userReference=user-42"

curl "http://localhost:8080/v1/bookings/10/invoice?userReference=user-42&type=REFUND"
```

### After cancel

- Do **not** call POST again for the same seats without checking the seat map — seats should be `AVAILABLE`.
- PAYMENT invoice unchanged; REFUND invoice and REFUND payment record created separately.
- CHARGE payment record stays `SUCCESS` with full amount; REFUND payment record has partial refund amount.

---

## 10. Ops health (Actuator only)

**Use when:** Load balancer probe, deployment smoke test, or verifying service is up.

There is **no `/v1/health`** and **no custom health code** in the repo. Use Spring Actuator:

| API | Purpose |
|-----|---------|
| `GET /actuator/health` | Service + DB connectivity (not in Swagger) |

No ordering dependency with booking flows.

```bash
curl http://localhost:8080/actuator/health
```

---

## 11. Discount catalog browse

**Use when:** Displaying available coupons to users before booking.

| Step | API | Why |
|------|-----|-----|
| 1 | `GET /v1/discount-codes/catalog?currentlyValid=true` | Enriched coupons: description, criteria, benefit summary, voucher type |

Admin raw list (no display metadata): `GET /v1/discount-codes?active=true`.

Apply at booking: pass `discountCode` on `POST /v1/bookings`.

---

## 12. Mock demo seed

**Use when:** First-time local demo with 20 theaters, 30 movies, multi-movie schedules, and sample bookings.

| Step | API | Prerequisites |
|------|-----|---------------|
| 1 | `POST /v1/mock/admin-configs/seed` | `app.mock.enabled=true`, fresh DB recommended |
| 2 | `GET /v1/mock/admin-configs/status` | Optional — verify seed counts |
| 3 | `POST /v1/mock/user-flows/seed` | Step 1 completed |
| 3 | Browse | `GET /v1/theaters?city=Mumbai`, `GET /v1/shows?city=Mumbai&screenId=…` |

See [MOCK-DATA-SEED.md](./MOCK-DATA-SEED.md) for full layout (Sat/Sun surge slots, 4 movies same screen/day). All mock endpoints are in Swagger under **`6. Mock (dev only)`**.

---

## Flow decision tree

```mermaid
flowchart TD
    Start([User opens app]) --> City[Select city]
    City --> Browse{Has movie + show + seat?}
    Browse -->|No| M["GET /v1/movies?city="]
    M --> S["GET /v1/shows?city=&movieId="]
    S --> ST[GET /v1/shows/id/seats]
    Browse -->|Theater browse| TL["GET /v1/theaters?city="]
    TL --> SCH["GET /v1/theaters/id/schedule?city=&date="]
    SCH --> ST
    Browse -->|Yes| ST

    ST --> Book[POST /v1/bookings]
    Book -->|201 CONFIRMED| After{What next?}
    Book -->|409 SEAT_UNAVAILABLE| ST
    Book -->|402 PAYMENT_FAILED| ST
    Book -->|Timeout / no response| Retry{Same Idempotency-Key?}
    Retry -->|Yes| Book
    Retry -->|No| BookNew[POST with new key — risk duplicate]

    After -->|Receipt| INV[GET .../invoice]
    After -->|My tickets| LIST[GET /v1/bookings]
    After -->|Cancel| CAN[DELETE /v1/bookings/id]
    CAN --> RINV[GET .../invoice?type=REFUND]
```

---

## Common mistakes

| Mistake | Correct approach |
|---------|------------------|
| List movies/shows without `city` | Always pass `?city=Mumbai` (or user's city) — returns `400` without it |
| Use removed `/v1/screens/{id}/shows` | Use `GET /v1/shows?city=&screenId=&date=` |
| Use removed `/v1/theaters/{id}/screens` | Use `GET /v1/theaters/{id}` (nested screens) or `GET /v1/screens?city=&theaterId=` |
| Use removed `/v1/health` or `health/` package | Use `GET /actuator/health` (ops only, not `/v1/`) |
| Expect all future shows when `date` omitted | Default is **today only** — use movie `upcomingShows` or search from tomorrow |
| Schedule overlapping shows on same screen | Respect blocked window or get `409 SCREEN_SCHEDULE_CONFLICT` |
| Update show into another show's window | `PUT /v1/shows/{id}` returns `409 SCREEN_SCHEDULE_CONFLICT` |
| New idempotency key on timeout retry | Reuse same `Idempotency-Key` + same body |
| Same idempotency key after payment failure | Use **new** key; refresh seat map |
| Invoice before confirmation | Wait for `201` with `status: CONFIRMED` |
| Cancel without checking theater flag | Expect `422 CANCELLATION_NOT_ENABLED` if disabled |
| Cancel inside 4h window | Expect `422 CANCELLATION_WINDOW_CLOSED` |
| `GET /v1/bookings` without `userReference` | Query param is **required** |
| Expect Spring HTML error page on failure | All errors return JSON **`ErrorResponse`** — see [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md#error-response-shape) |

---

## Related reading

- Payload fields and error codes: [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md)
- Booking workflow, locking, concurrency: [DESIGNDOCUMENTATION.md §6–§8](./DESIGNDOCUMENTATION.md#6-booking-workflow-orchestration--monolith)
- Design tradeoffs: [TRADEOFFS.md](./TRADEOFFS.md)
- Mock seed guide: [MOCK-DATA-SEED.md](./MOCK-DATA-SEED.md)

---

## Changelog

| Date | Change |
|------|--------|
| 2026-07-20 | **Show schedule validation** — create/update checks screen blocked window; `PUT /v1/shows/{id}`; `app.show.turnaround-buffer-minutes` |
| 2026-07-19 | **Fail-safe errors** — all API failures return consistent `ErrorResponse`; see [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md#error-response-shape) |
| 2026-07-19 | **Mock APIs in Swagger** — tag `6. Mock (dev only)`; status endpoint in seed flow |
| 2026-07-19 | **Show `showDate`/`dayOfWeek`**; movie detail `todayShows`/`upcomingShows`; mock multi-movie schedules; pricing pipeline + discount strategies |
| 2026-07-19 | **Health module removed** — no `/v1/health`, no `health/` Java package; Actuator only |
| 2026-07-19 | **API dedup**: removed `/v1/theaters/{id}/screens`, `/v1/screens/{id}/shows` |
| 2026-07-19 | **TRADEOFFS.md** added; discount catalog API; mock seed APIs documented |
| 2026-07-19 | **Default date = today** when `date` omitted on browse APIs |
| 2026-07-19 | **City-scoped discovery**: mandatory `city` on browse APIs; admin setup flow §0; theater schedule §1a |
| 2026-07-19 | **Admin create APIs**: POST movies, shows, discount-codes; theater requires `city` |
| 2026-07-19 | Seat categories: REGULAR, GOLD, PLATINUM |
| 2026-07-19 | Theater cancellation AVAILABLE/NOT_AVAILABLE; STRIPE; partial refund; payment/invoice audit APIs |
| 2026-07-19 | API paths updated from `/api/` to `/v1/` |
| 2026-07-19 | Initial API flow guide: happy path, retry, recovery, invoice, user lists, cancel |
