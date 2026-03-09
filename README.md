## SkyHigh Core – Digital Check-In System

### Overview

SkyHigh Core is a Java 17 / Spring Boot backend service that powers digital self check-in for SkyHigh Airlines.  
It provides:
- Conflict-free seat holds and confirmations
- Time-bound seat reservations (2 minutes)
- Baggage handling with overweight fee orchestration
- Clear check-in session state
- High-performance seat map browsing

This repository contains everything needed to **run the service locally** using Docker Compose, including PostgreSQL.

### Tech Stack

- **Language**: Java 17  
- **Framework**: Spring Boot 3  
- **Database**: PostgreSQL  
- **ORM**: Spring Data JPA  
- **Caching**: Spring Cache + Caffeine (in-memory)  
- **Build**: Maven  
- **Testing**: JUnit 5, Mockito, JaCoCo (coverage)

### Prerequisites

- Docker and Docker Compose installed
- Java 17 (for running locally without Docker, optional)
- Maven (for running tests and generating coverage, optional)

### Running with Docker Compose

1. From the project root:
   ```bash
   docker-compose up --build
   ```

2. This will start:
   - `postgres` at `localhost:5432`
     - DB: `skyhigh_core`
     - User: `skyhigh`
     - Password: `skyhigh`
   - `skyhigh-core` Spring Boot app at `http://localhost:8080`

3. Verify health:
   ```bash
   curl http://localhost:8080/actuator/health
   ```

### Running Locally (without Docker)

1. Ensure Postgres is running locally with the same credentials as `application.yml`:

   - Create DB and user:
     ```sql
     CREATE DATABASE skyhigh_core;
     CREATE USER skyhigh WITH PASSWORD 'skyhigh';
     GRANT ALL PRIVILEGES ON DATABASE skyhigh_core TO skyhigh;
     ```

2. Start the app:

   ```bash
   mvn spring-boot:run
   ```

3. Application is available at `http://localhost:8080`.

### Background Workers

Seat hold expiry is handled by a scheduled worker inside the main Spring Boot process:
- `SeatHoldExpiryScheduler` (Spring `@Scheduled`) runs every 15 seconds.
- No separate worker process is needed; by running the application, you also run background jobs.

### Running Tests and Coverage

1. Run unit tests:
   ```bash
   mvn test
   ```

2. Generate JaCoCo coverage report:
   ```bash
   mvn test jacoco:report
   ```

3. Open the HTML report at:
   - `target/site/jacoco/index.html`

### Key Endpoints (Summary)

- **Seat map**
  - `GET /api/flights/{flightId}/seat-map`

- **Seat holds & confirmation**
  - `POST /api/flights/{flightId}/seats/{seatNumber}/hold`
  - `POST /api/seat-holds/{holdId}/confirm`

- **Check-in**
  - `POST /api/checkins`
  - `GET /api/checkins/{sessionId}`
  - `POST /api/checkins/{sessionId}/baggage`
  - `POST /api/checkins/{sessionId}/complete`

- **Payments (simulated callbacks)**
  - `POST /api/payments/callback`

For full request/response details, see `API-SPECIFICATION.yml`.

