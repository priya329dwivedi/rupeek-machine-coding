package com.hotelbooking.domain.property;

import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.common.ValidationException;

import java.util.UUID;

/** e.g. "Deluxe", sleeps 2, 3000/night, 5 rooms. Inventory is counted per room type. */
public class RoomType {

    private final String id = UUID.randomUUID().toString();
    private final String name;
    private final int maxGuests;
    private final Money pricePerNight;
    private final int totalRooms;

    public RoomType(String name, int maxGuests, Money pricePerNight, int totalRooms) {
        if (maxGuests <= 0 || totalRooms <= 0) {
            throw new ValidationException("maxGuests and totalRooms must be positive");
        }
        this.name = name;
        this.maxGuests = maxGuests;
        this.pricePerNight = pricePerNight;
        this.totalRooms = totalRooms;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getMaxGuests() { return maxGuests; }
    public Money getPricePerNight() { return pricePerNight; }
    public int getTotalRooms() { return totalRooms; }
}
