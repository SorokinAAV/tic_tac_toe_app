package com.flamingo.tic_tac_toe.engine.service;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.engine.dto.MoveRequest;

/**
 * Core Tic-Tac-Toe game-engine contract.
 * Implementations manage board state, validate moves, and evaluate outcomes.
 */
public interface GameEngineService {

    /**
     * Creates a new game with the given identifier and returns its initial state.
     *
     * @param gameId caller-supplied unique identifier (typically the session ID)
     * @throws IllegalArgumentException if a game with this ID already exists
     */
    GameResponse createGame(String gameId);

    /**
     * Applies a move to the specified game.
     *
     * @param gameId  target game
     * @param request move details (player, row, col)
     * @return updated game state after the move
     * @throws com.flamingo.tic_tac_toe.engine.exception.GameNotFoundException       if gameId is unknown
     * @throws com.flamingo.tic_tac_toe.engine.exception.InvalidMoveException        if the move violates rules
     * @throws com.flamingo.tic_tac_toe.engine.exception.GameAlreadyFinishedException if game is over
     */
    GameResponse makeMove(String gameId, MoveRequest request);

    /**
     * Returns the current state of an existing game.
     *
     * @throws com.flamingo.tic_tac_toe.engine.exception.GameNotFoundException if gameId is unknown
     */
    GameResponse getGame(String gameId);
}

