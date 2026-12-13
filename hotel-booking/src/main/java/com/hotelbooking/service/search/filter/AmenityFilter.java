package com.hotelbooking.service.search.filter;

import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.service.search.SearchCriteria;
import com.hotelbooking.service.search.SearchFilter;
import org.springframework.stereotype.Component;

/** Property must have every requested amenity. */
@Component
public class AmenityFilter implements SearchFilter {

    public boolean matches(Property property, RoomType roomType, SearchCriteria criteria) {
        return criteria.amenities() == null
                || property.getAmenities().containsAll(criteria.amenities());
    }
}
