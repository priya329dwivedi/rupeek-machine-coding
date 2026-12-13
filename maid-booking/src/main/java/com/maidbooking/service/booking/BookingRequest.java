package com.maidbooking.service.booking;

import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.maid.ServiceType;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/**
 * Everything needed to book. Which fields are used depends on the type:
 *   INSTANT   - hours
 *   SCHEDULED - date, start, hours
 *   RECURRING - daysOfWeek, start, hours, fromDate, toDate
 * Each BookingTypeStrategy validates the fields it needs.
 */
public record BookingRequest(
        BookingType type,
        String customerId,
        String maidId,
        ServiceType service,
        int hours,
        LocalDate date,
        LocalTime start,
        Set<DayOfWeek> daysOfWeek,
        LocalDate fromDate,
        LocalDate toDate) {
}
