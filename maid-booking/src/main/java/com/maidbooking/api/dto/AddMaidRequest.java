package com.maidbooking.api.dto;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.maid.AvailabilityWindow;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.domain.maid.ServiceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public record AddMaidRequest(
        @NotBlank String name,
        @NotBlank String locality,
        @NotNull Gender gender,
        @DecimalMin("0") @DecimalMax("5") double rating,
        @NotEmpty Set<ServiceType> services,
        @NotNull @Positive BigDecimal pricePerHour,
        @NotEmpty List<@Valid WindowRequest> availability) {

    /** e.g. {"day":"MONDAY","start":"08:00","end":"14:00"} */
    public record WindowRequest(@NotNull DayOfWeek day, @NotNull LocalTime start, @NotNull LocalTime end) {
        AvailabilityWindow toDomain() {
            return new AvailabilityWindow(day, start, end);
        }
    }

    public Maid toDomain() {
        return new Maid(name, locality, gender, rating, services, new Money(pricePerHour),
                availability.stream().map(WindowRequest::toDomain).toList());
    }
}
