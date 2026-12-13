package com.hotelbooking.service.pricing;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.property.RoomType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;

/** Friday and Saturday nights cost 20% more. */
@Component
@ConditionalOnProperty(name = "booking.pricing", havingValue = "weekend")
public class WeekendPricingStrategy implements PricingStrategy {

    private static final int WEEKEND_PERCENT = 120;

    public Money priceFor(RoomType roomType, DateRange stay) {
        Money base = roomType.getPricePerNight();
        return stay.eachNight().stream()
                .map(night -> isWeekend(night) ? base.percent(WEEKEND_PERCENT) : base)
                .reduce(Money.ZERO, Money::plus);
    }

    private static boolean isWeekend(LocalDate night) {
        return night.getDayOfWeek() == DayOfWeek.FRIDAY || night.getDayOfWeek() == DayOfWeek.SATURDAY;
    }
}
