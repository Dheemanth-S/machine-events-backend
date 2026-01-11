# Machine Events Backend System

## Overview

This project implements a backend system that ingests machine-generated events from a factory environment and provides statistical insights over configurable time windows.

The system is designed to be:

- **Thread-safe** under concurrent ingestion
- **Deterministic and testable**
- **Simple to reason about and explain in an interview**

---

## Tech Stack

- **Language:** Java 21
- **Framework:** Spring Boot 3.x
- **Database:** H2 (in-memory)
- **ORM:** Spring Data JPA (Hibernate)
- **Build Tool:** Maven
- **Testing:** JUnit 5

---

## Architecture

### Controller Layer
- Exposes REST APIs
- Handles request/response mapping
- Contains **no business logic**

### Service Layer
- Core business logic
- Validation rules
- Deduplication & update logic
- Statistics computation
- Transaction boundaries using `@Transactional`

### Repository Layer
- Database access via Spring Data JPA
- Custom aggregation queries for statistics

### Database Layer
- In-memory H2 database
- Unique constraint on `eventId` ensures correctness under concurrency

---

## Event Ingestion Rules

### Validation
An event is **rejected** if:
- `durationMs < 0`
- `durationMs > 6 hours`
- `eventTime` is more than **15 minutes in the future**

### receivedTime Handling
- Client-provided `receivedTime` is **ignored**
- Backend sets `receivedTime` at ingestion time
- Used only for update conflict resolution

---

## Deduplication & Update Logic

- Same `eventId` + identical payload → deduped
- Same `eventId` + different payload:
  - Newer `receivedTime` → update
  - Older `receivedTime` → ignored

Payload comparison excludes `receivedTime` and uses a deterministic hash.

---

## Special Defect Rule

- `defectCount = -1` means **unknown**
- Stored but ignored in defect calculations

---

## Thread Safety

Thread safety is guaranteed by:
- DB unique constraint on `eventId`
- Transactional ingestion
- No in-memory locking

---

## Data Model

Event table includes:
`eventId`, `machineId`, `eventTime`, `receivedTime`, `durationMs`, `defectCount`, `payloadHash`

---

## API Endpoints

### POST /events/batch
Batch ingestion with validation and deduplication.

### GET /events/stats
Machine statistics for a time window.

### GET /events/stats/top-defect-lines
Top defect-producing lines.

---

## Performance Strategy

- Single transactional batch ingestion
- Database-level deduplication
- In-memory database for fast I/O

See **BENCHMARK.md** for results.

---

## Tests

9 automated tests covering validation, deduplication, updates, stats boundaries, and concurrency.

Run:
```
./mvnw test
```

---

## Setup & Run Instructions

### Prerequisites
- Java 21

### Run
```
./mvnw spring-boot:run
```

---

## Improvements

- Persistent DB
- Pagination
- Metrics
- Docker support
