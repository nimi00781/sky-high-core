## Chat History – Design Journey with AI Assistant

This document summarizes how the SkyHigh Core system was designed and implemented with help from an AI assistant.

### 1. Understanding the Problem

- The initial requirement described **SkyHigh Airlines' digital check-in** needs:
  - Time-bound seat holds (2 minutes).
  - Conflict-free seat assignments.
  - Baggage weight validation and extra-fee handling.
  - High-performance seat map browsing.
  - Abuse-resistance and scalability during peak usage.
- With the assistant, we clarified:
  - The **seat lifecycle** (`AVAILABLE → HELD → CONFIRMED`).
  - The need for **hard guarantees** against seat conflicts.
  - The need for a **check-in session state machine** with clear states.

### 2. High-Level Design with AI

- The assistant first produced a **high-level architecture**:
  - A layered Spring Boot service on Java 17.
  - PostgreSQL as the relational backing store.
  - Entities for `Flight`, `Seat`, `SeatHold`, `SeatAssignment`, `CheckInSession`, `BaggageItem`, and `Payment`.
  - Domain enums for seat/check-in/hold/payment states.
- It recommended:
  - Using **row-level locking** or **optimistic locking** on `Seat` to prevent concurrent conflicts.
  - A `SeatHold` table with expiry timestamps and a scheduled job for cleanup.
  - A **separate payment integration** component (simulated) with callbacks.

### 3. Low-Level Design with AI

- Next, we requested a **low-level design**:
  - Detailed entity schemas, fields, constraints, and relationships.
  - The roles of services (`SeatCommandService`, `SeatQueryService`, `CheckInService`, `BaggageService`, `PaymentService`).
  - Transaction boundaries for holds, confirmations, baggage updates, and payments.
  - Background expiry of seat holds using a scheduler.
- The assistant documented:
  - Pseudo-SQL for the database schema.
  - Detailed method-level steps (e.g., how `confirmSeat` validates state and payment).
  - Error handling patterns and HTTP status mapping.

### 4. Implementation with AI

- The assistant then **implemented the full Spring Boot application**:
  - Set up `pom.xml` with Spring Boot, JPA, validation, Actuator, Caffeine, and PostgreSQL.
  - Created:
    - Entities and enums in `domain`.
    - Repositories in `repository`.
    - Services in `service`.
    - Controllers and DTOs in `api`.
    - `SeatHoldExpiryScheduler` for scheduled hold expiry.
    - `CacheConfig` to configure the seat map cache.
    - `GlobalExceptionHandler` for consistent error responses.
- Decisions validated via AI:
  - Cache invalidation was wired to operations that change seat state (hold, confirm, expire).
  - Payment handling was kept **simulated** with a `PaymentService` and callback endpoint.
  - `CheckInSession` status transitions enforce payment and baggage rules.

### 5. Testing Strategy with AI

- We requested **unit tests with JUnit and Mockito**, and the assistant:
  - Added service tests (`SeatCommandServiceTest`, `SeatQueryServiceTest`, `CheckInServiceTest`, `BaggageServiceTest`, `PaymentServiceTest`).
  - Added controller integration-style tests (`ControllersTest`) focused on delegation.
  - Added scheduler tests (`SeatHoldExpirySchedulerTest`) to ensure expired holds are processed.
  - Configured **JaCoCo** in `pom.xml` for coverage reporting.
- It could not run Maven itself in this environment, so it:
  - Performed static review to ensure compilation consistency.
  - Provided commands to run tests and generate coverage locally (`mvn test jacoco:report`).

### 6. Documentation and Packaging with AI

- Finally, we asked the assistant to create all required project documents:
  - `PRD.md`: Problem definition, goals, and NFRs.
  - `README.md`: Setup, run instructions, background workers, and endpoint summary.
  - `PROJECT_STRUCTURE.md`: Explanation of the folder and module layout.
  - `WORKFLOW_DESIGN.md`: Detailed workflows, diagrams, and DB schema explanation.
  - `ARCHITECTURE.md`: Architecture overview and diagrams.
  - `API-SPECIFICATION.yml`: OpenAPI-style spec for the REST API.
  - `docker-compose.yml`: Local orchestration for PostgreSQL and the app.
  - `CHAT_HISTORY.md`: This narrative.
- The assistant also:
  - Removed leftover boilerplate (`org.example.Main`) and cleaned the root.
  - Added a `Dockerfile` for containerizing the Spring Boot application.
  - Wired JaCoCo to produce a coverage report.

### 7. Key Design Decisions Influenced by AI

- **Concurrency strategy**:
  - Use pessimistic locking and unique constraints instead of ad-hoc synchronization.
  - Store hold expirations as timestamps and validate both at use-time and via background jobs.

- **State modeling**:
  - Keep separate aggregates: `Seat`, `SeatHold`, `SeatAssignment`, `CheckInSession`, and `Payment`.
  - Represent check-in progression with an explicit status enum instead of booleans.

- **Performance**:
  - Introduce read caching (Caffeine) for seat maps with short TTL and cache eviction on writes.

- **Test coverage**:
  - Follow a **service-first** testing strategy, with lightweight controller and scheduler tests.

Overall, the AI assistant was used iteratively: first to shape the architecture, then to design detailed flows and schema, then to implement code and tests, and finally to assemble documentation and Docker-based deployment artifacts.

