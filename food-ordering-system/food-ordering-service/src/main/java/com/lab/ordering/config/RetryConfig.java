package com.lab.ordering.config;

import com.lab.ordering.retry.LoggingRetryListener;
import com.lab.ordering.retry.RetryPolicy;
import com.lab.ordering.retry.RetryPolicy.JitterStrategy;
import com.lab.ordering.retry.RetryTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * RetryConfig
 *
 * <p>Spring {@code @Configuration} that constructs and wires all retry
 * infrastructure beans.  Keeping bean wiring separate from business logic
 * makes both easier to test and reason about.
 *
 * <p>All values are driven from {@code application.properties} and can be
 * overridden via environment variables, making this suitable for
 * deployment in cloud environments (Kubernetes ConfigMaps, AWS Parameter
 * Store, etc.).
 */
@Configuration
public class RetryConfig {

    // ── RetryPolicy bean ──────────────────────────────────────────────────────

    @Bean
    public RetryPolicy retryPolicy(
            @Value("${retry.max-attempts:5}")    int maxAttempts,
            @Value("${retry.base-delay-ms:800}") long baseDelayMs,
            @Value("${retry.multiplier:2.0}")    double multiplier,
            @Value("${retry.max-delay-ms:10000}") long maxDelayMs,
            @Value("${retry.jitter:FULL}")        String jitter) {

        return RetryPolicy.builder()
            .maxAttempts(maxAttempts)
            .baseDelayMs(baseDelayMs)
            .multiplier(multiplier)
            .maxDelayMs(maxDelayMs)
            .jitter(JitterStrategy.valueOf(jitter.toUpperCase()))
            .build();
    }

    // ── RetryTemplate bean ────────────────────────────────────────────────────

    @Bean
    public RetryTemplate retryTemplate(RetryPolicy retryPolicy) {
        return new RetryTemplate(retryPolicy)
            .addListener(new LoggingRetryListener());
    }

    // ── RestTemplate bean (HTTP client) ───────────────────────────────────────

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
