# AGENTS.md — Cursor Agent Instructions

Instructions for **Cursor Agent** (and compatible AI coding assistants) used during development of the Movie Ticket Booking Service.

**Canonical rule files (raw):** [`.cursor/rules/`](../.cursor/rules/) — seven `.mdc` rule files. This document summarizes them; when in doubt, the `.mdc` files win.

---

## 1. Project mandate

- **Monolithic Spring Boot 3** application only — one deployable JAR (`MovieTicketBookingApplication`).
- **MySQL** database name: `ticketbooking`.
- **Docs-first:** read [REQUIREMENTS.md](./REQUIREMENTS.md) and [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md) before implementing features.
- **Minimal diffs** — no unrelated refactors.
- **Out of scope** unless explicitly requested: real payment gateways, microservices, full auth/RBAC.

---

## 2. Rule index (`.cursor/rules/`)

| File | Always apply | Purpose |
|------|--------------|---------|
| [movie-ticket-booking-core.mdc](../.cursor/rules/movie-ticket-booking-core.mdc) | Yes | Project index, docs ownership, scope |
| [layer-architecture.mdc](../.cursor/rules/layer-architecture.mdc) | Yes | Controller → Service → Dao layering |
| [error-handling.mdc](../.cursor/rules/error-handling.mdc) | Yes | `ErrorResponse`, `ErrorCodes`, `GlobalExceptionHandler` |
| [logging-standards.mdc](../.cursor/rules/logging-standards.mdc) | Yes | SLF4J only, no PII in logs |
| [java-spring-conventions.mdc](../.cursor/rules/java-spring-conventions.mdc) | Java | Spring idioms, transactions, tests |
| [design-patterns-solid.mdc](../.cursor/rules/design-patterns-solid.mdc) | Java | Strategy, workflow, pipeline patterns |
| [documentation-standards.mdc](../.cursor/rules/documentation-standards.mdc) | Markdown | Doc naming, API sync, changelog |

---

## 3. Architecture rules

**Flow:** `Controller → Service (interface) → ServiceImpl → Dao → Entity`

- Never skip layers or call Dao from controllers.
- Package-by-feature: `bookings`, `movies`, `shows`, `theaters`, `seats`, `pricing`, `payment`, `discounts`, `invoice`, `mock`, `commonutil`.
- DTOs at API boundary — never expose JPA entities in REST responses.
- Constructor injection only; no field injection.

---

## 4. Error handling rules

All API failures → **`GlobalExceptionHandler`** → consistent JSON:

```json
{
  "timestamp": "...",
  "status": 409,
  "error": "SEAT_UNAVAILABLE",
  "message": "Seat is not available for showId=1 seatId=1",
  "path": "/v1/bookings",
  "correlationId": "..."
}
```

- Use domain exceptions (`ValidationException`, `SeatUnavailableException`, etc.) extending `BookingException`.
- Map to `ErrorCodes` constants — never raw exception class names in `error` field.
- No stack traces to clients; log details server-side only.

---

## 5. Documentation sync rules

| File | When to update |
|------|----------------|
| `docs/API-DOCUMENTATIONS.md` | Any API contract or consumer-visible behavior change (+ changelog row) |
| `README.md` | Setup, structure, major milestones |
| `docs/REQUIREMENTS.md` | **Only when user explicitly asks** |
| `docs/DESIGNDOCUMENTATION.md` | **Only when user explicitly asks** |

After API changes, verify against [Design §17 checklist](./DESIGNDOCUMENTATION.md#17-appendix--requirements-coverage-checklist).

---

## 6. Security rules (organization SSDLC)

Workspace rule **`bb-cursor-security-rules`** (OWASP-aligned) applies to all code:

- Parameterized queries / JPA only — no SQL concatenation.
- No hardcoded secrets — use `env.example` / environment variables.
- Validate inputs server-side; enforce authz on every mutating endpoint (when auth is added).
- Never log passwords, tokens, or PII.

---

## 7. Testing expectations

- Run `mvn test` before considering work complete (**135 tests**).
- Integration-first: MockMvc + H2 for HTTP contracts.
- Critical suites: `ConcurrentBookingIntegrationTest`, `BookingPaymentFailureIntegrationTest`, `ErrorHandlingIntegrationTest`, `AdminCatalogIntegrationTest`.
- Add tests only when they cover real behavior — avoid trivial assertions.

---

## 8. Git / PR rules (user-configured)

- **Do not commit** unless the user explicitly asks.
- **Do not push** unless explicitly asked.
- Use `gh` for GitHub PRs when requested.
- Follow existing commit message style.

---

## 9. Typical agent workflow used on this project

1. Read requirements / design doc section for the feature.
2. Implement minimal Java change following layer architecture.
3. Update `docs/API-DOCUMENTATIONS.md` if API surface changed.
4. Add or extend integration test.
5. Run `mvn test`.
6. Update `README.md` only if setup or milestone changed.

---

## 10. Key domain flows (agent context)

| Flow | Entry | Notes |
|------|-------|-------|
| Booking saga | `POST /v1/bookings` | Validate → lock seats → pay → confirm → invoice |
| Concurrency | `ShowSeatDao.findByShowIdAndSeatIdForUpdate` | Pessimistic lock; `409 SEAT_UNAVAILABLE` on conflict |
| Pricing | `PricingPipeline` + discount strategies | Per-seat pricing; dominant tier on booking |
| Multi-seat | `seatIds[]` + `booking_seats` table | Detail API returns `tickets[]`; list API returns comma-separated `seatLabel` |

---

## 11. References

- [DEVELOPMENT-MANDATE.md](./DEVELOPMENT-MANDATE.md) — mandate checklist
- [SKILLS.md](./SKILLS.md) — Cursor skills used
- [DEVELOPMENT-RAW-FILES.md](./DEVELOPMENT-RAW-FILES.md) — full file inventory
- [API-FLOWS.md](./API-FLOWS.md) — client journey order
