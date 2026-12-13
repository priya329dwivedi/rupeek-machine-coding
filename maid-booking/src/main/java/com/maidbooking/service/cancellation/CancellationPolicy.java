package com.maidbooking.service.cancellation;

import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.common.Money;

import java.time.LocalDateTime;

/**
 * How much of a paid visit is refunded when it is cancelled (Strategy).
 * The active policy is chosen by booking.cancellation-policy.
 */
public interface CancellationPolicy {
    Money refundFor(Occurrence visit, LocalDateTime cancelledAt);
}
