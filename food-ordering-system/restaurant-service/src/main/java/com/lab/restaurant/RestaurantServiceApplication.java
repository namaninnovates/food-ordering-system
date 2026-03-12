package com.lab.restaurant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Restaurant Service — Microservice Entry Point
 *
 * <p>Runs on port 8081 and exposes:
 * <ul>
 *   <li>GET  /api/menu          — returns full menu (may fail based on failure.rate)</li>
 *   <li>POST /api/admin/failure-rate?rate=X  — adjust failure rate at runtime</li>
 *   <li>GET  /actuator/health   — liveness probe</li>
 * </ul>
 */
@SpringBootApplication
public class RestaurantServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RestaurantServiceApplication.class, args);
    }
}
