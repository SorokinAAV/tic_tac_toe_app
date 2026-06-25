package com.flamingo.tic_tac_toe.engine.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Inbound DTO for a move request.
 *
 * @param player "X" or "O"
 * @param row    0-based row index (0–2)
 * @param col    0-based column index (0–2)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MoveRequest(String player, int row, int col) {

    /** Computes the flat board index: row*3 + col. */
    public int position() {
        return row * 3 + col;
    }
}

