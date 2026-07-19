# DEVELOPMENT-RAW-FILES.md — Source Artifact Inventory

Complete inventory of **raw files** used to build and document the Movie Ticket Booking Service (excluding build output `target/` and `.git/`). **278 files** total — categorized below.

---

## Summary by category

| Category | Count | Location |
|----------|------:|----------|
| Java (main) | 216 | `src/main/java/` |
| Java (test) | 25 | `src/test/java/` |
| Documentation | 12+ | `docs/`, `README.md`, `private/` |
| Cursor agent rules | 7 | `.cursor/rules/*.mdc` |
| Mock seed JSON | 5 | `mock-creations/` |
| Config / infra | 10+ | `pom.xml`, `Dockerfile`, `docker-compose.yml`, `env.example`, `src/main/resources/` |
| Scripts | 2 | `scripts/` |
| **Total** | **278** | See manifest |

---

## 1. Agent & AI development files

| Path | Role |
|------|------|
| `.cursor/rules/movie-ticket-booking-core.mdc` | Project index, scope, doc ownership |
| `.cursor/rules/layer-architecture.mdc` | Layering mandate |
| `.cursor/rules/error-handling.mdc` | ErrorResponse contract |
| `.cursor/rules/logging-standards.mdc` | SLF4J rules |
| `.cursor/rules/java-spring-conventions.mdc` | Spring/Java conventions |
| `.cursor/rules/design-patterns-solid.mdc` | SOLID + patterns guide |
| `.cursor/rules/documentation-standards.mdc` | Markdown / API doc sync |
| `docs/AGENTS.md` | Cursor Agent instructions (this mandate) |
| `docs/SKILLS.md` | Skills used (this mandate) |
| `docs/DEVELOPMENT-MANDATE.md` | Mandate index (this mandate) |

---

## 2. Requirements & design (authored before / during implementation)

| Path | Role |
|------|------|
| `docs/REQUIREMENTS.md` | Business requirements, API list, NFRs |
| `docs/DESIGNDOCUMENTATION.md` | Architecture, schema, workflow, patterns |
| `docs/TRADEOFFS.md` | Design decision log |
| `docs/ENTITIES.md` | Entity / table catalog |
| `docs/API-DOCUMENTATIONS.md` | API contracts + changelog |
| `docs/API-FLOWS.md` | Client journeys and call order |
| `docs/MOCK-DATA-SEED.md` | Demo seed guide |

---

## 3. Private prep materials (interview / demo)

| Path | Role |
|------|------|
| `private/INTERVIEW-QA.md` | Q&A prep |
| `private/LOOM-10MIN-READ-SCRIPT.md` | 10-min video read-aloud script |
| `private/LOOM-15MIN-SCRIPT.md` | 15-min structured demo script |

---

## 4. Application source (`src/main/java`)

Package-by-feature layout under `com.movieticket.booking`:

| Package | Purpose |
|---------|---------|
| `bookings/` | Booking saga, workflow steps, cancellation, user list |
| `movies/` | Movie catalog |
| `shows/` | Showtimes, schedule validation |
| `theaters/` | Theaters, screens, bulk seats |
| `seats/` | Seat map, hold/lock, availability |
| `pricing/` | Pricing pipeline, tier rules, weekend surge |
| `discounts/` | Coupon strategies (6 types) |
| `payment/` | Mock gateway strategies |
| `invoice/` | Payment/refund invoices |
| `mock/` | Dev-only demo seed APIs |
| `catalog/` | Search criteria, date range utils |
| `commonutil/` | Enums, exceptions, `GlobalExceptionHandler`, constants |
| `config/` | OpenAPI, correlation ID, hold sweeper |

Entry point: `MovieTicketBookingApplication.java`

---

## 5. Test source (`src/test/java`)

| Test class | Covers |
|------------|--------|
| `ConcurrentBookingIntegrationTest` | Race on same seat, parallel locks |
| `BookingHappyPathIntegrationTest` | Gateways, GET booking, multi-seat tickets |
| `BookingValidationIntegrationTest` | Validation, double-book 409 |
| `BookingPaymentFailureIntegrationTest` | 8 mock failure scenarios |
| `BookingIdempotencyIntegrationTest` | Idempotency-Key replay |
| `ShowSeatHoldIntegrationTest` | Hold expiry sweeper |
| `UserBookingsIntegrationTest` | Ongoing/upcoming lists |
| `DiscountTypesIntegrationTest` | All discount strategies |
| `PricingIntegrationTest` | Tiers, surge, GST |
| `AdminCatalogIntegrationTest` | Show schedule conflicts |
| `CatalogDiscoveryIntegrationTest` | City-scoped browse |
| `ErrorHandlingIntegrationTest` | Fail-safe error shape |
| + unit tests | Pricing, discounts, refund calculator, parsers |

Test config: `src/test/resources/application.properties`

---

## 6. Mock seed payloads (`mock-creations/`)

| Path | Role |
|------|------|
| `mock-creations/admin/theaters.json` | Theater/screen seed data |
| `mock-creations/admin/movies.json` | Movie seed data |
| `mock-creations/admin/discount-codes.json` | Coupon seed data |
| `mock-creations/admin/locations.json` | City/location metadata |
| `mock-creations/user-flow/bookings.json` | Sample booking scenarios |
| `mock-creations/README.md` | Payload notes |

---

## 7. Infrastructure & config

| Path | Role |
|------|------|
| `pom.xml` | Maven dependencies (Spring Boot 3.3) |
| `Dockerfile` | App container image |
| `docker-compose.yml` | MySQL + app compose |
| `docker/mysql/init/01-init.sql` | DB init |
| `env.example` | Environment variable template |
| `scripts/create-database.sql` | Local MySQL create script |
| `scripts/refactor-packages.py` | One-time package refactor helper |
| `src/main/resources/application.properties` | Runtime config |
| `.cursorignore` | Cursor ignore patterns |
| `.gitignore` | Git ignore |
| `.dockerignore` | Docker ignore |

---

## 8. Root README

| Path | Role |
|------|------|
| `README.md` | Setup, run, API overview, test index, doc links |

---

## Notes

- **`target/`** is build output (compiled classes, surefire reports) — not source; excluded from manifest.
- **Agent transcripts** (Cursor chat history) are stored outside the repo under the user's Cursor project folder — not committed.
- For mandate submission, this document + `.cursor/rules/` + `docs/` + `src/` constitute the complete development artifact set.
