package com.maidbooking.service.pricing;

import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.maid.Maid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** pricePerHour x hours. */
@Component
@ConditionalOnProperty(name = "booking.pricing", havingValue = "flat", matchIfMissing = true)
public class FlatPricingStrategy implements PricingStrategy {

    public Money priceFor(Maid maid, TimeSlot slot) {
        return maid.getPricePerHour().times(slot.hours());
    }
}
