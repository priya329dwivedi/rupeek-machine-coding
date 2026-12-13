package com.hotelbooking.service.search;

import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.property.Amenity;

import java.util.List;
import java.util.Set;

public record SearchResult(
        String propertyId,
        String name,
        Location location,
        int starRating,
        Set<Amenity> amenities,
        List<AvailableRoom> rooms) {

    public record AvailableRoom(
            String roomTypeId,
            String name,
            int maxGuests,
            Money pricePerNight,
            Money totalPrice,
            int roomsLeft) {
    }
}
