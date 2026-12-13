package com.maidbooking.service.booking;

import com.maidbooking.domain.booking.Booking;
import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.booking.OccurrenceStatus;
import com.maidbooking.domain.common.MaidNotAvailableException;
import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.domain.maid.ServiceType;
import com.maidbooking.support.TestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static com.maidbooking.support.TestFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** "Now" is Monday 2027-01-11 09:20; the maid works 08:00-14:00 on Mon, Wed, Fri. */
class BookingServiceTest {

    private static final LocalTime NINE = LocalTime.of(9, 0);
    private static final LocalTime ELEVEN = LocalTime.of(11, 0);

    private TestFixtures fx;
    private BookingService bookingService;
    private Maid maid;

    @BeforeEach
    void setUp() {
        fx = new TestFixtures();
        bookingService = fx.bookingService;
        maid = fx.addMaid(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY);
    }

    private BookingRequest instant(int hours) {
        return new BookingRequest(BookingType.INSTANT, "c1", maid.getId(), ServiceType.CLEANING,
                hours, null, null, null, null, null);
    }

    private BookingRequest scheduled(LocalDate date, LocalTime start, int hours) {
        return new BookingRequest(BookingType.SCHEDULED, "c1", maid.getId(), ServiceType.CLEANING,
                hours, date, start, null, null, null);
    }

    private BookingRequest recurring(Set<DayOfWeek> days, LocalTime start, LocalDate from, LocalDate to) {
        return new BookingRequest(BookingType.RECURRING, "c1", maid.getId(), ServiceType.CLEANING,
                2, null, start, days, from, to);
    }

    // ---- booking types ----

    @Test
    void instantStartsAtNextWholeHour() {
        Booking booking = bookingService.createBooking(instant(2));

        assertThat(booking.getOccurrences()).hasSize(1);
        assertThat(booking.getOccurrences().get(0).getSlot())
                .isEqualTo(TimeSlot.of(MONDAY, LocalTime.of(10, 0), 2));   // now is 09:20
    }

    @Test
    void scheduledBooksOneVisitPricedByHours() {
        Booking booking = bookingService.createBooking(scheduled(MONDAY.plusDays(2), NINE, 3));

        assertThat(booking.getOccurrences()).singleElement().satisfies(o -> {
            assertThat(o.getAmount()).isEqualTo(Money.of(600));   // 3h x 200
            assertThat(o.getStatus()).isEqualTo(OccurrenceStatus.PENDING_PAYMENT);
        });
    }

    @Test
    void recurringCreatesOneVisitPerMatchingDay() {
        // Mon 11th .. Sun 24th, Mon + Wed -> 11, 13, 18, 20
        Booking booking = bookingService.createBooking(recurring(
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), ELEVEN, MONDAY, MONDAY.plusDays(13)));

        assertThat(booking.getOccurrences()).extracting(o -> o.getSlot().date())
                .containsExactlyInAnyOrder(MONDAY, MONDAY.plusDays(2), MONDAY.plusDays(7), MONDAY.plusDays(9));
    }

    @Test
    void recurringIsRejectedWholeIfAnyVisitClashesAndReportsWhich() {
        bookingService.createBooking(scheduled(MONDAY.plusDays(9), ELEVEN, 1));   // Wed 20th, 11-12

        assertThatThrownBy(() -> bookingService.createBooking(recurring(
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), ELEVEN, MONDAY, MONDAY.plusDays(13))))
                .isInstanceOfSatisfying(MaidNotAvailableException.class, e ->
                        assertThat(e.getUnavailableSlots()).extracting(TimeSlot::date)
                                .containsExactly(MONDAY.plusDays(9)));

        assertThat(fx.bookingRepository.findByMaidId(maid.getId())).hasSize(1);   // nothing partial was saved
    }

    @Test
    void recurringOnADayTheMaidDoesNotWorkIsRejected() {
        assertThatThrownBy(() -> bookingService.createBooking(recurring(
                Set.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY), ELEVEN, MONDAY, MONDAY.plusDays(6))))
                .isInstanceOfSatisfying(MaidNotAvailableException.class, e ->
                        assertThat(e.getUnavailableSlots()).extracting(TimeSlot::date)
                                .containsExactly(MONDAY.plusDays(1)));   // Tuesday
    }

    @Test
    void recurringValidatesItsFields() {
        assertThatThrownBy(() -> bookingService.createBooking(recurring(Set.of(), ELEVEN, MONDAY, MONDAY.plusDays(7))))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> bookingService.createBooking(recurring(
                Set.of(DayOfWeek.MONDAY), ELEVEN, MONDAY, MONDAY.plusDays(100))))
                .isInstanceOf(ValidationException.class);   // over the 92-day cap
        assertThatThrownBy(() -> bookingService.createBooking(recurring(
                Set.of(DayOfWeek.SATURDAY), ELEVEN, MONDAY, MONDAY.plusDays(2))))
                .isInstanceOf(ValidationException.class);   // no Saturday in Mon-Wed
    }

    // ---- shared rules ----

    @Test
    void preventsOverlappingBookingButAllowsBackToBack() {
        bookingService.createBooking(scheduled(MONDAY.plusDays(2), NINE, 2));   // 09-11

        assertThatThrownBy(() -> bookingService.createBooking(scheduled(MONDAY.plusDays(2), LocalTime.of(10, 0), 2)))
                .isInstanceOf(MaidNotAvailableException.class);
        assertThat(bookingService.createBooking(scheduled(MONDAY.plusDays(2), ELEVEN, 2))).isNotNull();   // 11-13
    }

    @Test
    void rejectsPastSlotAndUnofferedService() {
        assertThatThrownBy(() -> bookingService.createBooking(scheduled(MONDAY, LocalTime.of(8, 0), 1)))
                .isInstanceOf(ValidationException.class);   // 08:00 today is before now (09:20)

        BookingRequest cooking = new BookingRequest(BookingType.SCHEDULED, "c1", maid.getId(), ServiceType.COOKING,
                1, MONDAY.plusDays(2), NINE, null, null, null);
        assertThatThrownBy(() -> bookingService.createBooking(cooking)).isInstanceOf(ValidationException.class);
    }

    @Test
    void cancelledVisitFreesTheSlotForANewBooking() {
        Booking first = bookingService.createBooking(scheduled(MONDAY.plusDays(2), NINE, 2));
        first.getOccurrences().get(0).cancel();

        assertThat(bookingService.createBooking(scheduled(MONDAY.plusDays(2), NINE, 2))).isNotNull();
    }

    @Test
    void onlyOneOfManyConcurrentRequestsGetsTheSlot() throws Exception {
        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    bookingService.createBooking(scheduled(MONDAY.plusDays(2), NINE, 2));
                    return true;
                } catch (MaidNotAvailableException e) {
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
    }
}
