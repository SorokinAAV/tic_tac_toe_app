package com.flamingo.tic_tac_toe.engine.util;

import com.flamingo.tic_tac_toe.engine.domain.GameStatus;
import com.flamingo.tic_tac_toe.engine.domain.Player;

/**
 * Pure-function utility for evaluating Tic-Tac-Toe board state.
 * All methods are static and operate on a flat String[9] board.
 */
public final class WinChecker {

    /** All eight lines that can produce a win. */
    private static final int[][] WINNING_LINES = {
        {0, 1, 2}, {3, 4, 5}, {6, 7, 8},  // rows
        {0, 3, 6}, {1, 4, 7}, {2, 5, 8},  // columns
        {0, 4, 8}, {2, 4, 6}               // diagonals
    };

    private WinChecker() {}

    /**
     * Evaluates the full board and returns the current {@link GameStatus}.
     * Checks each winning line; if no winner is found checks for a draw.
     */
    public static GameStatus check(String[] board) {
        for (int[] line : WINNING_LINES) {
            String a = board[line[0]], b = board[line[1]], c = board[line[2]];
            if (a != null && a.equals(b) && a.equals(c)) {
                return new GameStatus.Won(Player.valueOf(a));
            }
        }
        for (String cell : board) {
            if (cell == null) return new GameStatus.InProgress();
        }
        return new GameStatus.Draw();
    }

    /**
     * Returns {@code true} if {@code player} already occupies a complete winning line.
     * Used by the minimax algorithm to evaluate terminal states.
     */
    public static boolean hasWinner(String[] board, String player) {
        for (int[] line : WINNING_LINES) {
            if (player.equals(board[line[0]])
                    && player.equals(board[line[1]])
                    && player.equals(board[line[2]])) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns {@code true} if {@code position} is within bounds and currently empty.
     */
    public static boolean isValidMove(String[] board, int position) {
        return position >= 0 && position < 9 && board[position] == null;
    }
}

