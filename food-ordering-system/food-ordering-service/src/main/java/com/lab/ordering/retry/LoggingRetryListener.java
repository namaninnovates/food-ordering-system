package com.lab.ordering.retry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * LoggingRetryListener
 *
 * <p>Writes structured log lines for every retry lifecycle event.
 * Registered automatically as a bean and wired into the {@link RetryTemplate}
 * by {@link com.lab.ordering.config.RetryConfig}.
 */
public class LoggingRetryListener implements RetryListener {

    private static final Logger log = LoggerFactory.getLogger(LoggingRetryListener.class);

    @Override
    public void onAttempt(RetryContext ctx) {
        log.info("[RETRY] ▶ Starting attempt {} | elapsed={}ms",
                 ctx.getAttemptCount(), ctx.getElapsed().toMillis());
    }

    @Override
    public void onFailure(RetryContext ctx, Exception exception, long delayMs) {
        log.warn("[RETRY] ✗ Attempt {} failed — {} | next delay={}ms",
                 ctx.getAttemptCount(), exception.getMessage(), delayMs);
    }

    @Override
    public void onSuccess(RetryContext ctx) {
        log.info("[RETRY] ✓ Success on attempt {} | totalElapsed={}ms | failures={}",
                 ctx.getAttemptCount(), ctx.getElapsed().toMillis(), ctx.getFailureCount());
    }

    @Override
    public void onExhausted(RetryContext ctx, Exception exception) {
        log.error("[RETRY] ✗ EXHAUSTED after {} attempts ({}ms) — {}",
                  ctx.getAttemptCount(), ctx.getElapsed().toMillis(), exception.getMessage());
    }
}
