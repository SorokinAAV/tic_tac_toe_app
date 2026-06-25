package com.flamingo.tic_tac_toe.engine.domain;

/**
 * The two players in a Tic-Tac-Toe game.
 */
public enum Player {
    X, O;

    public Player opponent() {
        return this == X ? O : X;
    }

    @Override
    public String toString() {
        return name();
    }
}

