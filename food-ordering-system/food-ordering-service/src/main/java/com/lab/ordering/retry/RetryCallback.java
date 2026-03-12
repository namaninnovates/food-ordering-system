package com.lab.ordering.retry;

/**
 * RetryCallback
 *
 * <p>A functional interface representing an operation that can be retried.
 * Implementations throw a {@link Exception} on failure; the {@link RetryTemplate}
 * catches it and decides whether to retry based on the configured policy.
 *
 * <p>Usage:
 * <pre>{@code
 *   RetryCallback<List<MenuItem>> callback = () -> client.fetchMenu();
 *   List<MenuItem> result = retryTemplate.execute(callback);
 * }</pre>
 *
 * @param <T> the return type of the operation
 */
@FunctionalInterface
public interface RetryCallback<T> {

    /**
     * Perform the operation.
     *
     * @return the result on success
     * @throws Exception on failure — the retry engine will catch this
     */
    T doWithRetry() throws Exception;
}
