package com.lab.ordering.retry;

/**
 * RetryListener
 *
 * <p>Lifecycle callbacks that fire around each retry attempt.
 * Implement this interface to add cross-cutting concerns such as
 * metrics, structured logging, or circuit-breaker integration
 * without modifying the {@link RetryTemplate}.
 */
public interface RetryListener {

    /**
     * Called immediately before each attempt (including the first).
     *
     * @param context current retry state
     */
    default void onAttempt(RetryContext context) {}

    /**
     * Called when an attempt throws an exception and the policy
     * allows further retries.
     *
     * @param context   current retry state
     * @param exception the exception from the failed attempt
     * @param delayMs   milliseconds the engine will sleep before the next attempt
     */
    default void onFailure(RetryContext context, Exception exception, long delayMs) {}

    /**
     * Called when an attempt succeeds.
     *
     * @param context current retry state (attemptCount = winning attempt number)
     */
    default void onSuccess(RetryContext context) {}

    /**
     * Called when all attempts have been exhausted.
     *
     * @param context   final retry state
     * @param exception the last exception thrown
     */
    default void onExhausted(RetryContext context, Exception exception) {}
}
