package com.maidbooking.service.cancellation;

import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.common.Money;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

/** 24h+ before the visit: 100%. 2-24h before: 50%. Under 2h: nothing. */
@Component
@ConditionalOnProperty(name = "booking.cancellation-policy", havingValue = "standard", matchIfMissing = true)
public class StandardCancellationPolicy implements CancellationPolicy {

    public Money refundFor(Occurrence visit, LocalDateTime cancelledAt) {
        LocalDateTime start = visit.getSlot().date().atTime(visit.getSlot().start());
        long hoursBefore = Duration.between(cancelledAt, start).toHours();
        if (hoursBefore >= 24) return visit.getAmount();
        if (hoursBefore >= 2) return visit.getAmount().percent(50);
        return Money.ZERO;
    }
}
