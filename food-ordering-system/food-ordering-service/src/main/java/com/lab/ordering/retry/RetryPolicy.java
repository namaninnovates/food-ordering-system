package com.lab.ordering.retry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Random;

/**
 * RetryPolicy
 *
 * <p>Encapsulates the rules governing retry behaviour:
 * <ul>
 *   <li><b>maxAttempts</b>  — total attempts including the first call (not just retries)</li>
 *   <li><b>baseDelayMs</b>  — starting delay in milliseconds</li>
 *   <li><b>multiplier</b>   — exponential growth factor (default 2.0 = pure doubling)</li>
 *   <li><b>maxDelayMs</b>   — upper cap to prevent runaway back-off</li>
 *   <li><b>jitter</b>       — FULL adds randomness; NONE uses deterministic delays</li>
 * </ul>
 *
 * <h3>Delay Formula</h3>
 * <pre>
 *   exponential = min(baseDelayMs × multiplier^(attempt-1), maxDelayMs)
 *
 *   FULL jitter : delay = random(0, exponential)   // avoids thundering herd
 *   NONE        : delay = exponential              // deterministic
 * </pre>
 *
 * <h3>Example with defaults</h3>
 * <pre>
 *   Attempt 1 — immediate (no delay before first try)
 *   Attempt 2 — delay ~  800ms ± jitter
 *   Attempt 3 — delay ~ 1600ms ± jitter
 *   Attempt 4 — delay ~ 3200ms ± jitter
 *   Attempt 5 — delay ~ 6400ms ± jitter  (capped at maxDelayMs)
 * </pre>
 */
public class RetryPolicy {

    private static final Logger log = LoggerFactory.getLogger(RetryPolicy.class);

    private final int maxAttempts;
    private final long baseDelayMs;
    private final double multiplier;
    private final long maxDelayMs;
    private final JitterStrategy jitter;

    private RetryPolicy(int maxAttempts, long baseDelayMs, double multiplier, long maxDelayMs, JitterStrategy jitter) {
        this.maxAttempts = maxAttempts;
        this.baseDelayMs = baseDelayMs;
        this.multiplier = multiplier;
        this.maxDelayMs = maxDelayMs;
        this.jitter = jitter;
    }

    public int getMaxAttempts() { return maxAttempts; }
    public long getBaseDelayMs() { return baseDelayMs; }
    public double getMultiplier() { return multiplier; }
    public long getMaxDelayMs() { return maxDelayMs; }
    public JitterStrategy getJitter() { return jitter; }

    @Override
    public String toString() {
        return "RetryPolicy(maxAttempts=" + maxAttempts + ", baseDelayMs=" + baseDelayMs +
               ", multiplier=" + multiplier + ", maxDelayMs=" + maxDelayMs + ", jitter=" + jitter + ")";
    }

    public static RetryPolicyBuilder builder() {
        return new RetryPolicyBuilder();
    }

    public static class RetryPolicyBuilder {
        private int maxAttempts = 5;
        private long baseDelayMs = 800L;
        private double multiplier = 2.0;
        private long maxDelayMs = 10_000L;
        private JitterStrategy jitter = JitterStrategy.FULL;

        public RetryPolicyBuilder maxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; return this; }
        public RetryPolicyBuilder baseDelayMs(long baseDelayMs) { this.baseDelayMs = baseDelayMs; return this; }
        public RetryPolicyBuilder multiplier(double multiplier) { this.multiplier = multiplier; return this; }
        public RetryPolicyBuilder maxDelayMs(long maxDelayMs) { this.maxDelayMs = maxDelayMs; return this; }
        public RetryPolicyBuilder jitter(JitterStrategy jitter) { this.jitter = jitter; return this; }

        public RetryPolicy build() {
            return new RetryPolicy(maxAttempts, baseDelayMs, multiplier, maxDelayMs, jitter);
        }
    }

    // ─────────────────────────────────────────────────────────────────────────

    private static final Random RANDOM = new Random();

    /**
     * Computes the delay in milliseconds before the given attempt number.
     *
     * @param attempt 1-based attempt number (attempt 1 = no delay; attempt 2+ gets backoff)
     * @return delay in milliseconds (0 for the very first attempt)
     */
    public long computeDelay(int attempt) {
        if (attempt <= 1) return 0L; // first attempt — no waiting

        // Exponent applies to the retry index (attempt-1)
        int retryIndex = attempt - 1;
        double exponential = baseDelayMs * Math.pow(multiplier, retryIndex - 1);
        long capped = Math.min((long) exponential, maxDelayMs);

        long delay = switch (jitter) {
            case FULL -> (long) (RANDOM.nextDouble() * capped);
            case EQUAL -> capped / 2 + (long) (RANDOM.nextDouble() * (capped / 2));
            case NONE  -> capped;
        };

        log.debug("Delay for attempt {}: {}ms (exponential={}ms, strategy={})",
                  attempt, delay, capped, jitter);
        return delay;
    }

    /** Whether another attempt should be made given the current context */
    public boolean shouldRetry(RetryContext ctx) {
        return ctx.getAttemptCount() < maxAttempts;
    }

    // ── Jitter strategies ────────────────────────────────────────────────────

    public enum JitterStrategy {
        /**
         * Full jitter: delay = random(0, exponential).
         * Best choice for distributed systems — smooths retry storms.
         */
        FULL,

        /**
         * Equal jitter: delay = exponential/2 + random(0, exponential/2).
         * Guarantees a minimum wait while still spreading retries.
         */
        EQUAL,

        /**
         * No jitter: delay = exponential exactly.
         * Useful for testing because delays are predictable.
         */
        NONE
    }
}
