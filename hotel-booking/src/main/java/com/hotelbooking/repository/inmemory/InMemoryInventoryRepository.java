package com.hotelbooking.repository.inmemory;

import com.hotelbooking.repository.InventoryRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryInventoryRepository implements InventoryRepository {

    private record Key(String roomTypeId, LocalDate night) {}

    private final Map<Key, Integer> booked = new ConcurrentHashMap<>();

    public int bookedRooms(String roomTypeId, LocalDate night) {
        return booked.getOrDefault(new Key(roomTypeId, night), 0);
    }

    public void addBookedRooms(String roomTypeId, LocalDate night, int delta) {
        booked.merge(new Key(roomTypeId, night), delta, Integer::sum);
    }
}
