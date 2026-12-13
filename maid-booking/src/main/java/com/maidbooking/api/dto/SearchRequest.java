package com.maidbooking.api.dto;

import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.ServiceType;
import com.maidbooking.service.search.SearchCriteria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/** Query parameters of GET /maids/search. */
public record SearchRequest(
        @NotBlank String locality,
        @NotNull ServiceType service,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @NotNull @DateTimeFormat(pattern = "HH:mm") LocalTime start,
        @Positive int hours,
        Double minRating,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Set<ServiceType> skills,
        Gender gender) {

    public SearchCriteria toCriteria() {
        return new SearchCriteria(locality, service, TimeSlot.of(date, start, hours),
                minRating, minPrice, maxPrice, skills, gender);
    }
}
