package com.flamingo.tic_tac_toe.engine.domain;

/**
 * Represents every possible outcome state for a Tic-Tac-Toe game.
 *
 * <pre>{@code
 *   String label = switch (status) {
 *       case GameStatus.InProgress()      -> "IN_PROGRESS";
 *       case GameStatus.Won(var winner)   -> winner.name() + "_WON";
 *       case GameStatus.Draw()            -> "DRAW";
 *   };
 * }</pre>
 */
public sealed interface GameStatus permits GameStatus.InProgress, GameStatus.Won, GameStatus.Draw {

    /** Game is still ongoing. */
    record InProgress() implements GameStatus {}

    /** One player has won. */
    record Won(Player winner) implements GameStatus {}

    /** All cells filled with no winner. */
    record Draw() implements GameStatus {}

    /** @return true when the game cannot accept more moves. */
    default boolean isTerminal() {
        return switch (this) {
            case InProgress() -> false;
            case Won ignored  -> true;
            case Draw()       -> true;
        };
    }

    /** Converts to the canonical string used in JSON API responses. */
    default String toStatusString() {
        return switch (this) {
            case InProgress()       -> "IN_PROGRESS";
            case Won(var w)         -> w.name() + "_WON";
            case Draw()             -> "DRAW";
        };
    }

    /** @return the winning player, or null for InProgress / Draw. */
    default Player winner() {
        return switch (this) {
            case Won(var w)              -> w;
            case InProgress(), Draw()   -> null;
        };
    }
}

