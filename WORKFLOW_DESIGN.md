## Workflow Design – SkyHigh Core

This document describes the **key workflows** implemented in SkyHigh Core, along with simple diagrams and the database schema.

---

### 1. Primary Flows

#### 1.1 Seat Map Browsing

**Goal**: Fast, read-heavy access to the current seat map for a given flight.

**Steps**:
1. Client calls `GET /api/flights/{flightId}/seat-map`.
2. `FlightController` delegates to `SeatQueryService.getSeatMap(flightId)`.
3. `SeatQueryService` checks cache (`seatMaps`).
4. On cache miss:
   - Queries `SeatRepository.findByFlightId(flightId)`.
   - Maps entities to `SeatDto` and stores the list in cache with a short TTL.
5. Returns the list of seats with state and class to the client.

**Diagram (simplified):**

```mermaid
sequenceDiagram
    participant C as Client
    participant FC as FlightController
    participant SQS as SeatQueryService
    participant Cache as SeatMap Cache
    participant DB as PostgreSQL

    C->>FC: GET /flights/{flightId}/seat-map
    FC->>SQS: getSeatMap(flightId)
    SQS->>Cache: lookup seatmap(flightId)
    alt cache hit
        Cache-->>SQS: seat list
    else cache miss
        SQS->>DB: query seats by flightId
        DB-->>SQS: Seat rows
        SQS->>Cache: store seatmap(flightId)
    end
    SQS-->>FC: List<SeatDto>
    FC-->>C: 200 OK + seat map
```

---

#### 1.2 Seat Hold (2-minute Reservation)

**Goal**: Reserve a seat exclusively for a passenger for 120 seconds.

**Steps**:
1. Client POSTs `SeatHoldRequest` to `/api/flights/{flightId}/seats/{seatNumber}/hold`.
2. `SeatController` calls `SeatCommandService.holdSeat(flightId, seatNumber, passengerId)`.
3. Within a transaction:
   - Load `Flight` by `flightId`.
   - Lock the corresponding `Seat` via `SeatRepository.findForUpdateByFlightAndSeatNumber`.
   - Ensure `Seat.state == AVAILABLE`.
   - Check for an existing active `SeatHold` for the seat that has not yet expired.
   - Create new `SeatHold` with:
     - `status = ACTIVE`
     - `expires_at = now + 120 seconds`
   - Set `Seat.state = HELD`.
   - Save `SeatHold` and rely on the transaction to flush the seat change.
   - Evict the seat map cache entry for that flight.

**Diagram:**

```mermaid
sequenceDiagram
    participant C as Client
    participant SC as SeatController
    participant SCS as SeatCommandService
    participant DB as PostgreSQL

    C->>SC: POST /flights/{flightId}/seats/{seatNumber}/hold
    SC->>SCS: holdSeat(flightId, seatNumber, passengerId)
    SCS->>DB: load Flight, lock Seat
    SCS->>DB: check active SeatHold for seat
    alt seat available and no active hold
        SCS->>DB: insert SeatHold (ACTIVE, expires_at)
        SCS->>DB: update Seat.state = HELD
        SCS-->>SC: SeatHoldResponse
    else conflict
        SCS-->>SC: throw SeatNotAvailable/SeatAlreadyHeld
    end
    SC-->>C: 200 OK or 409 CONFLICT
```

---

#### 1.3 Seat Confirmation

**Goal**: Permanently assign a held seat to a passenger during check-in.

**Steps**:
1. Client POSTs `SeatConfirmRequest` to `/api/seat-holds/{holdId}/confirm` with `checkInSessionId`.
2. `SeatController` calls `SeatCommandService.confirmSeat(holdId, checkInSessionId)`.
3. Within a transaction:
   - Lock the `SeatHold` record.
   - Verify `SeatHold.status == ACTIVE` and `expires_at > now`.
   - Retrieve and verify `Seat` is still `HELD`.
   - Load `CheckInSession`; ensure it is neither `CANCELLED` nor `COMPLETED`.
   - If `requires_additional_fee = true`, verify associated `Payment.status == AUTHORIZED`.
   - Check there is no existing `SeatAssignment` for the seat.
   - Create `SeatAssignment` with links to seat and session.
   - Set `Seat.state = CONFIRMED`.
   - Set `SeatHold.status = CONVERTED_TO_CONFIRMED`.
   - Evict the seat map cache entry for that flight.

**Diagram:**

```mermaid
sequenceDiagram
    participant C as Client
    participant SC as SeatController
    participant SCS as SeatCommandService
    participant DB as PostgreSQL

    C->>SC: POST /seat-holds/{holdId}/confirm
    SC->>SCS: confirmSeat(holdId, checkInSessionId)
    SCS->>DB: lock SeatHold
    SCS->>DB: load Seat, CheckInSession, Payment
    alt hold active and not expired and session valid
        SCS->>DB: check for existing SeatAssignment
        SCS->>DB: insert SeatAssignment
        SCS->>DB: update Seat.state = CONFIRMED
        SCS->>DB: update SeatHold.status = CONVERTED_TO_CONFIRMED
        SCS-->>SC: SeatAssignmentResponse
    else errors
        SCS-->>SC: appropriate exception (expired, conflict, payment required)
    end
    SC-->>C: 200 OK or error
```

---

#### 1.4 Baggage and Payment Flow

**Goal**: Validate baggage weight and perform payment for overweight baggage.

