package com.flamingo.tic_tac_toe.engine.domain;

import java.time.Instant;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import lombok.Getter;

/**
 * Mutable in-memory representation of a single Tic-Tac-Toe game.
 *
 * <p>Thread safety: all write operations must be performed while holding {@link #lock()}.
 * Reads of {@code volatile} fields (status, currentPlayer, winner) are safe without the lock.
 * The board array itself must only be read/written under the lock.
 *
 * <p>Concurrency approach:
 * <ul>
 *   <li>Per-game {@link ReentrantLock} for fine-grained concurrency (no global lock).
 *   <li>Optimistic version counter via {@link AtomicInteger} – consumers can detect
 *       stale state without acquiring the lock.
 * </ul>
 */
@Getter
public final class GameEntity {

    private final String gameId;

    /**
     * Flat 3×3 board. Index = row*3 + col.
     * {@code null} = empty, {@code "X"} or {@code "O"} = occupied.
     * MUST be accessed only while holding {@link #lock()}.
     */
    private final String[] board = new String[9];

    private volatile Player currentPlayer = Player.X;
    private volatile GameStatus status = new GameStatus.InProgress();
    private volatile int moveCount = 0;
    private final Instant createdAt = Instant.now();

    /** Incremented on every state mutation; allows optimistic-read-checks. */
    private final AtomicInteger version = new AtomicInteger(0);

    /** Per-entity lock – prevents concurrent writes to the same game. */
    private final ReentrantLock lock = new ReentrantLock();

    public GameEntity(String gameId) {
        this.gameId = gameId;
    }

    // ── Locking ─────────────────────────────────────────────────────────────

    public void lock()   { lock.lock(); }
    public void unlock() { lock.unlock(); }

    // ── Mutations (must be called under lock) ───────────────────────────────

    /**
     * Places {@code player}'s mark at {@code position} and updates status.
     * Caller is responsible for validation and holding the lock.
     */
    public void applyMove(int position, Player player) {
        board[position] = player.name();
        moveCount++;
        version.incrementAndGet();
    }

    public void applyStatus(GameStatus newStatus) {
        this.status = newStatus;
        if (!newStatus.isTerminal()) {
            this.currentPlayer = currentPlayer.opponent();
        }
    }

    // ── Reads ────────────────────────────────────────────────────────────────

    /** Returns a defensive copy of the board (safe to read outside the lock). */
    public String[] boardSnapshot() {
        lock.lock();
        try {
            return Arrays.copyOf(board, board.length);
        } finally {
            lock.unlock();
        }
    }

    /** Returns the raw board array. Caller MUST hold the lock. */
    public String[] boardUnsafe() {
        return board;
    }

    public int getVersion()           { return version.get(); }
    public boolean isFinished()       { return status.isTerminal(); }
}

