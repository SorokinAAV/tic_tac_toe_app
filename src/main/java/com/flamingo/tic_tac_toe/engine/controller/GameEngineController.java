package com.flamingo.tic_tac_toe.engine.controller;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.engine.dto.MoveRequest;
import com.flamingo.tic_tac_toe.engine.service.GameEngineService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for the Game Engine Service.
 *
 * <pre>
 *   POST /api/engine/games/{gameId}       – create a new game
 *   POST /api/engine/games/{gameId}/move  – submit a move
 *   GET  /api/engine/games/{gameId}       – retrieve current state
 * </pre>
 *
 * All handler threads run on virtual threads (configured via
 * {@code spring.threads.virtual.enabled=true}) for high concurrency without
 * extra thread-pool sizing.
 */
@RestController
@AllArgsConstructor
@RequestMapping({"/api/engine/games", "/games"})
public class GameEngineController {

    private final GameEngineService engineService;

    /** Creates a new game. Returns 201 Created with the initial game state. */
    @PostMapping("/{gameId}")
    @ResponseStatus(HttpStatus.CREATED)
    public GameResponse createGame(@PathVariable String gameId) {
        return engineService.createGame(gameId);
    }

    /** Submits a move. Returns 200 OK with the updated game state. */
    @PostMapping("/{gameId}/move")
    public GameResponse makeMove(@PathVariable String gameId,
                                 @RequestBody MoveRequest request) {
        return engineService.makeMove(gameId, request);
    }

    /** Retrieves the current game state. */
    @GetMapping("/{gameId}")
    public GameResponse getGame(@PathVariable String gameId) {
        return engineService.getGame(gameId);
    }
}

