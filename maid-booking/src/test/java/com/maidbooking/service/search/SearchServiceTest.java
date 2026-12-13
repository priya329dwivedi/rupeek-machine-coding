package com.maidbooking.service.search;

import com.maidbooking.domain.booking.Booking;
import com.maidbooking.domain.booking.BookingType;
import com.maidbooking.domain.booking.Occurrence;
import com.maidbooking.domain.common.Money;
import com.maidbooking.domain.common.TimeSlot;
import com.maidbooking.domain.maid.AvailabilityWindow;
import com.maidbooking.domain.maid.Gender;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.domain.maid.ServiceType;
import com.maidbooking.repository.inmemory.InMemoryBookingRepository;
import com.maidbooking.repository.inmemory.InMemoryMaidRepository;
import com.maidbooking.service.ScheduleService;
import com.maidbooking.service.pricing.FlatPricingStrategy;
import com.maidbooking.service.search.filter.GenderFilter;
import com.maidbooking.service.search.filter.PriceRangeFilter;
import com.maidbooking.service.search.filter.RatingFilter;
import com.maidbooking.service.search.filter.ServiceTypeFilter;
import com.maidbooking.service.search.filter.SkillsFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SearchServiceTest {

    private static final LocalDate MONDAY = LocalDate.of(2027, 1, 11);
    private static final TimeSlot MON_9_TO_11 = TimeSlot.of(MONDAY, LocalTime.of(9, 0), 2);
    private static final List<AvailabilityWindow> MON_8_TO_14 =
            List.of(new AvailabilityWindow(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(14, 0)));

    private final InMemoryMaidRepository maidRepo = new InMemoryMaidRepository();
    private final InMemoryBookingRepository bookingRepo = new InMemoryBookingRepository();
    private final SearchService searchService = new SearchService(maidRepo, new ScheduleService(bookingRepo), new FlatPricingStrategy(),
            List.of(new ServiceTypeFilter(), new RatingFilter(), new GenderFilter(),
                    new SkillsFilter(), new PriceRangeFilter()));

    private Maid sunita;   // female, 4.8, cleaning+cooking, 300/h
    private Maid ravi;     // male, 4.0, cleaning, 200/h

    @BeforeEach
    void setUp() {
        sunita = maidRepo.save(new Maid("Sunita", "Indiranagar", Gender.FEMALE, 4.8,
                Set.of(ServiceType.CLEANING, ServiceType.COOKING), Money.of(300), MON_8_TO_14));
        ravi = maidRepo.save(new Maid("Ravi", "Indiranagar", Gender.MALE, 4.0,
                Set.of(ServiceType.CLEANING), Money.of(200), MON_8_TO_14));
        maidRepo.save(new Maid("Asha", "Whitefield", Gender.FEMALE, 5.0,
                Set.of(ServiceType.CLEANING), Money.of(200), MON_8_TO_14));
    }

    private static SearchCriteria cleaning(TimeSlot slot) {
        return new SearchCriteria("indiranagar", ServiceType.CLEANING, slot, null, null, null, null, null);
    }

    private static List<String> names(List<SearchResult> results) {
        return results.stream().map(SearchResult::name).toList();
    }

    @Test
    void findsMaidsInLocalityBestRatedFirstWithSlotPrice() {
        List<SearchResult> results = searchService.search(cleaning(MON_9_TO_11));

        assertThat(names(results)).containsExactly("Sunita", "Ravi");
        assertThat(results.get(0).priceForSlot()).isEqualTo(Money.of(600));   // 2h x 300
    }

    @Test
    void excludesMaidsWhoDoNotOfferTheService() {
        var cooking = new SearchCriteria("Indiranagar", ServiceType.COOKING, MON_9_TO_11, null, null, null, null, null);

        assertThat(names(searchService.search(cooking))).containsExactly("Sunita");
    }

    @Test
    void appliesRatingGenderSkillsAndPriceFilters() {
        assertThat(names(searchService.search(new SearchCriteria("Indiranagar", ServiceType.CLEANING, MON_9_TO_11,
                4.5, null, null, null, null)))).containsExactly("Sunita");
        assertThat(names(searchService.search(new SearchCriteria("Indiranagar", ServiceType.CLEANING, MON_9_TO_11,
                null, null, null, null, Gender.MALE)))).containsExactly("Ravi");
        assertThat(names(searchService.search(new SearchCriteria("Indiranagar", ServiceType.CLEANING, MON_9_TO_11,
                null, null, null, Set.of(ServiceType.COOKING), null)))).containsExactly("Sunita");
        assertThat(names(searchService.search(new SearchCriteria("Indiranagar", ServiceType.CLEANING, MON_9_TO_11,
                null, null, new BigDecimal("250"), null, null)))).containsExactly("Ravi");
    }

    @Test
    void excludesSlotsOutsideWorkingHours() {
        assertThat(searchService.search(cleaning(TimeSlot.of(MONDAY, LocalTime.of(13, 0), 2)))).isEmpty();  // past 14:00
        assertThat(searchService.search(cleaning(TimeSlot.of(MONDAY.plusDays(1), LocalTime.of(9, 0), 2)))).isEmpty(); // Tuesday
    }

    @Test
    void excludesMaidBusyWithOverlappingVisitAndShowsHerAgainOnceCancelled() {
        Occurrence visit = new Occurrence(TimeSlot.of(MONDAY, LocalTime.of(10, 0), 1), Money.of(300));
        bookingRepo.save(new Booking("c1", sunita.getId(), ServiceType.CLEANING, BookingType.SCHEDULED, List.of(visit)));

        assertThat(names(searchService.search(cleaning(MON_9_TO_11)))).containsExactly("Ravi");

        visit.cancel();
        assertThat(names(searchService.search(cleaning(MON_9_TO_11)))).containsExactly("Sunita", "Ravi");
    }

    @Test
    void backToBackVisitDoesNotBlock() {
        Occurrence visit = new Occurrence(TimeSlot.of(MONDAY, LocalTime.of(11, 0), 2), Money.of(600));
        bookingRepo.save(new Booking("c1", ravi.getId(), ServiceType.CLEANING, BookingType.SCHEDULED, List.of(visit)));

        assertThat(names(searchService.search(cleaning(MON_9_TO_11)))).containsExactly("Sunita", "Ravi");
    }
}
