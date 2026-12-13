package com.maidbooking.service.cancellation;

import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.common.Money;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@ConditionalOnProperty(name = "booking.cancellation-policy", havingValue = "non-refundable")
public class NonRefundableCancellationPolicy implements CancellationPolicy {

    public Money refundFor(Occurrence visit, LocalDateTime cancelledAt) {
        return Money.ZERO;
    }
}
