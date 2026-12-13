package com.maidbooking.service.booking;

import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.common.TimeSlot;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Turns a booking request into the list of time slots (visits) it needs (Strategy).
 * This is the only thing that differs between booking types - availability checks, locking,
 * pricing, payment and cancellation are shared. A new type = one enum value + one class.
 */
public interface BookingTypeStrategy {
    BookingType type();
    List<TimeSlot> slotsFor(BookingRequest request, LocalDateTime now);
}
