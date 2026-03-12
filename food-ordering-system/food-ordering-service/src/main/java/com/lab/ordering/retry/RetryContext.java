package com.lab.ordering.retry;



import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RetryContext
 *
 * <p>Holds the mutable state of a single retry execution:
 * attempt counter, recorded failures, and timing information.
 * Passed to {@link RetryListener} callbacks so listeners can
 * observe progress without coupling to the template internals.
 */
public class RetryContext {

    private final Instant startTime = Instant.now();
    private int attemptCount = 0;
    private int failureCount = 0;
    private Throwable lastException;

    /** Ordered list of per-attempt records */
    private final List<AttemptRecord> attemptHistory = new ArrayList<>();

    public Instant getStartTime() { return startTime; }
    public int getAttemptCount() { return attemptCount; }
    public int getFailureCount() { return failureCount; }
    public Throwable getLastException() { return lastException; }

    @Override
    public String toString() {
        return "RetryContext(startTime=" + startTime + ", attemptCount=" + attemptCount +
               ", failureCount=" + failureCount + ", lastException=" + lastException + ")";
    }

    // ────────────────────────────────────────────────────────────────────────

    /** Called by RetryTemplate before each attempt */
    void recordAttemptStart() {
        attemptCount++;
    }

    /** Called by RetryTemplate when an attempt fails */
    void recordFailure(Throwable cause, long delayMs) {
        failureCount++;
        lastException = cause;
        attemptHistory.add(new AttemptRecord(attemptCount, false, cause.getMessage(), delayMs));
    }

    /** Called by RetryTemplate when an attempt succeeds */
    void recordSuccess() {
        attemptHistory.add(new AttemptRecord(attemptCount, true, null, 0));
    }

    /** Total elapsed time since the first attempt */
    public Duration getElapsed() {
        return Duration.between(startTime, Instant.now());
    }

    public List<AttemptRecord> getAttemptHistory() {
        return Collections.unmodifiableList(attemptHistory);
    }

    // ── Inner record ─────────────────────────────────────────────────────────

    /**
     * Immutable snapshot of a single attempt.
     */
    public record AttemptRecord(
        int     attemptNumber,
        boolean succeeded,
        String  errorMessage,
        long    nextDelayMs        // 0 when succeeded or last failed attempt
    ) {}
}
