package com.maidbooking.service.search;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.ServiceType;

import java.util.Set;

public record SearchResult(
        String maidId,
        String name,
        String locality,
        Gender gender,
        double rating,
        Set<ServiceType> services,
        Money pricePerHour,
        Money priceForSlot) {
}
