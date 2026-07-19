# API Documentations

Human-readable API reference for the Movie Ticket Booking Service. For interactive exploration, use [Swagger UI](http://localhost:8080/swagger-ui.html).

## Documentation

| Document | Purpose |
|----------|---------|
| [README.md](../README.md) | Setup, run, Docker, project structure |
| [REQUIREMENTS.md](./REQUIREMENTS.md) | Business requirements, API scope, NFRs |
| [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md) | Architecture, schema, patterns, booking workflow, tradeoffs |
| [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md) | API contracts, payloads, status codes, edge cases (you are here) |
| [TRADEOFFS.md](./TRADEOFFS.md) | Design tradeoffs — rationale for key decisions |
| [MOCK-DATA-SEED.md](./MOCK-DATA-SEED.md) | Demo DB seed guide |
| [ENTITIES.md](./ENTITIES.md) | Database entities, PK/FK, indexes |
| [API-FLOWS.md](./API-FLOWS.md) | When to use which API, step order, client journeys |

**Base URL:** `http://localhost:8080`

All business endpoints are versioned under **`/v1/`** (e.g. `/v1/movies`, `/v1/bookings`). Future breaking changes will ship under `/v2/`, etc. Actuator and OpenAPI paths (`/actuator/*`, `/api-docs`, `/swagger-ui.html`) are not versioned.

---

## API index

Swagger UI groups endpoints in recommended call order (`1. Movies` → `6. Mock (dev only)`). See [API-FLOWS.md](./API-FLOWS.md) for client journeys.

| # | Method | Path | Description |
|---|--------|------|-------------|
| 1 | `POST` | `/v1/movies` | Create movie |
| 2 | `GET` | `/v1/movies?city=` | **List movies in city** (city required) |
| 3 | `GET` | `/v1/movies/{id}?city=` | Get movie; with `city`, includes `todayShows` + `upcomingShows` |
| 4 | `POST` | `/v1/theaters` | Create theater + screens (`city` in body) |
| 5 | `GET` | `/v1/theaters?city=` | **List theaters in city** (city required) |
| 6 | `GET` | `/v1/theaters/{id}` | Theater details, nested screens, cancellation, price range |
| 7 | `GET` | `/v1/theaters/{id}/movies?city=` | Movies + showtimes at theater |
| 8 | `GET` | `/v1/theaters/{id}/schedule?city=&date=` | **Screens grouped with showtimes** (`date` defaults to today) |
| 9 | `POST` | `/v1/theaters/.../seats/bulk` | Bulk-create seats for a screen |
| 10 | `GET` | `/v1/screens?city=` | **List screens in city** (city required); use with `theaterId` filter |
| 11 | `POST` | `/v1/shows` | Create showtime (screen schedule conflict check) |
| 12 | `PUT` | `/v1/shows/{id}` | Update showtime (same schedule validation) |
| 13 | `GET` | `/v1/shows?city=&screenId=` | **Search showtimes** — filter by screen, theater, movie, date |
| 14 | `GET` | `/v1/shows/{id}` | Show details + `showDate`, `dayOfWeek`, price range |
| 15 | `GET` | `/v1/shows/{id}/seats` | Seat map — availability + per-seat pricing |
| 16 | `POST` | `/v1/discount-codes` | Create discount coupon |
| 17 | `GET` | `/v1/discount-codes` | List coupons (`?active=`, `?code=`) |
| 18 | `GET` | `/v1/discount-codes/catalog` | Browse coupon catalog with description, criteria, voucher type |
| 19 | `POST` | `/v1/bookings` | Create booking (workflow) |
| 20 | `GET` | `/v1/bookings` | List user bookings |
| 21 | `GET` | `/v1/bookings/{id}` | Get booking + payment summary |
| 22 | `GET` | `/v1/bookings/{id}/payment` | Payment record (`?type=CHARGE` or `REFUND`) |
| 23 | `GET` | `/v1/bookings/{id}/invoice` | Single invoice |
| 24 | `GET` | `/v1/bookings/{id}/invoices` | All invoices for audit |
| 25 | `DELETE` | `/v1/bookings/{id}` | Cancel booking + partial refund |
| 26 | `POST` | `/v1/mock/admin-configs/seed` | Demo seed catalog *(dev; `app.mock.enabled=true`)* |
| 27 | `GET` | `/v1/mock/admin-configs/status` | Demo seed registry counts |
| 28 | `POST` | `/v1/mock/user-flows/seed` | Demo seed bookings/cancellations |
| — | `GET` | `/actuator/health` | Ops health (Actuator, DB) — **not** `/v1/`; **not** in Swagger |

**Payment gateways:** `RAZORPAY`, `PAYTM`, `BHIM`, `STRIPE` (all mock in v1).

**Refund policy:** On cancellation, refund = **ticket after discount + GST on ticket only**. Convenience fee and its GST are **not** refunded.

### Location scoping (`city`)

Browse/list APIs for **movies**, **theaters**, **shows**, and **screens** require **`city`** as a query parameter. Without it the catalog is unbounded and the API returns **`400 VALIDATION_ERROR`**.

| Rule | Detail |
|------|--------|
| Mandatory on | `GET /v1/movies`, `GET /v1/theaters`, `GET /v1/shows`, `GET /v1/screens`, nested discovery under theaters/screens |
| Not required on | `GET /v1/movies/{id}`, `GET /v1/theaters/{id}`, `GET /v1/shows/{id}`, `GET /v1/shows/{id}/seats`, booking APIs |
| Theater create | `city` is **required** in `POST /v1/theaters` body |
| Date filter | Optional `date=YYYY-MM-DD`; **defaults to today** when omitted — only showtimes on that calendar day are returned |
| Seat categories | `REGULAR`, `GOLD`, `PLATINUM` |

---

## Global conventions

### Common headers

| Header | Required | Description |
|--------|----------|-------------|
| `Content-Type` | Yes (POST) | `application/json` for request bodies |
| `X-Correlation-Id` | No | Client-supplied trace id. If omitted, the server generates one and echoes it on the response. |
| `Idempotency-Key` | No | See [POST /v1/bookings](#post-v1bookings) |

### Error response shape

All API errors return a consistent JSON body:

```json
{
  "timestamp": "2026-07-18T12:30:00Z",
  "status": 404,
  "error": "RESOURCE_NOT_FOUND",
  "message": "Show not found with id=999",
  "path": "/v1/shows/999",
  "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
  "details": {
    "showId": "must not be null"
  }
}
```

| Field | Type | Description |
|-------|------|-------------|
| `timestamp` | ISO-8601 instant | When the error occurred |
| `status` | integer | HTTP status code |
| `error` | string | Machine-readable error code (see [Error codes](#error-codes)) |
| `message` | string | Human-readable description (no stack traces, SQL, or internal class names) |
| `path` | string | Request URI |
| `correlationId` | string | Trace id for log correlation (from `X-Correlation-Id` or server-generated) |
| `details` | object | Optional — e.g. per-field validation errors from `@Valid` |

All failures — business rules, bad input, wrong HTTP method, unknown routes, DB conflicts, and unexpected server errors — are handled by **`GlobalExceptionHandler`** (`@RestControllerAdvice`). Clients always receive this JSON shape; the application never returns raw stack traces or Spring whitelabel pages.

**5xx safety:** `INTERNAL_ERROR` and `BOOKING_WORKFLOW_ERROR` return generic user-safe messages; full exception details are logged server-side only.

### Error codes

| Code | Typical HTTP status | When |
|------|---------------------|------|
| `VALIDATION_ERROR` | 400 | Request body, query/path param, or field validation failed |
| `INVALID_SEAT_FOR_SHOW` | 400 | Seat does not belong to the show's theater |
| `INVALID_PAYMENT_GATEWAY` | 400 | Unsupported payment gateway |
| `RESOURCE_NOT_FOUND` | 404 | Movie, show, seat, booking, or **unknown API path** not found |
| `SEAT_UNAVAILABLE` | 409 | Seat is HELD or BOOKED (concurrent booking) |
| `SCREEN_SCHEDULE_CONFLICT` | 409 | Screen blocked window overlaps another show on same screen |
| `SHOW_ALREADY_STARTED` | 422 | Show start time is in the past or now |
| `PAYMENT_FAILED` | 402 | Mock payment declined or failed |
| `PAYMENT_GATEWAY_ERROR` | 502 | Mock gateway unavailable |
| `INVALID_DISCOUNT_CODE` | 400 | Discount code invalid, inactive, or expired |
| `BOOKING_NOT_CANCELLABLE` | 400 | Booking status does not allow cancellation |
| `INVOICE_NOT_AVAILABLE` | 400 | Invoice not yet generated for booking |
| `UNAUTHORIZED_BOOKING_ACCESS` | 403 | User reference does not match booking |
| `CANCELLATION_NOT_ENABLED` | 422 | Theater has cancellation disabled |
| `CANCELLATION_WINDOW_CLOSED` | 422 | Cancellation deadline passed (default 4h before show) |
| `BOOKING_WORKFLOW_ERROR` | 500 | Unexpected booking workflow failure (generic client message) |
| `DUPLICATE_REQUEST` | 409 | Duplicate idempotency key or resource conflict |
| `METHOD_NOT_ALLOWED` | 405 | HTTP method not supported for endpoint |
| `UNSUPPORTED_MEDIA_TYPE` | 415 | Request Content-Type not supported (use `application/json`) |
| `INTERNAL_ERROR` | 500 | Unhandled server or database error (generic client message) |

---

## Health (ops only — no custom `/v1/health`)

The project has **no custom health REST API** and **no `health/` source package**. Previously removed:

- `GET /v1/health` (custom endpoint)
- `health/controller`, `health/service`, `health/dto`
- `HealthConstants`

For liveness/readiness use **Spring Actuator** (configured in `application.properties`, not listed in Swagger):

```bash
curl http://localhost:8080/actuator/health
```

**Success response — `200 OK`**

```json
{
  "status": "UP"
}
```

Business APIs start at `/v1/movies`, `/v1/bookings`, etc.

---

## Theaters & Screens

Theaters are **multiplex-aware**: each theater has one or more **screens (auditoriums)**. Seats belong to a **screen**, not directly to the theater. Each seat has its own **base price** and **category** (`REGULAR`, `GOLD`, `PLATINUM`).

### POST /v1/theaters

Creates a theater and auto-provisions empty screens.

**Request body**

```json
{
  "name": "PVR Phoenix",
  "address": "Phoenix Mall, Lower Parel, Mumbai",
  "city": "Mumbai",
  "theaterType": "MULTIPLEX",
  "screenCount": 4,
  "dynamicPricingEnabled": true,
  "cancellationEnabled": false
}
```

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `name` | string | Yes | Theater name |
| `address` | string | Yes | Full postal address |
| `city` | string | Yes | City for location-scoped catalog (`GET ?city=` filters) |
| `theaterType` | string | Yes | `SINGLE_SCREEN` (forces 1 screen) or `MULTIPLEX` |
| `screenCount` | integer | Conditional | Required for `MULTIPLEX` (min 2). Ignored for `SINGLE_SCREEN` |
| `dynamicPricingEnabled` | boolean | No | Enables weekend surge on Gold/Platinum tiers (default false) |
| `cancellationEnabled` | boolean | No | Allows booking cancellation (default false) |

**Success — `201 Created`**

Returns theater with nested `screens[]`. Response includes `city`. `priceRange` is null until seats are loaded via bulk API.

---

### GET /v1/theaters

Lists theaters in a **city** (required). Optionally filter by movie, date, or name.

**Query params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `city` | string | **Yes** | City name (case-insensitive match on `theaters.city`) |
| `movieId` | long | No | Theaters showing this movie |
| `date` | date (`YYYY-MM-DD`) | No | Theaters with showtimes on this day; **defaults to today** |
| `name` | string | No | Substring match on theater name |

**Success — `200 OK`** — array of [GET /v1/theaters/{id}](#get-v1theatersid) objects (screens may be empty in list view).

**Missing `city` — `400 VALIDATION_ERROR`:** `city query parameter is required`

**Example**

```bash
curl "http://localhost:8080/v1/theaters?city=Mumbai"
curl "http://localhost:8080/v1/theaters?city=Mumbai&movieId=1&date=2026-07-25"
```

---

### GET /v1/theaters/{id}

Returns theater details, all screens, theater-wide **price range**, and **cancellation availability**.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Theater id |

**Success response — `200 OK`**

```json
{
  "id": 10,
  "name": "PVR Phoenix",
  "address": "Phoenix Mall, Lower Parel, Mumbai",
  "city": "Mumbai",
  "theaterType": "MULTIPLEX",
  "screenCount": 4,
  "dynamicPricingEnabled": true,
  "cancellationEnabled": true,
  "cancellation": "AVAILABLE",
  "priceRange": { "minPrice": 150.00, "maxPrice": 400.00 },
  "screens": [
    {
      "id": 1,
      "theaterId": 10,
      "name": "Screen 1",
      "screenNumber": 1,
      "seatCount": 100,
      "priceRange": { "minPrice": 150.00, "maxPrice": 400.00 }
    }
  ]
}
```

| Field | Type | Description |
|-------|------|-------------|
| `cancellationEnabled` | boolean | Raw DB flag — whether cancellation is allowed at this theater |
| `cancellation` | string | **`AVAILABLE`** when `cancellationEnabled=true`, **`NOT_AVAILABLE`** when false |
| `priceRange` | object | Min/max seat base price across all screens (null if no seats yet) |
| `screens` | array | All screens with seat counts and per-screen price ranges |

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Theater exists | 200 | — |
| Theater not found | 404 | `RESOURCE_NOT_FOUND` |

**Example**

```bash
curl http://localhost:8080/v1/theaters/10
```

---

### POST /v1/theaters/{theaterId}/screens/{screenId}/seats/bulk

Creates all seats for one screen in a **single request**. Allowed only when the screen has **no existing seats**.

**Request body**

```json
{
  "totalSeats": 100,
  "categories": [
    {
      "category": "PLATINUM",
      "seatCount": 12,
      "price": 400,
      "rows": ["a1-a12"]
    },
    {
      "category": "GOLD",
      "seatCount": 40,
      "price": 200,
      "rows": ["b1-b12", "c1-c10", "d1-d10", "e1-e8"]
    },
    {
      "category": "REGULAR",
      "seatCount": 48,
      "price": 150,
      "rows": ["f1-f10", "g1-g10", "h1-h10", "i1-i10", "j1-j8"]
    }
  ]
}
```

| Field | Description |
|-------|-------------|
| `totalSeats` | Must equal sum of all category `seatCount` values |
| `categories[].category` | `REGULAR`, `GOLD`, or `PLATINUM` |
| `categories[].price` | Base ticket price stored on each seat in that category |
| `categories[].rows` | Row specs like `b1-b12` (row B seats 1–12) or single `a1` |

**Row syntax:** `{letter}{number}` with optional range `{letter}{start}-{letter}{end}` (same row only).

**Success — `201 Created`**

```json
{
  "theaterId": 10,
  "screenId": 1,
  "seatsCreated": 100,
  "totalSeats": 100
}
```

**Validation errors (`400 VALIDATION_ERROR`):** count mismatch, duplicate seat labels, screen already has seats, invalid row token.

---

### GET /v1/theaters/{id}/movies

Movies with showtimes at a specific theater. **`city` is required** and must match the theater's stored city.

**Query params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `city` | string | **Yes** | Must match theater's city |
| `date` | date | No | Filter showtimes to this calendar day; **defaults to today** |

**Success — `200 OK`**

```json
[
  {
    "id": 1,
    "title": "Inception",
    "durationMinutes": 148,
    "genre": "Sci-Fi",
    "rating": "PG-13",
    "shows": [
      {
        "id": 10,
        "movieId": 1,
        "theaterId": 5,
        "screenId": 1,
        "startTime": "2026-07-25T18:00:00",
        "price": 150.00,
        "priceRange": { "minPrice": 150.00, "maxPrice": 400.00 }
      }
    ]
  }
]
```

---

### GET /v1/theaters/{id}/schedule

Theater schedule for a calendar day — showtimes grouped by screen. **`city` is required.** **`date` defaults to today** when omitted.

**Query params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `city` | string | **Yes** | Must match theater's city |
| `date` | date | No | Schedule date (`YYYY-MM-DD`); **defaults to today** |

**Success — `200 OK`**

```json
{
  "theaterId": 5,
  "city": "Mumbai",
  "date": "2026-07-25",
  "screens": [
    {
      "screenId": 1,
      "name": "Screen 1",
      "screenNumber": 1,
      "shows": [
        {
          "id": 10,
          "movieId": 1,
          "theaterId": 5,
          "screenId": 1,
          "startTime": "2026-07-25T18:00:00",
          "price": 150.00,
          "priceRange": { "minPrice": 150.00, "maxPrice": 400.00 }
        }
      ]
    }
  ]
}
```

---

## Screens

### GET /v1/screens

Lists screens in a **city** (required). Optionally filter by theater.

**Query params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `city` | string | **Yes** | City name |
| `theaterId` | long | No | Filter to one theater |

**Success — `200 OK`** — array of screen objects (same shape as nested `screens[]` in theater response).

**Example**

```bash
curl "http://localhost:8080/v1/screens?city=Mumbai&theaterId=5"
```

For showtimes on a screen, use `GET /v1/shows?city=Mumbai&screenId={id}&date=YYYY-MM-DD`.

---

## Movies

### POST /v1/movies

Adds a movie to the catalog. **`id` is auto-generated** by the database.

**Request body**

```json
{
  "title": "Inception",
  "durationMinutes": 148,
  "genre": "Sci-Fi",
  "rating": "PG-13"
}
```

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `title` | string | Yes | Movie title |
| `durationMinutes` | integer | Yes | Runtime in minutes (min 1) |
| `genre` | string | No | Genre label |
| `rating` | string | No | Content rating (e.g. PG-13) |

**Success — `201 Created`**

```json
{
  "id": 1,
  "title": "Inception",
  "durationMinutes": 148,
  "genre": "Sci-Fi",
  "rating": "PG-13"
}
```

**Validation errors (`400 VALIDATION_ERROR`):** missing title, invalid duration.

---

### GET /v1/movies

Returns movies that have showtimes in the given **city** (required).

**Query params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `city` | string | **Yes** | City name (case-insensitive) |
| `date` | date | No | Movies with showtimes on this day; **defaults to today** |
| `theaterId` | long | No | Filter to a specific theater |
| `genre` | string | No | Substring match on genre |
| `title` | string | No | Substring match on title |
| `upcoming` | boolean | No | When `true`, only movies with future showtimes |

**Success response — `200 OK`**

```json
[
  {
    "id": 1,
    "title": "Inception",
    "durationMinutes": 148,
    "genre": "Sci-Fi",
    "rating": "PG-13"
  }
]
```

**Missing `city` — `400 VALIDATION_ERROR`:** `city query parameter is required`

**Examples**

```bash
curl "http://localhost:8080/v1/movies?city=Mumbai"
curl "http://localhost:8080/v1/movies?city=Mumbai&date=2026-07-25&genre=Sci-Fi&upcoming=true"
```

**Race conditions:** None (read-only).

---

### GET /v1/movies/{id}

Returns a single movie by id. When **city** is provided, the response also includes **todayShows** and **upcomingShows** for that movie in the city.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Movie id |

**Query params (optional — enable showtimes)**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `city` | string | No | When set, includes showtimes for this movie in the city |
| `date` | date | No | Calendar day for **todayShows**; defaults to today |
| `theaterId` | long | No | Narrow showtimes to one theater |
| `screenId` | long | No | Narrow showtimes to one screen |

**Success response — `200 OK`** (without `city`)

```json
{
  "id": 1,
  "title": "Inception",
  "durationMinutes": 148,
  "genre": "Sci-Fi",
  "rating": "PG-13"
}
```

**Success response — `200 OK`** (with `city`)

```json
{
  "id": 1,
  "title": "Inception",
  "durationMinutes": 148,
  "genre": "Sci-Fi",
  "rating": "PG-13",
  "todayShows": [
    {
      "id": 10,
      "movieId": 1,
      "theaterId": 2,
      "screenId": 3,
      "startTime": "2026-07-20T18:00:00",
      "showDate": "2026-07-20",
      "dayOfWeek": "MONDAY",
      "price": 250.00,
      "priceRange": { "minPrice": 150.00, "maxPrice": 400.00 }
    }
  ],
  "upcomingShows": []
}
```

- **todayShows** — showtimes on `date` (default today), optionally filtered by `theaterId` / `screenId`.
- **upcomingShows** — showtimes from the next calendar day onward with the same filters. When `screenId` is omitted, shows across all screens in the city are included.

**Example**

```bash
curl "http://localhost:8080/v1/movies/1?city=Mumbai"
curl "http://localhost:8080/v1/movies/1?city=Mumbai&screenId=3&date=2026-07-26"
```

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Movie exists | 200 | — |
| Movie not found | 404 | `RESOURCE_NOT_FOUND` |
| Invalid id format | 400 | Spring default (non-numeric path) |

**Race conditions:** None (read-only).

---

## Shows

### Screen schedule rule (create & update)

Each show blocks its screen for:

**`[startTime, startTime + movie.durationMinutes + turnaroundBuffer]`**

| Setting | Property | Default |
|---------|----------|---------|
| Turnaround buffer (minutes) | `app.show.turnaround-buffer-minutes` | `10` |

- Applies to **`POST /v1/shows`** and **`PUT /v1/shows/{id}`**
- Overlap with any other show on the **same screen** → **`409 SCREEN_SCHEDULE_CONFLICT`**
- On update, the current show is excluded from the conflict check
- Next show may start exactly when the previous blocked window ends (e.g. 120 min movie + 10 min buffer → 130 min block)

**Example** (120 min movie, 10 min buffer): show at **10:00** blocks until **12:10**; a show at **12:09** is rejected; **12:10** is allowed.

---

### POST /v1/shows

Schedules a showtime. Requires an existing **movie**, **theater**, and **screen** (screen must belong to the theater). Validates **screen schedule availability** before insert. **`id` is auto-generated**.

**Request body**

```json
{
  "movieId": 1,
  "theaterId": 1,
  "screenId": 1,
  "startTime": "2026-07-25T18:00:00",
  "price": 150.00
}
```

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `movieId` | long | Yes | Movie id from POST/GET `/v1/movies` |
| `theaterId` | long | Yes | Theater id from POST `/v1/theaters` |
| `screenId` | long | Yes | Screen id from theater response |
| `startTime` | datetime | Yes | Must be **in the future** |
| `price` | decimal | No | Reference price; defaults to **minimum seat base price** on the screen when seats exist |

**Success — `201 Created`**

Same shape as [GET /v1/shows/{id}](#get-v1showsid) response.

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Valid show created | 201 | — |
| Screen schedule conflict | 409 | `SCREEN_SCHEDULE_CONFLICT` |
| Movie/theater not found | 404 | `RESOURCE_NOT_FOUND` |
| Screen not in theater | 400 | `VALIDATION_ERROR` |
| `startTime` in past | 400 | `VALIDATION_ERROR` |
| No seats and no `price` | 400 | `VALIDATION_ERROR` |

---

### PUT /v1/shows/{id}

Updates an existing showtime (movie, theater, screen, start time, price). Same validation as create, including **screen schedule conflict check** (the show being updated is excluded).

**Path params**

| Param | Type | Description |
|-------|------|-------------|
| `id` | long | Show id |

**Request body** — same as [POST /v1/shows](#post-v1shows).

**Success — `200 OK`** — same shape as GET show response.

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Updated | 200 | — |
| Show not found | 404 | `RESOURCE_NOT_FOUND` |
| Screen schedule conflict | 409 | `SCREEN_SCHEDULE_CONFLICT` |
| Same validation failures as POST | 400 / 404 | respective codes |

**Example**

```bash
curl -X PUT http://localhost:8080/v1/shows/5 -H "Content-Type: application/json" \
  -d '{"movieId":1,"theaterId":1,"screenId":1,"startTime":"2026-08-01T20:00:00"}'
```

---

### GET /v1/shows

Search showtimes in a **city** (required). Combine filters as needed.

**Query params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `city` | string | **Yes** | City name |
| `movieId` | long | No | Filter by movie |
| `theaterId` | long | No | Filter by theater |
| `screenId` | long | No | Filter by screen |
| `date` | date | No | Filter to calendar day; **defaults to today** |
| `genre` | string | No | Substring match on movie genre |
| `title` | string | No | Substring match on movie title |
| `upcoming` | boolean | No | When `true`, only future showtimes |

**Success response — `200 OK`**

```json
[
  {
    "id": 1,
    "movieId": 1,
    "theaterId": 1,
    "screenId": 1,
    "startTime": "2026-07-20T18:00:00",
    "price": 150.00,
    "priceRange": { "minPrice": 150.00, "maxPrice": 400.00 }
  }
]
```

| Field | Description |
|-------|-------------|
| `screenId` | Screen (auditorium) for this showtime |
| `price` | Reference minimum ticket price for the screen |
| `priceRange` | Min/max **seat base prices** on that screen (null if no seats configured) |

**Missing `city` — `400 VALIDATION_ERROR`:** `city query parameter is required`

**Examples**

```bash
curl "http://localhost:8080/v1/shows?city=Mumbai&movieId=1"
curl "http://localhost:8080/v1/shows?city=Mumbai&theaterId=5&date=2026-07-25&upcoming=true"
```

**Race conditions:** None (read-only).

---

### GET /v1/shows/{id}

Returns a single showtime by id.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Show id |

**Success response — `200 OK`**

```json
{
  "id": 1,
  "movieId": 1,
  "theaterId": 1,
  "screenId": 1,
  "startTime": "2026-07-20T18:00:00",
  "showDate": "2026-07-20",
  "dayOfWeek": "SATURDAY",
  "price": 250.00,
  "priceRange": { "minPrice": 150.00, "maxPrice": 400.00 }
}
```

| Field | Description |
|-------|-------------|
| `showDate` | Calendar date of the show (`YYYY-MM-DD`), derived from `startTime` |
| `dayOfWeek` | Day name (`MONDAY` … `SUNDAY`) — use to spot weekend surge slots |

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Show exists | 200 | — |
| Show not found | 404 | `RESOURCE_NOT_FOUND` |

**Race conditions:** None (read-only).

---

### GET /v1/shows/{id}/seats

Returns the **full seat map** for a show: availability status and **per-seat pricing preview**. Call this before `POST /v1/bookings` to pick an `AVAILABLE` seat.

Seat availability is tracked **per show** — the same physical seat (e.g. A5) can be `BOOKED` for the 4pm show and `AVAILABLE` for the 7pm show.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Show id |

**Success response — `200 OK`**

```json
[
  {
    "seatId": 1,
    "rowLabel": "A",
    "seatNumber": 1,
    "seatLabel": "A1",
    "seatCategory": "PLATINUM",
    "basePrice": 400.00,
    "status": "AVAILABLE",
    "pricing": {
      "seatBasePrice": 400.00,
      "tier": "PLATINUM",
      "ticketPriceBeforeDiscount": 400.00,
      "convenienceFee": 18.50,
      "gstOnTicket": 72.00,
      "gstOnConvenienceFee": 2.97,
      "totalPrice": 491.47,
      "weekendSurgeApplied": false
    }
  }
]
```

| Field | Type | Description |
|-------|------|-------------|
| `seatId` | long | Seat id |
| `rowLabel` | string | Row label (e.g. `A`, `B`) |
| `seatNumber` | integer | Seat number within the row |
| `seatLabel` | string | Combined label (e.g. `A1`) |
| `seatCategory` | string | `REGULAR`, `GOLD`, or `PLATINUM` |
| `basePrice` | decimal | Stored per-seat ticket price |
| `status` | string | `AVAILABLE`, `HELD`, or `BOOKED` |
| `pricing` | object | **Single-ticket preview** (`PriceBreakdown`) for this seat on this show — no discount code applied |

**Handled cases**

| Case | Status | Error code | Notes |
|------|--------|------------|-------|
| Show exists | 200 | — | Lazy-initializes `show_seats` rows for all theater seats on first access |
| Show not found | 404 | `RESOURCE_NOT_FOUND` | — |
| No seats in theater | 200 | — | Returns `[]` if theater has no seats |

**Race conditions**

- Seat status may change between this read and a subsequent booking attempt. The booking workflow re-checks availability under a pessimistic lock.
- `HELD` seats may become `AVAILABLE` again when the hold TTL expires (default 5 minutes) via the background hold sweeper.

---

## Discounts

Discount coupons are configured via admin APIs and applied at booking time using the `discountCode` field on [POST /v1/bookings](#post-v1bookings).

### POST /v1/discount-codes

Creates a discount coupon. **`code` is stored uppercase**; duplicates are rejected (case-insensitive).

**Request body — percent off one ticket**

```json
{
  "code": "SAVE10",
  "discountType": "PERCENT_ON_TICKET",
  "discountPercent": 10,
  "active": true
}
```

**Request body — flat off when buying 2+ tickets**

```json
{
  "code": "FLAT500",
  "discountType": "FLAT_MIN_TICKETS",
  "flatAmount": 500,
  "minTickets": 2
}
```

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `code` | string | Yes | Unique coupon code |
| `discountType` | string | Yes | See [discount types](#discount-types) on booking |
| `discountPercent` | decimal | Conditional | Required for `PERCENT_*` types |
| `flatAmount` | decimal | Conditional | Required for `FLAT_*` types |
| `minTickets` | integer | No | For `*_MIN_TICKETS` types |
| `minBillAmount` | decimal | No | For `*_ON_TOTAL_BILL` types |
| `freeTicketCount` | integer | No | For `FREE_TICKETS` |
| `active` | boolean | No | Default `true` |
| `validFrom` / `validTo` | datetime | No | Optional validity window |
| `description` | string | No | Human-readable promo text for catalog UI |
| `criteria` | string | No | Eligibility rules text; auto-generated from type/fields if omitted |

**Success — `201 Created`**

```json
{
  "id": 1,
  "code": "SAVE10",
  "discountType": "PERCENT_ON_TICKET",
  "discountPercent": 10.00,
  "description": "Save 10% on any movie ticket booking.",
  "criteria": "Apply on any booking; discount applies to ticket subtotal only.",
  "active": true
}
```

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Created | 201 | — |
| Duplicate code | 400 | `VALIDATION_ERROR` |
| Missing type-specific fields | 400 | `VALIDATION_ERROR` |

---

### GET /v1/discount-codes

Returns configured discount coupons. Optional filters.

**Query params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `active` | boolean | No | When set, filter by active flag |
| `code` | string | No | Exact code lookup (case-insensitive) |

**Success — `200 OK`** — array of [POST response](#post-v1discount-codes) objects.

**Example**

```bash
curl "http://localhost:8080/v1/discount-codes?active=true"
curl "http://localhost:8080/v1/discount-codes?code=SAVE10"
```

---

### GET /v1/discount-codes/catalog

Returns the **full coupon catalog** for client display before booking — description, voucher type, criteria, benefit summary, validity, and structured eligibility.

**Query params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `active` | boolean | No | Filter by configured active flag |
| `currentlyValid` | boolean | No | Filter by active + within `validFrom`/`validTo` window |

**Success — `200 OK`**

```json
[
  {
    "id": 1,
    "code": "PAIR10A",
    "description": "Date night deal — 10% off for 2+ tickets.",
    "discountType": "PERCENT_MIN_TICKETS",
    "voucherTypeLabel": "Percent off (minimum tickets)",
    "voucherCategory": "PERCENT",
    "criteria": "At least 2 tickets; percent applied to combined ticket subtotal.",
    "criteriaDetails": {
      "minTickets": 2,
      "minBillAmount": null,
      "discountPercent": 10.00,
      "flatAmount": null,
      "freeTicketCount": null,
      "appliesToTicketSubtotalOnly": true,
      "convenienceFeeExcluded": true
    },
    "benefitSummary": "10% off ticket subtotal",
    "discountPercent": 10.00,
    "minTickets": 2,
    "active": true,
    "currentlyValid": true,
    "validFrom": "2026-07-18T00:00:00",
    "validTo": "2027-07-18T23:59:59"
  }
]
```

**Example**

```bash
curl "http://localhost:8080/v1/discount-codes/catalog"
curl "http://localhost:8080/v1/discount-codes/catalog?currentlyValid=true"
```

---

## Bookings

### POST /v1/bookings

Creates a booking by running the full workflow: validate → lock seat → create booking → process payment → confirm.

**Headers**

| Header | Required | Description |
|--------|----------|-------------|
| `Content-Type` | Yes | `application/json` |
| `Idempotency-Key` | No | Unique key per booking attempt. Retries with the same key return the existing booking without re-running the workflow. |

**Request body**

```json
{
  "userReference": "user-42",
  "showId": 1,
  "seatId": 1,
  "seatIds": [1, 2],
  "paymentGateway": "PAYTM",
  "simulateFailure": "NONE",
  "discountCode": "PAIR10"
}
```

| Field | Type | Required | Description |
|-------|------|----------|-------------|
| `userReference` | string | Yes | Opaque client user identifier (not authenticated) |
| `showId` | long | Yes | Show to book |
| `seatId` | long | Conditional | Single seat (use **or** `seatIds`) |
| `seatIds` | long[] | Conditional | Multiple seats for multi-ticket booking (min 1). Takes precedence over `seatId` when provided |
| `paymentGateway` | string | Yes | `RAZORPAY`, `PAYTM`, `BHIM`, or `STRIPE` |
| `simulateFailure` | string | No | Mock failure scenario (default `NONE`). Only active when `app.booking.mock-payment-failure-enabled=true` |
| `discountCode` | string | No | Optional discount code — see [Discount types](#discount-types) below |

**Discount types**

Discount codes are configured in `discount_codes` with a `discountType`:

| Type | Description | Key fields |
|------|-------------|------------|
| `PERCENT_ON_TICKET` | Legacy/default — percent off ticket subtotal | `discountPercent` |
| `FLAT_MIN_TICKETS` | Flat amount off when buying ≥ N tickets | `flatAmount`, `minTickets` (default 2) |
| `PERCENT_MIN_TICKETS` | Percent off ticket subtotal when buying ≥ N tickets | `discountPercent`, `minTickets` |
| `FLAT_ON_TOTAL_BILL` | Flat amount off ticket subtotal when ticket subtotal reaches threshold | `flatAmount`, `minBillAmount` |
| `PERCENT_ON_TOTAL_BILL` | Percent off ticket subtotal when threshold reached | `discountPercent`, `minBillAmount` |
| `FREE_TICKETS` | Waives price of N cheapest tickets | `freeTicketCount` (default 2) |

If eligibility is not met (e.g. 1 ticket with `FLAT_MIN_TICKETS`), returns `400 INVALID_DISCOUNT_CODE`.

**Convenience fee is never discounted** — all discount types apply to the **ticket subtotal only**. Convenience fee and its GST are always charged in full (bare minimum per ticket).

Bill threshold (`minBillAmount`) for `FLAT_ON_TOTAL_BILL` / `PERCENT_ON_TOTAL_BILL` compares against **ticket subtotal only** (excludes convenience fee and GST).

**Example discount configs**

| Code | Type | Config |
|------|------|--------|
| `SAVE10` | `PERCENT_ON_TICKET` | 10% off |
| `FLAT500` | `FLAT_MIN_TICKETS` | ₹500 off when ≥ 2 tickets |
| `PAIR10` | `PERCENT_MIN_TICKETS` | 10% off when ≥ 2 tickets |
| `BILL100` | `FLAT_ON_TOTAL_BILL` | ₹100 off when bill ≥ ₹400 |
| `FREE2` | `FREE_TICKETS` | 2 cheapest tickets free |

**Pricing calculation (server-side)**

Applied in order on the ticket portion only (not on fees until ticket is finalized):

1. **Seat base price** — stored per seat at bulk creation (`REGULAR` / `GOLD` / `PLATINUM` each with its own price)
2. **Weekend surge** — configurable % (default **50%**) on **GOLD and PLATINUM ticket price only** when show is Saturday/Sunday **and** `theater.dynamicPricingEnabled=true` (regular seats unchanged)
3. **Discount code** — applied to **ticket subtotal only** (convenience fee excluded); see [discount types](#discount-types)
4. **Convenience fee** — flat per ticket, always charged in full (never discounted)
5. **GST on ticket** — default 18% of discounted ticket (`app.pricing.gst-percent-on-ticket`)
6. **GST on convenience fee** — default 18% of full convenience fee (`app.pricing.gst-percent-on-convenience-fee`)

`totalPrice` = discounted ticket + convenience fee + GST on ticket + GST on convenience fee.

Configure via `application.properties` under `app.pricing.*` (system-wide for all theaters/seat types):

| Property | Default | Description |
|----------|---------|-------------|
| `app.pricing.convenience-fee-per-ticket` | `18.50` | Flat platform fee per ticket |
| `app.pricing.gst-percent-on-ticket` | `18` | GST on discounted ticket |
| `app.pricing.gst-percent-on-convenience-fee` | `18` | GST on convenience fee |
| `app.pricing.regular-seat-multiplier` | `1.0` | Standard seat multiplier |
| `app.pricing.premium-seat-multiplier` | `1.5` | Gold/Platinum seat multiplier |
| `app.pricing.weekend-surge-percent` | `50.0` | Weekend surge on premium ticket price only |

Theater-level flag `dynamicPricingEnabled` (database column on `theaters`) gates weekend surge — not configurable per show.

**Mock failure scenarios (`simulateFailure`)**

| Value | Effect |
|-------|--------|
| `NONE` | Normal successful payment |
| `DECLINED` | Payment declined (gateway-specific code) |
| `TIMEOUT` | Gateway timeout |
| `INSUFFICIENT_FUNDS` | Insufficient balance |
| `GATEWAY_DOWN` | Gateway unavailable |
| `INVALID_VPA` | Invalid UPI VPA (BHIM) |
| `LIMIT_EXCEEDED` | Wallet limit exceeded (Paytm) |
| `DUPLICATE` | Duplicate transaction |

**Success response — `201 Created`**

Single-seat example:

```json
{
  "bookingId": 10,
  "status": "CONFIRMED",
  "showId": 1,
  "seatId": 1,
  "seatIds": [1],
  "ticketCount": 1,
  "totalPrice": 257.83,
  "tickets": [
    {
      "seatId": 1,
      "rowLabel": "A",
      "seatNumber": 1,
      "seatLabel": "A1",
      "seatCategory": "REGULAR",
      "basePrice": 200.00
    }
  ],
  "pricing": {
    "baseShowPrice": 200.00,
    "tier": "REGULAR",
    "tierMultiplier": 1.0,
    "weekendSurgeApplied": false,
    "weekendSurgePercent": 0.00,
    "ticketCount": 1,
    "ticketPriceBeforeDiscount": 200.00,
    "discountCode": "SAVE10",
    "discountAmount": 20.00,
    "ticketPriceAfterDiscount": 180.00,
    "convenienceFee": 18.50,
    "gstOnTicket": 32.40,
    "gstOnConvenienceFee": 2.97,
    "totalPrice": 257.83
  },
  "payment": {
    "gateway": "PAYTM",
    "status": "SUCCESS",
    "gatewayTxnId": "MOCK-PAYTM-abc123",
    "failureCode": null,
    "failureMessage": null
  }
}
```

Multi-seat (mixed tiers) example — `seatIds: [1, 2]` with REGULAR + GOLD:

```json
{
  "bookingId": 11,
  "status": "CONFIRMED",
  "showId": 1,
  "seatId": 1,
  "seatIds": [1, 2],
  "ticketCount": 2,
  "totalPrice": 633.66,
  "tickets": [
    {
      "seatId": 1,
      "rowLabel": "A",
      "seatNumber": 1,
      "seatLabel": "A1",
      "seatCategory": "REGULAR",
      "basePrice": 200.00
    },
    {
      "seatId": 2,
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
    "ticketCount": 2,
    "ticketPriceBeforeDiscount": 500.00,
    "convenienceFee": 37.00,
    "gstOnTicket": 90.00,
    "gstOnConvenienceFee": 6.66,
    "totalPrice": 633.66
  },
  "payment": { "gateway": "PAYTM", "status": "SUCCESS", "gatewayTxnId": "MOCK-PAYTM-xyz" }
}
```

| Field | Type | Description |
|-------|------|-------------|
| `bookingId` | long | Created booking id |
| `status` | string | Final booking status (`CONFIRMED` on success) |
| `showId` | long | Booked show |
| `seatId` | long | Primary seat (first in `seatIds`; legacy single-seat field) |
| `seatIds` | long[] | All booked seat ids (from `booking_seats`) |
| `ticketCount` | integer | Number of seats/tickets in booking |
| `tickets` | array | Per-seat ticket details (see below) |
| `totalPrice` | decimal | Grand total including ticket, convenience fee, and GST |
| `pricing` | object | Price breakdown (tier, fees, GST, discount) |
| `pricing.baseShowPrice` | decimal | Lowest seat base price in the booking |
| `pricing.tier` | string | **Dominant** tier — highest among booked seats (`REGULAR` < `GOLD` < `PLATINUM`) |
| `pricing.tierMultiplier` | decimal | Multiplier for dominant tier (e.g. `1.0`, `1.5`) |
| `pricing.minSeatPrice` | decimal | Min seat base price (mixed-tier bookings) |
| `pricing.maxSeatPrice` | decimal | Max seat base price (mixed-tier bookings) |
| `pricing.weekendSurgeApplied` | boolean | Whether weekend dynamic surge was applied to any eligible seat |
| `pricing.weekendSurgePercent` | decimal | Surge percent applied (`0` when not applicable) |
| `pricing.ticketPriceBeforeDiscount` | decimal | Sum of per-seat ticket prices (after tier + weekend), before discount |
| `pricing.discountCode` | string | Applied code (null if none) |
| `pricing.discountType` | string | Discount type enum (null if no code) |
| `pricing.discountAmount` | decimal | Discount subtracted from ticket/bill |
| `pricing.ticketCount` | integer | Number of seats/tickets in booking |
| `pricing.ticketPriceAfterDiscount` | decimal | Ticket price after discount, before fees/tax |
| `pricing.convenienceFee` | decimal | Total convenience fee (`per-ticket fee × ticketCount`) |
| `pricing.gstOnTicket` | decimal | GST on discounted ticket price |
| `pricing.gstOnConvenienceFee` | decimal | GST on convenience fee |
| `pricing.totalPrice` | decimal | Same as top-level `totalPrice` (breakdown sum) |
| `tickets[].seatId` | long | Seat id |
| `tickets[].rowLabel` | string | Row label (e.g. `A`) |
| `tickets[].seatNumber` | integer | Seat number within row |
| `tickets[].seatLabel` | string | Combined label (e.g. `A1`) |
| `tickets[].seatCategory` | string | `REGULAR`, `GOLD`, or `PLATINUM` |
| `tickets[].basePrice` | decimal | Seat base price before multipliers/surge |
| `payment.gateway` | string | Payment gateway used |
| `payment.status` | string | `SUCCESS` or `FAILED` |
| `payment.gatewayTxnId` | string | Mock transaction id (null on failure) |
| `payment.failureCode` | string | Gateway failure code (null on success) |
| `payment.failureMessage` | string | Failure description (null on success) |

**Status codes**

| Status | Error code | When |
|--------|------------|------|
| 201 | — | Booking confirmed |
| 400 | `VALIDATION_ERROR` | Missing/invalid request fields |
| 400 | `INVALID_SEAT_FOR_SHOW` | Seat not in show's theater |
| 400 | `INVALID_PAYMENT_GATEWAY` | Unknown gateway |
| 400 | `INVALID_DISCOUNT_CODE` | Unknown, inactive, or expired discount code |
| 402 | `PAYMENT_FAILED` | Mock payment failed; seat released via workflow compensation |
| 404 | `RESOURCE_NOT_FOUND` | Show or seat not found |
| 409 | `SEAT_UNAVAILABLE` | Seat already HELD or BOOKED |
| 422 | `SHOW_ALREADY_STARTED` | Show start time has passed |
| 500 | `BOOKING_WORKFLOW_ERROR` | Unexpected booking workflow failure |

**Handled edge cases**

| Case | Behavior |
|------|----------|
| Duplicate booking (same seat, concurrent) | Second request gets `409 SEAT_UNAVAILABLE` after pessimistic lock |
| Idempotent retry | Same `Idempotency-Key` returns existing booking (any status) without re-locking; request body must match (including `discountCode`) |
| Payment failure | Workflow compensates: seat released to `AVAILABLE`, booking persisted as `PAYMENT_FAILED` |
| Show already started | Rejected before seat lock (`422`) |
| Seat from wrong theater | Rejected before seat lock (`400`) |
| Hold expiry during payment | Background sweeper releases expired `HELD` seats; booking marked `EXPIRED` |
| Mock failures disabled | `simulateFailure` values are ignored; payment always succeeds |

**Race conditions**

Handled via **pessimistic row locking** on `show_seats`:

1. `ValidateBookingStep` validates show/seat and computes price via `PricingService`.
2. `LockSeatAndCreateBookingStep` calls `findByShowIdAndSeatIdForUpdate` (`PESSIMISTIC_WRITE`) and persists booking with pricing snapshot.
3. Only one transaction can hold the lock for a given show+seat at a time.
4. If status is not `AVAILABLE`, `SeatUnavailableException` → `409 Conflict`.
5. On workflow failure, completed steps compensate in LIFO order (seat released, booking cancelled/failed).
6. Expired holds are swept every 30s (`app.booking.hold-sweep-interval-ms`) to prevent indefinite locks.

**Example — successful booking**

```bash
curl -X POST http://localhost:8080/v1/bookings \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: booking-001" \
  -H "X-Correlation-Id: trace-abc" \
  -d '{
    "userReference": "user-42",
    "showId": 1,
    "seatId": 1,
    "paymentGateway": "PAYTM",
    "simulateFailure": "NONE"
  }'
```

**Example — payment declined**

```bash
curl -X POST http://localhost:8080/v1/bookings \
  -H "Content-Type: application/json" \
  -d '{
    "userReference": "user-42",
    "showId": 1,
    "seatId": 2,
    "paymentGateway": "RAZORPAY",
    "simulateFailure": "DECLINED"
  }'
```

Response (`402 Payment Required`):

```json
{
  "timestamp": "2026-07-18T12:35:00Z",
  "status": 402,
  "error": "PAYMENT_FAILED",
  "message": "Mock: payment declined",
  "path": "/v1/bookings",
  "correlationId": "..."
}
```

---

### GET /v1/bookings/{id}

Returns booking details including payment status and **all tickets** for multi-seat bookings.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Booking id |

**Success response — `200 OK`**

Same shape as [POST /v1/bookings](#post-v1bookings) success response (includes `tickets[]`, `seatIds[]`, and full `pricing` breakdown).

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Booking exists | 200 | — |
| Booking not found | 404 | `RESOURCE_NOT_FOUND` |

**Race conditions:** None (read-only). Status reflects point-in-time state; a concurrent cancel may change subsequent reads.

---

### GET /v1/bookings/{id}/payment

Returns a **persisted payment record** for a booking. Charge and refund are **separate rows** — cancelling does not modify the original charge record.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Booking id |

**Query params**

| Param | Required | Description |
|-------|----------|-------------|
| `type` | No | `CHARGE` (default) — original booking payment; `REFUND` — refund record after cancellation |

**Success response — `200 OK` (type=CHARGE)**

```json
{
  "paymentId": 5,
  "bookingId": 10,
  "type": "CHARGE",
  "originalPaymentId": null,
  "gateway": "PAYTM",
  "status": "SUCCESS",
  "amount": 257.83,
  "gatewayTxnId": "paytm_mock_10",
  "failureCode": null,
  "failureMessage": null,
  "processedAt": "2026-07-19T10:30:00",
  "updatedAt": "2026-07-19T10:30:00"
}
```

**Success response — `200 OK` (type=REFUND, after cancellation)**

```json
{
  "paymentId": 12,
  "bookingId": 10,
  "type": "REFUND",
  "originalPaymentId": 5,
  "gateway": "PAYTM",
  "status": "SUCCESS",
  "amount": 257.83,
  "gatewayTxnId": "refund_paytm_mock_10",
  "failureCode": null,
  "failureMessage": null,
  "processedAt": "2026-07-19T11:00:00",
  "updatedAt": "2026-07-19T11:00:00"
}
```

| Field | Type | Description |
|-------|------|-------------|
| `paymentId` | long | Payment record id |
| `bookingId` | long | Associated booking |
| `type` | string | `CHARGE` or `REFUND` |
| `originalPaymentId` | long | Charge payment id (set on `REFUND` records only) |
| `gateway` | string | `RAZORPAY`, `PAYTM`, `BHIM`, or `STRIPE` |
| `status` | string | `INITIATED`, `SUCCESS`, or `FAILED` |
| `amount` | decimal | Transaction amount |
| `gatewayTxnId` | string | Mock gateway transaction id |
| `failureCode` | string | Gateway failure code when `status=FAILED` |
| `failureMessage` | string | Human-readable failure reason |
| `processedAt` | datetime | When record was created |
| `updatedAt` | datetime | Last update |

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Booking with requested payment type | 200 | — |
| Booking not found | 404 | `RESOURCE_NOT_FOUND` |
| Booking exists but no record for type | 404 | `RESOURCE_NOT_FOUND` (`Payment not found for bookingId=... type=...`) |

Charge records exist for **successful and failed** mock payments. Refund records are created on cancellation (or workflow compensation after a successful charge). The charge record **stays unchanged** when a refund is issued.

**Examples**

```bash
# Original charge
curl http://localhost:8080/v1/bookings/10/payment

# Refund record (after cancel)
curl "http://localhost:8080/v1/bookings/10/payment?type=REFUND"
```

---

### GET /v1/bookings

Lists confirmed bookings for a user, filtered by event timing. Returns a **summary** per booking (not full `tickets` or payment detail — use `GET /v1/bookings/{id}` for that).

**Query params**

| Param | Required | Description |
|-------|----------|-------------|
| `userReference` | Yes | Client user identifier |
| `eventFilter` | No | `upcomingevents` — shows starting in the future. **Default (omit):** ongoing events only (show has started and not yet ended by movie duration) |

**Success response — `200 OK`**

```json
{
  "userReference": "user-42",
  "eventFilter": "upcomingevents",
  "bookings": [
    {
      "bookingId": 10,
      "status": "CONFIRMED",
      "movieTitle": "Test Movie",
      "theaterName": "PVR Phoenix",
      "showStartTime": "2026-07-22T18:00:00",
      "showEndTime": "2026-07-22T20:00:00",
      "seatLabel": "A1, A2",
      "pricingTier": "GOLD",
      "totalPrice": 633.66
    }
  ]
}
```

| Field | Type | Description |
|-------|------|-------------|
| `userReference` | string | Echo of query param |
| `eventFilter` | string | `ongoing` or `upcomingevents` |
| `bookings` | array | Matching confirmed bookings (empty if none) |
| `bookings[].bookingId` | long | Booking id |
| `bookings[].status` | string | Always `CONFIRMED` for this endpoint |
| `bookings[].movieTitle` | string | Movie title |
| `bookings[].theaterName` | string | Theater name |
| `bookings[].showStartTime` | datetime | Show start (ISO local) |
| `bookings[].showEndTime` | datetime | Show end (start + movie duration) |
| `bookings[].seatLabel` | string | All seat labels, comma-separated (e.g. `A1, A2`) |
| `bookings[].pricingTier` | string | Dominant tier (highest among booked seats) |
| `bookings[].totalPrice` | decimal | Grand total paid |

**Examples**

```bash
# Ongoing events (default)
curl "http://localhost:8080/v1/bookings?userReference=user-42"

# Upcoming events only
curl "http://localhost:8080/v1/bookings?userReference=user-42&eventFilter=upcomingevents"
```

---

### GET /v1/bookings/{id}/invoice

Returns a billing invoice for a confirmed booking. Payment invoices are generated automatically on booking confirmation; refund invoices on cancellation.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Booking id |

**Query params**

| Param | Required | Description |
|-------|----------|-------------|
| `userReference` | Yes | Must match booking owner |
| `type` | No | `PAYMENT` (default) or `REFUND` |

**Success response — `200 OK`**

```json
{
  "invoiceId": 1,
  "invoiceNumber": "INV-10-PAYMENT",
  "type": "PAYMENT",
  "issuedAt": "2026-07-19T10:30:00",
  "bookingId": 10,
  "userReference": "user-42",
  "movieTitle": "Test Movie",
  "theaterName": "PVR Phoenix",
  "theaterLocation": "Mumbai",
  "showStartTime": "2026-07-19T18:00:00",
  "showEndTime": "2026-07-19T20:00:00",
  "seatLabel": "A1",
  "pricingTier": "REGULAR",
  "pricing": {
    "baseShowPrice": 200.00,
    "ticketPriceAfterDiscount": 200.00,
    "convenienceFee": 18.50,
    "gstOnTicket": 36.00,
    "gstOnConvenienceFee": 2.97,
    "totalPrice": 257.83
  },
  "totalAmount": 257.83,
  "paymentGateway": "PAYTM",
  "gatewayTxnId": "paytm_mock_10",
  "refundGatewayTxnId": null
}
```

For `type=REFUND`, `refundGatewayTxnId` is populated, `type` is `REFUND`, and `totalAmount` / `refundableAmount` equal **ticket + ticket GST only** (convenience fee excluded). Full pricing breakdown is retained for audit.

**Status codes**

| Status | Error code | When |
|--------|------------|------|
| 200 | — | Invoice found |
| 400 | `INVOICE_NOT_AVAILABLE` | Invoice not generated yet |
| 403 | `UNAUTHORIZED_BOOKING_ACCESS` | Wrong `userReference` |
| 404 | `RESOURCE_NOT_FOUND` | Booking not found |

**Example**

```bash
curl "http://localhost:8080/v1/bookings/10/invoice?userReference=user-42"
curl "http://localhost:8080/v1/bookings/10/invoice?userReference=user-42&type=REFUND"
```

---

### GET /v1/bookings/{id}/invoices

Returns **all persisted invoices** for a booking (audit trail). Typically one `PAYMENT` invoice after confirmation and one `REFUND` invoice after cancellation.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Booking id |

**Query params**

| Param | Required | Description |
|-------|----------|-------------|
| `userReference` | Yes | Must match booking owner |

**Success response — `200 OK`**

```json
[
  {
    "invoiceId": 1,
    "invoiceNumber": "INV-10-PAYMENT",
    "type": "PAYMENT",
    "totalAmount": 257.83,
    "issuedAt": "2026-07-19T10:30:00"
  },
  {
    "invoiceId": 2,
    "invoiceNumber": "INV-10-REFUND",
    "type": "REFUND",
    "totalAmount": 236.00,
    "refundableAmount": 236.00,
    "refundGatewayTxnId": "refund_paytm_mock_10",
    "issuedAt": "2026-07-19T11:00:00"
  }
]
```

| Field | Type | Description |
|-------|------|-------------|
| `refundableAmount` | decimal | On REFUND invoices — ticket + ticket GST refunded (null on PAYMENT) |

**Handled cases**

| Case | Status | Error code |
|------|--------|------------|
| Invoices exist | 200 | — |
| No invoices yet | 404 | `RESOURCE_NOT_FOUND` |
| Wrong user | 403 | `UNAUTHORIZED_BOOKING_ACCESS` |

**Example**

```bash
curl "http://localhost:8080/v1/bookings/10/invoices?userReference=user-42"
```

---

### DELETE /v1/bookings/{id}

Cancels a confirmed booking with mock refund and generates a refund invoice. Only allowed when:

1. Theater `cancellation` is **`AVAILABLE`** (`cancellationEnabled = true`, default `false`)
2. Current time is at least `app.booking.cancel-min-hours-before-show` hours before show start (default **4 hours**)
3. Booking status is `CONFIRMED`
4. `userReference` matches booking owner
5. No prior refund exists for this booking

**Refund amount:** `ticketPriceAfterDiscount + gstOnTicket` only. Convenience fee and GST on convenience fee are **not** refunded.

Example (standard REGULAR seat): charged **₹257.83**, refunded **₹236.00**.

**Path params**

| Param | Type | Required | Description |
|-------|------|----------|-------------|
| `id` | long | Yes | Booking id |

**Query params**

| Param | Required | Description |
|-------|----------|-------------|
| `userReference` | Yes | Must match booking owner |

**Success response — `200 OK`**

```json
{
  "bookingId": 10,
  "status": "CANCELLED",
  "refundAmount": 236.00,
  "refundInvoice": {
    "invoiceNumber": "INV-10-REFUND",
    "type": "REFUND",
    "totalAmount": 236.00,
    "refundableAmount": 236.00,
    "refundGatewayTxnId": "refund_paytm_mock_10"
  }
}
```

| Field | Type | Description |
|-------|------|-------------|
| `refundAmount` | decimal | Amount refunded (ticket + ticket GST) |
| `refundInvoice` | object | Persisted REFUND invoice snapshot |

**Side effects:** Seat released to `AVAILABLE`, new **REFUND** payment record created (amount = refundAmount; **CHARGE** record unchanged), refund invoice persisted for audit.

**Status codes**

| Status | Error code | When |
|--------|------------|------|
| 200 | — | Cancelled with refund |
| 400 | `BOOKING_NOT_CANCELLABLE` | Not in `CONFIRMED` status or already refunded |
| 403 | `UNAUTHORIZED_BOOKING_ACCESS` | Wrong user |
| 404 | `RESOURCE_NOT_FOUND` | Booking not found |
| 422 | `CANCELLATION_NOT_ENABLED` | Theater has cancellation disabled |
| 422 | `CANCELLATION_WINDOW_CLOSED` | Inside cancellation cutoff window |

**Example**

```bash
curl -X DELETE "http://localhost:8080/v1/bookings/10?userReference=user-42"
```

---

## Mock seed (dev only — Swagger tag `6. Mock`)

Demo data seeding for local presentations. Documented in Swagger under **`6. Mock (dev only)`**. Requires **`app.mock.enabled=true`** (default in dev; set `false` in production).

Full guide: [MOCK-DATA-SEED.md](./MOCK-DATA-SEED.md).

### POST /v1/mock/admin-configs/seed

Loads movies, theaters, screens, seats, shows, and discount codes from `mock-creations/` JSON. Show schedules include multi-movie same-day slots and Sat/Sun surge test times.

**Query params**

| Param | Type | Default | Description |
|-------|------|---------|-------------|
| `force` | boolean | `false` | Reset in-memory seed registry before seeding |

**Success — `201 Created`**

```json
{
  "status": "SEEDED",
  "moviesCreated": 30,
  "theatersCreated": 20,
  "screensSeeded": 40,
  "showsCreated": 320,
  "discountCodesCreated": 12,
  "cities": ["Mumbai", "Delhi", "Bangalore", "Pune"],
  "theaterKeys": { "mumbai-plex-1": 1 }
}
```

| Case | Status | Error code |
|------|--------|------------|
| Seeded | 201 | — |
| Mock disabled | 400 | `VALIDATION_ERROR` |
| Already seeded (no `force`) | 400 | `VALIDATION_ERROR` |

---

### GET /v1/mock/admin-configs/status

Returns in-memory registry counts after seeding.

**Success — `200 OK`**

```json
{
  "adminSeeded": true,
  "userFlowSeeded": true,
  "movies": 30,
  "theaters": 20,
  "shows": 320,
  "bookings": 12,
  "cancelledBookings": 4
}
```

| Case | Status | Error code |
|------|--------|------------|
| OK | 200 | — |
| Mock disabled | 400 | `VALIDATION_ERROR` |

---

### POST /v1/mock/user-flows/seed

Creates sample bookings, cancellations, payments, and invoices from `mock-creations/user-flow/bookings.json`. **Run admin seed first.**

**Query params**

| Param | Type | Default | Description |
|-------|------|---------|-------------|
| `force` | boolean | `false` | Reset user-flow registry before seeding |

**Success — `201 Created`** — includes `bookingsCreated`, `outcomes[]` with per-scenario notes (failed scenarios recorded in `note`, not as HTTP errors).

| Case | Status | Error code |
|------|--------|------------|
| Seeded | 201 | — |
| Mock disabled | 400 | `VALIDATION_ERROR` |
| Admin seed not run | 400 | `VALIDATION_ERROR` |
| Already seeded (no `force`) | 400 | `VALIDATION_ERROR` |

---

## Actuator (supplementary)

### GET /actuator/health

Spring Actuator health endpoint including database connectivity. **Not a business API** — there is no `/v1/health` and no custom health module in the codebase. Useful for ops, Docker, and load balancers.

**Success response — `200 OK`** (when healthy)

```json
{
  "status": "UP",
  "components": {
    "db": { "status": "UP" },
    "diskSpace": { "status": "UP" }
  }
}
```

---

## Changelog

| Date | Change |
|------|--------|
| 2026-07-20 | **Multi-seat booking responses** — `GET/POST /v1/bookings` detail includes `tickets[]`, `seatIds[]`, `ticketCount`; list view uses comma-separated `seatLabel` for all seats; mixed-tier bookings use dominant `pricing.tier` + `minSeatPrice`/`maxSeatPrice` |
| 2026-07-20 | **Show schedule validation** — `POST`/`PUT /v1/shows` check screen blocked window (runtime + `app.show.turnaround-buffer-minutes`); `409 SCREEN_SCHEDULE_CONFLICT`; `PUT /v1/shows/{id}` update |
| 2026-07-19 | **Fail-safe error handling** — `GlobalExceptionHandler` covers all failure paths; `METHOD_NOT_ALLOWED`, `UNSUPPORTED_MEDIA_TYPE`; validation `details`; generic 5xx messages |
| 2026-07-19 | **Mock APIs in Swagger** — tag `6. Mock (dev only)`; admin seed, status, user-flow seed documented |
| 2026-07-19 | **Health module removed** — no `/v1/health`, no `health/` Java package; ops use `/actuator/health` only |
| 2026-07-19 | **Default date = today** when `date` omitted on catalog browse APIs |
| 2026-07-19 | **Admin create APIs**: `POST /v1/movies`, `POST /v1/shows`, `POST /v1/discount-codes`; theater create requires **`city`** |
| 2026-07-19 | **Seat categories renamed**: `REGULAR`, `GOLD`, `PLATINUM` (was PREMIUM / ULTRA_PREMIUM) |
| 2026-07-19 | **City-scoped discovery**: mandatory `city` on movies/theaters/shows/screens lists; nested schedule & filter APIs |
| 2026-07-19 | Theater `cancellation`: `AVAILABLE` / `NOT_AVAILABLE`; STRIPE payment gateway |
| 2026-07-19 | Partial refund: ticket + ticket GST only; `refundAmount`, `refundableAmount`; `GET .../invoices` audit |
| 2026-07-19 | Separate CHARGE/REFUND payment records; `GET .../payment?type=REFUND` |
| 2026-07-19 | Booking workflow rename; theaters/screens; discount types; multi-seat `seatIds` |
| 2026-07-19 | Pricing engine, invoices, cancel/refund, user bookings, `/v1/` versioning |
| 2026-07-18 | Initial document: health, movies, shows, seat map, create/get booking |
