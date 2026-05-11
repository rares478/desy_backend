package com.euro6.backend.integration.semanticscholar;

import com.euro6.backend.config.SemanticScholarProperties;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Process-wide throttle for Semantic Scholar HTTP calls (authenticated tier ~1 rps).
 */
@Component
public class GlobalSemanticScholarRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(GlobalSemanticScholarRateLimiter.class);

    private final long minIntervalNanos;

    private long nextEligibleNanos;

    public GlobalSemanticScholarRateLimiter(SemanticScholarProperties properties) {
        long ms = Math.max(properties.getMinIntervalMs(), 200L);
        this.minIntervalNanos = TimeUnit.MILLISECONDS.toNanos(ms);
        this.nextEligibleNanos = System.nanoTime();
    }

    public synchronized void acquireSlot() throws InterruptedException {
        long now = System.nanoTime();
        long waitNanos = nextEligibleNanos - now;
        if (waitNanos > 0) {
            long waitMs = TimeUnit.NANOSECONDS.toMillis(waitNanos) + 1;
            log.debug("Semantic Scholar rate limiter waiting {} ms", waitMs);
            Thread.sleep(waitMs);
            now = System.nanoTime();
        }
        nextEligibleNanos = now + minIntervalNanos;
    }
}
