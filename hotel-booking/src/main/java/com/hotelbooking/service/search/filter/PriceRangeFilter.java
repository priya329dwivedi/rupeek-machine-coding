package com.hotelbooking.service.search.filter;

import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.service.search.SearchCriteria;
import com.hotelbooking.service.search.SearchFilter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Compares against the per-night price. */
@Component
public class PriceRangeFilter implements SearchFilter {

    public boolean matches(Property property, RoomType roomType, SearchCriteria criteria) {
        BigDecimal price = roomType.getPricePerNight().amount();
        boolean aboveMin = criteria.minPrice() == null || price.compareTo(criteria.minPrice()) >= 0;
        boolean belowMax = criteria.maxPrice() == null || price.compareTo(criteria.maxPrice()) <= 0;
        return aboveMin && belowMax;
    }
}
