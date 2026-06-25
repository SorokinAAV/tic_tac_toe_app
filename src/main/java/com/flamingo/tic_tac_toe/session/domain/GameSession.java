package com.flamingo.tic_tac_toe.session.domain;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Mutable in-memory representation of a game session.
 *
 * <p>Thread safety: {@link #status} and {@link #winner} are {@code volatile} for
 * safe single-field reads without the lock. Multi-field updates (e.g. status + winner)
 * must be performed while holding {@link #lock()}.
 *
 * <p>{@link #moveHistory} uses {@link CopyOnWriteArrayList} so that readers never
 * block the simulation thread that appends moves.
 */
@Setter
@Getter
public final class GameSession {

    /** sessionId doubles as gameId – see Task.txt §2 "sessionId may also serve as gameId". */
    private final String sessionId;
    private volatile SessionStatus status = SessionStatus.CREATED;
    private volatile String winner = null;
    private volatile String errorMessage = null;
    private final List<MoveRecord> moveHistory = new CopyOnWriteArrayList<>();
    private final Instant createdAt = Instant.now();

    private final ReentrantLock lock = new ReentrantLock();

    public GameSession(String sessionId) {
        this.sessionId = sessionId;
    }

    // ── Locking ──────────────────────────────────────────────────────────────

    public void lock()   { lock.lock(); }
    public void unlock() { lock.unlock(); }

    // ── Mutations ─────────────────────────────────────────────────────────────

    public void addMove(MoveRecord move)            { moveHistory.add(move); }

    // ── Reads ─────────────────────────────────────────────────────────────────

    /** Sessions share their ID with the game on the engine service. */
    public String getGameId()                 { return sessionId; }
    public List<MoveRecord> getMoveHistory()  { return List.copyOf(moveHistory); }
}

