package com.hotelbooking.service.search;

import com.hotelbooking.domain.common.DateRange;
import com.hotelbooking.domain.common.Location;
import com.hotelbooking.domain.common.Money;
import com.hotelbooking.domain.property.Amenity;
import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.repository.inmemory.InMemoryInventoryRepository;
import com.hotelbooking.repository.inmemory.InMemoryPropertyRepository;
import com.hotelbooking.service.InventoryService;
import com.hotelbooking.service.search.filter.AmenityFilter;
import com.hotelbooking.service.search.filter.GuestCapacityFilter;
import com.hotelbooking.service.search.filter.LocalityFilter;
import com.hotelbooking.service.search.filter.PriceRangeFilter;
import com.hotelbooking.service.search.filter.StarRatingFilter;
import com.hotelbooking.service.pricing.FlatPricingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SearchServiceTest {

    private static final DateRange STAY = new DateRange(LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 12));

    private final InMemoryPropertyRepository propertyRepo = new InMemoryPropertyRepository();
    private final InMemoryInventoryRepository inventoryRepo = new InMemoryInventoryRepository();
    private final SearchService searchService = new SearchService(propertyRepo, new InventoryService(inventoryRepo), new FlatPricingStrategy(),
            List.of(new GuestCapacityFilter(), new LocalityFilter(), new PriceRangeFilter(),
                    new AmenityFilter(), new StarRatingFilter()));

    private RoomType budgetRoom;  // 1 guest, 1500, 2 rooms
    private RoomType deluxeRoom;  // 3 guests, 4000, 1 room

    @BeforeEach
    void setUp() {
        budgetRoom = new RoomType("Budget", 1, Money.of(1500), 2);
        deluxeRoom = new RoomType("Deluxe", 3, Money.of(4000), 1);
        propertyRepo.save(new Property("o1", "Grand", new Location("Bangalore", "Koramangala"), 4,
                Set.of(Amenity.WIFI, Amenity.POOL), List.of(budgetRoom, deluxeRoom)));
        propertyRepo.save(new Property("o1", "Mumbai Inn", new Location("Mumbai", "Andheri"), 3,
                Set.of(Amenity.WIFI), List.of(new RoomType("Std", 2, Money.of(2000), 5))));
    }

    private static SearchCriteria criteria(int guests) {
        return new SearchCriteria("bangalore", STAY, guests, null, null, null, null, null);
    }

    @Test
    void findsByCityCaseInsensitiveWithTotalPriceForStay() {
        List<SearchResult> results = searchService.search(criteria(1));

        assertThat(results).extracting(SearchResult::name).containsExactly("Grand");
        assertThat(results.get(0).rooms()).hasSize(2);
        SearchResult.AvailableRoom budget = results.get(0).rooms().stream()
                .filter(r -> r.name().equals("Budget")).findFirst().orElseThrow();
        assertThat(budget.totalPrice()).isEqualTo(Money.of(3000)); // 2 nights x 1500
    }

    @Test
    void hidesRoomTypesTooSmallForGuests() {
        List<SearchResult> results = searchService.search(criteria(2));

        assertThat(results.get(0).rooms()).extracting(SearchResult.AvailableRoom::name).containsExactly("Deluxe");
    }

    @Test
    void appliesPriceAmenityAndStarFilters() {
        var cheap = new SearchCriteria("Bangalore", STAY, 1, null, null, new BigDecimal("2000"), null, null);
        assertThat(searchService.search(cheap).get(0).rooms())
                .extracting(SearchResult.AvailableRoom::name).containsExactly("Budget");

        var needsGym = new SearchCriteria("Bangalore", STAY, 1, null, null, null, Set.of(Amenity.GYM), null);
        assertThat(searchService.search(needsGym)).isEmpty();

        var fiveStar = new SearchCriteria("Bangalore", STAY, 1, null, null, null, null, 5);
        assertThat(searchService.search(fiveStar)).isEmpty();
    }

    @Test
    void excludesRoomTypeFullyBookedOnAnyNightOfStay() {
        // Deluxe has 1 room; it is booked on the 2nd night only
        inventoryRepo.addBookedRooms(deluxeRoom.getId(), LocalDate.of(2027, 1, 11), 1);

        List<SearchResult> results = searchService.search(criteria(2));

        assertThat(results).isEmpty();
    }

    @Test
    void checkOutDayIsNotCountedAsBooked() {
        // Deluxe booked on the night of the 12th - our stay checks out on the 12th, so no clash
        inventoryRepo.addBookedRooms(deluxeRoom.getId(), LocalDate.of(2027, 1, 12), 1);

        assertThat(searchService.search(criteria(2))).hasSize(1);
    }

    @Test
    void reportsRoomsLeft() {
        inventoryRepo.addBookedRooms(budgetRoom.getId(), LocalDate.of(2027, 1, 10), 1);

        SearchResult.AvailableRoom budget = searchService.search(criteria(1)).get(0).rooms().stream()
                .filter(r -> r.name().equals("Budget")).findFirst().orElseThrow();
        assertThat(budget.roomsLeft()).isEqualTo(1);
    }
}
