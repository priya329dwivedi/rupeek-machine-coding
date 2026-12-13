package com.hotelbooking.api.dto;

import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.property.Amenity;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

public record AddPropertyRequest(
        @NotBlank String name,
        @NotBlank String city,
        String locality,
        @Min(1) @Max(5) int starRating,
        Set<Amenity> amenities,
        @NotEmpty List<@Valid RoomTypeRequest> roomTypes) {

    public record RoomTypeRequest(
            @NotBlank String name,
            @Positive int maxGuests,
            @Positive BigDecimal pricePerNight,
            @Positive int totalRooms) {

        RoomType toDomain() {
            return new RoomType(name, maxGuests, new Money(pricePerNight), totalRooms);
        }
    }

    public Property toDomain(String ownerId) {
        return new Property(
                ownerId,
                name,
                new Location(city, locality),
                starRating,
                amenities == null ? Set.of() : amenities,
                roomTypes.stream().map(RoomTypeRequest::toDomain).toList());
    }
}
