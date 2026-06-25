package com.flamingo.tic_tac_toe.session.domain;

/** Lifecycle states for a {@link GameSession}. */
public enum SessionStatus {
    /** Session created; simulation not yet started. */
    CREATED,
    /** Simulation is actively running in a virtual thread. */
    RUNNING,
    /** Game has concluded (win or draw). */
    COMPLETED,
    /** An unrecoverable error occurred during simulation. */
    ERROR
}

