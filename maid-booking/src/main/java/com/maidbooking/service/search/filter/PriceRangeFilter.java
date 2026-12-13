package com.maidbooking.service.search.filter;

import com.maidbooking.domain.maid.Maid;
import com.maidbooking.service.search.SearchCriteria;
import com.maidbooking.service.search.SearchFilter;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Compares the hourly price. */
@Component
public class PriceRangeFilter implements SearchFilter {

    public boolean matches(Maid maid, SearchCriteria criteria) {
        BigDecimal price = maid.getPricePerHour().amount();
        boolean aboveMin = criteria.minPricePerHour() == null || price.compareTo(criteria.minPricePerHour()) >= 0;
        boolean belowMax = criteria.maxPricePerHour() == null || price.compareTo(criteria.maxPricePerHour()) <= 0;
        return aboveMin && belowMax;
    }
}
