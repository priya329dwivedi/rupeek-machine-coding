package com.maidbooking.service.cancellation;

import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class StandardCancellationPolicyTest {

    private static final LocalDateTime VISIT_START = LocalDate.of(2027, 1, 20).atTime(10, 0);
    private final Occurrence visit = new Occurrence(
            TimeSlot.of(VISIT_START.toLocalDate(), LocalTime.of(10, 0), 2), Money.of(400));
    private final CancellationPolicy policy = new StandardCancellationPolicy();

    @Test
    void fullRefund24HoursOrMoreBefore() {
        assertThat(policy.refundFor(visit, VISIT_START.minusHours(24))).isEqualTo(Money.of(400));
        assertThat(policy.refundFor(visit, VISIT_START.minusDays(5))).isEqualTo(Money.of(400));
    }

    @Test
    void halfRefundBetween2And24HoursBefore() {
        assertThat(policy.refundFor(visit, VISIT_START.minusHours(23))).isEqualTo(Money.of(200));
        assertThat(policy.refundFor(visit, VISIT_START.minusHours(2))).isEqualTo(Money.of(200));
    }

    @Test
    void noRefundUnder2HoursBefore() {
        assertThat(policy.refundFor(visit, VISIT_START.minusMinutes(119))).isEqualTo(Money.ZERO);
    }

    @Test
    void nonRefundableAlwaysZero() {
        assertThat(new NonRefundableCancellationPolicy().refundFor(visit, VISIT_START.minusDays(5)))
                .isEqualTo(Money.ZERO);
    }
}
