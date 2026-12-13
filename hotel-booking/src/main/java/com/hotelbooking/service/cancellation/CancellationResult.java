package com.hotelbooking.service.cancellation;

import com.hotelbooking.domain.booking.BookingStatus;
import com.hotelbooking.domain.common.Money;

public record CancellationResult(String bookingId, BookingStatus status, Money refundAmount) {
}
