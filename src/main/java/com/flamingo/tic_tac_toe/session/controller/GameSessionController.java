package com.flamingo.tic_tac_toe.session.controller;

import com.flamingo.tic_tac_toe.session.dto.SessionResponse;
import com.flamingo.tic_tac_toe.session.service.GameSessionService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the Game Session Service.
 *
 * <pre>
 *   POST /api/session/sessions                      – create a new session
 *   POST /api/session/sessions/{sessionId}/simulate – trigger automated simulation
 *   GET  /api/session/sessions/{sessionId}          – retrieve session details
 * </pre>
 */
@RestController
@AllArgsConstructor
@RequestMapping({"/api/session/sessions", "/sessions"})
public class GameSessionController {

    private final GameSessionService sessionService;

    /** Creates a new session and initialises the game on the engine. Returns 201 Created. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse createSession() {
        return sessionService.createSession();
    }

    /**
     * Starts the automated simulation for an existing session.
     * Returns 202 Accepted immediately; actual gameplay runs on a virtual thread.
     * Subscribe to {@code GET /sse/games/{gameId}} for live move events.
     */
    @PostMapping("/{sessionId}/simulate")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SessionResponse simulate(@PathVariable String sessionId) {
        return sessionService.startSimulation(sessionId);
    }

    /** Returns current session state plus the latest board snapshot from the engine. */
    @GetMapping("/{sessionId}")
    public SessionResponse getSession(@PathVariable String sessionId) {
        return sessionService.getSession(sessionId);
    }
}

