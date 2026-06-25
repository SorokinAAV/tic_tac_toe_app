package com.flamingo.tic_tac_toe.engine.dto;

import com.flamingo.tic_tac_toe.engine.domain.GameEntity;

import java.util.Arrays;
import java.util.List;

/**
 * Outbound DTO representing the full game state returned by the engine service.
 *
 * @param gameId        unique game identifier
 * @param board         9-element list (null = empty, "X"/"O" = occupied)
 * @param currentPlayer whose turn it is next (null when game is over)
 * @param status        "IN_PROGRESS" | "X_WON" | "O_WON" | "DRAW"
 * @param winner        "X" | "O" | null
 * @param moveCount     total moves made so far
 * @param version       monotonically increasing state version for optimistic checks
 */
public record GameResponse(
        String gameId,
        List<String> board,
        String currentPlayer,
        String status,
        String winner,
        int moveCount,
        int version
) {

    /** Factory method – converts a {@link GameEntity} to a response DTO. */
    public static GameResponse from(GameEntity entity) {
        return new GameResponse(
                entity.getGameId(),
                Arrays.asList(entity.boardSnapshot()),
                entity.isFinished() ? null : entity.getCurrentPlayer().name(),
                entity.getStatus().toStatusString(),
                entity.getStatus().winner() != null ? entity.getStatus().winner().name() : null,
                entity.getMoveCount(),
                entity.getVersion()
        );
    }
}

