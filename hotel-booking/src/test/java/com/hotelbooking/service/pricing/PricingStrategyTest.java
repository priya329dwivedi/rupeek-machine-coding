package com.hotelbooking.service.pricing;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.property.RoomType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PricingStrategyTest {

    private final RoomType deluxe = new RoomType("Deluxe", 2, Money.of(1000), 5);
    // 2027-01-07 is a Thursday: nights of Thu, Fri, Sat, Sun
    private final DateRange thuToMon = new DateRange(LocalDate.of(2027, 1, 7), LocalDate.of(2027, 1, 11));

    @Test
    void flatChargesSamePriceEveryNight() {
        assertThat(new FlatPricingStrategy().priceFor(deluxe, thuToMon)).isEqualTo(Money.of(4000));
    }

    @Test
    void weekendChargesTwentyPercentMoreOnFridayAndSaturdayNights() {
        // Thu 1000 + Fri 1200 + Sat 1200 + Sun 1000
        assertThat(new WeekendPricingStrategy().priceFor(deluxe, thuToMon)).isEqualTo(Money.of(4400));
    }
}
