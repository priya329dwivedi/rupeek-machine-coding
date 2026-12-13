package com.hotelbooking.api;

import com.hotelbooking.api.dto.CreateBookingRequest;
import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.service.BookingService;
import com.hotelbooking.service.cancellation.CancellationResult;
import com.hotelbooking.service.cancellation.CancellationService;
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
        return bookingService.createBooking(request.guestId(), request.propertyId(),
                request.roomTypeId(), request.stay(), request.guests());
    }

    @GetMapping("/bookings/{bookingId}")
    public Booking getBooking(@PathVariable String bookingId) {
        return bookingService.getBooking(bookingId);
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    public CancellationResult cancelBooking(@PathVariable String bookingId) {
        return cancellationService.cancel(bookingId);
    }
}
