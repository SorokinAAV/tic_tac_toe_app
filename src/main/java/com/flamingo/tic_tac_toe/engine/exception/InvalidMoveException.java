package com.flamingo.tic_tac_toe.engine.exception;

public class InvalidMoveException extends RuntimeException {
    public InvalidMoveException(String reason) {
        super(reason);
    }
}

