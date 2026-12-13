package com.maidbooking.api.dto;

import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.maid.ServiceType;
import com.maidbooking.service.booking.BookingRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/**
 * INSTANT:   {"type":"INSTANT",   ..., "hours":2}
 * SCHEDULED: {"type":"SCHEDULED", ..., "hours":2, "date":"2027-01-11", "start":"09:00"}
 * RECURRING: {"type":"RECURRING", ..., "hours":2, "start":"09:00", "daysOfWeek":["MONDAY","WEDNESDAY"],
 *             "fromDate":"2027-01-11", "toDate":"2027-02-28"}
 */
public record CreateBookingRequest(
        @NotNull BookingType type,
        @NotBlank String customerId,
        @NotBlank String maidId,
        @NotNull ServiceType service,
        @Positive int hours,
        LocalDate date,
        LocalTime start,
        Set<DayOfWeek> daysOfWeek,
        LocalDate fromDate,
        LocalDate toDate) {

    public BookingRequest toBookingRequest() {
        return new BookingRequest(type, customerId, maidId, service, hours, date, start, daysOfWeek, fromDate, toDate);
    }
}
