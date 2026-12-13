package com.hotelbooking.domain.property;

import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.NotFoundException;
import com.hotelbooking.domain.common.ValidationException;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class Property {

    private final String id = UUID.randomUUID().toString();
    private final String ownerId;
    private final String name;
    private final Location location;
    private final int starRating;
    private final Set<Amenity> amenities;
    private final List<RoomType> roomTypes;

    public Property(String ownerId, String name, Location location, int starRating,
                    Set<Amenity> amenities, List<RoomType> roomTypes) {
        if (starRating < 1 || starRating > 5) throw new ValidationException("starRating must be 1-5");
        if (roomTypes == null || roomTypes.isEmpty()) throw new ValidationException("at least one room type is required");
        this.ownerId = ownerId;
        this.name = name;
        this.location = location;
        this.starRating = starRating;
        this.amenities = Set.copyOf(amenities);
        this.roomTypes = List.copyOf(roomTypes);
    }

    public RoomType getRoomType(String roomTypeId) {
        return roomTypes.stream()
                .filter(rt -> rt.getId().equals(roomTypeId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("RoomType", roomTypeId));
    }

    public String getId() { return id; }
    public String getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public Location getLocation() { return location; }
    public int getStarRating() { return starRating; }
    public Set<Amenity> getAmenities() { return amenities; }
    public List<RoomType> getRoomTypes() { return roomTypes; }
}
