package com.flamingo.tic_tac_toe.session.client;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.engine.dto.MoveRequest;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * HTTP client facade for the Game Engine Service REST API.
 *
 * <p>Uses Spring 6.1+ {@link RestClient} (synchronous, blocking).
 * Because simulation runs on virtual threads, blocking here is fine – no
 * platform thread is wasted while waiting for the loopback response.
 *
 * <p>In a truly distributed deployment, change {@code game-engine.base-url}
 * to the engine service's host without touching this class.
 */
@Component
@AllArgsConstructor
public class GameEngineClient {

    private static final Logger log = LoggerFactory.getLogger(GameEngineClient.class);

    private final RestClient restClient;

    /**
     * Creates a new game on the engine service.
     *
     * @param gameId caller-chosen unique identifier
     * @return initial game state
     */
    public GameResponse createGame(String gameId) {
        log.debug("Creating game {} on engine", gameId);
        return restClient.post()
                .uri("/api/engine/games/{id}", gameId)
                .retrieve()
                .body(GameResponse.class);
    }

    /**
     * Submits a move on behalf of a player.
     *
     * @throws EngineClientException wraps 4xx/5xx from the engine
     */
    public GameResponse makeMove(String gameId, MoveRequest request) {
        log.debug("Making move for game {}: player={} pos=({},{})",
                gameId, request.player(), request.row(), request.col());
        try {
            return restClient.post()
                    .uri("/api/engine/games/{id}/move", gameId)
                    .body(request)
                    .retrieve()
                    .body(GameResponse.class);
        } catch (RestClientResponseException ex) {
            throw new EngineClientException(
                    "Engine rejected move for game %s: HTTP %d – %s"
                            .formatted(gameId, ex.getStatusCode().value(), ex.getResponseBodyAsString()),
                    ex);
        }
    }

    /**
     * Retrieves the current game state.
     *
     * @throws EngineClientException if the engine returns a non-2xx response
     */
    public GameResponse getGame(String gameId) {
        try {
            return restClient.get()
                    .uri("/api/engine/games/{id}", gameId)
                    .retrieve()
                    .body(GameResponse.class);
        } catch (RestClientResponseException ex) {
            throw new EngineClientException(
                    "Could not fetch game %s: HTTP %d".formatted(gameId, ex.getStatusCode().value()), ex);
        }
    }

    // ── Inner exception ───────────────────────────────────────────────────────

    public static class EngineClientException extends RuntimeException {
        public EngineClientException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

