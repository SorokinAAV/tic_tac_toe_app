package com.flamingo.tic_tac_toe.sse;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;

import java.time.Instant;
import java.util.List;

/**
 * Payload pushed via SSE after each move and at game completion.
 * Java 25 record – compact immutable DTO, auto-serialised to JSON by Jackson.
 *
 * @param type          "MOVE" | "COMPLETE" | "ERROR"
 * @param gameId        associated game
 * @param player        who just moved ("X"/"O"), null for non-move events
 * @param position      flat board index (0–8), -1 for non-move events
 * @param row           move row (0–2)
 * @param col           move col (0–2)
 * @param status        current game status string
 * @param winner        "X"/"O"/"DRAW" or null
 * @param board         full board snapshot after the event
 * @param moveCount     total moves made so far
 * @param timestamp     when the event was generated (ISO-8601)
 * @param errorMessage  non-null only for ERROR events
 */
public record GameEvent(
        String type,
        String gameId,
        String player,
        int position,
        int row,
        int col,
        String status,
        String winner,
        List<String> board,
        int moveCount,
        String timestamp,
        String errorMessage
) {

    /** Factory: normal move event. */
    public static GameEvent move(GameResponse state, String player, int position) {
        return new GameEvent(
                "MOVE",
                state.gameId(),
                player,
                position,
                position / 3,
                position % 3,
                state.status(),
                state.winner(),
                state.board(),
                state.moveCount(),
                Instant.now().toString(),
                null
        );
    }

    /** Factory: game-over event (win or draw). */
    public static GameEvent complete(GameResponse state) {
        String winner = "DRAW".equals(state.status()) ? "DRAW" : state.winner();
        return new GameEvent(
                "COMPLETE",
                state.gameId(),
                null,
                -1, -1, -1,
                state.status(),
                winner,
                state.board(),
                state.moveCount(),
                Instant.now().toString(),
                null
        );
    }

    /** Factory: error event. */
    public static GameEvent error(String gameId, String message) {
        return new GameEvent(
                "ERROR",
                gameId,
                null,
                -1, -1, -1,
                "ERROR",
                null,
                List.of(),
                0,
                Instant.now().toString(),
                message
        );
    }
}