**Steps**:
1. Client POSTs `AddBaggageRequest` to `/api/checkins/{sessionId}/baggage`.
2. `CheckInController` calls `BaggageService.addBaggage(sessionId, request)`.
3. Within a transaction:
   - Load `CheckInSession` and ensure it is not `COMPLETED` or `CANCELLED`.
   - Insert `BaggageItem` rows for each item.
   - Recompute `totalBaggageWeight` for the session.
   - If `totalWeight <= 25 kg`:
     - Set `requiresAdditionalFee = false`.
     - Ensure status is `IN_PROGRESS` (if not already).
   - If `totalWeight > 25 kg`:
     - Set `requiresAdditionalFee = true`.
     - Set status to `WAITING_FOR_PAYMENT`.
     - Compute fee (simple rule: 10 units per kg over limit).
     - Call `PaymentService.initiatePayment(session, fee)` to create a `Payment`.

4. External payment simulation:
   - A separate client (or test) calls `POST /api/payments/callback` with `externalPaymentId` and `status`.
   - `PaymentService.handlePaymentCallback`:
     - Finds `Payment` by `externalPaymentId`.
     - Updates `Payment.status` and `completed_at`.
     - If `AUTHORIZED` and `CheckInSession.status == WAITING_FOR_PAYMENT`, set status back to `IN_PROGRESS`.

**Diagram (baggage + payment):**

```mermaid
sequenceDiagram
    participant C as Client
    participant CC as CheckInController
    participant BS as BaggageService
    participant PS as PaymentService
    participant DB as PostgreSQL

    C->>CC: POST /checkins/{id}/baggage
    CC->>BS: addBaggage(sessionId, items)
    BS->>DB: load CheckInSession
    BS->>DB: insert BaggageItems
    BS->>DB: compute total weight
    alt overweight
        BS->>PS: initiatePayment(session, fee)
        PS->>DB: insert Payment (PENDING)
        DB-->>PS: Payment
        PS->>DB: link Payment to CheckInSession (WAITING_FOR_PAYMENT)
    else within limit
        BS->>DB: update session (IN_PROGRESS, no fee)
    end
    BS-->>CC: updated CheckInSessionResponse
    CC-->>C: 200 OK
```

---

#### 1.5 Seat Hold Expiry (Background Worker)

**Goal**: Automatically release expired holds and free their seats.

**Steps**:
1. `SeatHoldExpiryScheduler` runs every 15 seconds.
2. Queries `SeatHoldRepository.findByStatusAndExpiresAtBefore(ACTIVE, now)`.
3. For each expired hold:
   - Calls `SeatCommandService.expireSeatHold(hold, flightId)`.
4. `expireSeatHold` (transactional):
   - Locks the `SeatHold`.
   - Validates it is still `ACTIVE` and actually expired.
   - If `Seat.state == HELD`, sets it back to `AVAILABLE`.
   - Marks `SeatHold.status = EXPIRED`.
   - Evicts seat map cache for that flight.

**Diagram:**

```mermaid
sequenceDiagram
    participant Sched as SeatHoldExpiryScheduler
    participant SCS as SeatCommandService
    participant DB as PostgreSQL

    Sched->>DB: find ACTIVE SeatHolds with expires_at < now
    DB-->>Sched: List<SeatHold>
    loop for each expired hold
        Sched->>SCS: expireSeatHold(hold, flightId)
        SCS->>DB: lock SeatHold
        SCS->>DB: update Seat.state, SeatHold.status
    end
```

---

### 2. Database Schema

Below is a relational view of the key tables and their relationships.

```text
flight (id PK)
  - flight_number
  - departure_time
  - arrival_time
  - origin
  - destination
  - status

seat (id PK)
  - flight_id FK -> flight.id
  - seat_number
  - seat_class
  - state
  - version

seat_hold (id PK)
  - seat_id FK -> seat.id
  - passenger_id
  - created_at
  - expires_at
  - status

seat_assignment (id PK)
  - seat_id FK -> seat.id (UNIQUE)
  - checkin_session_id FK -> checkin_session.id
  - passenger_id
  - assigned_at

checkin_session (id PK)
  - flight_id FK -> flight.id
  - passenger_id
  - status
  - created_at
  - updated_at
  - total_baggage_weight
  - requires_additional_fee
  - payment_id FK -> payment.id

baggage_item (id PK)
  - checkin_session_id FK -> checkin_session.id
  - weight_kg
  - description

payment (id PK)
  - amount
  - currency
  - status
  - initiated_at
  - completed_at
  - external_payment_id
```

#### Relationships

- `flight 1..* seat` – a flight has many seats.
- `seat 1..* seat_hold` – a seat can have many holds over time, but at most one `ACTIVE` at once.
- `seat 1..1 seat_assignment` – a seat may have at most one confirmed assignment.
- `flight 1..* checkin_session` – many check-in sessions per flight.
- `checkin_session 1..* baggage_item` – multiple baggage items per session.
- `checkin_session 1..1 payment` – at most one associated overweight payment.

**State History Storage**

- **Seat state history** is implicit across tables:
  - Holds (`seat_hold`) and assignments (`seat_assignment`) record key events.
  - Current state (`AVAILABLE`/`HELD`/`CONFIRMED`) is stored on `seat`.
- **Check-in state history**:
  - Current state on `checkin_session.status`.
  - Timestamps (`created_at`, `updated_at`) track when changes occurred.
- **Payment state history**:
  - Current payment status on `payment.status`.
  - `initiated_at` and `completed_at` mark time boundaries.

---

### 3. Summary

The implemented workflows ensure:
- **Seat consistency** via row-level locking, unique constraints, and clear lifecycles.
- **Time-bound holds** with both proactive expiry and soft validation.
- **Baggage and payment orchestration** integrated with check-in state.
- **High-performance seat map reads** with caching and efficient database access.

