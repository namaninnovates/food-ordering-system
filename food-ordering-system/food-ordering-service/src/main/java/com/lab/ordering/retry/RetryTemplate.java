package com.lab.ordering.retry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * RetryTemplate
 *
 * <p>The core retry engine.  Given a {@link RetryPolicy} and a
 * {@link RetryCallback}, it executes the callback and — if it throws —
 * sleeps for an exponentially increasing delay before trying again.
 *
 * <h3>Execution flow</h3>
 * <pre>
 *   ┌──────────────────────────────────────────────────────────────────┐
 *   │  RetryTemplate.execute(callback)                                 │
 *   │                                                                  │
 *   │   attempt 1 ──► callback.doWithRetry()                          │
 *   │                      OK? ──► return result ✓                    │
 *   │                    FAIL? ──► policy.shouldRetry(ctx)?           │
 *   │                                 YES ──► sleep(policy.delay(2))  │
 *   │   attempt 2 ──► callback.doWithRetry()                          │
 *   │                      OK? ──► return result ✓                    │
 *   │                    FAIL? ──► policy.shouldRetry(ctx)?           │
 *   │                                 NO  ──► throw RetryExhaustedException │
 *   └──────────────────────────────────────────────────────────────────┘
 * </pre>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 *   RetryPolicy policy = RetryPolicy.builder()
 *       .maxAttempts(5)
 *       .baseDelayMs(800)
 *       .jitter(RetryPolicy.JitterStrategy.FULL)
 *       .build();
 *
 *   RetryTemplate template = new RetryTemplate(policy);
 *   template.addListener(new LoggingRetryListener());
 *
 *   List<MenuItem> menu = template.execute(() -> client.fetchMenu());
 * }</pre>
 */
public class RetryTemplate {

    private static final Logger log = LoggerFactory.getLogger(RetryTemplate.class);

    private final RetryPolicy       policy;
    private final List<RetryListener> listeners = new ArrayList<>();

    public RetryTemplate(RetryPolicy policy) {
        this.policy = policy;
    }

    public RetryTemplate addListener(RetryListener listener) {
        listeners.add(listener);
        return this;
    }

    // ────────────────────────────────────────────────────────────────────────

    /**
     * Execute the callback, retrying on failure according to the configured policy.
     *
     * @param callback the operation to execute
     * @param <T>      return type
     * @return result of the callback on success
     * @throws RetryExhaustedException if all attempts fail
     */
    public <T> T execute(RetryCallback<T> callback) throws RetryExhaustedException {

        RetryContext ctx = new RetryContext();
        Exception lastException = null;

        while (true) {
            ctx.recordAttemptStart();
            notifyAttempt(ctx);

            log.info("▶ Attempt {}/{} — invoking Restaurant Service",
                     ctx.getAttemptCount(), policy.getMaxAttempts());

            try {
                T result = callback.doWithRetry();

                ctx.recordSuccess();
                notifySuccess(ctx);

                log.info("✓ Attempt {} succeeded after {}ms total",
                         ctx.getAttemptCount(), ctx.getElapsed().toMillis());
                return result;

            } catch (Exception ex) {
                lastException = ex;

                if (policy.shouldRetry(ctx)) {
                    // ── More attempts remaining ──────────────────────────
                    long delay = policy.computeDelay(ctx.getAttemptCount() + 1);
                    ctx.recordFailure(ex, delay);
                    notifyFailure(ctx, ex, delay);

                    log.warn("✗ Attempt {}/{} failed: {} | Retrying in {}ms…",
                             ctx.getAttemptCount(), policy.getMaxAttempts(),
                             ex.getMessage(), delay);

                    sleep(delay);

                } else {
                    // ── All attempts exhausted ───────────────────────────
                    ctx.recordFailure(ex, 0);
                    notifyExhausted(ctx, ex);

                    log.error("✗ All {} attempts exhausted. Last error: {}",
                              policy.getMaxAttempts(), ex.getMessage());

                    throw new RetryExhaustedException(
                        "Menu retrieval failed after " + ctx.getAttemptCount()
                        + " attempts. Last error: " + ex.getMessage(),
                        ex,
                        ctx
                    );
                }
            }
        }
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void sleep(long millis) {
        if (millis <= 0) return;
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            log.warn("Retry sleep interrupted");
        }
    }

    private void notifyAttempt(RetryContext ctx) {
        listeners.forEach(l -> l.onAttempt(ctx));
    }

    private void notifyFailure(RetryContext ctx, Exception ex, long delayMs) {
        listeners.forEach(l -> l.onFailure(ctx, ex, delayMs));
    }

    private void notifySuccess(RetryContext ctx) {
        listeners.forEach(l -> l.onSuccess(ctx));
    }

    private void notifyExhausted(RetryContext ctx, Exception ex) {
        listeners.forEach(l -> l.onExhausted(ctx, ex));
    }

    // ── Exception type ────────────────────────────────────────────────────────

    /**
     * Thrown when the retry policy has been exhausted without a successful result.
     */
    public static class RetryExhaustedException extends Exception {

        private final RetryContext retryContext;

        public RetryExhaustedException(String message, Throwable cause, RetryContext ctx) {
            super(message, cause);
            this.retryContext = ctx;
        }

        public RetryContext getRetryContext() { return retryContext; }
    }
}
