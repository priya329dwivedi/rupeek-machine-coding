package com.maidbooking.service.search.filter;

import com.maidbooking.domain.maid.Maid;
import com.maidbooking.service.search.SearchCriteria;
import com.maidbooking.service.search.SearchFilter;
import org.springframework.stereotype.Component;

/** Maid must also offer every extra skill asked for, e.g. cleaning + cooking. */
@Component
public class SkillsFilter implements SearchFilter {

    public boolean matches(Maid maid, SearchCriteria criteria) {
        return criteria.skills() == null || maid.getServices().containsAll(criteria.skills());
    }
}
