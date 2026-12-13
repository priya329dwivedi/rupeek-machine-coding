package com.maidbooking.service.search.filter;

import com.maidbooking.domain.maid.Maid;
import com.maidbooking.service.search.SearchCriteria;
import com.maidbooking.service.search.SearchFilter;
import org.springframework.stereotype.Component;

/** Gender preference. */
@Component
public class GenderFilter implements SearchFilter {

    public boolean matches(Maid maid, SearchCriteria criteria) {
        return criteria.gender() == null || maid.getGender() == criteria.gender();
    }
}
