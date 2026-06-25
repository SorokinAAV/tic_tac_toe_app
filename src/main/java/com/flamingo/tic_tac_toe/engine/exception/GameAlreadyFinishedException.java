package com.flamingo.tic_tac_toe.engine.exception;

public class GameAlreadyFinishedException extends RuntimeException {
    public GameAlreadyFinishedException(String gameId) {
        super("Game has already finished: " + gameId);
    }
}

