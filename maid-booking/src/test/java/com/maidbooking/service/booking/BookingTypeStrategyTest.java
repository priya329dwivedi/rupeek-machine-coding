package com.maidbooking.service.booking;

import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;
import com.maidbooking.domain.maid.ServiceType;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The strategies are pure: request + now -> slots. */
class BookingTypeStrategyTest {

    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);

    private static BookingRequest hours(int hours) {
        return new BookingRequest(BookingType.INSTANT, "c", "m", ServiceType.CLEANING, hours,
                null, null, null, null, null);
    }

    @Test
    void instantOnTheHourStillStartsAtTheNextHour() {
        assertThat(new InstantBookingStrategy().slotsFor(hours(1), MONDAY.atTime(10, 0)))
                .containsExactly(TimeSlot.of(MONDAY, LocalTime.of(11, 0), 1));
    }

    @Test
    void instantLateAtNightRollsOverToTheNextDay() {
        assertThat(new InstantBookingStrategy().slotsFor(hours(2), MONDAY.atTime(23, 30)))
                .containsExactly(TimeSlot.of(MONDAY.plusDays(1), LocalTime.MIDNIGHT, 2));
    }

    @Test
    void instantThatWouldRunPast23IsRejected() {
        assertThatThrownBy(() -> new InstantBookingStrategy().slotsFor(hours(2), MONDAY.atTime(21, 10)))
                .isInstanceOf(ValidationException.class);   // 22:00 + 2h = 24:00
    }

    @Test
    void recurringIncludesBothEndDatesAndKeepsDateOrder() {
        BookingRequest request = new BookingRequest(BookingType.RECURRING, "c", "m", ServiceType.CLEANING, 1,
                null, LocalTime.of(9, 0), Set.of(DayOfWeek.MONDAY), MONDAY, MONDAY.plusDays(14));

        assertThat(new RecurringBookingStrategy().slotsFor(request, LocalDateTime.MIN))
                .extracting(TimeSlot::date)
                .containsExactly(MONDAY, MONDAY.plusDays(7), MONDAY.plusDays(14));
    }

    @Test
    void recurringCapAllowsExactly92Days() {
        BookingRequest atCap = new BookingRequest(BookingType.RECURRING, "c", "m", ServiceType.CLEANING, 1,
                null, LocalTime.of(9, 0), Set.of(DayOfWeek.MONDAY), MONDAY, MONDAY.plusDays(91));
        BookingRequest overCap = new BookingRequest(BookingType.RECURRING, "c", "m", ServiceType.CLEANING, 1,
                null, LocalTime.of(9, 0), Set.of(DayOfWeek.MONDAY), MONDAY, MONDAY.plusDays(92));

        assertThat(new RecurringBookingStrategy().slotsFor(atCap, LocalDateTime.MIN)).hasSize(14);
        assertThatThrownBy(() -> new RecurringBookingStrategy().slotsFor(overCap, LocalDateTime.MIN))
                .isInstanceOf(ValidationException.class);
    }
}
