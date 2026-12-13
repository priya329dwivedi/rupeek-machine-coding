package com.hotelbooking.service.cancellation;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.common.Money;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@ConditionalOnProperty(name = "booking.cancellation-policy", havingValue = "non-refundable")
public class NonRefundableCancellationPolicy implements CancellationPolicy {

    public Money refundFor(Booking booking, LocalDate cancelledOn) {
        return Money.ZERO;
    }
}
