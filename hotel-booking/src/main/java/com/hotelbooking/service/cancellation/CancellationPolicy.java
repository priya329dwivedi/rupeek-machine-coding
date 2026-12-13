package com.hotelbooking.service.cancellation;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.common.Money;

import java.time.LocalDate;

/**
 * How much of a confirmed booking's amount is refunded on cancellation (Strategy).
 * The active policy is chosen by the property booking.cancellation-policy.
 */
public interface CancellationPolicy {
    Money refundFor(Booking booking, LocalDate cancelledOn);
}
