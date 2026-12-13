package com.hotelbooking.service.search;

import com.hotelbooking.domain.property.Property;
import com.hotelbooking.domain.property.RoomType;
import com.hotelbooking.repository.PropertyRepository;
import com.hotelbooking.service.InventoryService;
import com.hotelbooking.service.pricing.PricingStrategy;
import com.hotelbooking.service.search.SearchResult.AvailableRoom;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class SearchService {

    private final PropertyRepository propertyRepository;
    private final InventoryService inventoryService;
    private final PricingStrategy pricingStrategy;
    private final List<SearchFilter> filters;

    public SearchService(PropertyRepository propertyRepository,
                         InventoryService inventoryService,
                         PricingStrategy pricingStrategy,
                         List<SearchFilter> filters) {
        this.propertyRepository = propertyRepository;
        this.inventoryService = inventoryService;
        this.pricingStrategy = pricingStrategy;
        this.filters = filters;
    }

    /** Properties in the city that have at least one room type passing all filters and free for the stay. */
    public List<SearchResult> search(SearchCriteria criteria) {
        return propertyRepository.findByCity(criteria.city()).stream()
                .map(property -> toResult(property, criteria))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<SearchResult> toResult(Property property, SearchCriteria criteria) {
        List<AvailableRoom> rooms = property.getRoomTypes().stream()
                .filter(roomType -> passesAllFilters(property, roomType, criteria))
                .map(roomType -> toAvailableRoom(roomType, criteria))
                .filter(room -> room.roomsLeft() > 0)
                .toList();

        if (rooms.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new SearchResult(property.getId(), property.getName(), property.getLocation(),
                property.getStarRating(), property.getAmenities(), rooms));
    }

    private boolean passesAllFilters(Property property, RoomType roomType, SearchCriteria criteria) {
        return filters.stream().allMatch(filter -> filter.matches(property, roomType, criteria));
    }

    private AvailableRoom toAvailableRoom(RoomType roomType, SearchCriteria criteria) {
        return new AvailableRoom(
                roomType.getId(),
                roomType.getName(),
                roomType.getMaxGuests(),
                roomType.getPricePerNight(),
                pricingStrategy.priceFor(roomType, criteria.stay()),
                inventoryService.availableRooms(roomType, criteria.stay()));
    }
}
