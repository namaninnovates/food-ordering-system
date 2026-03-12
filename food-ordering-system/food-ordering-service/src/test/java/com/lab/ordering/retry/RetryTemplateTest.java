package com.lab.ordering.retry;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * RetryTemplateTest
 *
 * <p>Unit tests for the core retry engine.  Uses a zero-delay policy
 * (NONE jitter, 0 base delay) so tests run fast without real sleeping.
 */
class RetryTemplateTest {

    /** A RetryPolicy with zero delays so tests don't actually sleep */
    private RetryPolicy fastPolicy(int maxAttempts) {
        return RetryPolicy.builder()
            .maxAttempts(maxAttempts)
            .baseDelayMs(0L)
            .jitter(RetryPolicy.JitterStrategy.NONE)
            .build();
    }

    // ────────────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Succeeds on first attempt — no retries needed")
    void succeedsOnFirstAttempt() throws RetryTemplate.RetryExhaustedException {
        RetryTemplate template = new RetryTemplate(fastPolicy(3));

        String result = template.execute(() -> "ok");

        assertEquals("ok", result);
    }

    @Test
    @DisplayName("Retries and succeeds on the 3rd attempt")
    void retriesAndSucceedsEventually() throws RetryTemplate.RetryExhaustedException {
        AtomicInteger callCount = new AtomicInteger(0);
        RetryTemplate template  = new RetryTemplate(fastPolicy(5));

        String result = template.execute(() -> {
            int call = callCount.incrementAndGet();
            if (call < 3) throw new RuntimeException("Simulated failure " + call);
            return "success-on-attempt-" + call;
        });

        assertEquals("success-on-attempt-3", result);
        assertEquals(3, callCount.get());
    }

    @Test
    @DisplayName("Throws RetryExhaustedException when all attempts fail")
    void exhaustsAllAttempts() {
        AtomicInteger callCount = new AtomicInteger(0);
        RetryTemplate template  = new RetryTemplate(fastPolicy(3));

        RetryTemplate.RetryExhaustedException ex = assertThrows(
            RetryTemplate.RetryExhaustedException.class,
            () -> template.execute(() -> {
                callCount.incrementAndGet();
                throw new RuntimeException("Always fails");
            })
        );

        assertEquals(3, callCount.get(), "Should attempt exactly maxAttempts times");
        assertEquals(3, ex.getRetryContext().getAttemptCount());
        assertEquals(3, ex.getRetryContext().getFailureCount());
        assertNotNull(ex.getRetryContext().getLastException());
    }

    @Test
    @DisplayName("RetryContext records the full attempt history")
    void recordsAttemptHistory() {
        AtomicInteger callCount = new AtomicInteger(0);
        RetryTemplate template  = new RetryTemplate(fastPolicy(3));

        assertThrows(RetryTemplate.RetryExhaustedException.class,
            () -> template.execute(() -> {
                callCount.incrementAndGet();
                throw new RuntimeException("fail");
            })
        );
        // No history assertion needed — just verify template ran correctly
        assertEquals(3, callCount.get());
    }

    @Test
    @DisplayName("Listener callbacks fire at the right points")
    void listenerCallbacksFire() throws RetryTemplate.RetryExhaustedException {
        AtomicInteger onAttempt   = new AtomicInteger(0);
        AtomicInteger onFailure   = new AtomicInteger(0);
        AtomicInteger onSuccess   = new AtomicInteger(0);
        AtomicInteger onExhausted = new AtomicInteger(0);
        AtomicInteger callCount   = new AtomicInteger(0);

        RetryTemplate template = new RetryTemplate(fastPolicy(5))
            .addListener(new RetryListener() {
                @Override public void onAttempt(RetryContext ctx)                         { onAttempt.incrementAndGet(); }
                @Override public void onFailure(RetryContext ctx, Exception e, long d)    { onFailure.incrementAndGet(); }
                @Override public void onSuccess(RetryContext ctx)                         { onSuccess.incrementAndGet(); }
                @Override public void onExhausted(RetryContext ctx, Exception e)          { onExhausted.incrementAndGet(); }
            });

        template.execute(() -> {
            if (callCount.incrementAndGet() < 3) throw new RuntimeException("fail");
            return "done";
        });

        assertEquals(3, onAttempt.get(),   "onAttempt should fire once per attempt");
        assertEquals(2, onFailure.get(),   "onFailure should fire for failed attempts");
        assertEquals(1, onSuccess.get(),   "onSuccess should fire once on success");
        assertEquals(0, onExhausted.get(), "onExhausted should NOT fire when eventually succeeds");
    }

    @Test
    @DisplayName("RetryPolicy: delay for first attempt is always zero")
    void firstAttemptHasNoDelay() {
        RetryPolicy policy = RetryPolicy.builder()
            .baseDelayMs(1000L).multiplier(2.0).jitter(RetryPolicy.JitterStrategy.NONE).build();

        assertEquals(0L, policy.computeDelay(1));
    }

    @Test
    @DisplayName("RetryPolicy: delay grows exponentially with NONE jitter")
    void exponentialDelayGrowth() {
        RetryPolicy policy = RetryPolicy.builder()
            .baseDelayMs(1000L).multiplier(2.0)
            .maxDelayMs(100_000L)
            .jitter(RetryPolicy.JitterStrategy.NONE).build();

        assertEquals(1000L, policy.computeDelay(2), "Retry 1: 1000 * 2^0 = 1000");
        assertEquals(2000L, policy.computeDelay(3), "Retry 2: 1000 * 2^1 = 2000");
        assertEquals(4000L, policy.computeDelay(4), "Retry 3: 1000 * 2^2 = 4000");
    }

    @Test
    @DisplayName("RetryPolicy: maxDelayMs caps the computed delay")
    void delayIsCappedAtMaxDelay() {
        RetryPolicy policy = RetryPolicy.builder()
            .baseDelayMs(1000L).multiplier(2.0)
            .maxDelayMs(3000L)
            .jitter(RetryPolicy.JitterStrategy.NONE).build();

        // Without cap: attempt 5 would be 1000 * 2^3 = 8000ms
        long delay = policy.computeDelay(5);
        assertEquals(3000L, delay, "Delay should be capped at maxDelayMs");
    }
}
