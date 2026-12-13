package com.hotelbooking.repository;

import java.time.LocalDate;

/** How many rooms of a room type are booked on a given night. */
public interface InventoryRepository {
    int bookedRooms(String roomTypeId, LocalDate night);
    void addBookedRooms(String roomTypeId, LocalDate night, int delta);
}
