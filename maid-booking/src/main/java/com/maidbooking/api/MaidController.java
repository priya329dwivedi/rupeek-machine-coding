package com.maidbooking.api;

import com.maidbooking.api.dto.AddMaidRequest;
import com.maidbooking.api.dto.SearchRequest;
import com.maidbooking.domain.maid.Maid;
import com.maidbooking.service.MaidService;
import com.maidbooking.service.search.SearchResult;
import com.maidbooking.service.search.SearchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MaidController {

    private final MaidService maidService;
    private final SearchService searchService;

    public MaidController(MaidService maidService, SearchService searchService) {
        this.maidService = maidService;
        this.searchService = searchService;
    }

    @PostMapping("/maids")
    @ResponseStatus(HttpStatus.CREATED)
    public Maid addMaid(@Valid @RequestBody AddMaidRequest request) {
        return maidService.addMaid(request.toDomain());
    }

    @GetMapping("/maids/{maidId}")
    public Maid getMaid(@PathVariable String maidId) {
        return maidService.getMaid(maidId);
    }

    /** e.g. /maids/search?locality=Indiranagar&service=CLEANING&date=2027-01-11&start=09:00&hours=2&gender=FEMALE */
    @GetMapping("/maids/search")
    public List<SearchResult> search(@Valid SearchRequest request) {
        return searchService.search(request.toCriteria());
    }
}
