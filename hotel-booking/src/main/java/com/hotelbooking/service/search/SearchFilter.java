package com.hotelbooking.service.search;

import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;

/**
 * One search rule (Strategy). Each filter is a Spring bean; SearchService applies all of them.
 * To add a new filter: add a field to SearchCriteria and a new class implementing this -
 * SearchService does not change.
 */
public interface SearchFilter {
    boolean matches(Property property, RoomType roomType, SearchCriteria criteria);
}
