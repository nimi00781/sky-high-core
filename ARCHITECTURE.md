## Architecture – SkyHigh Core

### 1. Architectural Style

- **Layered architecture** with clear separation:
  - **API layer** (`api`): REST controllers and DTOs.
  - **Service layer** (`service`): domain logic, transactions, seat/baggage/payment rules.
  - **Persistence layer** (`repository`, `domain`): JPA entities and Spring Data repositories.
  - **Infrastructure/config layer** (`config`, `schedule`): caching, scheduling, app wiring.

- **Data store**: PostgreSQL as the single source of truth.
- **Caching**: Caffeine-based in-memory caching for hot read paths (seat maps).
- **Background processing**: In-process scheduled jobs for seat hold expiry.

---

### 2. High-Level Component Diagram

```mermaid
graph TD
    Client[Web / Mobile Clients]
    API[REST Controllers<br/>(api)]
    Services[Service Layer<br/>(service)]
    Repos[Repositories<br/>(repository)]
    DB[(PostgreSQL)]
    Cache[Caffeine Cache]
    Scheduler[SeatHoldExpiryScheduler<br/>(schedule)]

    Client --> API
    API --> Services
    Services --> Repos
    Repos --> DB
    Services --> Cache
    Scheduler --> Services
    Scheduler --> Repos
```

**Notes:**
- Controllers are thin; they validate input and delegate to services.
- Services enforce business invariants and boundaries using transactions.
- Repositories abstract raw persistence.
- Scheduler periodically triggers expiry logic without exposing additional APIs.

---

### 3. Service Responsibilities

- **SeatQueryService**
  - Read-only operations for seat maps.
  - Uses `@Cacheable` with Caffeine to store seat maps keyed by `flightId`.
  - Evictions triggered when seat state changes (holds, confirmations, expiries).

- **SeatCommandService**
  - Writes for seat lifecycle:
    - Holding seats (creating `SeatHold`, setting seat to `HELD`).
    - Confirming seats (creating `SeatAssignment`, setting seat to `CONFIRMED`).
    - Expiring holds (releasing seats back to `AVAILABLE`).
  - Uses pessimistic locks and unique constraints to prevent seat conflicts.

- **CheckInService**
  - Manages `CheckInSession` lifecycle:
    - Creating new or reusing sessions.
    - Finalizing check-in (setting status to `COMPLETED` after validations).

- **BaggageService**
  - Aggregates baggage items and computes total baggage weight.
  - Determines overweight and triggers payment for additional fees.
  - Updates check-in session state (`IN_PROGRESS` vs `WAITING_FOR_PAYMENT`).

- **PaymentService**
  - Simulates integration with an external payment provider.
  - Creates and manages `Payment` records.
  - Processes callbacks to update payment and check-in session state.

- **SeatHoldExpiryScheduler**
  - Periodic job that finds expired seat holds and uses `SeatCommandService` to expire them and free seats.

---

### 4. Data Consistency & Concurrency

#### 4.1 Seat Consistency

- **Unique constraints**
  - `seat`:
    - Unique (`flight_id`, `seat_number`) to ensure seat identity per flight.
  - `seat_assignment`:
    - Unique (`seat_id`) to ensure only one confirmed assignment per seat.

- **Locks**
  - `SeatRepository.findForUpdateByFlightAndSeatNumber` uses `PESSIMISTIC_WRITE` to lock the seat row when creating holds.
  - `SeatHoldRepository.findForUpdateById` locks the hold row before confirmation or expiry.

- **Seat hold logic**
  - Only allows one active, non-expired hold per seat.
  - If a hold expires, it is marked `EXPIRED` and the seat reverts to `AVAILABLE`.

#### 4.2 Check-In and Payment Consistency

- `CheckInSession.status` and `CheckInSession.requiresAdditionalFee` define the check-in state.
- A `Payment` record ties to a `CheckInSession`:
  - `PENDING` → awaiting callback.
  - `AUTHORIZED` → check-in can proceed.
  - `FAILED` → check-in remains `WAITING_FOR_PAYMENT` or manual resolution is required.

- `finalizeCheckIn` validates:
  - Session is not `CANCELLED` or already `COMPLETED`.
  - If additional fee is required, payment must be `AUTHORIZED`.

---

### 5. Deployment Topology

For the coding assignment, the system is deployed as a single application plus a database:

```mermaid
graph LR
    Browser[Browser / Mobile Client]
    App[SkyHigh Core<br/>Spring Boot Container]
    DB[(PostgreSQL Container)]

    Browser --> App
    App --> DB
```

- Docker Compose orchestrates:
  - A `postgres` service.
  - A `skyhigh-core` service that depends on `postgres`.

---

### 6. Error Handling Strategy

- `GlobalExceptionHandler`:
  - Maps domain exceptions to appropriate HTTP status codes:
    - Seat conflicts → `409 CONFLICT`
    - Hold expired → `410 GONE`
    - Invalid check-in state → `400 BAD REQUEST`
    - Additional payment required → `402 PAYMENT_REQUIRED`
    - Rate limit exceeded → `429 TOO_MANY_REQUESTS` (reserved)
  - Validation errors from request DTOs → `400 BAD REQUEST`
  - Unknown errors → `500 INTERNAL_SERVER_ERROR`

---

### 7. Extensibility and Future Enhancements

- **Rate limiting & abuse detection**
  - Current codebase includes a `RateLimitExceededException` for integration.
  - Future work could add filters using Redis or gateway-level rate limiting.

- **Externalized payment and weight services**
  - `PaymentService` can be adapted to call real payment providers.
  - Baggage weighting can integrate directly with a scale/Weight service instead of trusting payloads.

- **Horizontally scalable deployment**
  - The stateless application and database-centric consistency allow scaling the app tier behind a load balancer.
  - Caching can be moved to a shared external cache like Redis for multi-instance deployments.

