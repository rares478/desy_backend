package com.euro6.backend.api;

import com.euro6.backend.api.dto.SyncRunResponse;
import com.euro6.backend.publication.PublicationSyncService;
import com.euro6.backend.publication.SyncRun;
import java.io.IOException;
import java.time.ZoneOffset;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/sync")
public class AdminSyncController {

    private final AdminTokenVerifier adminTokenVerifier;
    private final PublicationSyncService publicationSyncService;

    public AdminSyncController(AdminTokenVerifier adminTokenVerifier, PublicationSyncService publicationSyncService) {
        this.adminTokenVerifier = adminTokenVerifier;
        this.publicationSyncService = publicationSyncService;
    }

    @PostMapping("/publications")
    public ResponseEntity<?> syncPublications(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        ResponseEntity<Void> denied = adminTokenVerifier.validate(token);
        if (denied != null) {
            return denied;
        }
        try {
            SyncRun run = publicationSyncService.syncPublicationsFromSemanticScholar();
            return ResponseEntity.ok(toDto(run));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.CONFLICT).build();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ResponseEntity.status(org.springframework.http.HttpStatus.BAD_GATEWAY).build();
        } catch (IOException e) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.BAD_GATEWAY).build();
        }
    }

    private static SyncRunResponse toDto(SyncRun run) {
        return new SyncRunResponse(
                run.getId() != null ? run.getId() : 0L,
                run.getStatus(),
                run.getPapersUpserted(),
                run.getPagesFetched(),
                run.getStartedAt() != null ? run.getStartedAt().atOffset(ZoneOffset.UTC).toString() : null,
                run.getFinishedAt() != null ? run.getFinishedAt().atOffset(ZoneOffset.UTC).toString() : null,
                run.getErrorMessage());
    }
}
