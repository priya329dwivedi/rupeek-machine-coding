package com.hotelbooking.service.cancellation;

import com.hotelbooking.domain.booking.Booking;
import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.Money;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class CancellationPolicyTest {

    private static final LocalDate CHECK_IN = LocalDate.of(2027, 3, 10);
    private final Booking booking = new Booking("g", "p", "rt",
            new DateRange(CHECK_IN, CHECK_IN.plusDays(2)), 2, Money.of(10000));

    private final CancellationPolicy standard = new StandardCancellationPolicy();

    @Test
    void standardGivesFullRefundTwoOrMoreDaysBefore() {
        assertThat(standard.refundFor(booking, CHECK_IN.minusDays(2))).isEqualTo(Money.of(10000));
        assertThat(standard.refundFor(booking, CHECK_IN.minusDays(30))).isEqualTo(Money.of(10000));
    }

    @Test
    void standardGivesHalfRefundOneDayBefore() {
        assertThat(standard.refundFor(booking, CHECK_IN.minusDays(1))).isEqualTo(Money.of(5000));
    }

    @Test
    void standardGivesNothingOnCheckInDay() {
        assertThat(standard.refundFor(booking, CHECK_IN)).isEqualTo(Money.ZERO);
    }

    @Test
    void nonRefundableAlwaysGivesNothing() {
        assertThat(new NonRefundableCancellationPolicy().refundFor(booking, CHECK_IN.minusDays(30)))
                .isEqualTo(Money.ZERO);
    }
}
