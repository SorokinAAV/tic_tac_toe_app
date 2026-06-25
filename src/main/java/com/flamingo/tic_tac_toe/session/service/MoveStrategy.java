package com.flamingo.tic_tac_toe.session.service;

/**
 * Strategy for selecting the next move in an automated game.
 * Implementations are injected into {@link GameSessionServiceImpl}.
 */
public interface MoveStrategy {

    /**
     * Selects the best available position for {@code player}.
     *
     * @param board  current board snapshot (9 elements; null = empty)
     * @param player "X" or "O"
     * @return flat board index 0–8 of the chosen move
     * @throws IllegalStateException if no empty cell is available
     */
    int selectMove(String[] board, String player);
}

