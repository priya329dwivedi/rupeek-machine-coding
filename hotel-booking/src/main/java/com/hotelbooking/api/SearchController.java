package com.hotelbooking.api;

import com.hotelbooking.api.dto.SearchRequest;
import com.hotelbooking.service.search.SearchResult;
import com.hotelbooking.service.search.SearchService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    /** e.g. /properties/search?city=Bangalore&checkIn=2027-01-10&checkOut=2027-01-12&guests=2&amenities=WIFI,POOL */
    @GetMapping("/properties/search")
    public List<SearchResult> search(@Valid SearchRequest request) {
        return searchService.search(request.toCriteria());
    }
}
