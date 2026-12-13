package com.maidbooking.service.booking;

import com.maidbooking.domain.booking.Booking;
import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.common.MaidNotAvailableException;
import com.maidbooking.domain.common.NotFoundException;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.common.ValidationException;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.repository.BookingRepository;
import com.maidbooking.service.MaidService;
import com.maidbooking.service.ScheduleService;
import com.maidbooking.service.pricing.PricingStrategy;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private final MaidService maidService;
    private final ScheduleService scheduleService;
    private final BookingRepository bookingRepository;
    private final Map<BookingType, BookingTypeStrategy> strategies;
    private final PricingStrategy pricingStrategy;
    private final Clock clock;
    private final Map<String, Object> maidLocks = new ConcurrentHashMap<>();

    public BookingService(MaidService maidService,
                          ScheduleService scheduleService,
                          BookingRepository bookingRepository,
                          List<BookingTypeStrategy> strategies,
                          PricingStrategy pricingStrategy,
                          Clock clock) {
        this.maidService = maidService;
        this.scheduleService = scheduleService;
        this.bookingRepository = bookingRepository;
        this.strategies = strategies.stream()
                .collect(Collectors.toMap(BookingTypeStrategy::type, Function.identity()));
        this.pricingStrategy = pricingStrategy;
        this.clock = clock;
    }

    /**
     * 1. The booking type turns the request into slots.
     * 2. Under a per-maid lock: check every slot is free, then save. All-or-nothing -
     *    if any slot clashes, nothing is booked and the clashing slots are reported.
     * Every visit starts in PENDING_PAYMENT.
     */
    public Booking createBooking(BookingRequest request) {
        Maid maid = maidService.getMaid(request.maidId());
        if (!maid.offers(request.service())) {
            throw new ValidationException(maid.getName() + " does not offer " + request.service());
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<TimeSlot> slots = strategyFor(request.type()).slotsFor(request, now);
        rejectPastSlots(slots, now);

        // Check-then-save must be atomic per maid, or two customers could both see her free.
        synchronized (maidLocks.computeIfAbsent(maid.getId(), id -> new Object())) {
            List<TimeSlot> unavailable = scheduleService.unavailableSlots(maid, slots);
            if (!unavailable.isEmpty()) {
                throw new MaidNotAvailableException(unavailable);
            }
            List<Occurrence> occurrences = slots.stream()
                    .map(slot -> new Occurrence(slot, pricingStrategy.priceFor(maid, slot)))
                    .toList();
            return bookingRepository.save(new Booking(request.customerId(), maid.getId(),
                    request.service(), request.type(), occurrences));
        }
    }

    public Booking getBooking(String bookingId) {
        return bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking", bookingId));
    }

    private BookingTypeStrategy strategyFor(BookingType type) {
        BookingTypeStrategy strategy = strategies.get(type);
        if (strategy == null) {
            throw new ValidationException("Unsupported booking type: " + type);
        }
        return strategy;
    }

    private static void rejectPastSlots(List<TimeSlot> slots, LocalDateTime now) {
        boolean anyPast = slots.stream().anyMatch(slot -> slot.date().atTime(slot.start()).isBefore(now));
        if (anyPast) {
            throw new ValidationException("cannot book a slot in the past");
        }
    }
}
