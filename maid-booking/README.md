# Maid Booking Service

Backend for a home-services (maid) booking platform:
- Maids are onboarded with their skills, price and weekly working hours.
- Customers find a free maid and book her **instantly**, **for a scheduled time**, or **on a recurring basis**.
- Each visit is paid for separately, and a visit or a whole recurring series can be cancelled.

Built with Java 21, Spring Boot 3.4 and Maven. Data is kept in memory.

## How to build and run

```bash
# Requires JDK 21
mvn test               # run all tests
mvn spring-boot:run    # start on http://localhost:8080
```

### Configuration (`application.properties`)

| Property | Values | Default |
|---|---|---|
| `booking.pricing` | `flat`, `peak-hours` (+25% for hours before 08:00 or from 18:00) | `flat` |
| `booking.cancellation-policy` | `standard`, `non-refundable` | `standard` |

Example: `mvn spring-boot:run -Dspring-boot.run.arguments=--booking.pricing=peak-hours`

## API

Interactive docs: **http://localhost:8080/swagger-ui.html**. The OpenAPI spec is at `/v3/api-docs`.

| Method | Path | Purpose |
|---|---|---|
| POST | `/maids` | Onboard a maid |
| GET | `/maids/{maidId}` | Get a maid |
| GET | `/maids/search` | Find maids who are free for a slot |
| POST | `/bookings` | Book a maid: `INSTANT`, `SCHEDULED` or `RECURRING`. Every visit starts as `PENDING_PAYMENT` |
| GET | `/bookings/{bookingId}` | Get a booking and its visits |
| POST | `/bookings/{bookingId}/occurrences/{occurrenceId}/payments` | Pay for **one visit**: `{"method":"CARD|UPI|WALLET","instrument":"..."}`, with an optional `Idempotency-Key` header |
| POST | `/bookings/{bookingId}/occurrences/{occurrenceId}/cancel` | Cancel **one visit** |
| POST | `/bookings/{bookingId}/cancel` | Cancel **every upcoming visit** (the whole series) |

### End-to-end example

```bash
H='Content-Type: application/json'

# 1. Onboard a maid with weekly working hours
curl -X POST localhost:8080/maids -H "$H" -d '{
  "name":"Sunita","locality":"Indiranagar","gender":"FEMALE","rating":4.5,
  "services":["CLEANING","COOKING"],"pricePerHour":250,
  "availability":[{"day":"MONDAY","start":"08:00","end":"18:00"},
                  {"day":"WEDNESDAY","start":"08:00","end":"18:00"}]}'

# 2. Search
#    optional: &minRating=4.5 &minPrice=100 &maxPrice=300 &skills=COOKING &gender=FEMALE
curl "localhost:8080/maids/search?locality=Indiranagar&service=CLEANING&date=2027-01-11&start=14:00&hours=2"

# 3. Book every Mon + Wed at 14:00 for two weeks (4 visits)
curl -X POST localhost:8080/bookings -H "$H" -d '{"type":"RECURRING","customerId":"c1","maidId":"...",
  "service":"CLEANING","hours":2,"start":"14:00","daysOfWeek":["MONDAY","WEDNESDAY"],
  "fromDate":"2027-01-11","toDate":"2027-01-24"}'

# 4. Pay for one visit
curl -X POST localhost:8080/bookings/{bookingId}/occurrences/{occurrenceId}/payments -H "$H" \
  -H 'Idempotency-Key: 7f3c...' -d '{"method":"UPI","instrument":"c1@okbank"}'

# 5. Cancel one visit, or everything that's left
curl -X POST localhost:8080/bookings/{bookingId}/occurrences/{occurrenceId}/cancel
curl -X POST localhost:8080/bookings/{bookingId}/cancel
```

### Details

Search results are sorted best-rated first. Each result shows `pricePerHour` and `priceForSlot` (the price for the requested hours).

Booking (`customerId`, `maidId`, `service` and `hours` are always required):

