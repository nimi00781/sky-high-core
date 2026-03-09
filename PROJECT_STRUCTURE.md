## Project Structure

High-level layout of the SkyHigh Core backend.

```text
.
├── pom.xml
├── PRD.md
├── README.md
├── PROJECT_STRUCTURE.md
├── WORKFLOW_DESIGN.md
├── ARCHITECTURE.md
├── API-SPECIFICATION.yml
├── docker-compose.yml
├── CHAT_HISTORY.md
├── src
│   ├── main
│   │   ├── java
│   │   │   └── com/skyhigh/core
│   │   │       ├── SkyhighCoreApplication.java
│   │   │       ├── api
│   │   │       ├── config
│   │   │       ├── domain
│   │   │       ├── exception
│   │   │       ├── repository
│   │   │       ├── schedule
│   │   │       └── service
│   │   └── resources
│   │       └── application.yml
│   └── test
│       └── java
│           └── com/skyhigh/core
│               ├── api
│               ├── schedule
│               └── service
```

### Root Files

- **`pom.xml`**: Maven build configuration, dependencies, Spring Boot and JaCoCo plugins.
- **`PRD.md`**: Product requirements document describing problem, goals, and NFRs.
- **`README.md`**: Setup, run instructions, testing, and high-level endpoint summary.
- **`PROJECT_STRUCTURE.md`**: This file; explains module and folder purposes.
- **`WORKFLOW_DESIGN.md`**: Details primary business flows, diagrams, and DB design.
- **`ARCHITECTURE.md`**: Explains overall architecture with diagrams.
- **`API-SPECIFICATION.yml`**: OpenAPI-style specification of REST endpoints.
- **`docker-compose.yml`**: Starts PostgreSQL and the Spring Boot app.
- **`CHAT_HISTORY.md`**: Narrative of the design journey with AI assistance.

### `src/main/java/com/skyhigh/core`

- **`SkyhighCoreApplication.java`**
  - Spring Boot entry point; enables auto-configuration and scheduling.

- **`api`**
  - REST controllers and DTOs.
  - `FlightController`: seat map read endpoint.
  - `SeatController`: seat hold and confirmation endpoints.
  - `CheckInController`: check-in lifecycle endpoints.
  - `PaymentCallbackController`: simulated payment callbacks.
  - `GlobalExceptionHandler`: maps domain exceptions to HTTP responses.
  - `api/dto`: request/response types (e.g., `SeatHoldRequest`, `CheckInSessionResponse`).

- **`config`**
  - Cross-cutting application configuration.
  - `CacheConfig`: configures Caffeine cache for seat maps.

- **`domain`**
  - JPA entities and enums modeling the domain:
    - `Flight`, `Seat`, `SeatHold`, `SeatAssignment`
    - `CheckInSession`, `BaggageItem`, `Payment`
    - Enums: `SeatState`, `SeatHoldStatus`, `CheckInStatus`, `PaymentStatus`, `FlightStatus`

- **`exception`**
  - Domain-specific runtime exceptions:
    - `SeatNotAvailableException`, `SeatAlreadyHeldException`, `SeatHoldExpiredException`
    - `SeatAlreadyConfirmedException`, `CheckInStateException`, `PaymentRequiredException`
    - `RateLimitExceededException` (for future abuse detection integrations)

- **`repository`**
  - Spring Data JPA repositories for persistence:
    - `FlightRepository`, `SeatRepository`, `SeatHoldRepository`, `SeatAssignmentRepository`
    - `CheckInSessionRepository`, `BaggageItemRepository`, `PaymentRepository`

- **`schedule`**
  - Scheduled/background components:
    - `SeatHoldExpiryScheduler`: periodically expires seat holds and releases seats.

- **`service`**
  - Business logic layer:
    - `SeatQueryService`: read-only seat map access with caching.
    - `SeatCommandService`: seat holds, confirmations, and expiry behavior.
    - `CheckInService`: manages check-in session lifecycle.
    - `BaggageService`: baggage aggregation, overweight detection, and payment triggering.
    - `PaymentService`: payment simulation and callback handling.

### `src/main/resources`

- **`application.yml`**
  - Spring Boot configuration:
    - Datasource (PostgreSQL), JPA settings, server port, Actuator, and Jackson settings.

### `src/test/java/com/skyhigh/core`

- **`api`**
  - `ControllersTest`: verifies controllers delegate to their services correctly.

- **`service`**
  - `SeatCommandServiceTest`, `SeatQueryServiceTest`
  - `CheckInServiceTest`, `BaggageServiceTest`, `PaymentServiceTest`
  - Cover major service behaviors, including happy paths and key edge cases.

- **`schedule`**
  - `SeatHoldExpirySchedulerTest`: validates that expired holds are passed to the command service.

