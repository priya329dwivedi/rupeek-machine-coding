# Hotel Booking Service

Backend for a hotel booking platform:
- Owners add their properties.
- Guests search for properties and book them for a range of dates.
- Bookings are paid for and can be cancelled.

Built with Java 21, Spring Boot 3.4 and Maven. Data is kept in memory.

## How to build and run

```bash
# Requires JDK 21
mvn test               # run all tests
mvn spring-boot:run    # start on http://localhost:8080
```

Interactive API docs: **http://localhost:8080/swagger-ui.html**. The OpenAPI spec is at `/v3/api-docs`.

### Configuration (`application.properties`)

| Property | Values | Default |
|---|---|---|
| `booking.pricing` | `flat`, `weekend` (+20% on Friday and Saturday nights) | `flat` |
| `booking.cancellation-policy` | `standard`, `non-refundable` | `standard` |

Example: `mvn spring-boot:run -Dspring-boot.run.arguments=--booking.pricing=weekend`

## API

| Method | Path | Purpose |
|---|---|---|
| POST | `/owners` | Create an owner account |
| GET | `/owners/{ownerId}` | Get an owner and its property ids |
| POST | `/owners/{ownerId}/properties` | Add a property to an owner |
| GET | `/properties/{propertyId}` | Get a property |
| GET | `/properties/search` | Search available properties |
| POST | `/bookings` | Book a room type for a date range. Holds the room; status `PENDING_PAYMENT` |
| GET | `/bookings/{bookingId}` | Get a booking |
| POST | `/bookings/{bookingId}/payments` | Pay for a booking (optional `Idempotency-Key` header) |
| POST | `/bookings/{bookingId}/cancel` | Cancel a booking. Releases the room and returns the refund amount |

Errors come back as `{"error": "..."}` with these status codes:
- `400`: invalid input
- `404`: not found
- `409`: no room available, or an illegal state change, for example paying for a cancelled booking

### End-to-end example

```bash
# 1. Owner and property
curl -X POST localhost:8080/owners -H 'Content-Type: application/json' -d '{"name":"Taj Group"}'

curl -X POST localhost:8080/owners/{ownerId}/properties -H 'Content-Type: application/json' \
  -d '{"name":"Taj MG Road","city":"Bangalore","locality":"MG Road","starRating":5,
       "amenities":["WIFI","POOL"],
       "roomTypes":[{"name":"Deluxe","maxGuests":2,"pricePerNight":3000,"totalRooms":5}]}'

# 2. Search
#    optional: &locality=MG%20Road &minPrice=1000 &maxPrice=5000 &amenities=WIFI,POOL &minStars=4
curl "localhost:8080/properties/search?city=Bangalore&checkIn=2027-01-10&checkOut=2027-01-12&guests=2"

# 3. Book
curl -X POST localhost:8080/bookings -H 'Content-Type: application/json' \
  -d '{"guestId":"g1","propertyId":"...","roomTypeId":"...","checkIn":"2027-01-10","checkOut":"2027-01-12","guests":2}'

# 4. Pay. instrument = card number, UPI id or wallet id, depending on method
curl -X POST localhost:8080/bookings/{bookingId}/payments -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: 7f3c...' -d '{"method":"UPI","instrument":"guest@okbank"}'

# 5. Cancel
curl -X POST localhost:8080/bookings/{bookingId}/cancel
```

Search returns each matching property with only its matching room types. Each room type shows its `pricePerNight`, the `totalPrice` for the stay, and `roomsLeft`.

The mock payment gateway approves everything except these test instruments, which it declines: `4000000000000002` (card), `fail@upi` and `fail-wallet`.

## Project structure

```
com.hotelbooking
├── domain/              plain Java business objects and rules, with no Spring imports
│   ├── common/          Money, DateRange, Location, exceptions
│   ├── property/        Owner, Property, RoomType, Amenity
│   ├── booking/         Booking, BookingStatus
│   └── payment/         Payment, PaymentMethod, PaymentStatus
├── repository/          storage interfaces
│   └── inmemory/        ConcurrentHashMap implementations
├── service/             PropertyService, InventoryService, BookingService
│   ├── search/          SearchService, SearchCriteria, SearchFilter
│   │   └── filter/      one class per filter
│   ├── pricing/         PricingStrategy + Flat / Weekend
│   ├── payment/         PaymentService, PaymentProcessor + Card / UPI / Wallet, PaymentGateway + mock
│   └── cancellation/    CancellationService, CancellationPolicy + Standard / NonRefundable
└── api/                 REST controllers, request DTOs, GlobalExceptionHandler, OpenApiConfig
```

