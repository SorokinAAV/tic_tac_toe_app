package com.flamingo.tic_tac_toe.session.service;

import com.flamingo.tic_tac_toe.session.domain.GameSession;
import com.flamingo.tic_tac_toe.session.dto.SessionResponse;

/**
 * Game Session Service contract.
 * Manages session lifecycle and delegates move automation to the engine.
 */
public interface GameSessionService {

    /**
     * Creates a new session (and a corresponding game on the engine).
     *
     * @return the newly created session
     */
    SessionResponse createSession();

    /**
     * Triggers automated game simulation for the given session.
     * Returns immediately (202 Accepted); simulation runs on a virtual thread.
     * Callers should subscribe to SSE for progress.
     *
     * @param sessionId target session
     * @return current (pre-simulation) session state
     */
    SessionResponse startSimulation(String sessionId);

    /**
     * Retrieves current session state combined with the latest engine board.
     *
     * @param sessionId target session
     * @throws com.flamingo.tic_tac_toe.session.exception.SessionNotFoundException if unknown
     */
    SessionResponse getSession(String sessionId);
}

