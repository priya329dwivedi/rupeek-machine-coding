package com.maidbooking.service.search;

import com.maidbooking.domain.maid.Maid;

/**
 * One search rule (Strategy). Every filter is a Spring bean and SearchService applies all of them.
 * To add a filter: add a field to SearchCriteria and one class implementing this.
 */
public interface SearchFilter {
    boolean matches(Maid maid, SearchCriteria criteria);
}