The layers depend on each other in one direction: `api` → `service` → `repository` and `domain`. The domain doesn't depend on Spring or on how data is stored.

## Design decisions

### Guiding principle
Keep it simple and to the point. A pattern is used only where the brief asks for something to be pluggable. Everything else is plain classes with constructors.

| Where | Pattern | How to extend |
|---|---|---|
| Search filters | Strategy (`SearchFilter`) | Add one `@Component` class and a field on `SearchCriteria` |
| Payment methods | Strategy (`PaymentProcessor`) + map lookup | Add one enum value and one `@Component` class |
| Payment provider | Adapter interface (`PaymentGateway`) | Add a real gateway class instead of the mock |
| Pricing | Strategy (`PricingStrategy`), chosen by config | Add one `@Component` class |
| Cancellation / refund | Strategy (`CancellationPolicy`), chosen by config | Add one `@Component` class |
| Booking lifecycle | State machine as an enum (`BookingStatus`) | Add a state and its allowed moves |
| Storage | Repository interfaces | Add JPA implementations; services don't change |

### Domain model
- **Value objects (`Money`, `DateRange`, `Location`)** are immutable records that check their own input. For example, a `DateRange` whose check-out isn't after its check-in can't be created.
- **`DateRange` counts check-in but not check-out.** `[10th, 12th)` covers the nights of the 10th and 11th, so another guest can check in on the 12th.
- **`Owner` → `Property` → `RoomType`.**
  - An `Owner` holds a list of property IDs. A standalone hotel is simply an owner with one property, and a chain is an owner with many. There's no "single vs chain" flag and no separate code path (requirement 3.2).
  - `Property` refers to its owner by `ownerId` rather than holding an `Owner` object, so the two stay independent, as they would in a database.
- **Inventory is counted per room type.** For example, "Deluxe: 5 rooms". Individual physical rooms aren't tracked.
- **Booking lifecycle.** `BookingStatus` is a small state machine:
  ```
  PENDING_PAYMENT ──pay ok──▶ CONFIRMED ──cancel──▶ CANCELLED
         │  └──pay failed──▶ PAYMENT_FAILED
         └──cancel (abandoned)──▶ CANCELLED
  ```
  The status can only change through `confirm()`, `markPaymentFailed()` or `cancel()`. An illegal move throws `InvalidStateTransitionException`, which becomes HTTP 409.
  An enum with a `switch` is used rather than one class per state (the full State pattern). With four states and no behaviour that differs per state, the enum is clearer.

### Inventory and availability
- `InventoryRepository` stores **how many rooms of a room type are booked on each night**, keyed by `(roomTypeId, date)`.
- Rooms available for a stay = `totalRooms` minus the bookings on the **busiest night** of the stay. A room type that is full on even one night can't be booked for that stay.
- `reserve(roomType, stay)` adds 1 to every night of the stay, and `release(roomTypeId, stay)` subtracts 1 from every night.

### Booking flow
`BookingService.createBooking` does the following, in order:
1. Look up the property and room type. Unknown ones return 404.
2. Validate the request:
   - check-in isn't in the past
   - the number of guests is at most the room type's `maxGuests`
   This happens **before** touching inventory, so a request that fails validation never holds a room.
3. `inventoryService.reserve(...)` holds one room for every night, or throws `RoomNotAvailableException`, which becomes HTTP 409.
4. Price the stay with the active `PricingStrategy`.
5. Save the `Booking` in `PENDING_PAYMENT`.

The room is held from the moment the booking is created, **not** when it's paid for, so a guest can't lose the room while paying. Payment then confirms the booking, and a failed payment or a cancellation releases the room.

### Concurrency
- **No double-booking.** Two guests must not both see "1 room left" and both book it, so checking availability and incrementing the count happen as **one atomic step**.
  - `InventoryService.reserve` and `release` run in a `synchronized` block on a **lock per room type**, kept in a `ConcurrentHashMap<roomTypeId, lock>`.
  - Bookings for the same room type queue up; bookings for different room types or hotels never wait on each other.
  - A test sends 20 threads at the last room at the same instant and checks that exactly one succeeds.
