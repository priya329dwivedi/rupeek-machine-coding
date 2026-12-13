package com.maidbooking.api;

import com.maidbooking.api.dto.CreateBookingRequest;
import com.maidbooking.domain.booking.Booking;
import com.maidbooking.service.booking.BookingService;
import com.maidbooking.service.cancellation.CancellationResult;
import com.maidbooking.service.cancellation.CancellationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {

    private final BookingService bookingService;
    private final CancellationService cancellationService;

    public BookingController(BookingService bookingService, CancellationService cancellationService) {
        this.bookingService = bookingService;
        this.cancellationService = cancellationService;
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public Booking createBooking(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.createBooking(request.toBookingRequest());
    }

    @GetMapping("/bookings/{bookingId}")
    public Booking getBooking(@PathVariable String bookingId) {
        return bookingService.getBooking(bookingId);
    }

    /** Cancels every upcoming visit of the booking (the whole series for a recurring booking). */
    @PostMapping("/bookings/{bookingId}/cancel")
    public CancellationResult cancelBooking(@PathVariable String bookingId) {
        return cancellationService.cancelBooking(bookingId);
    }

    /** Cancels a single visit. */
    @PostMapping("/bookings/{bookingId}/occurrences/{occurrenceId}/cancel")
    public CancellationResult cancelVisit(@PathVariable String bookingId, @PathVariable String occurrenceId) {
        return cancellationService.cancelVisit(bookingId, occurrenceId);
    }
}
