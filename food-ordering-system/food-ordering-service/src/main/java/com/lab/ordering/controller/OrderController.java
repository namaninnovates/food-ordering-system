package com.lab.ordering.controller;

import com.lab.ordering.dto.MenuItemDto;
import com.lab.ordering.retry.RetryContext;
import com.lab.ordering.service.FoodOrderingService;
import com.lab.ordering.service.FoodOrderingService.MenuResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * OrderController
 *
 * <p>Exposes the Food Ordering Service's HTTP API.
 *
 * <pre>
 *   GET /api/orders/menu        — fetch menu (triggers retry pattern)
 *   GET /api/orders/menu/status — last fetch metadata (for the UI)
 * </pre>
 *
 * <p>Responds with:
 * <ul>
 *   <li><b>200 OK</b>              — menu fetched successfully</li>
 *   <li><b>503 Service Unavailable</b> — all retry attempts exhausted</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final FoodOrderingService foodOrderingService;

    public OrderController(FoodOrderingService foodOrderingService) {
        this.foodOrderingService = foodOrderingService;
    }

    // ── Last fetch metadata (shown in frontend) ───────────────────────────────
    private volatile FetchSummary lastFetchSummary = null;

    // ────────────────────────────────────────────────────────────────────────

    /**
     * Primary menu endpoint.  Calls the Restaurant Service with retry.
     * Returns the full menu on success, or a structured error body on exhaustion.
     */
    @GetMapping("/menu")
    public ResponseEntity<?> getMenu() {
        log.info("GET /api/orders/menu — triggering menu retrieval");

        MenuResult result = foodOrderingService.getMenu();

        if (result instanceof MenuResult.Success success) {
            List<MenuItemDto> items = success.items();
            lastFetchSummary = new FetchSummary(true, items.size(), null, null, Instant.now());

            return ResponseEntity.ok(Map.of(
                "status",    "OK",
                "timestamp", Instant.now().toString(),
                "itemCount", items.size(),
                "items",     items
            ));
        }

        // All retries exhausted — return 503 with retry history
        MenuResult.Failure failure = (MenuResult.Failure) result;
        RetryContext ctx = failure.retryContext();
        lastFetchSummary = new FetchSummary(false, 0, failure.reason(),
                                            ctx.getAttemptHistory(), Instant.now());

        return ResponseEntity
            .status(HttpStatus.SERVICE_UNAVAILABLE)
            .body(Map.of(
                "status",         "SERVICE_UNAVAILABLE",
                "timestamp",      Instant.now().toString(),
                "message",        "Restaurant Service is currently unavailable. Please try again later.",
                "reason",         failure.reason(),
                "totalAttempts",  ctx.getAttemptCount(),
                "totalElapsedMs", ctx.getElapsed().toMillis(),
                "attemptHistory", ctx.getAttemptHistory()
            ));
    }

    /**
     * Returns metadata about the most recent fetch attempt.
     * Used by the frontend to show retry diagnostics.
     */
    @GetMapping("/menu/status")
    public ResponseEntity<?> getLastFetchStatus() {
        if (lastFetchSummary == null) {
            return ResponseEntity.ok(Map.of("status", "NO_FETCH_YET"));
        }
        return ResponseEntity.ok(lastFetchSummary);
    }

    // ── Inner type ────────────────────────────────────────────────────────────

    record FetchSummary(
        boolean   success,
        int       itemCount,
        String    errorReason,
        Object    attemptHistory,
        Instant   timestamp
    ) {}
}
