# Machine Coding Practice: Booking Systems

Solutions to two take-home machine-coding exercises, each a runnable Spring Boot service:

| Folder | Problem | Highlights |
|---|---|---|
| [`hotel-booking/`](hotel-booking/README.md) | **Hotel Booking System**: search properties, book rooms for a date range, pay, cancel | Inventory counted per room type per night; lock per room type; filters, payments, pricing and cancellation as strategies |
| [`maid-booking/`](maid-booking/README.md) | **Maid Booking System**: search maids, book **instant / scheduled / recurring**, pay and cancel **per visit** | Booking types as a strategy (request → time slots); busy time read from visits; lock per maid; all-or-nothing recurring series |

Each folder has its own README covering how to run it, the API, design decisions and trade-offs, assumptions, tests, and what I'd do with more time.

## Tech
- Java 21, Spring Boot 3.4, Maven
- In-memory repositories behind interfaces
- Mock payment gateway
- OpenAPI / Swagger UI

## Run

```bash
cd hotel-booking   # or maid-booking
mvn test           # hotel-booking: 53 tests, maid-booking: 58 tests
mvn spring-boot:run
# Swagger UI: http://localhost:8080/swagger-ui.html
```
