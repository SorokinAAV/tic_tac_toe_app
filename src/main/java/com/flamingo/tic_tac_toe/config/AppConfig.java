package com.flamingo.tic_tac_toe.config;

import com.flamingo.tic_tac_toe.session.service.MinimaxMoveStrategy;
import com.flamingo.tic_tac_toe.session.service.MoveStrategy;
import com.flamingo.tic_tac_toe.session.service.RandomMoveStrategy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * Application-level Spring bean configuration.
 *
 * <p><b>Virtual-thread Executor</b><br>
 * Configured via {@code spring.threads.virtual.enabled=true} in application.yaml,
 * which makes Spring Boot's embedded Tomcat use virtual threads for every request.
 * The simulation loop additionally spawns its own virtual thread via
 * {@code Thread.ofVirtual().start()} for fire-and-forget async execution.
 *
 * <p><b>RestClient</b><br>
 * A single {@link RestClient} bean pointed at the engine service base URL.
 * In production split this is would point at a different host/port or go through
 * an API gateway.
 */
@Configuration
public class AppConfig {

    /**
     * RestClient pre-configured for the Game Engine REST API.
     * Base URL is resolved from {@code game-engine.base-url} (defaults to localhost).
     */
    @Bean
    public RestClient gameEngineRestClient(
            @Value("${game-engine.base-url:http://localhost:8080}") String baseUrl) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * Selects the move strategy based on the {@code simulation.strategy} property.
     * Supported values: {@code random} (default) or {@code minimax}.
     */
    @Bean
    public MoveStrategy moveStrategy(
            @Value("${simulation.strategy:minimax}") String strategyName,
            MinimaxMoveStrategy minimax,
            RandomMoveStrategy random) {
        return switch (strategyName.toLowerCase()) {
            case "minimax" -> minimax;
            case "random"  -> random;
            default        -> throw new IllegalArgumentException(
                    "Unknown strategy '%s'; use 'minimax' or 'random'".formatted(strategyName));
        };
    }
}

