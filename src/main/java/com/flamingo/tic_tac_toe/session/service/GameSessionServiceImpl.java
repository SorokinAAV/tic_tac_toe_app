package com.flamingo.tic_tac_toe.session.service;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.engine.dto.MoveRequest;
import com.flamingo.tic_tac_toe.session.client.GameEngineClient;
import com.flamingo.tic_tac_toe.session.domain.GameSession;
import com.flamingo.tic_tac_toe.session.domain.MoveRecord;
import com.flamingo.tic_tac_toe.session.domain.SessionStatus;
import com.flamingo.tic_tac_toe.session.dto.SessionResponse;
import com.flamingo.tic_tac_toe.session.exception.SessionNotFoundException;
import com.flamingo.tic_tac_toe.session.repository.SessionRepository;
import com.flamingo.tic_tac_toe.sse.GameEvent;
import com.flamingo.tic_tac_toe.sse.SseService;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Default {@link GameSessionService} implementation.
 *
 * <p><b>Concurrency model</b>
 * <ol>
 *   <li>Session state changes are guarded by a per-session {@link java.util.concurrent.locks.ReentrantLock}.
 *   <li>The simulation loop runs on a <em>virtual thread</em> (Java 21+) so that
 *       the simulated HTTP calls to the engine never block a platform thread.
 *   <li>SSE events are published from the virtual thread; {@link SseService}
 *       handles thread-safe emitter dispatch.
 * </ol>
 */
@Service
public class GameSessionServiceImpl implements GameSessionService {

    private static final Logger log = LoggerFactory.getLogger(GameSessionServiceImpl.class);

    private final SessionRepository sessionRepository;
    private final GameEngineClient engineClient;
    private final SseService sseService;
    private final MoveStrategy moveStrategy;

    @Value("${simulation.move-delay-ms:500}")
    private long moveDelayMs;

    public GameSessionServiceImpl(
            SessionRepository sessionRepository,
            GameEngineClient engineClient,
            SseService sseService,
            MoveStrategy moveStrategy) {
        this.sessionRepository = sessionRepository;
        this.engineClient      = engineClient;
        this.sseService        = sseService;
        this.moveStrategy      = moveStrategy;
    }

    // ── Session lifecycle ─────────────────────────────────────────────────────

    @Override
    public SessionResponse createSession() {
        String id = UUID.randomUUID().toString();
        GameSession session = new GameSession(id);

        // Initialise the corresponding game on the engine (same ID)
        engineClient.createGame(id);

        sessionRepository.save(session);
        log.info("Session created: {}", id);
        return SessionResponse.from(session);
    }

    @Override
    public SessionResponse startSimulation(String sessionId) {
        GameSession session = requireSession(sessionId);

        session.lock();
        try {
            if (session.getStatus() == SessionStatus.RUNNING) {
                throw new IllegalStateException("Simulation already running for session: " + sessionId);
            }
            if (session.getStatus() == SessionStatus.COMPLETED) {
                throw new IllegalStateException("Simulation already completed for session: " + sessionId);
            }
            session.setStatus(SessionStatus.RUNNING);
        } finally {
            session.unlock();
        }

        // Launch simulation on a virtual thread – returns immediately (202 Accepted)
        Thread.ofVirtual()
                .name("sim-" + sessionId)
                .start(() -> runSimulation(session));

        log.info("Simulation started for session: {}", sessionId);
        return SessionResponse.from(session);
    }

    @Override
    public SessionResponse getSession(String sessionId) {
        GameSession session = requireSession(sessionId);
        GameResponse game   = engineClient.getGame(session.getGameId());
        return SessionResponse.from(session, game);
    }

    // ── Simulation loop ───────────────────────────────────────────────────────

    /**
     * Runs inside a virtual thread: alternates moves until the game concludes,
     * publishing an SSE event after every move.
     */
    private void runSimulation(GameSession session) {
        String gameId = session.getGameId();
        try {
            while (true) {
                // Fetch current board to determine whose turn it is
                GameResponse state = engineClient.getGame(gameId);

                if (!"IN_PROGRESS".equals(state.status())) {
                    finalise(session, state);
                    break;
                }

                String player = state.currentPlayer();
                String[] board = state.board().toArray(new String[0]);

                // Select best move using configured strategy
                int position = moveStrategy.selectMove(board, player);

                // Submit move to the engine via HTTP
                GameResponse result = engineClient.makeMove(
                        gameId,
                        new MoveRequest(player, position / 3, position % 3));

                // Record the move
                session.addMove(MoveRecord.of(player, position));

                // Push SSE event to all subscribed UI clients
                sseService.sendMoveEvent(gameId, GameEvent.move(result, player, position));

                if (!"IN_PROGRESS".equals(result.status())) {
                    finalise(session, result);
                    break;
                }

                // Paced delay so the UI can visualise each move
                //noinspection BusyWait
                Thread.sleep(moveDelayMs);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Simulation interrupted for session {}", session.getSessionId());
            markError(session, "Simulation interrupted");
        } catch (Exception e) {
            log.error("Simulation failed for session {}", session.getSessionId(), e);
            markError(session, e.getMessage());
        }
    }

    private void finalise(GameSession session, GameResponse finalState) {
        session.lock();
        try {
            session.setStatus(SessionStatus.COMPLETED);
            if ("DRAW".equals(finalState.status())) {
                session.setWinner("DRAW");
            } else {
                session.setWinner(finalState.winner());
            }
        } finally {
            session.unlock();
        }
        sseService.sendCompleteEvent(session.getGameId(),
                GameEvent.complete(finalState));
        log.info("Simulation completed for session {} – winner: {}", session.getSessionId(), session.getWinner());
    }

    private void markError(GameSession session, String message) {
        session.lock();
        try {
            session.setStatus(SessionStatus.ERROR);
            session.setErrorMessage(message);
        } finally {
            session.unlock();
        }
        sseService.sendErrorEvent(session.getGameId(), message);
    }

    private GameSession requireSession(String sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));
    }
}