```bash
# Instant: starts at the next whole hour
{"type":"INSTANT","customerId":"c1","maidId":"...","service":"CLEANING","hours":2}

# Scheduled: one visit
{"type":"SCHEDULED", ..., "hours":2, "date":"2027-01-20", "start":"11:00"}

# Recurring: every Mon and Wed at 14:00 between two dates (inclusive, at most 92 days)
{"type":"RECURRING", ..., "hours":2, "start":"14:00", "daysOfWeek":["MONDAY","WEDNESDAY"],
 "fromDate":"2027-01-11", "toDate":"2027-03-31"}
```

If the maid can't take every requested slot, nothing is booked. The response is `409`, and the body lists the slots that clash:

```json
{"error":"Maid is not available for 1 of the requested slot(s)",
 "unavailableSlots":[{"date":"2027-01-20","start":"11:00:00","end":"13:00:00"}]}
```

Payment is per visit. `instrument` is a card number, a UPI id or a wallet id, depending on `method`. The mock gateway declines only these test instruments: `4000000000000002`, `fail@upi` and `fail-wallet`.

Both cancel endpoints return the visits cancelled, each with its refund, plus `totalRefund`.

Errors come back as `{"error": "..."}` with these status codes:
- `400`: invalid input
- `404`: not found
- `409`: maid not available (with `unavailableSlots`), or an illegal state change

## Project structure

```
com.maidbooking
├── domain/              plain Java business objects and rules, with no Spring imports
│   ├── common/          Money, TimeSlot, exceptions
│   ├── maid/            Maid, AvailabilityWindow, ServiceType, Gender
│   ├── booking/         Booking, Occurrence, OccurrenceStatus, BookingType
│   └── payment/         Payment, PaymentMethod, PaymentStatus
├── repository/          storage interfaces
│   └── inmemory/        ConcurrentHashMap implementations
├── config/              ClockConfig (injectable "now")
├── service/             MaidService, ScheduleService
│   ├── booking/         BookingService, BookingTypeStrategy + Instant / Scheduled / Recurring
│   ├── payment/         PaymentService, PaymentProcessor + Card / UPI / Wallet, PaymentGateway + mock
│   ├── cancellation/    CancellationService, CancellationPolicy + Standard / NonRefundable
│   ├── pricing/         PricingStrategy + Flat / PeakHour
│   └── search/          SearchService, SearchCriteria, SearchFilter
│       └── filter/      one class per filter
└── api/                 REST controllers, request DTOs, GlobalExceptionHandler, OpenApiConfig
```

## Design decisions

### Guiding principle
Keep it simple and to the point. A pattern is used only where the brief asks for something to be pluggable. Everything else is plain classes with constructors.

| Where | Pattern | How to extend |
|---|---|---|
| Booking types | Strategy (`BookingTypeStrategy`: request → list of slots) | One enum value and one `@Component` class |
| Search filters | Strategy (`SearchFilter`) | One `@Component` class and a field on `SearchCriteria` |
| Payment methods | Strategy (`PaymentProcessor`) + map lookup | One enum value and one `@Component` class |
| Payment provider | Adapter interface (`PaymentGateway`) | A real gateway class instead of the mock |
| Pricing | Strategy (`PricingStrategy`), chosen by config | One `@Component` class |
| Cancellation / refund | Strategy (`CancellationPolicy`), chosen by config | One `@Component` class |
| Visit lifecycle | State machine as an enum (`OccurrenceStatus`) | A state and its allowed moves |
| Storage | Repository interfaces | JPA implementations; services don't change |
| Time | Injected `Clock` | Tests fix "now"; production uses the system clock |

