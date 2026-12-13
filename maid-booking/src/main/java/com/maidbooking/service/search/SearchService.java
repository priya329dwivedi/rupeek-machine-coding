package com.maidbooking.service.search;

import com.maidbooking.domain.maid.Maid;
import com.maidbooking.repository.MaidRepository;
import com.maidbooking.service.ScheduleService;
import com.maidbooking.service.pricing.PricingStrategy;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class SearchService {

    private final MaidRepository maidRepository;
    private final ScheduleService scheduleService;
    private final PricingStrategy pricingStrategy;
    private final List<SearchFilter> filters;

    public SearchService(MaidRepository maidRepository, ScheduleService scheduleService,
                         PricingStrategy pricingStrategy, List<SearchFilter> filters) {
        this.maidRepository = maidRepository;
        this.scheduleService = scheduleService;
        this.pricingStrategy = pricingStrategy;
        this.filters = filters;
    }

    /** Maids in the locality who pass every filter and are free for the slot, best rated first. */
    public List<SearchResult> search(SearchCriteria criteria) {
        return maidRepository.findByLocality(criteria.locality()).stream()
                .filter(maid -> passesAllFilters(maid, criteria))
                .filter(maid -> scheduleService.isFree(maid, criteria.slot()))
                .sorted(Comparator.comparingDouble(Maid::getRating).reversed())
                .map(maid -> toResult(maid, criteria))
                .toList();
    }

    private boolean passesAllFilters(Maid maid, SearchCriteria criteria) {
        return filters.stream().allMatch(filter -> filter.matches(maid, criteria));
    }

    private SearchResult toResult(Maid maid, SearchCriteria criteria) {
        return new SearchResult(maid.getId(), maid.getName(), maid.getLocality(), maid.getGender(),
                maid.getRating(), maid.getServices(), maid.getPricePerHour(),
                pricingStrategy.priceFor(maid, criteria.slot()));
    }
}
