package com.lab.ordering.client;

import com.lab.ordering.dto.MenuItemDto;
import com.lab.ordering.dto.MenuResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * RestaurantServiceClient
 *
 * <p>HTTP client responsible for calling the Restaurant Service's
 * {@code GET /api/menu} endpoint.
 *
 * <p>This class is intentionally thin — it only handles the HTTP
 * mechanics.  Retry logic lives exclusively in {@link RetryTemplate};
 * mixing it here would violate the single-responsibility principle.
 *
 * <p>Throws a checked {@link MenuFetchException} on any failure so
 * that the retry engine can catch and re-invoke the call.
 */
@Component
public class RestaurantServiceClient {

    private static final Logger log = LoggerFactory.getLogger(RestaurantServiceClient.class);

    private final RestTemplate restTemplate;
    private final String       menuUrl;

    public RestaurantServiceClient(
            RestTemplate restTemplate,
            @Value("${restaurant.service.url:http://localhost:8081}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.menuUrl = baseUrl + "/api/menu";
        log.info("RestaurantServiceClient targeting: {}", this.menuUrl);
    }

    // ────────────────────────────────────────────────────────────────────────

    /**
     * Calls the Restaurant Service and returns menu items.
     *
     * @return list of menu items on success
     * @throws MenuFetchException on HTTP error or connectivity problem
     */
    public List<MenuItemDto> fetchMenu() throws MenuFetchException {
        log.debug("Calling Restaurant Service at {}", menuUrl);

        try {
            ResponseEntity<MenuResponse> response =
                restTemplate.getForEntity(menuUrl, MenuResponse.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                List<MenuItemDto> items = response.getBody().getItems();
                log.debug("Received {} items from Restaurant Service", items.size());
                return items;
            }

            throw new MenuFetchException(
                "Unexpected response: HTTP " + response.getStatusCode());

        } catch (HttpServerErrorException ex) {
            // 503, 500, etc. — transient failures suitable for retry
            throw new MenuFetchException(
                "Restaurant Service HTTP error: " + ex.getStatusCode()
                + " — " + ex.getResponseBodyAsString(), ex);

        } catch (ResourceAccessException ex) {
            // Connection refused / timeout
            throw new MenuFetchException(
                "Cannot reach Restaurant Service at " + menuUrl
                + " — " + ex.getMessage(), ex);
        }
    }

    // ── Exception type ────────────────────────────────────────────────────────

    /**
     * Checked exception representing any failure when fetching from the
     * Restaurant Service.  Extends {@link Exception} so it is compatible
     * with {@link com.lab.ordering.retry.RetryCallback}.
     */
    public static class MenuFetchException extends Exception {
        public MenuFetchException(String message)                  { super(message); }
        public MenuFetchException(String message, Throwable cause) { super(message, cause); }
    }
}
