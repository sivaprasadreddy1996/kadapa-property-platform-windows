package com.kadapaproperty.search.controller;

import com.kadapaproperty.search.dto.SearchFilterRequest;
import com.kadapaproperty.search.entity.PropertyDocument;
import com.kadapaproperty.search.service.SearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;

    @GetMapping
    public ResponseEntity<List<PropertyDocument>> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String mandal,
            @RequestParam(required = false) Double minPrice,
            @RequestParam(required = false) Double maxPrice,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false, defaultValue = "10") Double radiusKm,
            @RequestParam(required = false) Integer minBedrooms,
            @RequestParam(required = false) Boolean verifiedOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        SearchFilterRequest req = new SearchFilterRequest();
        req.setQuery(query); req.setType(type); req.setMandal(mandal);
        req.setMinPrice(minPrice); req.setMaxPrice(maxPrice);
        req.setLat(lat); req.setLng(lng); req.setRadiusKm(radiusKm);
        req.setMinBedrooms(minBedrooms); req.setVerifiedOnly(verifiedOnly);
        req.setPage(page); req.setSize(size);

        return ResponseEntity.ok(searchService.search(req));
    }

    @GetMapping("/autocomplete")
    public ResponseEntity<List<String>> autocomplete(@RequestParam String prefix) {
        return ResponseEntity.ok(searchService.autocomplete(prefix));
    }
}
