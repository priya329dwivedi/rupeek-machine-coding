package com.maidbooking.service.pricing;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.maid.Maid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.stream.IntStream;

/** Early (before 08:00) and evening (from 18:00) hours cost 25% more. Priced hour by hour. */
@Component
@ConditionalOnProperty(name = "booking.pricing", havingValue = "peak-hours")
public class PeakHourPricingStrategy implements PricingStrategy {

    private static final int PEAK_PERCENT = 125;

    public Money priceFor(Maid maid, TimeSlot slot) {
        Money rate = maid.getPricePerHour();
        return IntStream.range(slot.start().getHour(), slot.end().getHour())
                .mapToObj(hour -> isPeak(hour) ? rate.percent(PEAK_PERCENT) : rate)
                .reduce(Money.ZERO, Money::plus);
    }

    private static boolean isPeak(int hour) {
        return hour < 8 || hour >= 18;
    }
}
