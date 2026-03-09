## SkyHigh Core – Digital Check-In System PRD

### 1. Problem Statement

SkyHigh Airlines experiences heavy peak-hour traffic during flight check-in windows. Hundreds of passengers simultaneously attempt to:
- View seat maps
- Select and reserve seats
- Add baggage
- Complete check-in and obtain boarding passes

Manual or naïve implementations lead to:
- Conflicting seat assignments (overlapping seats)
- Slow seat map responses under load
- Inconsistent baggage fee handling
- Lack of visibility into check-in and payment status

SkyHigh Core is a backend service that must provide a fast, safe, and automated digital check-in workflow with strict consistency guarantees.

### 2. Goals

- **G1 – Conflict-free seat assignment**  
  Ensure that no two passengers can ever end up with the same seat on the same flight, even under high concurrency.

- **G2 – Time-bound seat holds (2 minutes)**  
  When a passenger selects a seat, it is reserved exclusively for them for 120 seconds, then automatically released if check-in is not completed.

- **G3 – Clear seat lifecycle**  
  Manage seat states with a strict lifecycle: `AVAILABLE → HELD → CONFIRMED`, with `CONFIRMED` being terminal.

- **G4 – Baggage validation & fee handling**  
  Enforce a maximum free baggage weight of 25 kg; trigger additional fees and payment flows when exceeded, and ensure check-in waits for payment completion when required.

- **G5 – High-performance seat map access**  
  Provide fast, scalable seat map reads suitable for peak usage (hundreds of concurrent users, P95 latency for seat map < 1 second).

- **G6 – Visibility into check-in state**  
  Represent check-in progress explicitly as: `IN_PROGRESS`, `WAITING_FOR_PAYMENT`, `COMPLETED`, `CANCELLED`.

- **G7 – Abuse detection hooks**  
  Provide basic points of integration for rate limiting and future abuse-detection logic.

### 3. Key Users

- **Passenger-facing web/mobile clients**
  - Browse seat maps
  - Start check-in
  - Hold/confirm seats
  - Add baggage and pay overweight fees

- **Airline operations / customer support**
  - Inspect seat map status
  - Inspect passenger check-in status
  - Troubleshoot seat and baggage/payment issues

- **Integration services**
  - Weight service (simulated here)
  - Payment service (simulated via callback)

### 4. Functional Requirements

#### 4.1 Seat Lifecycle & Allocation

- Each seat belongs to a specific flight instance (flight + date/time).
- Seat states:
  - `AVAILABLE`: seat can be browsed and selected.
  - `HELD`: seat is temporarily reserved by a passenger.
  - `CONFIRMED`: seat is permanently assigned and immutable.
- Rules:
  - A seat can be held only if its state is `AVAILABLE`.
  - A held seat is exclusive to one passenger via a `SeatHold`.
  - A `CONFIRMED` seat can never transition back to another state.

#### 4.2 Time-Bound Seat Hold (2 minutes)

- When a passenger selects a seat:
  - Create a `SeatHold` with `expires_at = now + 120 seconds`.
  - Set seat state to `HELD`.
- During the hold:
  - No other passenger can place an active hold on that seat.
  - No other assignment for that seat is possible.
- If hold expires:
  - Background worker identifies expired holds and:
    - Marks the hold as `EXPIRED`.
    - Returns seat state to `AVAILABLE` if it is still `HELD` for that hold.

#### 4.3 Conflict-Free Seat Assignment

- Given concurrent requests for the same seat:
  - At most one `SeatHold` in `ACTIVE` status can exist for a seat at a time.
  - At most one `SeatAssignment` can exist per seat.
- If multiple `confirmSeat` calls race:
  - Only the first successful transaction creates a `SeatAssignment` and sets `Seat.state = CONFIRMED`.
  - Others receive a conflict error.

#### 4.4 Baggage Validation & Payment

- Each check-in session may have multiple baggage items.
- Total baggage weight is the sum of all baggage items for the session.
- Maximum free baggage weight: **25 kg**.
- If total weight ≤ 25 kg:
  - No additional fee required.
  - Check-in may proceed to completion.
- If total weight > 25 kg:
  - Mark `requires_additional_fee = true`.
  - Transition check-in status to `WAITING_FOR_PAYMENT`.
  - Initiate a payment record and simulate an external payment through callbacks.
  - Check-in cannot be `COMPLETED` until payment is `AUTHORIZED`.

#### 4.5 Check-In Lifecycle

- `IN_PROGRESS`
  - Seat holds and seat confirmation allowed.
  - Baggage can be added.
  - Payment can be initiated for overweight.
- `WAITING_FOR_PAYMENT`
  - Payment for overweight baggage is pending.
  - Seat confirmation is allowed only if payment either is not required or has been authorized.
- `COMPLETED`
  - Final state after successful seat confirmation and payment (if applicable).
  - Session is immutable regarding baggage and seat changes.
- `CANCELLED`
  - Session is terminated; no more modifications allowed.

#### 4.6 Seat Map Read Performance

- Primary operation: `GET /flights/{flightId}/seat-map`.
- Must:
  - Return data for all seats of a flight.
  - Indicate seat state and class.
  - Support heavy read concurrency.
- Strategy:
  - Use JPA queries combined with application-level caching.

### 5. Non-Functional Requirements (NFRs)

- **NFR1 – Performance**
  - P95 latency for seat map endpoint (< 1 second) under normal peak load.
  - Minimal overhead for write operations (seat holds and confirms).

- **NFR2 – Consistency**
  - Strong consistency for seat assignments:
    - No duplicate seat assignments for the same seat and flight.
    - No active holds conflicts for the same seat.

- **NFR3 – Scalability**
  - Must support hundreds of concurrent users.
  - Read-heavy operations (seat maps) optimized via caching.

- **NFR4 – Reliability**
  - Seat holds must be reliably expired and released by scheduled background workers.
  - System should tolerate scheduler delays (soft validation of expiry on use).

- **NFR5 – Observability**
  - Basic metrics via Spring Boot Actuator.
  - Log key transitions (holds, confirmations, payments) through standard logging.

- **NFR6 – Security**
  - Service is designed to sit behind an API gateway that handles authentication/authorization.
  - Input validation via Bean Validation on request DTOs.

- **NFR7 – Operability**
  - A single `docker-compose.yml` can bring up Postgres and the app.
  - README explains how to bootstrap DB, run application, and background workers.

