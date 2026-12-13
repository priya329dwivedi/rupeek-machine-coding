package com.maidbooking.repository.inmemory;

import com.maidbooking.domain.booking.Booking;
import com.maidbooking.repository.BookingRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryBookingRepository implements BookingRepository {

    private final Map<String, Booking> store = new ConcurrentHashMap<>();

    public Booking save(Booking booking) {
        store.put(booking.getId(), booking);
        return booking;
    }

    public Optional<Booking> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    public List<Booking> findByMaidId(String maidId) {
        return store.values().stream().filter(b -> b.getMaidId().equals(maidId)).toList();
    }
}
