package com.euro6.backend.api;

import com.euro6.backend.api.dto.PagedPublicationsResponse;
import com.euro6.backend.api.dto.PublicationDetailResponse;
import com.euro6.backend.api.dto.PublicationFacetsResponse;
import com.euro6.backend.api.dto.PublicationResponse;
import com.euro6.backend.api.dto.PublicationStatsResponse;
import com.euro6.backend.config.ExpertisePublicationProperties;
import com.euro6.backend.publication.Publication;
import com.euro6.backend.publication.PublicationRepository;
import com.euro6.backend.publication.PublicationSpecifications;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class PublicationApiService {

    private static final int MAX_PAGE_SIZE = 5000;
    private static final int MAX_AUTHOR_FACETS = 800;

    private final PublicationRepository publicationRepository;
    private final ObjectMapper objectMapper;
    private final ExpertisePublicationProperties expertisePublicationProperties;

    public PublicationApiService(
            PublicationRepository publicationRepository,
            ObjectMapper objectMapper,
            ExpertisePublicationProperties expertisePublicationProperties) {
        this.publicationRepository = publicationRepository;
        this.objectMapper = objectMapper;
        this.expertisePublicationProperties = expertisePublicationProperties;
    }

    public PagedPublicationsResponse list(
            String search,
            Integer year,
            String category,
            String author,
            String expertise,
            int pageZeroBased,
            int requestedSize) {
        int size = Math.min(Math.max(requestedSize, 1), MAX_PAGE_SIZE);
        String s = search == null || search.isBlank() ? null : search.strip();
        String c = category == null || category.isBlank() || "All".equalsIgnoreCase(category) ? null : category;
        String a = author == null || author.isBlank() || "All".equalsIgnoreCase(author) ? null : author.strip();
        Integer y = year;
        Pageable pageable = PageRequest.of(
                Math.max(pageZeroBased, 0),
                size,
                Sort.by(
                        Sort.Order.desc("year").with(Sort.NullHandling.NULLS_LAST),
                        Sort.Order.asc("title")));

        Specification<Publication> spec = Specification.allOf(
                PublicationSpecifications.hasSearch(s),
                PublicationSpecifications.hasYear(y),
                PublicationSpecifications.hasAuthor(a));

        String pillar = expertise == null || expertise.isBlank() ? null : expertise.strip().toLowerCase();
        if (pillar != null && !pillar.isEmpty()) {
            List<String> tokens = expertisePublicationProperties.tokensForPillar(pillar);
            if (tokens.isEmpty()) {
                return emptyPage(pageZeroBased, size);
            }
            spec = spec.and(PublicationSpecifications.matchesAnyFoSToken(tokens));
        } else {
            spec = spec.and(PublicationSpecifications.hasCategory(c));
        }

        Page<Publication> result = publicationRepository.findAll(spec, pageable);
        List<PublicationResponse> content = result.getContent().stream().map(this::toResponse).toList();
        return new PagedPublicationsResponse(
                content,
                result.getTotalElements(),
                result.getTotalPages(),
                result.getNumber(),
                result.getSize());
    }

    private static PagedPublicationsResponse emptyPage(int pageZeroBased, int size) {
        return new PagedPublicationsResponse(List.of(), 0L, 0, Math.max(pageZeroBased, 0), size);
    }

    public PublicationFacetsResponse facets() {
        return new PublicationFacetsResponse(
                publicationRepository.findDistinctYears(),
                distinctFieldsOfStudyLabels(),
                distinctAuthorNamesForFacets());
    }

    private List<String> distinctFieldsOfStudyLabels() {
        TreeSet<String> unique = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String json : publicationRepository.findAllNonEmptyFieldsOfStudyJson()) {
            if (json == null || json.isBlank()) {
                continue;
            }
            try {
                List<String> arr = objectMapper.readValue(json, new TypeReference<>() {});
                if (arr == null) {
                    continue;
                }
                for (String label : arr) {
                    if (label == null) {
                        continue;
                    }
                    String t = label.strip();
                    if (!t.isEmpty()) {
                        unique.add(t);
                    }
                }
            } catch (Exception ignored) {
                // skip malformed
            }
        }
        return new ArrayList<>(unique);
    }

    public PublicationStatsResponse stats() {
        long total = publicationRepository.count();
        long recent = publicationRepository.countByYearGreaterThanEqual(2023);
        int distinctIndexing = countDistinctIndexingTags();
        return new PublicationStatsResponse(total, recent, distinctIndexing);
    }

    public Optional<PublicationDetailResponse> getById(long id) {
        return publicationRepository.findById(id).map(this::toDetailResponse);
    }

    private int countDistinctIndexingTags() {
        Set<String> tags = new HashSet<>();
        for (String json : publicationRepository.findAllIndexingJson()) {
            try {
                List<String> arr = objectMapper.readValue(json, new TypeReference<>() {});
                tags.addAll(arr);
            } catch (Exception ignored) {
                // skip malformed
            }
        }
        return tags.size();
    }

    private List<String> distinctAuthorNamesForFacets() {
        TreeSet<String> unique = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String json : publicationRepository.findAllAuthorsJson()) {
            if (json == null || json.isBlank()) {
                continue;
            }
            try {
                List<String> arr = objectMapper.readValue(json, new TypeReference<>() {});
                if (arr == null) {
                    continue;
                }
                for (String n : arr) {
                    if (n == null) {
                        continue;
                    }
                    String t = n.strip();
                    if (!t.isEmpty()) {
                        unique.add(t);
                    }
                    if (unique.size() >= MAX_AUTHOR_FACETS) {
                        return new ArrayList<>(unique);
                    }
                }
            } catch (Exception ignored) {
                // skip malformed
            }
        }
        return new ArrayList<>(unique);
    }

    private PublicationResponse toResponse(Publication p) {
        List<String> indexing = parseIndexing(p.getIndexingJson());
        List<String> authors = parseAuthors(p.getAuthorsJson());
        List<String> fieldsOfStudy = parseFieldsOfStudy(p.getFieldsOfStudyJson());
        return new PublicationResponse(
                p.getId() != null ? p.getId() : 0L,
                p.getPaperId(),
                p.getTitle(),
                p.getYear(),
                p.getJournal() == null ? "" : p.getJournal(),
                p.getCategory(),
                p.getShortDescription(),
                indexing,
                authors,
                p.getOpenAccessPdfUrl(),
                fieldsOfStudy);
    }

    private PublicationDetailResponse toDetailResponse(Publication p) {
        PublicationResponse base = toResponse(p);
        return new PublicationDetailResponse(
                base.id(),
                base.paperId(),
                base.title(),
                base.year(),
                base.journal(),
                base.category(),
                base.shortDescription(),
                base.indexing(),
                base.authors(),
                base.openAccessPdfUrl(),
                base.fieldsOfStudy(),
                p.getPaperAbstract());
    }

    private List<String> parseFieldsOfStudy(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<String> arr = objectMapper.readValue(json, new TypeReference<>() {});
            return arr == null ? List.of() : List.copyOf(arr);
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<String> parseAuthors(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<String> arr = objectMapper.readValue(json, new TypeReference<>() {});
            return arr == null ? List.of() : List.copyOf(arr);
        } catch (Exception e) {
            return List.of();
        }
    }

    private List<String> parseIndexing(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            List<String> arr = objectMapper.readValue(json, new TypeReference<>() {});
            return arr == null ? List.of() : List.copyOf(arr);
        } catch (Exception e) {
            return List.of();
        }
    }
}
