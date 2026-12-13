package com.maidbooking.service.booking;

import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Same time on chosen weekdays between fromDate and toDate (both inclusive),
 * e.g. every MON/WED/FRI 09:00 for 2h from 1 Feb to 28 Feb. Capped at 92 days.
 */
@Component
public class RecurringBookingStrategy implements BookingTypeStrategy {

    static final int MAX_DAYS = 92;

    public BookingType type() {
        return BookingType.RECURRING;
    }

    public List<TimeSlot> slotsFor(BookingRequest request, LocalDateTime now) {
        validate(request);
        List<TimeSlot> slots = request.fromDate().datesUntil(request.toDate().plusDays(1))
                .filter(date -> request.daysOfWeek().contains(date.getDayOfWeek()))
                .map(date -> TimeSlot.of(date, request.start(), request.hours()))
                .toList();
        if (slots.isEmpty()) {
            throw new ValidationException("no matching days between fromDate and toDate");
        }
        return slots;
    }

    private void validate(BookingRequest request) {
        if (request.daysOfWeek() == null || request.daysOfWeek().isEmpty()
                || request.start() == null || request.fromDate() == null || request.toDate() == null) {
            throw new ValidationException("daysOfWeek, start, fromDate and toDate are required for a recurring booking");
        }
        if (request.toDate().isBefore(request.fromDate())) {
            throw new ValidationException("toDate must not be before fromDate");
        }
        if (ChronoUnit.DAYS.between(request.fromDate(), request.toDate()) >= MAX_DAYS) {
            throw new ValidationException("a recurring booking can span at most " + MAX_DAYS + " days");
        }
    }
}
