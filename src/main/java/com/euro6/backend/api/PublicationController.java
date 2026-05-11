package com.euro6.backend.api;

import com.euro6.backend.api.dto.PagedPublicationsResponse;
import com.euro6.backend.api.dto.PublicationDetailResponse;
import com.euro6.backend.api.dto.PublicationFacetsResponse;
import com.euro6.backend.api.dto.PublicationStatsResponse;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/publications")
public class PublicationController {

    private static final Set<String> ALLOWED_EXPERTISE = Set.of("cps", "dependability", "intelligent");

    private final PublicationApiService publicationApiService;

    public PublicationController(PublicationApiService publicationApiService) {
        this.publicationApiService = publicationApiService;
    }

    @GetMapping
    public PagedPublicationsResponse list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String expertise,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "2000") int size) {
        if (expertise != null && !expertise.isBlank()) {
            String key = expertise.strip().toLowerCase();
            if (!ALLOWED_EXPERTISE.contains(key)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid expertise; use cps, dependability, or intelligent");
            }
        }
        return publicationApiService.list(search, year, category, author, expertise, page, size);
    }

    @GetMapping("/{id:\\d+}")
    public PublicationDetailResponse getById(@PathVariable long id) {
        return publicationApiService
                .getById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/facets")
    public PublicationFacetsResponse facets() {
        return publicationApiService.facets();
    }

    @GetMapping("/stats")
    public PublicationStatsResponse stats() {
        return publicationApiService.stats();
    }
}