### Decisions agreed before coding
| Question | Decision | Why |
|---|---|---|
| How is a recurring booking paid for? | **Per occurrence (visit)** | Each visit is paid, confirmed and cancelled on its own, so cancelling one visit is just "refund that visit". |
| One visit in a series clashes with an existing booking | **Reject the whole series** and report the clashing dates | All-or-nothing is predictable for the customer, and one rule works for every booking type. |
| Time granularity | **Whole hours**, for example 09:00 for 2 hours | Easy to validate, and covers how home services are actually booked. |
| How a series ends | **Start date + end date**, capped at about 3 months | A series never generates endless visits. |

### Domain model
- **`TimeSlot(date, start, end)`** is a value object for a block of whole hours on one day.
  - The end is exclusive, so 09:00–11:00 and 11:00–12:00 don't overlap.
  - Slots must end by 23:00, since there's no overnight work.
  - `overlaps()` is the basis of the double-booking check.
- **`Maid`** has a locality, gender, rating, the services she offers (`CLEANING`, `COOKING`, ...), a price per hour, and **weekly `AvailabilityWindow`s**, for example `MONDAY 08:00–14:00`.
- **Free vs. busy.** A maid is free for a slot when both of these hold:
  1. The slot fits completely inside one of her weekly windows (`maid.worksDuring(slot)`). This says when she *can* work.
  2. It doesn't overlap any of her visits that still **block the slot**, meaning `PENDING_PAYMENT` or `CONFIRMED`.
- **Busy time comes from the bookings themselves.** It isn't stored separately. When a visit is cancelled or its payment fails, it stops blocking its slot automatically, so there's no separate "release" step that could be forgotten or done twice.
- **`Booking` → many `Occurrence`s.**
  - A booking is one customer, one maid, one service and one type (`INSTANT`, `SCHEDULED` or `RECURRING`).
  - Each `Occurrence` is one visit, with its own slot, amount and status. Instant and scheduled bookings have one occurrence; recurring bookings have many.
  - The booking itself has no status; each visit does.
- **Occurrence lifecycle** (`OccurrenceStatus`, an enum state machine):
  ```
  PENDING_PAYMENT ──pay ok──▶ CONFIRMED ──cancel──▶ CANCELLED
         │  └──pay failed──▶ PAYMENT_FAILED
         └──cancel──▶ CANCELLED
  ```
  Illegal moves throw `InvalidStateTransitionException`.

### Onboarding a maid
- `POST /maids` takes the profile and a list of weekly availability windows (`day`, `start`, `end`). `AddMaidRequest.toDomain()` builds the `Maid`.
- Validation happens in two layers:
  - **The request** checks the shape: required fields, rating 0–5, price > 0, at least one service and one window.
  - **The domain objects** check the business rules again, for example that a window's end is after its start. A `Maid` is valid no matter how it was created, including in tests.
- `GlobalExceptionHandler` maps domain exceptions to 400, 404 and 409 in one place, as in Part A.
- Controllers return domain objects directly to keep things simple. Response DTOs are listed under "with more time".

### Schedule: is a maid free?
- `ScheduleService.unavailableSlots(maid, slots)` returns the requested slots the maid **can't** take. An empty list means she's free for all of them. A slot is unavailable when either:
  - it's outside her weekly working hours, or
  - it overlaps one of her visits that is `PENDING_PAYMENT` or `CONFIRMED`.
- It takes a **list** of slots on purpose. Search asks about one slot; a recurring booking asks about all of its visits at once and reports exactly which dates clash.
- Search and booking both use this service, so there's exactly one definition of "free".

### Search (Strategy pattern)
- `SearchFilter` is a one-method interface: `matches(maid, criteria)`.
- There's one small class per rule:
  - `ServiceTypeFilter` (always applies)
  - `RatingFilter`
  - `PriceRangeFilter` (hourly price)
  - `SkillsFilter`: the maid must *also* offer every extra skill asked for, for example cleaning + cooking
  - `GenderFilter`

  A filter whose parameter wasn't given lets everything through.
