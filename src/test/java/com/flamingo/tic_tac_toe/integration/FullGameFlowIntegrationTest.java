package com.flamingo.tic_tac_toe.integration;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.session.dto.SessionResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full end-to-end integration test.
 *
 * Uses DEFINED_PORT=8099 so the {@link com.flamingo.tic_tac_toe.session.client.GameEngineClient}
 * RestClient (configured via {@code game-engine.base-url}) can reach the running server
 * via HTTP loopback – exactly as it would in production.
 *
 * Flow tested:
 *   1. POST /api/session/sessions        – create session + engine game
 *   2. GET  /api/engine/games/{id}       – engine returns empty board
 *   3. POST /api/session/sessions/{id}/simulate – kick off automated game
 *   4. Poll GET /api/session/sessions/{id} until COMPLETED or timeout
 *   5. Assert final board, winner, move count
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = {
                "server.port=8099",
                "game-engine.base-url=http://localhost:8099",
                "simulation.move-delay-ms=50",   // fast for tests
                "simulation.strategy=random"
        }
)
@TestPropertySource(properties = "spring.threads.virtual.enabled=true")
@DisplayName("Full Game Flow – integration")
@AutoConfigureTestRestTemplate
class FullGameFlowIntegrationTest {

    @Autowired
    TestRestTemplate rest;

    // ── Create session ────────────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/session/sessions → 201 with sessionId")
    void createSession_returns201() {
        ResponseEntity<SessionResponse> resp =
                rest.postForEntity("/api/session/sessions", null, SessionResponse.class);

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().sessionId()).isNotBlank();
        assertThat(resp.getBody().status()).isEqualTo("CREATED");
    }

    // ── Engine endpoints ──────────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/engine/games/{id} on created session → empty board")
    void engineReturnsEmptyBoard() {
        SessionResponse session = createSession();

        GameResponse game = rest.getForObject(
                "/api/engine/games/{id}", GameResponse.class, session.gameId());

        assertThat(game).isNotNull();
        assertThat(game.status()).isEqualTo("IN_PROGRESS");
        assertThat(game.board()).hasSize(9).containsOnlyNulls();
    }

    // ── Full simulation ───────────────────────────────────────────────────────

    @Test
    @DisplayName("Simulate full game → session COMPLETED, board fully played")
    void simulateFullGame() throws InterruptedException {
        SessionResponse session = createSession();

        // Trigger simulation (202 Accepted – runs async in virtual thread)
        ResponseEntity<SessionResponse> simResp = rest.postForEntity(
                "/api/session/sessions/{id}/simulate", null, SessionResponse.class, session.sessionId());
        assertThat(simResp.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);

        // Poll until completed (max 10 seconds for a random game)
        SessionResponse finalState = pollUntilCompleted(session.sessionId(), Duration.ofSeconds(10));

        assertThat(finalState.status()).isEqualTo("COMPLETED");
        assertThat(finalState.winner()).isNotNull(); // "X", "O", or "DRAW"
        assertThat(finalState.moveHistory()).isNotEmpty();
        assertThat(finalState.moveHistory().size()).isBetween(5, 9); // min 5 for win
    }

    @Test
    @DisplayName("Second simulate call → 409 Conflict")
    void simulateTwice_conflict() throws InterruptedException {
        SessionResponse session = createSession();

        rest.postForEntity("/api/session/sessions/{id}/simulate",
                null, SessionResponse.class, session.sessionId());

        ResponseEntity<String> second = rest.postForEntity(
                "/api/session/sessions/{id}/simulate",
                null, String.class, session.sessionId());

        assertThat(second.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        pollUntilCompleted(session.sessionId(), Duration.ofSeconds(10));
    }

    @Test
    @DisplayName("GET unknown session → 404")
    void unknownSession_404() {
        ResponseEntity<String> resp = rest.getForEntity(
                "/api/session/sessions/no-such-id", String.class);
        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private SessionResponse createSession() {
        ResponseEntity<SessionResponse> resp =
                rest.postForEntity("/api/session/sessions", null, SessionResponse.class);
        assertThat(resp.getBody()).isNotNull();
        return resp.getBody();
    }

    private SessionResponse pollUntilCompleted(String sessionId, Duration timeout)
            throws InterruptedException {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            SessionResponse state = rest.getForObject(
                    "/api/session/sessions/{id}", SessionResponse.class, sessionId);
            if (state != null && "COMPLETED".equals(state.status())) return state;
            Thread.sleep(200);
        }
        throw new AssertionError("Simulation did not complete within " + timeout);
    }
}

