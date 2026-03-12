package com.lab.restaurant.service;

import com.lab.restaurant.model.MenuItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * MenuService
 *
 * <p>Holds the in-memory menu catalogue and controls simulated transient failures.
 * The failure rate is configurable via {@code restaurant.failure-rate} in
 * {@code application.properties} and can be changed at runtime via the admin endpoint.
 *
 * <p><b>Why simulate failures?</b> — A key goal of this lab is to observe the
 * retry pattern triggering.  Setting the failure rate to 60-80% guarantees that
 * the Food Ordering Service will need multiple attempts before succeeding.
 */
@Service
public class MenuService {

    private static final Logger log = LoggerFactory.getLogger(MenuService.class);

    /** Percentage (0–100) of requests that will intentionally fail */
    private volatile int failureRate;

    private final Random random = new Random();

    /** Total requests received since startup — for logging */
    private final AtomicInteger totalRequests  = new AtomicInteger(0);
    private final AtomicInteger totalFailures  = new AtomicInteger(0);
    private final AtomicInteger totalSuccesses = new AtomicInteger(0);

    // ─── Static menu catalogue ──────────────────────────────────────────────

    private static final List<MenuItem> MENU = List.of(
        MenuItem.builder().id(1L).category("Starters").name("Vada Pav")
            .description("Mumbai's iconic street food - spiced potato fritter in a soft bun with chutneys")
            .price(80.00).dietaryTag("VEG").build(),

        MenuItem.builder().id(2L).category("Starters").name("Samosa")
            .description("Crispy pastry triangles stuffed with spiced potatoes and peas")
            .price(120.00).dietaryTag("POPULAR").build(),

        MenuItem.builder().id(3L).category("Starters").name("Paneer Tikka")
            .description("Marinated paneer cubes grilled to perfection with onions and capsicum")
            .price(250.00).dietaryTag("VEG").build(),

        MenuItem.builder().id(4L).category("Mains").name("Paneer Butter Masala")
            .description("Soft paneer cubes in a rich, creamy tomato-based gravy")
            .price(350.00).dietaryTag("VEG").build(),

        MenuItem.builder().id(5L).category("Mains").name("Chicken Biryani")
            .description("Fragrant basmati rice cooked with succulent chicken and aromatic spices")
            .price(450.00).dietaryTag("POPULAR").build(),

        MenuItem.builder().id(6L).category("Mains").name("Masala Dosa")
            .description("Crispy rice crepe stuffed with potato masala, served with sambar and chutney")
            .price(180.00).dietaryTag("VEG").build(),

        MenuItem.builder().id(7L).category("Mains").name("Kotu Parotta")
            .description("Shredded parotta tossed with eggs, vegetables, and spicy salna")
            .price(220.00).dietaryTag("SPICY").build(),

        MenuItem.builder().id(8L).category("Mains").name("Butter Chicken")
            .description("Classic tandoori chicken in a silky, buttery tomato sauce")
            .price(420.00).dietaryTag("POPULAR").build(),

        MenuItem.builder().id(9L).category("Desserts").name("Gulab Jamun")
            .description("Deep-fried milk dumplings soaked in cardamom-infused sugar syrup")
            .price(150.00).dietaryTag("VEG").build(),

        MenuItem.builder().id(10L).category("Desserts").name("Rasmalai")
            .description("Soft cottage cheese discs in thickened, saffron-flavored milk")
            .price(180.00).dietaryTag("VEG").build(),

        MenuItem.builder().id(11L).category("Drinks").name("Masala Chai")
            .description("Traditional Indian tea brewed with ginger, cardamom, and milk")
            .price(60.00).dietaryTag(null).build(),

        MenuItem.builder().id(12L).category("Drinks").name("Mango Lassi")
            .description("Creamy yogurt-based drink blended with sweet Alphonso mangoes")
            .price(140.00).dietaryTag("VEG").build()
    );

    // ────────────────────────────────────────────────────────────────────────

    public MenuService(@Value("${restaurant.failure-rate:60}") int failureRate) {
        this.failureRate = failureRate;
        log.info("MenuService initialised — failure rate: {}%", failureRate);
    }

    /**
     * Returns the menu, throwing a {@link ServiceUnavailableException} on
     * simulated failures so the caller (Food Ordering Service) must retry.
     */
    public List<MenuItem> getMenu() {
        int req = totalRequests.incrementAndGet();
        log.info("Menu request #{} received", req);

        if (shouldFail()) {
            int failCount = totalFailures.incrementAndGet();
            log.warn("Simulated failure on request #{} (total failures: {})", req, failCount);
            throw new ServiceUnavailableException(
                "Restaurant Service is temporarily unavailable (simulated failure #" + failCount + ")");
        }

        int successCount = totalSuccesses.incrementAndGet();
        log.info("Returning {} menu items (success #{})", MENU.size(), successCount);
        return MENU;
    }

    /** Returns runtime stats for the admin endpoint */
    public Stats getStats() {
        return new Stats(failureRate, totalRequests.get(),
                         totalFailures.get(), totalSuccesses.get());
    }

    /** Change failure rate at runtime (0–100) */
    public void setFailureRate(int rate) {
        if (rate < 0 || rate > 100) throw new IllegalArgumentException("Rate must be 0–100");
        log.info("Failure rate changed from {}% to {}%", this.failureRate, rate);
        this.failureRate = rate;
    }

    // ────────────────────────────────────────────────────────────────────────

    private boolean shouldFail() {
        return failureRate > 0 && random.nextInt(100) < failureRate;
    }

    // ── Inner types ──────────────────────────────────────────────────────────

    public static class ServiceUnavailableException extends RuntimeException {
        public ServiceUnavailableException(String msg) { super(msg); }
    }

    public record Stats(int failureRate, int totalRequests,
                        int totalFailures, int totalSuccesses) {}
}
