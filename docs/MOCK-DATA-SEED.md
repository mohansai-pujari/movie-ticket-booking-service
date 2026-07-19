# Mock Data Seed Guide

One-time demo seeding for presentations and local exploration. Loads catalog admin configs from JSON, then simulates user bookings, cancellations, refunds, and invoices.

## Documentation

| Document | Purpose |
|----------|---------|
| [TRADEOFFS.md](./TRADEOFFS.md) | Why mock seed works this way (§7) |
| [API-FLOWS.md §12](./API-FLOWS.md#12-mock-demo-seed) | Client journey for demo seed |

## Prerequisites

- MySQL running with schema from `application.properties`
- `app.mock.enabled=true` in `application.properties` (default in dev)
- **Empty or fresh database** recommended for first run (re-seeding duplicates theater/movie/discount rows)

## Folder layout

```
mock-creations/
├── admin/
│   ├── locations.json       # Mumbai, Delhi (major) + Bangalore, Pune (normal)
│   ├── theaters.json        # 20 theaters (multiplex + single-screen mix)
│   ├── movies.json          # 30 titles with duration/genre/rating
│   └── discount-codes.json  # 12 coupons — 2 per DiscountType
└── user-flow/
    └── bookings.json        # 16 booking/cancel scenarios across users
```

Seat layouts and show schedules are generated in code (`MockSeatLayoutGenerator`, `MockAdminConfigService`) from theater metadata.

## What gets created

### Locations (4)

| City | Tier | Theaters |
|------|------|----------|
| Mumbai | MAJOR | 6 (4 multiplex + 2 single-screen) |
| Delhi | MAJOR | 6 (4 multiplex + 2 single-screen) |
| Bangalore | NORMAL | 4 (2 multiplex + 2 single-screen) |
| Pune | NORMAL | 4 (2 multiplex + 2 single-screen) |

### Theater policies

| Type | Cancellation | Dynamic pricing |
|------|--------------|-----------------|
| All multiplex | `true` | `true` |
| Single-screen (selected) | `true` | `true` |
| Single-screen (selected) | `true` | `false` |
| Single-screen (selected) | `false` | `false` |

### Screens & seats

- **8 large premium screens** (230–250 seats, PLATINUM-only, high price) across major multiplexes
- **Small premium screens** (30–40 seats, PLATINUM-only) on selected multiplex screen 2
- **Standard multiplex screens** (150–180 seats): REGULAR + GOLD + PLATINUM tiers
- **Single-screen** (150–250 seats): REGULAR + GOLD only

### Shows

- **Same day, same screen:** 4 movies on tomorrow at 10:00, 14:00, 18:00, 21:00 (different titles) — spaced to satisfy schedule validation (runtime + 10 min buffer)
- **Day after:** 2 movies at 14:00 and 18:00
- **Next Saturday:** 2 movies at 14:00 and 18:00 (for weekend surge testing at dynamic-pricing theaters)
- **Next Sunday:** 1 movie at 18:00
- Movies rotated from the 30 seeded titles (offset per screen so schedules differ)

Show API responses include **showDate** (`YYYY-MM-DD`) and **dayOfWeek** (`SATURDAY`, `SUNDAY`, etc.) derived from `startTime`.

### Discount codes (12)

| Type | Codes |
|------|-------|
| `PERCENT_ON_TICKET` | PCT10A, PCT15B |
| `FLAT_MIN_TICKETS` | FLAT500A, FLAT300B |
| `FLAT_ON_TOTAL_BILL` | BILL100A, BILL200B |
| `PERCENT_MIN_TICKETS` | PAIR10A, TRIO15B |
| `PERCENT_ON_TOTAL_BILL` | BILLPCT10A, BILLPCT15B |
| `FREE_TICKETS` | FREE1A, FREE2B |

## APIs

All three endpoints are listed in **Swagger UI** under tag **`6. Mock (dev only)`** (`/swagger-ui.html`).

### Step 1 — Admin configs

```http
POST /v1/mock/admin-configs/seed
```

Optional query: `?force=true` (re-runs in-memory registry reset; DB must be clean to avoid duplicates)

**Response:** counts for movies, theaters, screens, shows, discount codes + `theaterKeys` map.

**Status check:**

```http
GET /v1/mock/admin-configs/status
```

### Step 2 — User flows (book / cancel / invoices)

```http
POST /v1/mock/user-flows/seed
```

Requires admin seed first. Creates bookings for 16 demo users with mixed:

- Payment gateways: PAYTM, RAZORPAY, BHIM, STRIPE
- Seat types: REGULAR, GOLD, PLATINUM
- Discount codes (where applicable)
- Cancellations (where theater allows + show is 4h+ ahead)
- Payment invoices on confirm; refund invoices on cancel

**Response:** per-scenario outcomes with `bookingId`, invoice numbers, and notes for skipped cancels.

## Example curl

```bash
# 1. Seed catalog
curl -X POST http://localhost:8080/v1/mock/admin-configs/seed

# 2. Seed bookings
curl -X POST http://localhost:8080/v1/mock/user-flows/seed

# 3. Browse seeded data
curl "http://localhost:8080/v1/theaters?city=Mumbai"
curl "http://localhost:8080/v1/movies?city=Mumbai"
curl "http://localhost:8080/v1/shows?city=Mumbai&screenId=1&date=2026-07-20"
curl "http://localhost:8080/v1/movies/1?city=Mumbai"
curl "http://localhost:8080/v1/discount-codes/catalog?currentlyValid=true"
curl "http://localhost:8080/v1/bookings?userReference=demo-alice-mumbai"
# List response: comma-separated seatLabel per booking; use GET /v1/bookings/{id} for tickets[] detail
```

## Security note

Set `app.mock.enabled=false` in production. Mock endpoints return **`400 VALIDATION_ERROR`** with message `Mock seed APIs are disabled. Set app.mock.enabled=true` when disabled (same shape as all API errors — see [API-DOCUMENTATIONS.md — Error response shape](./API-DOCUMENTATIONS.md#error-response-shape)).

## Additional demo ideas (not auto-seeded)

Consider manually after seed:

- Browse catalog: `GET /v1/theaters?city=Delhi&date=2026-07-20`
- Screen day schedule: `GET /v1/shows?city=Mumbai&screenId={id}&date=2026-07-20` (multiple movies same day)
- Movie showtimes: `GET /v1/movies/{id}?city=Mumbai`
- Weekend surge: filter shows where `dayOfWeek` is `SATURDAY` or `SUNDAY`; book GOLD at Mumbai/Delhi multiplex
- Seat map: `GET /v1/shows/{showId}/seats`
- Payment lookup: `GET /v1/bookings/{id}/payment?userReference=...`
- Invoice list: `GET /v1/bookings/{id}/invoices?userReference=...`
- Failed payment demo: enable `app.booking.mock-payment-failure-enabled=true` and book with `simulateFailure`

## Troubleshooting

| Issue | Fix |
|-------|-----|
| `Mock seed APIs are disabled` | Set `app.mock.enabled=true` |
| `already seeded` | Use fresh DB or restart app with truncated tables |
| `SCREEN_SCHEDULE_CONFLICT` on manual show create | Another show blocks that screen window — pick a non-overlapping `startTime` or adjust `app.show.turnaround-buffer-minutes` |
| Cancel skipped in outcome | Theater has `cancellationEnabled=false` (by design for Eros, Sagar, Alka) |
| User flow before admin | Run admin seed first |
