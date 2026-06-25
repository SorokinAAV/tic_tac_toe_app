package com.flamingo.tic_tac_toe.session.service;

import com.flamingo.tic_tac_toe.engine.util.WinChecker;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Optimal move selection via Minimax with alpha-beta pruning.
 *
 * <p>Minimax is feasible for Tic-Tac-Toe because the game tree is small
 * (≤9! = 362,880 nodes).  Alpha-beta pruning reduces average evaluated
 * nodes to roughly √(branches), making every call complete in microseconds.
 *
 * <p>Score convention (from the perspective of the calling player):
 * <ul>
 *   <li>+10 – depth: win found earlier is ranked higher.
 *   <li> 0  : draw
 *   <li>-10 + depth: loss found later is ranked higher (delays defeat).
 * </ul>
 */
@Component("minimaxMoveStrategy")
public class MinimaxMoveStrategy implements MoveStrategy {

    @Override
    public int selectMove(String[] board, String player) {
        String[] copy = Arrays.copyOf(board, board.length);
        String opponent = player.equals("X") ? "O" : "X";

        int bestScore = Integer.MIN_VALUE;
        int bestMove  = -1;

        for (int i = 0; i < 9; i++) {
            if (copy[i] == null) {
                copy[i] = player;
                int score = minimax(copy, opponent, player, 1, false, Integer.MIN_VALUE, Integer.MAX_VALUE);
                copy[i] = null;
                if (score > bestScore) {
                    bestScore = score;
                    bestMove  = i;
                }
            }
        }
        if (bestMove == -1) throw new IllegalStateException("No available moves");
        return bestMove;
    }

    /**
     * Recursive minimax with alpha-beta pruning.
     *
     * @param board           mutable scratch board
     * @param current         player whose turn it is at this node
     * @param maximizingFor   original caller (whose score we're maximising)
     * @param depth           recursion depth (used to weight speed-of-win)
     * @param isMaximising    true iff this node maximises for {@code maximizingFor}
     * @param alpha           best score the maximiser can guarantee so far
     * @param beta            best score the minimiser can guarantee so far
     */
    private int minimax(String[] board, String current, String maximizingFor,
                        int depth, boolean isMaximising, int alpha, int beta) {

        String opponent = maximizingFor.equals("X") ? "O" : "X";

        // Terminal checks
        if (WinChecker.hasWinner(board, maximizingFor)) return 10 - depth;
        if (WinChecker.hasWinner(board, opponent))      return depth - 10;
        boolean full = true;
        for (String cell : board) { if (cell == null) { full = false; break; } }
        if (full) return 0;

        String next = current.equals("X") ? "O" : "X";

        if (isMaximising) {
            int best = Integer.MIN_VALUE;
            for (int i = 0; i < 9; i++) {
                if (board[i] == null) {
                    board[i] = current;
                    best  = Math.max(best, minimax(board, next, maximizingFor, depth + 1, false, alpha, beta));
                    board[i] = null;
                    alpha = Math.max(alpha, best);
                    if (beta <= alpha) break; // beta cut-off
                }
            }
            return best;
        } else {
            int best = Integer.MAX_VALUE;
            for (int i = 0; i < 9; i++) {
                if (board[i] == null) {
                    board[i] = current;
                    best  = Math.min(best, minimax(board, next, maximizingFor, depth + 1, true, alpha, beta));
                    board[i] = null;
                    beta = Math.min(beta, best);
                    if (beta <= alpha) break; // alpha cut-off
                }
            }
            return best;
        }
    }
}

