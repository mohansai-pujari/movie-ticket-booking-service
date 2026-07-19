# Entity Reference

Database entities for the Movie Ticket Booking Service. All domain entities extend **`BaseEntity`** (`id`, `created_at`, `updated_at`).

## Documentation

| Document | Purpose |
|----------|---------|
| [README.md](../README.md) | Setup, run, project structure |
| [ENTITIES.md](./ENTITIES.md) | Entity catalog, keys, indexes (you are here) |
| [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md) | REST API contracts |
| [REQUIREMENTS.md](./REQUIREMENTS.md) | Business requirements, API scope, NFRs |
| [TRADEOFFS.md](./TRADEOFFS.md) | Design tradeoffs |
| [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md) | Architecture and schema design |
| [API-FLOWS.md](./API-FLOWS.md) | Client journeys and call order |

---

## Entity order (dependency flow)

```
movies ──┐
theaters ── screens ── seats ──┐
                                ├── shows ── show_seats
discount_codes                  │
                                └── bookings ── booking_seats
                                         ├── payments
                                         ├── invoices
                                         └── booking_workflow_step_logs
```

---

## BaseEntity (mapped superclass)

| | |
|---|---|
| **Table** | — (inherited by all entities below) |
| **PK** | `id` BIGINT AUTO_INCREMENT |
| **Columns** | `created_at`, `updated_at` |
| **Role** | Auto-generated primary key and audit timestamps |

---

## 1. `movies`

| | |
|---|---|
| **Entity** | `Movie` |
| **Function** | Movie catalog (title, duration, genre, rating) |
| **PK** | `id` |
| **FK** | — |
| **Unique** | — |
| **Indexes** | PK on `id` |

---

## 2. `theaters`

| | |
|---|---|
| **Entity** | `Theater` |
| **Function** | Venue; **city** for location-scoped catalog; flags for dynamic pricing and cancellation |
| **PK** | `id` |
| **FK** | — |
| **Unique** | — |
| **Indexes** | PK on `id`; filter index recommended on `city` |

---

## 3. `screens`

| | |
|---|---|
| **Entity** | `Screen` |
| **Function** | Auditorium within a theater |
| **PK** | `id` |
| **FK** | `theater_id` → `theaters.id` |
| **Unique** | `(theater_id, screen_number)` |
| **Indexes** | PK on `id`; FK index on `theater_id` |

---

## 4. `seats`

| | |
|---|---|
| **Entity** | `Seat` |
| **Function** | Physical seat on a screen; category (`REGULAR` / `GOLD` / `PLATINUM`) and base price |
| **PK** | `id` |
| **FK** | `theater_id` → `theaters.id`, `screen_id` → `screens.id` |
| **Unique** | `(screen_id, row_label, seat_number)` |
| **Indexes** | PK on `id`; FK indexes on `theater_id`, `screen_id` |

---

## 5. `shows`

| | |
|---|---|
| **Entity** | `Show` |
| **Function** | Showtime linking movie + theater + screen |
| **PK** | `id` |
| **FK** | `movie_id` → `movies.id`, `theater_id` → `theaters.id`, `screen_id` → `screens.id` |
| **Unique** | — |
| **Indexes** | PK on `id`; FK indexes on `movie_id`, `theater_id`, `screen_id`; recommended `(theater_id, start_time)`, `(movie_id, start_time)` for city-scoped search |

---

## 6. `discount_codes`

| | |
|---|---|
| **Entity** | `DiscountCode` |
| **Function** | Promotional coupons applied at booking; catalog fields for client display |
| **PK** | `id` |
| **FK** | — |
| **Unique** | `code` |
| **Indexes** | PK on `id`; unique index on `code` |
| **Notable columns** | `description`, `criteria`, `discount_type`, thresholds (`min_tickets`, `min_bill_amount`, …), validity window |

---

## 7. `bookings`

| | |
|---|---|
| **Entity** | `Booking` |
| **Function** | User reservation; pricing snapshot, status, idempotency |
| **PK** | `id` |
| **FK** | `show_id` → `shows.id`, `seat_id` → `seats.id` (primary seat; multi-seat via `booking_seats`) |
| **Unique** | `idempotency_key` (nullable) |
| **Indexes** | PK on `id`; FK indexes on `show_id`, `seat_id`; unique on `idempotency_key` |

