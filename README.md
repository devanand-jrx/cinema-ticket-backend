# cinema-ticket-backend

Backend for a small cinema chain: staff manage screenings, customers book numbered seats, staff search bookings and review ticket sales.

Spring Boot 3.4.0 · Java 21 · H2 (in-memory, PostgreSQL mode) · Flyway

## Run

```bash
mvn spring-boot:run          # http://localhost:8080
```

## Test

```bash
mvn test
```

## Error format

Every error response has the same JSON shape:

```json
{ "timestamp": "...", "status": 400, "code": "VALIDATION_FAILED", "message": "...", "path": "/...",
  "fieldErrors": [ { "field": "phone", "message": "must be 10 digits" } ] }
```

## Pull requests

| # | Problem | PR |
|---|---------|----|
| 1 | Screenings and Ticket Booking API | |
| 2 | Booking Search | |
| 3 | Exclusive Seat Allocation | |
| 4 | Cancellation and Ticket Sales Report | |
