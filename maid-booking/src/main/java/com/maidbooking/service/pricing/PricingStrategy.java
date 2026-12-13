package com.maidbooking.service.pricing;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.maid.Maid;

/**
 * Price of one visit (Strategy). Used by both search and booking, so the price a customer
 * sees is the price each visit costs. The active strategy is chosen by booking.pricing.
 */
public interface PricingStrategy {
    Money priceFor(Maid maid, TimeSlot slot);
}
