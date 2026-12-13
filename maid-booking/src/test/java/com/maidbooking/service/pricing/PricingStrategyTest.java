package com.maidbooking.service.pricing;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.maid.AvailabilityWindow;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.domain.maid.ServiceType;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PricingStrategyTest {

    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private final Maid maid = new Maid("Sunita", "Indiranagar", Gender.FEMALE, 4.5, Set.of(ServiceType.CLEANING),
            Money.of(200), List.of(new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(6, 0), LocalTime.of(22, 0))));

    private static TimeSlot slot(int startHour, int hours) {
        return TimeSlot.of(MONDAY, LocalTime.of(startHour, 0), hours);
    }

    @Test
    void flatChargesTheHourlyRate() {
        assertThat(new FlatPricingStrategy().priceFor(maid, slot(6, 3))).isEqualTo(Money.of(600));
    }

    @Test
    void peakHoursCost25PercentMoreHourByHour() {
        PricingStrategy peak = new PeakHourPricingStrategy();

        assertThat(peak.priceFor(maid, slot(10, 2))).isEqualTo(Money.of(400));   // all off-peak
        assertThat(peak.priceFor(maid, slot(6, 3))).isEqualTo(Money.of(700));    // 06, 07 peak (250 each) + 08 (200)
        assertThat(peak.priceFor(maid, slot(17, 2))).isEqualTo(Money.of(450));   // 17 (200) + 18 peak (250)
    }
}
