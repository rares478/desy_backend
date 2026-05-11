package com.euro6.backend.api;

import com.euro6.backend.api.dto.TrackedAuthorCreateRequest;
import com.euro6.backend.api.dto.TrackedAuthorPatchRequest;
import com.euro6.backend.api.dto.TrackedAuthorResponse;
import com.euro6.backend.config.SemanticScholarProperties;
import com.euro6.backend.integration.semanticscholar.SemanticScholarHttpClient;
import com.euro6.backend.publication.TrackedAuthor;
import com.euro6.backend.publication.TrackedAuthorRepository;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/admin/authors")
@Validated
public class AdminAuthorsController {

    private final AdminTokenVerifier adminTokenVerifier;
    private final SemanticScholarHttpClient semanticScholarHttpClient;
    private final SemanticScholarProperties semanticScholarProperties;
    private final TrackedAuthorRepository trackedAuthorRepository;

    public AdminAuthorsController(
            AdminTokenVerifier adminTokenVerifier,
            SemanticScholarHttpClient semanticScholarHttpClient,
            SemanticScholarProperties semanticScholarProperties,
            TrackedAuthorRepository trackedAuthorRepository) {
        this.adminTokenVerifier = adminTokenVerifier;
        this.semanticScholarHttpClient = semanticScholarHttpClient;
        this.semanticScholarProperties = semanticScholarProperties;
        this.trackedAuthorRepository = trackedAuthorRepository;
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchAuthors(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @RequestParam String query,
            @RequestParam(required = false, defaultValue = "20") int limit,
            @RequestParam(required = false, defaultValue = "0") int offset)
            throws Exception {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        int lim = Math.min(Math.max(limit, 1), 100);
        int off = Math.max(offset, 0);
        URI uri = semanticScholarHttpClient.buildAuthorSearchUri(
                query, semanticScholarProperties.getAuthorSearchFields(), lim, off);
        JsonNode body = semanticScholarHttpClient.getGraph(uri);
        return ResponseEntity.ok(body);
    }

    @GetMapping("/tracked")
    public ResponseEntity<?> listTracked(
            @RequestHeader(value = "X-Admin-Token", required = false) String token) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        List<TrackedAuthorResponse> list =
                trackedAuthorRepository.findAllByOrderByNameAsc().stream().map(this::toDto).toList();
        return ResponseEntity.ok(list);
    }

    @PostMapping("/tracked")
    public ResponseEntity<?> addTracked(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @Valid @RequestBody TrackedAuthorCreateRequest body) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        if (trackedAuthorRepository.findByAuthorId(body.authorId().trim()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        TrackedAuthor a = new TrackedAuthor();
        a.setAuthorId(body.authorId().trim());
        a.setName(body.name().trim());
        a.setUrl(body.url() == null ? null : body.url().trim());
        a.setEnabled(true);
        TrackedAuthor saved = trackedAuthorRepository.save(a);
        return ResponseEntity.ok(toDto(saved));
    }

    @PatchMapping("/tracked/{authorId}")
    public ResponseEntity<?> patchTracked(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @PathVariable String authorId,
            @Valid @RequestBody TrackedAuthorPatchRequest body) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        return trackedAuthorRepository
                .findByAuthorId(authorId)
                .map(
                        a -> {
                            a.setEnabled(body.enabled());
                            return ResponseEntity.ok(toDto(trackedAuthorRepository.save(a)));
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/tracked/{authorId}")
    public ResponseEntity<Void> deleteTracked(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @PathVariable String authorId) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        return trackedAuthorRepository
                .findByAuthorId(authorId)
                .map(
                        a -> {
                            trackedAuthorRepository.delete(a);
                            return ResponseEntity.noContent().<Void>build();
                        })
                .orElse(ResponseEntity.notFound().build());
    }

    private TrackedAuthorResponse toDto(TrackedAuthor a) {
        return new TrackedAuthorResponse(
                a.getId() != null ? a.getId() : 0L,
                a.getAuthorId(),
                a.getName(),
                a.getUrl(),
                a.isEnabled(),
                a.getLastSyncedAt() != null ? a.getLastSyncedAt().atOffset(ZoneOffset.UTC).toString() : null);
    }
}
