package com.hotelbooking.domain.common;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Check-in inclusive, check-out exclusive: [10th, 12th) = nights of 10th and 11th. */
public record DateRange(LocalDate checkIn, LocalDate checkOut) {

    public DateRange {
        if (checkIn == null || checkOut == null || !checkOut.isAfter(checkIn)) {
            throw new ValidationException("checkOut must be after checkIn");
        }
    }

    public long nights() {
        return ChronoUnit.DAYS.between(checkIn, checkOut);
    }

    public List<LocalDate> eachNight() {
        return checkIn.datesUntil(checkOut).toList();
    }
}
