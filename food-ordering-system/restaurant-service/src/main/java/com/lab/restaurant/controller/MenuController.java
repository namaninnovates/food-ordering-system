package com.lab.restaurant.controller;

import com.lab.restaurant.model.MenuItem;
import com.lab.restaurant.service.MenuService;
import com.lab.restaurant.service.MenuService.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * MenuController
 *
 * <p>Exposes the restaurant's menu over HTTP.  Returns 503 on simulated
 * failures so the Food Ordering Service's retry engine can detect and
 * retry the request appropriately.
 *
 * <p>Endpoints:
 * <pre>
 *   GET  /api/menu                       — fetch menu (may return 503)
 *   GET  /api/stats                      — request statistics
 *   POST /api/admin/failure-rate?rate=N  — set failure rate at runtime
 * </pre>
 */
@RestController
@RequestMapping("/api")
public class MenuController {

    private static final Logger log = LoggerFactory.getLogger(MenuController.class);

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    // ── Menu endpoint ────────────────────────────────────────────────────────

    /**
     * Returns all menu items.
     * Responds with 503 Service Unavailable when a simulated failure is triggered,
     * providing a realistic retry scenario for the Food Ordering Service.
     */
    @GetMapping("/menu")
    public ResponseEntity<?> getMenu() {
        try {
            List<MenuItem> items = menuService.getMenu();
            return ResponseEntity.ok(Map.of(
                "status",    "OK",
                "timestamp", Instant.now().toString(),
                "itemCount", items.size(),
                "items",     items
            ));
        } catch (ServiceUnavailableException ex) {
            log.warn("Returning 503 to caller — {}", ex.getMessage());
            return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of(
                    "status",    "SERVICE_UNAVAILABLE",
                    "timestamp", Instant.now().toString(),
                    "message",   ex.getMessage()
                ));
        }
    }

    // ── Admin / observability endpoints ──────────────────────────────────────

    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        return ResponseEntity.ok(menuService.getStats());
    }

    /**
     * Adjust the simulated failure rate at runtime without restarting the service.
     * Example: POST /api/admin/failure-rate?rate=80
     */
    @PostMapping("/admin/failure-rate")
    public ResponseEntity<?> setFailureRate(@RequestParam int rate) {
        menuService.setFailureRate(rate);
        return ResponseEntity.ok(Map.of(
            "message",     "Failure rate updated",
            "failureRate", rate
        ));
    }
}
