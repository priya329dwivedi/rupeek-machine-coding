package com.hotelbooking.api.dto;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.property.Amenity;
import com.hotelbooking.service.search.SearchCriteria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/** Query parameters of GET /properties/search. */
public record SearchRequest(
        @NotBlank String city,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
        @Positive int guests,
        String locality,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Set<Amenity> amenities,
        Integer minStars) {

    public SearchCriteria toCriteria() {
        return new SearchCriteria(city, new DateRange(checkIn, checkOut), guests,
                locality, minPrice, maxPrice, amenities, minStars);
    }
}