- Each filter is a Spring `@Component`, and `SearchService` receives them all as a `List<SearchFilter>`. **Adding a filter** means one new class and one field on `SearchCriteria`, with no change to `SearchService`.
- `SearchService` does the following, in order:
  1. Find maids in the locality (`MaidRepository.findByLocality`, case-insensitive).
  2. Apply the filters, which are cheap.
  3. Check availability. This is the expensive step, so it runs last.
  4. Sort by rating, highest first.
- **Availability isn't one of the filters.** It always applies and needs the bookings, so `SearchService` calls `ScheduleService` directly, the same choice as in Part A.

### Booking types (Strategy pattern)
- **`BookingTypeStrategy`** has one job: turn a `BookingRequest` into the **list of time slots** it needs.

  | Type | Slots |
  |---|---|
  | `InstantBookingStrategy` | 1 slot starting at the **next whole hour**, for example 10:00 when requested at 09:20 |
  | `ScheduledBookingStrategy` | 1 slot at the given date and start time |
  | `RecurringBookingStrategy` | 1 slot on every chosen weekday from `fromDate` to `toDate` (inclusive). The span is capped at 92 days, and the request is rejected if it produces no slots. |

- **That's the only thing that differs between the types.** Availability checks, locking, pricing, payment and cancellation all work on the resulting list of visits, so they're written once.
- **Adding a new type**, for example "every other week", means one enum value and one `@Component` class. `BookingService` gets all strategies as a `Map<BookingType, BookingTypeStrategy>` and doesn't change.
- There's a single `BookingRequest` shape with optional fields, and each strategy checks the fields it needs. This keeps the JSON API simple: one endpoint, with `type` deciding which fields matter.
- Strategies receive `now` as a parameter, and `BookingService` gets it from an injected `Clock`. This makes "instant" and "is it in the past?" testable with a fixed time.

