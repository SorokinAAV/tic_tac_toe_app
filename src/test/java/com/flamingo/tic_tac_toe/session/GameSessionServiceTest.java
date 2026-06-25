package com.flamingo.tic_tac_toe.session;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.session.client.GameEngineClient;
import com.flamingo.tic_tac_toe.session.domain.SessionStatus;
import com.flamingo.tic_tac_toe.session.dto.SessionResponse;
import com.flamingo.tic_tac_toe.session.exception.SessionNotFoundException;
import com.flamingo.tic_tac_toe.session.repository.InMemorySessionRepository;
import com.flamingo.tic_tac_toe.session.service.GameSessionServiceImpl;
import com.flamingo.tic_tac_toe.session.service.RandomMoveStrategy;
import com.flamingo.tic_tac_toe.sse.SseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("GameSessionService – unit tests (engine client mocked)")
class GameSessionServiceTest {

    @Mock GameEngineClient engineClient;
    @Mock SseService sseService;

    private GameSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new GameSessionServiceImpl(
                new InMemorySessionRepository(),
                engineClient,
                sseService,
                new RandomMoveStrategy());
    }

    // ── createSession ─────────────────────────────────────────────────────────

    @Test
    void createSession_callsEngineCreate_returnsCreated() {
        when(engineClient.createGame(anyString())).thenReturn(emptyGame("id"));

        SessionResponse resp = service.createSession();

        assertThat(resp.status()).isEqualTo("CREATED");
        assertThat(resp.sessionId()).isNotNull();
        verify(engineClient).createGame(resp.sessionId());
    }

    // ── getSession ────────────────────────────────────────────────────────────

    @Test
    void getSession_unknownId_throwsNotFound() {
        assertThatThrownBy(() -> service.getSession("ghost"))
                .isInstanceOf(SessionNotFoundException.class);
    }

    @Test
    void getSession_existingId_returnsSession() {
        when(engineClient.createGame(anyString())).thenReturn(emptyGame("id"));
        when(engineClient.getGame(anyString())).thenReturn(emptyGame("id"));

        SessionResponse created = service.createSession();
        SessionResponse fetched = service.getSession(created.sessionId());

        assertThat(fetched.sessionId()).isEqualTo(created.sessionId());
    }

    // ── startSimulation ───────────────────────────────────────────────────────

    @Test
    void startSimulation_unknownSession_throwsNotFound() {
        assertThatThrownBy(() -> service.startSimulation("ghost"))
                .isInstanceOf(SessionNotFoundException.class);
    }

    @Test
    void startSimulation_returnsAccepted_statusRunning() {
        when(engineClient.createGame(anyString())).thenReturn(emptyGame("id"));

        // Engine keeps returning IN_PROGRESS for first call, then ends
        List<String> board = Collections.nCopies(9, null);
        GameResponse inProgress = new GameResponse("id", board, "X", "IN_PROGRESS", null, 0, 0);
        GameResponse won = new GameResponse("id", board, null, "X_WON", "X", 5, 5);

        when(engineClient.getGame(anyString()))
                .thenReturn(inProgress)
                .thenReturn(inProgress)
                .thenReturn(won);
        when(engineClient.makeMove(anyString(), any())).thenReturn(won);

        SessionResponse created = service.createSession();
        SessionResponse resp    = service.startSimulation(created.sessionId());

        // Immediately returns RUNNING (async simulation is background)
        assertThat(resp.status()).isEqualTo("RUNNING");
        verify(engineClient, timeout(1000).atLeastOnce()).getGame(anyString());
        verify(engineClient, timeout(1000)).makeMove(anyString(), any());
    }

    @Test
    void startSimulation_twice_throwsConflict() {
        when(engineClient.createGame(anyString())).thenReturn(emptyGame("id"));

        SessionResponse session = service.createSession();
        service.startSimulation(session.sessionId()); // starts background thread

        assertThatThrownBy(() -> service.startSimulation(session.sessionId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already running");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private GameResponse emptyGame(String id) {
        return new GameResponse(id, Collections.nCopies(9, null), "X", "IN_PROGRESS", null, 0, 0);
    }
}

