package com.maidbooking.service.booking;

import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.common.TimeSlot;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Starts at the next whole hour, e.g. requested at 10:20 -> 11:00. */
@Component
public class InstantBookingStrategy implements BookingTypeStrategy {

    public BookingType type() {
        return BookingType.INSTANT;
    }

    public List<TimeSlot> slotsFor(BookingRequest request, LocalDateTime now) {
        LocalDateTime start = now.truncatedTo(ChronoUnit.HOURS).plusHours(1);
        return List.of(TimeSlot.of(start.toLocalDate(), start.toLocalTime(), request.hours()));
    }
}
