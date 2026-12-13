package com.maidbooking.service.search;

import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.ServiceType;

import java.math.BigDecimal;
import java.util.Set;

/** locality, service and slot are required; everything else is an optional filter (null/empty = ignore). */
public record SearchCriteria(
        String locality,
        ServiceType service,
        TimeSlot slot,
        Double minRating,
        BigDecimal minPricePerHour,
        BigDecimal maxPricePerHour,
        Set<ServiceType> skills,
        Gender gender) {
}