---

## 8. `booking_seats`

| | |
|---|---|
| **Entity** | `BookingSeat` |
| **Function** | Join table for multi-seat bookings; source of truth for all seats in API `tickets[]` / list `seatLabel` |
| **PK** | `id` |
| **FK** | `booking_id` → `bookings.id`, `seat_id` → `seats.id` |
| **Unique** | `(booking_id, seat_id)` |
| **Indexes** | PK on `id`; FK indexes on `booking_id`, `seat_id` |

---

## 9. `show_seats`

| | |
|---|---|
| **Entity** | `ShowSeat` |
| **Function** | Per-show seat availability (`AVAILABLE` / `HELD` / `BOOKED`); concurrency control |
| **PK** | `id` |
| **FK** | `show_id` → `shows.id`, `seat_id` → `seats.id`, `booking_id` → `bookings.id` (nullable) |
| **Unique** | `(show_id, seat_id)` |
| **Other** | `version` — optimistic lock |
| **Indexes** | PK on `id`; FK indexes on `show_id`, `seat_id`, `booking_id`; unique on `(show_id, seat_id)` |

---

## 10. `payments`

| | |
|---|---|
| **Entity** | `Payment` |
| **Function** | Charge and refund payment records (separate rows per type) |
| **PK** | `id` |
| **FK** | `booking_id` → `bookings.id`, `original_payment_id` → `payments.id` (REFUND only) |
| **Unique** | `(booking_id, type)` — one `CHARGE` and one `REFUND` per booking |
| **Indexes** | PK on `id`; FK indexes on `booking_id`, `original_payment_id`; unique on `(booking_id, type)` |

---

## 11. `invoices`

| | |
|---|---|
| **Entity** | `Invoice` |
| **Function** | Immutable billing snapshot (`PAYMENT` / `REFUND`); audit trail |
| **PK** | `id` |
| **FK** | `booking_id` → `bookings.id` |
| **Unique** | `invoice_number` |
| **Indexes** | PK on `id`; FK index on `booking_id`; unique on `invoice_number` |

---

## 12. `booking_workflow_step_logs`

| | |
|---|---|
| **Entity** | `BookingWorkflowStepLog` |
| **Function** | Append-only workflow step audit (validate → lock → pay → confirm) |
| **PK** | `id` |
| **FK** | `booking_id` → `bookings.id` (nullable) |
| **Unique** | — |
| **Indexes** | PK on `id`; FK index on `booking_id` |

---

## Quick reference — constraints only

| Table | PK | Foreign keys | Unique constraints |
|-------|----|--------------|-------------------|
| `movies` | `id` | — | — |
| `theaters` | `id` | — | — |
| `screens` | `id` | `theater_id` | `(theater_id, screen_number)` |
| `seats` | `id` | `theater_id`, `screen_id` | `(screen_id, row_label, seat_number)` |
| `shows` | `id` | `movie_id`, `theater_id`, `screen_id` | — |
| `discount_codes` | `id` | — | `code` |
| `bookings` | `id` | `show_id`, `seat_id` | `idempotency_key` |
| `booking_seats` | `id` | `booking_id`, `seat_id` | `(booking_id, seat_id)` |
| `show_seats` | `id` | `show_id`, `seat_id`, `booking_id` | `(show_id, seat_id)` |
| `payments` | `id` | `booking_id`, `original_payment_id` | `(booking_id, type)` |
| `invoices` | `id` | `booking_id` | `invoice_number` |
| `booking_workflow_step_logs` | `id` | `booking_id` | — |

---

## Changelog

| Date | Change |
|------|--------|
| 2026-07-20 | Doc sync — show schedule validation is application-layer; no schema change |
| 2026-07-19 | Doc sync — no schema change; error handling and Swagger are application-layer only |
| 2026-07-19 | **`city`** on theaters; recommended index on `theaters.city`; show search indexes `(theater_id, start_time)`, `(movie_id, start_time)` |
| 2026-07-19 | Seat categories **REGULAR**, **GOLD**, **PLATINUM** |
| 2026-07-19 | Initial entity reference |
