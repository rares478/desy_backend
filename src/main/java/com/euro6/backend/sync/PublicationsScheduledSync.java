package com.euro6.backend.sync;

import com.euro6.backend.publication.PublicationSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "spring.task.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class PublicationsScheduledSync {

    private static final Logger log = LoggerFactory.getLogger(PublicationsScheduledSync.class);

    private final PublicationSyncService publicationSyncService;

    public PublicationsScheduledSync(PublicationSyncService publicationSyncService) {
        this.publicationSyncService = publicationSyncService;
    }

    @Scheduled(cron = "${publications.sync.cron}")
    public void runNightlySync() {
        try {
            publicationSyncService.syncPublicationsFromSemanticScholar();
        } catch (IllegalStateException e) {
            log.info("Scheduled sync skipped: {}", e.getMessage());
        } catch (Exception e) {
            log.error("Scheduled publication sync failed", e);
        }
    }
}
