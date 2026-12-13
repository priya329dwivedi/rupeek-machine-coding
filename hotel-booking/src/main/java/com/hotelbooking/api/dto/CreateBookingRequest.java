package com.hotelbooking.api.dto;

import com.hotelbooking.domain.common.DateRange;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record CreateBookingRequest(
        @NotBlank String guestId,
        @NotBlank String propertyId,
        @NotBlank String roomTypeId,
        @NotNull LocalDate checkIn,
        @NotNull LocalDate checkOut,
        @Positive int guests) {

    public DateRange stay() {
        return new DateRange(checkIn, checkOut);
    }
}
