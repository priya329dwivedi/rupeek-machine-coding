package com.maidbooking.service.booking;

import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/** One visit at a chosen future date and time. */
@Component
public class ScheduledBookingStrategy implements BookingTypeStrategy {

    public BookingType type() {
        return BookingType.SCHEDULED;
    }

    public List<TimeSlot> slotsFor(BookingRequest request, LocalDateTime now) {
        if (request.date() == null || request.start() == null) {
            throw new ValidationException("date and start are required for a scheduled booking");
        }
        return List.of(TimeSlot.of(request.date(), request.start(), request.hours()));
    }
}
