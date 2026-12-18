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

## API

| Method | Path | What |
|---|---|---|
| POST | `/api/screenings` | Create a screening (title, hall, start time, `rows` x `seatsPerRow` layout, price, active) |
| GET | `/api/screenings/{id}` | Get a screening |
| PUT | `/api/screenings/{id}` | Update a screening; the layout is locked once it has bookings |
| POST | `/api/screenings/{id}/bookings` | Book seats: `{ "customerName", "phone", "seats": ["A1","A2"] }` |
| GET | `/api/bookings?hall=&date=&status=&phone=&size=&after=` | Search a hall's bookings, newest first; `date` is the screening's IST date; pass `nextCursor` as `after` for the next page |
| POST | `/api/bookings/{id}/cancel` | Cancel an active booking before its screening starts; frees its seats; repeating it changes nothing |
| GET | `/api/reports/sales?hall=&date=` | Active ticket sales for a hall on an IST date: seats and amount per screening, plus grand totals |
| GET | `/api/bookings/{id}` | Get a booking with seats, prices, total and status |

Seat ids are a row letter and a seat number (`B4`); rows run from `A`, numbers from `1`. A seat can be held by one active booking per screening; if any requested seat is taken, the whole booking is rejected with `409 SEAT_UNAVAILABLE` and no seat is reserved.

## Error format

Every error response has the same JSON shape:

```json
{ "timestamp": "...", "status": 400, "code": "VALIDATION_FAILED", "message": "...", "path": "/...",
  "fieldErrors": [ { "field": "phone", "message": "must be 10 digits" } ] }
```

## Pull requests

| # | Problem | PR |
|---|---------|----|
| 1 | Screenings and Ticket Booking API | [#1](../../pull/1) |
| 2 | Booking Search | [#2](../../pull/2) |
| 3 | Exclusive Seat Allocation | [#3](../../pull/3) |
| 4 | Cancellation and Ticket Sales Report | [#4](../../pull/4) |
