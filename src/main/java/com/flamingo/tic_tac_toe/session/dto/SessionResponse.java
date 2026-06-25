package com.flamingo.tic_tac_toe.session.dto;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.session.domain.GameSession;
import com.flamingo.tic_tac_toe.session.domain.MoveRecord;

import java.util.List;

/**
 * Outbound DTO for a game session (returned by all session endpoints).
 *
 * @param sessionId   unique session identifier (also used as gameId on the engine)
 * @param gameId      alias for sessionId – kept explicit for API clarity
 * @param status      "CREATED" | "RUNNING" | "COMPLETED" | "ERROR"
 * @param winner      "X" | "O" | "DRAW" | null
 * @param moveHistory ordered list of moves made so far
 * @param board       current board snapshot (null when game not yet started)
 * @param moveCount   total moves made
 * @param createdAt   ISO-8601 creation timestamp
 * @param message     optional informational or error message
 */
public record SessionResponse(
        String sessionId,
        String gameId,
        String status,
        String winner,
        List<MoveRecord> moveHistory,
        List<String> board,
        int moveCount,
        String createdAt,
        String message
) {
    /** Factory from session + latest engine state. */
    public static SessionResponse from(GameSession session, GameResponse game) {
        String winner = resolveWinner(session, game);
        return new SessionResponse(
                session.getSessionId(),
                session.getGameId(),
                session.getStatus().name(),
                winner,
                session.getMoveHistory(),
                game != null ? game.board() : List.of(),
                game != null ? game.moveCount() : 0,
                session.getCreatedAt().toString(),
                session.getErrorMessage()
        );
    }

    /** Factory when game state is not available (e.g. session just created). */
    public static SessionResponse from(GameSession session) {
        return from(session, null);
    }

    private static String resolveWinner(GameSession session, GameResponse game) {
        if (session.getWinner() != null) return session.getWinner();
        if (game == null) return null;
        if ("DRAW".equals(game.status())) return "DRAW";
        return game.winner();
    }
}

