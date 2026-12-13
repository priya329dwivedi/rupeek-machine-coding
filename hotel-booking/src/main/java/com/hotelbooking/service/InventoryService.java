package com.hotelbooking.service;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.RoomNotAvailableException;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.repository.InventoryRepository;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the "rooms booked per night" counts.
 *
 * Concurrency: reserve() must check availability and then increment the counts as one
 * step, otherwise two guests could both see "1 room left" and both book it. We take a
 * lock per room type, so bookings for different room types never wait on each other.
 */
@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final Map<String, Object> locks = new ConcurrentHashMap<>();

    public InventoryService(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    /** Rooms free for the whole stay = total minus the busiest night's bookings. */
    public int availableRooms(RoomType roomType, DateRange stay) {
        int maxBooked = stay.eachNight().stream()
                .mapToInt(night -> inventoryRepository.bookedRooms(roomType.getId(), night))
                .max()
                .orElse(0);
        return roomType.getTotalRooms() - maxBooked;
    }

    /** Holds one room for every night of the stay, or throws if any night is full. */
    public void reserve(RoomType roomType, DateRange stay) {
        synchronized (lockFor(roomType.getId())) {
            if (availableRooms(roomType, stay) < 1) {
                throw new RoomNotAvailableException(roomType.getId());
            }
            stay.eachNight().forEach(night -> inventoryRepository.addBookedRooms(roomType.getId(), night, 1));
        }
    }

    /** Gives the room back for every night of the stay. */
    public void release(String roomTypeId, DateRange stay) {
        synchronized (lockFor(roomTypeId)) {
            stay.eachNight().forEach(night -> inventoryRepository.addBookedRooms(roomTypeId, night, -1));
        }
    }

    private Object lockFor(String roomTypeId) {
        return locks.computeIfAbsent(roomTypeId, id -> new Object());
    }
}
