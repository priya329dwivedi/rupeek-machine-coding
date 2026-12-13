package com.hotelbooking.service.search;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.property.Amenity;

import java.math.BigDecimal;
import java.util.Set;

/** city, stay and guests are required; everything else is an optional filter (null/empty = ignore). */
public record SearchCriteria(
        String city,
        DateRange stay,
        int guests,
        String locality,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Set<Amenity> amenities,
        Integer minStars) {
}