- **Why not a `Semaphore(totalRooms)`?**
  - A semaphore limits how many *threads* are inside the block, not how many *rooms* are taken. With N permits, N threads could all read "1 left" and all book it, so check-then-act still needs a single permit, which is just a lock.
  - Rooms are also held per *night*, which one counter per room type can't represent.
- **Pay and cancel on one booking can't interleave.** `PaymentService.pay` and `CancellationService.cancel` both lock on the booking.
- **Limitation:** both locks live inside one JVM, and the booking lock relies on the in-memory repository returning the same object every time. With a database and several app instances, the database would take over:
  - an atomic conditional update for inventory: `UPDATE inventory SET booked = booked + 1 WHERE room_type = ? AND night IN (...) AND booked < total`, then check the number of updated rows
  - optimistic locking (a version column) on the booking row

### Search
- `SearchFilter` is a one-method interface: `matches(property, roomType, criteria)`.
- There's one small class per rule: `GuestCapacityFilter`, `LocalityFilter`, `PriceRangeFilter`, `AmenityFilter` and `StarRatingFilter`. A filter whose parameter wasn't given lets everything through.
- Each filter is a Spring `@Component`. `SearchService` receives all of them as a `List<SearchFilter>` and keeps a room type only if every filter matches. **Adding a filter doesn't change `SearchService`** (open/closed principle).
- Filters work on room types, not whole properties. Price and capacity belong to a room type, so one interface covers both property-level rules (stars, amenities) and room-level rules (price, guests).
- **Availability isn't one of the filters.** It always applies and it also supplies `roomsLeft`, so `SearchService` checks it directly, after the cheaper filters have run.
- City is matched first through `PropertyRepository.findByCity` (case-insensitive). The price filter compares the per-night price.

### Pricing
- `PricingStrategy.priceFor(roomType, stay)` returns the total for the stay.
  - `FlatPricingStrategy`: `pricePerNight × nights`.
  - `WeekendPricingStrategy`: prices each night separately, with Friday and Saturday nights at +20%.
- **Search and booking use the same strategy**, so the `totalPrice` shown in search is exactly what the guest is charged.
- The price is fixed when the booking is created and stored on it. Later price changes don't affect existing bookings or their refunds.

### Payment
- **`PaymentProcessor`** has one implementation per method: Card, UPI and Wallet.
  - Each checks its own details: a 16-digit card number, a `name@bank` UPI id, or a non-blank wallet id.
  - Each then charges through **`PaymentGateway`**, our own interface over the third-party provider. `MockPaymentGateway` is the only implementation.
- `PaymentService` builds a `Map<PaymentMethod, PaymentProcessor>` from all processor beans.
- **The payment result drives the booking status:**

  | Outcome | Payment record | Booking | Room |
  |---|---|---|---|
  | Gateway approves | `SUCCESS` saved | `CONFIRMED` | stays held |
  | Gateway declines | `FAILED` saved | `PAYMENT_FAILED` | released |
  | Invalid details (400) | not saved, gateway not called | stays `PENDING_PAYMENT` | held, guest can retry |
  | Booking not `PENDING_PAYMENT` | rejected with 409 | unchanged | unchanged |

- Every attempt that reaches the gateway is saved as a `Payment`, which gives an audit trail and is used for refunds.
- A decline is final: the room is released and the guest makes a new booking. This keeps the state machine simple.
- **Idempotency.** The client may send an `Idempotency-Key` header, for example one UUID per checkout attempt.
  - A repeated key returns **the original `Payment`**, whether it succeeded or failed. The gateway isn't called again and the booking isn't touched. A client that timed out can retry safely and gets the real result.
  - The lookup runs inside the per-booking lock, so two simultaneous retries can't both charge.
  - Reusing a key for a different booking returns 400.
  - Without a key, paying a booking that is no longer `PENDING_PAYMENT` returns 409, so there's still no double charge.

### Cancellation
- `CancellationPolicy.refundFor(booking, cancelledOn)` returns the refund amount.
  - `StandardCancellationPolicy`:

    | When cancelled | Refund |
    |---|---|
    | 2 or more days before check-in | 100% |
    | 1 day before check-in | 50% |
    | On the check-in day | 0 |

  - `NonRefundableCancellationPolicy`: always 0.
