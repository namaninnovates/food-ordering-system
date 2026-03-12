package com.lab.ordering.service;

import com.lab.ordering.client.RestaurantServiceClient;
import com.lab.ordering.dto.MenuItemDto;
import com.lab.ordering.retry.RetryContext;
import com.lab.ordering.retry.RetryTemplate;
import com.lab.ordering.retry.RetryTemplate.RetryExhaustedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * FoodOrderingService
 *
 * <p>The primary business-logic layer of the Food Ordering Service.
 *
 * <p>It delegates to {@link RestaurantServiceClient} to fetch the menu
 * and wraps every call in the injected {@link RetryTemplate}, implementing
 * the <b>Retry Pattern</b>:
 *
 * <pre>
 *  ┌──────────────────────┐      HTTP GET /api/menu      ┌──────────────────────┐
 *  │  FoodOrderingService │ ──────────────────────────► │  RestaurantService   │
 *  │                      │                              │  (port 8081)         │
 *  │   RetryTemplate      │ ◄──── 503 / timeout ──────  │  failure-rate = 60%  │
 *  │   (exponential       │                              │                      │
 *  │    backoff + jitter) │ ──── retry after delay ───► │                      │
 *  │                      │ ◄──── 200 OK ─────────────  │                      │
 *  └──────────────────────┘                              └──────────────────────┘
 * </pre>
 */
@Service
public class FoodOrderingService {

    private static final Logger log = LoggerFactory.getLogger(FoodOrderingService.class);

    private final RestaurantServiceClient restaurantClient;
    private final RetryTemplate           retryTemplate;

    public FoodOrderingService(RestaurantServiceClient restaurantClient, RetryTemplate retryTemplate) {
        this.restaurantClient = restaurantClient;
        this.retryTemplate = retryTemplate;
    }

    // ────────────────────────────────────────────────────────────────────────

    /**
     * Retrieves the menu from the Restaurant Service, retrying on failure.
     *
     * @return {@link MenuResult} containing items on success, or an error
     *         description with retry history on exhaustion
     */
    public MenuResult getMenu() {
        log.info("=== Menu retrieval started ===");

        try {
            List<MenuItemDto> items = retryTemplate.execute(
                restaurantClient::fetchMenu   // RetryCallback lambda
            );

            log.info("=== Menu retrieval complete — {} items ===", items.size());
            return MenuResult.success(items);

        } catch (RetryExhaustedException ex) {
            RetryContext ctx = ex.getRetryContext();
            log.error("=== Menu retrieval FAILED after {} attempts ({} ms) ===",
                      ctx.getAttemptCount(), ctx.getElapsed().toMillis());
            return MenuResult.failure(ex.getMessage(), ctx);
        }
    }

    // ── Result type ───────────────────────────────────────────────────────────

    /**
     * Sealed result wrapper — carries either a successful menu list or
     * details about the retry failure, avoiding exception propagation
     * into the HTTP controller layer.
     */
    public sealed interface MenuResult
            permits MenuResult.Success, MenuResult.Failure {

        boolean isSuccess();

        // ── Factory methods ────────────────────────────────────────────────

        static MenuResult success(List<MenuItemDto> items) {
            return new Success(items);
        }

        static MenuResult failure(String reason, RetryContext ctx) {
            return new Failure(reason, ctx);
        }

        // ── Concrete types ─────────────────────────────────────────────────

        record Success(List<MenuItemDto> items) implements MenuResult {
            @Override public boolean isSuccess() { return true; }
        }

        record Failure(String reason, RetryContext retryContext) implements MenuResult {
            @Override public boolean isSuccess() { return false; }
        }
    }
}
