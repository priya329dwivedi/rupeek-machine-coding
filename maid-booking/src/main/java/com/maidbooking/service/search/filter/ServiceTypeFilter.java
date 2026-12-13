package com.maidbooking.service.search.filter;

import com.maidbooking.domain.maid.Maid;
import com.maidbooking.service.search.SearchCriteria;
import com.maidbooking.service.search.SearchFilter;
import org.springframework.stereotype.Component;

/** Maid must offer the requested service (always applied). */
@Component
public class ServiceTypeFilter implements SearchFilter {

    public boolean matches(Maid maid, SearchCriteria criteria) {
        return maid.offers(criteria.service());
    }
}