- The cancellation date is passed into the policy rather than read from the clock inside it, so policies are pure functions and easy to test.
- **`CancellationService.cancel` flow:**
  1. Reject the request if the check-in date has already passed.
  2. Call `booking.cancel()`. The state machine allows this only from `PENDING_PAYMENT` or `CONFIRMED`; otherwise it returns 409.
  3. Release the room.
  4. Refund **only if the booking was paid**: call `gateway.refund(transactionId, amount)` and record `refundedAmount` on the `Payment`.
- Because the status check runs first, the room can never be released twice.
- Refunds go through `PaymentGateway` directly, because a refund always goes back to the original transaction whatever method was used.

### Persistence
- There are five repository interfaces: `Owner`, `Property`, `Booking`, `Inventory` and `Payment`. Each has a `ConcurrentHashMap` implementation, and services depend only on the interfaces.
- Each repository exposes only the queries currently used. There's no generic base class on purpose, to keep it simple.

### API layer
- Request DTOs are Java records with Bean Validation annotations. Each has a `toDomain()` (or similar) method that converts it into domain objects.
- `GlobalExceptionHandler` maps domain exceptions to 400, 404 and 409 in one place.
- Controllers return the domain objects directly to keep things simple. In production, separate response DTOs would stop the API from changing whenever the domain changes.
- `springdoc-openapi` generates Swagger UI from the controllers.

## Testing

`mvn test` runs 53 tests:

| Test class | What it covers |
|---|---|
| `DateRangeTest`, `PropertyTest` | Value objects and validation: date order, nights, star rating, room counts, money rounding |
| `BookingStateTest` | Booking state machine: legal moves, and illegal ones rejected |
| `PropertyServiceTest` | Standalone owner and chain owner go through the same code path; unknown owner |
| `SearchServiceTest` | City match, each filter, guest capacity, availability on any night, check-out day free, rooms left |
| `BookingServiceTest` | Pricing, double-booking, back-to-back stays, validation before reserving, **20 threads racing for the last room** |
| `PricingStrategyTest` | Flat price, and the weekend surge on Friday and Saturday nights |
| `PaymentServiceTest` | Success confirms; decline fails the booking and releases the room; invalid details allow retry; no double payment; idempotent retries |
| `CancellationPolicyTest` | Refund tiers of each policy, as pure functions |
| `CancellationServiceTest` | Refund recorded, room released exactly once, illegal cancels rejected |
| `HotelBookingApiTest` | Full HTTP flow add → search → book → pay → cancel on the real Spring context; 400, 404 and 409 mapping |

- Service tests use the real in-memory repositories instead of mocks. They're fast and test real behaviour.
- `HotelBookingApiTest` is the only test that starts Spring. It checks that the beans are wired together correctly and that errors map to the right HTTP status codes.
- **The concurrency test was checked against a broken version.** With the `synchronized` block removed from `InventoryService.reserve`, all 20 threads booked the single room and the test failed.

## Assumptions
- There is a single currency (INR).
- One booking is for one room of one room type, and the number of guests must fit that room type's `maxGuests`.
- Booking rejects a check-in date in the past. Search doesn't.
- One pricing strategy and one cancellation policy apply to the whole platform at a time, chosen in config.
- The mock gateway answers immediately, and the mock refund always succeeds.
- Idempotency keys never expire.
- Authentication is out of scope. The guest is identified by a `guestId` in the request.
- Properties can only be added, not updated or deleted.

## What I would do with more time
In priority order:
1. **Use a real database with database-level concurrency control:**
   - an atomic conditional update on inventory
   - optimistic locking on bookings

   This replaces the in-JVM locks, so the service can run as several instances.
2. **Expire unpaid `PENDING_PAYMENT` bookings** after a few minutes, so abandoned checkouts don't hold rooms forever.
3. **Accept the gateway's asynchronous webhook** (payment pending → success or failure), and **retry failed refunds** from a queue.
4. **Add response DTOs**, so the API doesn't change whenever the domain does.
5. **Let each property choose its own pricing and cancellation policy**, by storing a type on `Property` and looking it up in a map, the same way payment processors are chosen.
6. **Add occupancy-based dynamic pricing**, for example +10% when over 80% of rooms are booked. It would be one more `PricingStrategy`.
7. Allow a retry with another payment method after a decline, instead of making the guest rebook.
8. Allow booking several rooms in one booking. Add pagination and sorting to search. Expire idempotency keys after 24 hours.
9. Add update and delete endpoints for properties.
