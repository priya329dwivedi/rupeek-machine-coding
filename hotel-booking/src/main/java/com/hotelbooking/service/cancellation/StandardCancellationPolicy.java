package com.hotelbooking.service.cancellation;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.common.Money;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** 2+ days before check-in: 100%. 1 day before: 50%. On check-in day: nothing. */
@Component
@ConditionalOnProperty(name = "booking.cancellation-policy", havingValue = "standard", matchIfMissing = true)
public class StandardCancellationPolicy implements CancellationPolicy {

    public Money refundFor(Booking booking, LocalDate cancelledOn) {
        long daysBefore = ChronoUnit.DAYS.between(cancelledOn, booking.getStay().checkIn());
        if (daysBefore >= 2) return booking.getAmount();
        if (daysBefore == 1) return booking.getAmount().percent(50);
        return Money.ZERO;
    }
}
