package com.maidbooking.service.search.filter;

import com.maidbooking.domain.maid.Maid;
import com.maidbooking.service.search.SearchCriteria;
import com.maidbooking.service.search.SearchFilter;
import org.springframework.stereotype.Component;

@Component
public class RatingFilter implements SearchFilter {

    public boolean matches(Maid maid, SearchCriteria criteria) {
        return criteria.minRating() == null || maid.getRating() >= criteria.minRating();
    }
}
