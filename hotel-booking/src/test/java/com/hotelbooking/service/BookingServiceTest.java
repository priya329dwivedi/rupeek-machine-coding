package com.hotelbooking.service;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.booking.BookingStatus;
import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.RoomNotAvailableException;
import com.hotelbooking.domain.common.ValidationException;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.repository.inmemory.InMemoryBookingRepository;
import com.hotelbooking.repository.inmemory.InMemoryInventoryRepository;
import com.hotelbooking.repository.inmemory.InMemoryOwnerRepository;
import com.hotelbooking.repository.inmemory.InMemoryPropertyRepository;
import com.hotelbooking.service.pricing.FlatPricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookingServiceTest {

    private static final LocalDate DAY_10 = LocalDate.now().plusDays(10);

    private InventoryService inventoryService;
    private BookingService bookingService;
    private Property hotel;
    private RoomType deluxe;   // 2 rooms
    private RoomType suite;    // 1 room

    @BeforeEach
    void setUp() {
        PropertyService propertyService = new PropertyService(new InMemoryOwnerRepository(), new InMemoryPropertyRepository());
        inventoryService = new InventoryService(new InMemoryInventoryRepository());
        bookingService = new BookingService(propertyService, inventoryService, new InMemoryBookingRepository(),
                new FlatPricingStrategy());

        String ownerId = propertyService.createOwner("Owner").getId();
        deluxe = new RoomType("Deluxe", 2, Money.of(3000), 2);
        suite = new RoomType("Suite", 4, Money.of(8000), 1);
        hotel = propertyService.addProperty(new Property(ownerId, "Grand", new Location("Goa", null), 4,
                Set.of(), List.of(deluxe, suite)));
    }

    private static DateRange stay(int fromOffset, int toOffset) {
        return new DateRange(DAY_10.plusDays(fromOffset), DAY_10.plusDays(toOffset));
    }

    private Booking book(RoomType roomType, DateRange stay) {
        return bookingService.createBooking("guest", hotel.getId(), roomType.getId(), stay, 2);
    }

    @Test
    void createsPendingBookingPricedForTheStayAndHoldsInventory() {
        Booking booking = book(deluxe, stay(0, 3));

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
        assertThat(booking.getAmount()).isEqualTo(Money.of(9000));         // 3 nights x 3000
        assertThat(inventoryService.availableRooms(deluxe, stay(0, 3))).isEqualTo(1);
        assertThat(bookingService.getBooking(booking.getId())).isSameAs(booking);
    }

    @Test
    void preventsDoubleBookingOnOverlappingDates() {
        book(suite, stay(0, 3));

        assertThatThrownBy(() -> book(suite, stay(2, 4)))   // overlaps on night 2
                .isInstanceOf(RoomNotAvailableException.class);
    }

    @Test
    void allowsBackToBackBookings() {
        book(suite, stay(0, 2));

        Booking next = book(suite, stay(2, 4));   // checks in the day the first checks out

        assertThat(next.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }

    @Test
    void releaseMakesRoomBookableAgain() {
        Booking booking = book(suite, stay(0, 2));

        inventoryService.release(suite.getId(), booking.getStay());

        assertThat(book(suite, stay(0, 2))).isNotNull();
    }

    @Test
    void rejectsTooManyGuests() {
        assertThatThrownBy(() -> bookingService.createBooking("guest", hotel.getId(), deluxe.getId(), stay(0, 1), 3))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void rejectsCheckInInThePast() {
        DateRange past = new DateRange(LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));

        assertThatThrownBy(() -> book(deluxe, past)).isInstanceOf(ValidationException.class);
    }

    @Test
    void failedValidationDoesNotHoldInventory() {
        assertThatThrownBy(() -> bookingService.createBooking("guest", hotel.getId(), suite.getId(), stay(0, 1), 9))
                .isInstanceOf(ValidationException.class);

        assertThat(inventoryService.availableRooms(suite, stay(0, 1))).isEqualTo(1);
    }

    @Test
    void onlyOneOfManyConcurrentRequestsGetsTheLastRoom() throws Exception {
        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();                       // release all threads at the same moment
                try {
                    book(suite, stay(0, 2));
                    return true;
                } catch (RoomNotAvailableException e) {
                    return false;
                }
            }));
        }
        start.countDown();

        int successes = 0;
        for (Future<Boolean> result : results) {
            if (result.get()) successes++;
        }
        pool.shutdown();

        assertThat(successes).isEqualTo(1);
        assertThat(inventoryService.availableRooms(suite, stay(0, 2))).isZero();
    }
}
