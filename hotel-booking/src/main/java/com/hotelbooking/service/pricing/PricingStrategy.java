package com.hotelbooking.service.pricing;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.property.RoomType;

/**
 * Total price of a stay (Strategy). Used by both search and booking, so the price a guest
 * sees is the price they pay. The active strategy is chosen by booking.pricing.
 */
public interface PricingStrategy {
    Money priceFor(RoomType roomType, DateRange stay);
}
