package com.hotelbooking.service.pricing;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.property.RoomType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** pricePerNight x nights. */
@Component
@ConditionalOnProperty(name = "booking.pricing", havingValue = "flat", matchIfMissing = true)
public class FlatPricingStrategy implements PricingStrategy {

    public Money priceFor(RoomType roomType, DateRange stay) {
        return roomType.getPricePerNight().times(stay.nights());
    }
}
