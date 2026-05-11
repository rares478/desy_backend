package com.euro6.backend.publication;

import com.euro6.backend.config.SemanticScholarProperties;
import com.euro6.backend.integration.semanticscholar.SemanticScholarHttpClient;
import tools.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PublicationSyncService {

    private static final Logger log = LoggerFactory.getLogger(PublicationSyncService.class);

    private final SemanticScholarProperties properties;
    private final SemanticScholarHttpClient httpClient;
    private final PublicationWriteService publicationWriteService;
    private final PublicationIngestMapper ingestMapper;
    private final SyncRunRepository syncRunRepository;
    private final TrackedAuthorRepository trackedAuthorRepository;
    private final ReentrantLock syncLock = new ReentrantLock();

    public PublicationSyncService(
            SemanticScholarProperties properties,
            SemanticScholarHttpClient httpClient,
            PublicationWriteService publicationWriteService,
            PublicationIngestMapper ingestMapper,
            SyncRunRepository syncRunRepository,
            TrackedAuthorRepository trackedAuthorRepository) {
        this.properties = properties;
        this.httpClient = httpClient;
        this.publicationWriteService = publicationWriteService;
        this.ingestMapper = ingestMapper;
        this.syncRunRepository = syncRunRepository;
        this.trackedAuthorRepository = trackedAuthorRepository;
    }

    public boolean isSyncRunning() {
        return syncLock.isLocked();
    }

    /**
     * Fetches papers for each enabled tracked author and upserts into {@code publications}.
     * Skips when there are no enabled tracked authors.
     */
    public SyncRun syncPublicationsFromSemanticScholar() throws IOException, InterruptedException {
        List<TrackedAuthor> authors = trackedAuthorRepository.findAllByEnabledTrueOrderByNameAsc();
        if (authors.isEmpty()) {
            log.info("No enabled tracked authors; skipping publication sync");
            SyncRun skipped = new SyncRun();
            skipped.setStartedAt(Instant.now());
            skipped.setFinishedAt(Instant.now());
            skipped.setStatus("SKIPPED");
            skipped.setPapersUpserted(0);
            skipped.setPagesFetched(0);
            skipped.setErrorMessage(null);
            return skipped;
        }

        if (!syncLock.tryLock()) {
            throw new IllegalStateException("A publication sync is already running");
        }

        SyncRun run = new SyncRun();
        run.setStartedAt(Instant.now());
        run.setStatus("RUNNING");
        run.setPapersUpserted(0);
        run.setPagesFetched(0);
        run = syncRunRepository.save(run);

        int upserted = 0;
        int authorsProcessed = 0;
        try {
            String paperFields = properties.getAuthorPaperFields();
            for (TrackedAuthor author : authors) {
                authorsProcessed++;
                try {
                    URI uri = httpClient.buildAuthorDetailUri(author.getAuthorId(), paperFields);
                    JsonNode root = httpClient.getGraph(uri);
                    JsonNode papers = root.get("papers");
                    if (papers != null && papers.isArray()) {
                        for (JsonNode paper : papers) {
                            try {
                                Publication incoming = ingestMapper.fromPaperNode(paper);
                                publicationWriteService.upsert(incoming);
                                upserted++;
                            } catch (Exception ex) {
                                log.warn(
                                        "Skipping malformed paper for author {}: {}",
                                        author.getAuthorId(),
                                        ex.getMessage());
                            }
                        }
                    }
                    author.setLastSyncedAt(Instant.now());
                    trackedAuthorRepository.save(author);
                } catch (Exception ex) {
                    log.error("Failed to sync author {}", author.getAuthorId(), ex);
                }
            }
            run.setStatus("SUCCESS");
            run.setPapersUpserted(upserted);
            run.setPagesFetched(authorsProcessed);
            run.setFinishedAt(Instant.now());
            run.setErrorMessage(null);
            return syncRunRepository.save(run);
        } catch (Exception e) {
            log.error("Publication sync failed", e);
            run.setStatus("FAILED");
            run.setPapersUpserted(upserted);
            run.setPagesFetched(authorsProcessed);
            run.setFinishedAt(Instant.now());
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            if (msg.length() > 7900) {
                msg = msg.substring(0, 7900) + "…";
            }
            run.setErrorMessage(msg);
            syncRunRepository.save(run);
            if (e instanceof IOException io) {
                throw io;
            }
            if (e instanceof InterruptedException ie) {
                throw ie;
            }
            throw new IOException(e);
        } finally {
            if (syncLock.isHeldByCurrentThread()) {
                syncLock.unlock();
            }
        }
    }
}
