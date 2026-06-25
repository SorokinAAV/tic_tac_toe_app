package com.flamingo.tic_tac_toe.session.domain;

import java.time.Instant;

/**
 * Immutable record of a single move made during a session.
 *
 * @param player    "X" or "O"
 * @param position  flat board index (0–8); row = position/3, col = position%3
 * @param row       0-based row
 * @param col       0-based column
 * @param timestamp when the move was submitted
 */
public record MoveRecord(String player, int position, int row, int col, Instant timestamp) {

    public static MoveRecord of(String player, int position) {
        return new MoveRecord(player, position, position / 3, position % 3, Instant.now());
    }
}

