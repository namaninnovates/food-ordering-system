package com.lab.ordering;

import com.lab.ordering.retry.RetryPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;

/**
 * FoodOrderingApplication — Microservice Entry Point
 *
 * <p>Runs on port 8080 and exposes:
 * <ul>
 *   <li>GET  /api/orders/menu         — fetch menu with retry</li>
 *   <li>GET  /api/orders/menu/status  — last fetch metadata</li>
 *   <li>GET  /                        — serves the frontend UI</li>
 *   <li>GET  /actuator/health         — liveness probe</li>
 * </ul>
 *
 * <p>Expects the Restaurant Service to be running on port 8081.
 * Configure {@code restaurant.service.url} in {@code application.properties}
 * to point to a different host/port if needed.
 */
@SpringBootApplication
public class FoodOrderingApplication {

    private static final Logger log = LoggerFactory.getLogger(FoodOrderingApplication.class);

    public static void main(String[] args) {
        ApplicationContext ctx = SpringApplication.run(FoodOrderingApplication.class, args);

        RetryPolicy policy = ctx.getBean(RetryPolicy.class);
        log.info("╔══════════════════════════════════════════════╗");
        log.info("║        Food Ordering Service started         ║");
        log.info("║  Frontend : http://localhost:8080            ║");
        log.info("║  API      : http://localhost:8080/api/orders ║");
        log.info("╠══════════════════════════════════════════════╣");
        log.info("║  Retry policy: {}", policy);
        log.info("╚══════════════════════════════════════════════╝");
    }
}
