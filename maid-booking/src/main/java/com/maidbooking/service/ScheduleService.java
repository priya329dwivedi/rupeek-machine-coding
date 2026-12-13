package com.maidbooking.service;

import com.maidbooking.domain.booking.Booking;
import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.repository.BookingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Answers "is this maid free?". Free = inside her weekly working hours AND not overlapping
 * any of her visits that still block a slot (pending payment or confirmed).
 * Busy time is read from the bookings, so cancelling a visit frees it automatically.
 */
@Service
public class ScheduleService {

    private final BookingRepository bookingRepository;

    public ScheduleService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public boolean isFree(Maid maid, TimeSlot slot) {
        return unavailableSlots(maid, List.of(slot)).isEmpty();
    }

    /** The requested slots the maid cannot take. Empty list = all free. */
    public List<TimeSlot> unavailableSlots(Maid maid, List<TimeSlot> requested) {
        List<TimeSlot> busy = busySlots(maid.getId());
        return requested.stream()
                .filter(slot -> !maid.worksDuring(slot) || busy.stream().anyMatch(slot::overlaps))
                .toList();
    }

    private List<TimeSlot> busySlots(String maidId) {
        return bookingRepository.findByMaidId(maidId).stream()
                .map(Booking::getOccurrences)
                .flatMap(List::stream)
                .filter(Occurrence::blocksSlot)
                .map(Occurrence::getSlot)
                .toList();
    }
}
