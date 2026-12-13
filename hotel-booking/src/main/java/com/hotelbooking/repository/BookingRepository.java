package com.hotelbooking.repository;

import com.hotelbooking.domain.booking.Booking;

import java.util.Optional;

public interface BookingRepository {
    Booking save(Booking booking);
    Optional<Booking> findById(String id);
}