### Booking flow and double-booking
`BookingService.createBooking` does the following, in order:
1. Load the maid and check she offers the service (400 if she doesn't).
2. Ask the strategy for the slots, and reject any slot that's in the past (400).
3. **Under a lock per maid:** call `ScheduleService.unavailableSlots(maid, slots)`.
   - If the list is empty, create one `Occurrence` per slot, priced by the active `PricingStrategy`, and save the booking.
   - Otherwise throw `MaidNotAvailableException` with those slots (409). **Nothing is saved**, so a recurring series is all-or-nothing.

On concurrency:
- Checking the schedule and saving the booking must happen as one step, or two customers could both see the maid as free.
- The lock is per maid, kept in a `ConcurrentHashMap<maidId, lock>`. Requests for *different* maids never wait for each other.
- A test sends 20 threads at the same slot and checks that exactly one wins. **It was checked against a broken version:** with the lock removed, all 20 booked the same slot.
- **Payment and cancellation lock on the visit** (`synchronized (occurrence)`). A double-click can't charge twice, and a pay and a cancel on the same visit can't interleave. They don't need the maid lock, because they only ever *free* a slot, never take one.
- **Why there's no separate "busy slots" store:** busy time is read from the visits themselves, so there's nothing to keep in sync, and there's no "release" step to forget or run twice. The cost is that each check reads all of a maid's bookings. That's fine in memory; a real system would index visits by maid and date.
- **Limitation:** both locks live inside one JVM, and the visit lock relies on the in-memory repository returning the same object every time. With a database and several instances:
  - store one row per booked `(maid, date, hour)` with a **unique constraint**, so the database rejects any overlap atomically
  - use optimistic locking (a version column) on visits

### Payment, per visit (Strategy pattern + gateway abstraction)
- **Reused from Part A:**
  - `PaymentProcessor`, one strategy per method (Card, UPI, Wallet), each checking its own details
  - `PaymentGateway`, our own interface over the provider, with `MockPaymentGateway`
- **What's new is that payment is per occurrence (visit).** `PaymentService.pay(bookingId, occurrenceId, method, instrument)` charges just that visit's amount. For a recurring series, each visit is paid separately, for example shortly before it happens.

  | Outcome | Payment record | That visit | Maid's slot |
  |---|---|---|---|
  | Approved | `SUCCESS` saved | `CONFIRMED` | stays booked |
  | Declined | `FAILED` saved | `PAYMENT_FAILED` | **freed automatically**, because the visit no longer blocks its slot |
  | Invalid details (400) | not saved, gateway not called | stays `PENDING_PAYMENT` | stays booked, customer can retry |
  | Visit not `PENDING_PAYMENT` | 409 | unchanged | unchanged |
  | Visit has already started | 400 | unchanged | unchanged |

- **Other visits in the series aren't affected.** One declined payment doesn't cancel the whole series.
- **No double charge:** `pay()` locks on the occurrence and first checks that it's `PENDING_PAYMENT`.
- **Why per visit, not upfront:**
  - The customer isn't charged months in advance.
  - Cancelling one visit means refunding exactly that visit's payment, not working out a partial refund.
  - A failed payment affects only one visit.

  The trade-off is that a long series needs many payments. In production a saved card or UPI mandate would auto-charge each visit; see "with more time".

### Cancellation: one visit or the whole series (Strategy pattern, selected by config)
- **`CancellationPolicy.refundFor(visit, cancelledAt)`** returns the refund for a paid visit. It works in **hours**, not days as in Part A, because visits are a few hours long.

  | `StandardCancellationPolicy` (default) | Refund |
  |---|---|
  | 24 or more hours before the visit | 100% |
  | 2 to 24 hours before | 50% |
  | Under 2 hours before | 0 |

  `NonRefundableCancellationPolicy` always refunds 0. The policy is chosen with `booking.cancellation-policy`, and a new policy is one new class.
- **Cancel one visit** (`cancelVisit`):
  - 400 if the visit has already started.
  - 409 if it's already cancelled or failed.
  - Otherwise: cancel it, refund it if it was paid, and leave the series' other visits alone.
- **Cancel the whole booking** (`cancelBooking`) cancels every visit that **hasn't started and is still active** (`PENDING_PAYMENT` or `CONFIRMED`).
  - Visits that already happened, are in progress, were cancelled, or failed are left as they are, so the history stays correct.
  - 409 if nothing is left to cancel.
  - This works for every booking type. For instant and scheduled bookings, "the series" is a single visit.
- **Refunds only go to visits that were paid.** The refund goes back through `PaymentGateway.refund(transactionId, amount)` and is recorded as `refundedAmount` on that visit's `Payment`. With payment per visit, the refund maps one-to-one, which is the reason we chose per-visit payment.
- **Freeing the slot needs no code.** A cancelled visit no longer blocks its slot, so the maid is immediately searchable and bookable again.
- Cancelling and paying lock on the same visit, so they can't interleave.

### Pricing (Strategy pattern, selected by config)
- **`PricingStrategy.priceFor(maid, slot)`** returns the price of one visit.
  - `FlatPricingStrategy` is the default: `pricePerHour × hours`.
  - `PeakHourPricingStrategy` prices **hour by hour**, with hours before 08:00 or from 18:00 at +25%. For example, 06:00–09:00 at ₹200/hour costs 250 + 250 + 200 = ₹700.
- **Search and booking use the same strategy**, so `priceForSlot` in search is exactly what each visit costs.
- **Why a peak-hour surcharge rather than a discount for recurring bookings:** the price depends only on the slot. A recurring discount would depend on the booking type, which search doesn't know, so the price shown in search could differ from the price charged.
- Each visit's price is fixed when it's booked and stored on the `Occurrence`, so later price changes don't affect existing visits or their refunds.

### Payment idempotency
- The client may send an `Idempotency-Key` header when paying for a visit.
- A repeated key returns **the original `Payment`**, whether it succeeded or failed, with no second charge. The visit isn't touched, so a client that timed out can retry safely.
- The lookup runs inside the same per-visit lock as the payment, so two simultaneous retries can't both charge.
- Reusing a key for a **different visit** is rejected with 400.
- Without a key, paying a visit that isn't `PENDING_PAYMENT` still returns 409.

### API documentation
- `springdoc-openapi` generates Swagger UI from the controllers and request records. `OpenApiConfig` sets the title and description.

### Persistence
- `MaidRepository`, `BookingRepository` and `PaymentRepository` are interfaces with `ConcurrentHashMap` implementations. Services depend only on the interfaces.

## Testing

`mvn test` runs 58 tests:

| Test class | What it covers |
|---|---|
| `TimeSlotTest`, `MaidTest` | Whole hours, overlap, back-to-back slots; working-window checks; profile validation |
| `OccurrenceTest` | Visit state machine, and which states block a slot |
| `MaidServiceTest` | Onboarding and lookup |
| `SearchServiceTest` | Locality, each filter, rating sort, working hours, busy maid hidden then shown again after a cancel |
| `BookingTypeStrategyTest` | The pure strategies: instant on the hour and past midnight, the recurring date range and its 92-day cap |
| `BookingServiceTest` | All three types, all-or-nothing series with the clashing dates reported, past slot, unoffered service, **20 threads racing for one slot** |
| `PaymentServiceTest` | Pay one visit only, decline frees the slot, retry after invalid details, no double payment, no paying after the visit starts, idempotent retries |
| `PricingStrategyTest` | Flat rate, and the peak-hour surcharge applied hour by hour across the 08:00 and 18:00 boundaries |
| `StandardCancellationPolicyTest` | Refund tiers at their exact boundaries |
| `CancellationServiceTest` | Cancel one visit or the series (skipping started and inactive visits), refunds only for paid visits, 409 and 400 cases |
| `MaidBookingApiTest` | Full HTTP flow on the real Spring context: onboard → search → recurring booking → pay → cancel a visit → cancel the series; 400, 404 and 409 mapping |

- Service tests use the real in-memory repositories, wired once in `TestFixtures`, with a **fixed clock** (Monday 09:20). That makes "instant", "in the past" and "has started" predictable.
- `MaidBookingApiTest` is the only test that starts Spring. It uses the real clock, so all its dates are 10 or more days ahead.
- **The concurrency test was checked against a broken version.** With the per-maid lock removed, all 20 threads booked the same slot and the test failed.

## Assumptions
- There is a single currency (INR).
- A maid's rating is given when she is onboarded. Reviews are out of scope.
- Search requires a locality, a service and a slot. Searching across all localities isn't supported.
- Search doesn't reject past slots; booking does.
- A booking is for one maid and one service. The same time is used for every visit of a recurring series.
- One pricing strategy and one cancellation policy apply platform-wide at a time.
- Idempotency keys never expire.
- The mock refund always succeeds.
- Visits must be paid one by one, and a visit can't be paid once it has started. A visit left unpaid keeps holding the slot; see "with more time".
- Instant means "starting at the next whole hour". There's no travel-time buffer between visits.
- Authentication is out of scope. The customer is identified by a `customerId` in the request.

## What I would do with more time
In priority order:
1. **Use a real database with database-level concurrency control:** a unique constraint on `(maid, date, hour)` and optimistic locking on visits. This replaces the in-JVM locks, so the service can run as several instances.
2. **Expire unpaid visits** after a short hold, so abandoned bookings release the maid's slot.
3. **Auto-charge recurring visits**, for example 24 hours before each one, using a saved card or UPI mandate and a scheduled job. Retry failed refunds from a queue.
4. **Let maids manage availability:** update their weekly windows and add leave days as exceptions. Optionally add a travel buffer between visits.
5. **Add response DTOs**, so the API doesn't change whenever the domain does.
6. **Make search faster:** index maids by locality and service, and visits by maid and date.
7. **Add a "book what's free, skip clashes" option** for recurring bookings. Let each maid choose her own cancellation policy. Expire idempotency keys after 24 hours.
