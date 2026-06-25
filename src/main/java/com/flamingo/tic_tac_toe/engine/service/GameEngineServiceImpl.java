package com.flamingo.tic_tac_toe.engine.service;

import com.flamingo.tic_tac_toe.engine.domain.GameEntity;
import com.flamingo.tic_tac_toe.engine.domain.GameStatus;
import com.flamingo.tic_tac_toe.engine.domain.Player;
import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.engine.dto.MoveRequest;
import com.flamingo.tic_tac_toe.engine.exception.GameAlreadyFinishedException;
import com.flamingo.tic_tac_toe.engine.exception.GameNotFoundException;
import com.flamingo.tic_tac_toe.engine.exception.InvalidMoveException;
import com.flamingo.tic_tac_toe.engine.repository.GameRepository;
import com.flamingo.tic_tac_toe.engine.util.WinChecker;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Default {@link GameEngineService} implementation.
 *
 * <p>Concurrency model: each {@link GameEntity} carries its own {@link java.util.concurrent.locks.ReentrantLock}.
 * The per-game lock is held only during the validate→apply→evaluate cycle, minimising contention.
 * The {@link GameRepository} uses a {@link java.util.concurrent.ConcurrentHashMap} so game-lookup
 * itself is lock-free.
 */
@Service
@AllArgsConstructor
public class GameEngineServiceImpl implements GameEngineService {

    private static final Logger log = LoggerFactory.getLogger(GameEngineServiceImpl.class);

    private final GameRepository gameRepository;

    @Override
    public GameResponse createGame(String gameId) {
        GameEntity entity = new GameEntity(gameId);
        GameEntity existing = gameRepository.saveIfAbsent(entity);
        if (existing != null) {
            throw new IllegalArgumentException("Game already exists: " + gameId);
        }
        log.info("Game created: {}", gameId);
        return GameResponse.from(entity);
    }

    @Override
    public GameResponse makeMove(String gameId, MoveRequest request) {
        GameEntity game = gameRepository.findById(gameId)
                .orElseThrow(() -> new GameNotFoundException(gameId));

        game.lock();
        try {
            // Guard: finished games reject further moves
            if (game.isFinished()) {
                throw new GameAlreadyFinishedException(gameId);
            }

            // Guard: it must be this player's turn
            Player requestedPlayer = parsePlayer(request.player(), gameId);
            if (requestedPlayer != game.getCurrentPlayer()) {
                throw new InvalidMoveException(
                        "It is %s's turn, not %s's".formatted(game.getCurrentPlayer(), requestedPlayer));
            }

            // Guard: position must be in-bounds and empty
            if (request.row() < 0 || request.row() > 2 || request.col() < 0 || request.col() > 2) {
                throw new InvalidMoveException("Position out of range (row=%d, col=%d)".formatted(request.row(), request.col()));
            }
            int pos = request.position();
            if (game.boardUnsafe()[pos] != null) {
                throw new InvalidMoveException("Cell (%d,%d) is already occupied".formatted(request.row(), request.col()));
            }

            // Apply move
            game.applyMove(pos, requestedPlayer);

            // Evaluate outcome with Java 25 pattern-matching switch
            GameStatus newStatus = WinChecker.check(game.boardUnsafe());
            game.applyStatus(newStatus);

            log.debug("Game {} – {} played ({},{}) → {}", gameId, requestedPlayer,
                    request.row(), request.col(), newStatus.toStatusString());

            return GameResponse.from(game);
        } finally {
            game.unlock();
        }
    }

    @Override
    public GameResponse getGame(String gameId) {
        return gameRepository.findById(gameId)
                .map(GameResponse::from)
                .orElseThrow(() -> new GameNotFoundException(gameId));
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private Player parsePlayer(String symbol, String gameId) {
        if (symbol == null) {
            throw new InvalidMoveException("Missing player symbol in game %s".formatted(gameId));
        }
        try {
            return Player.valueOf(symbol.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new InvalidMoveException("Unknown player symbol '%s' in game %s".formatted(symbol, gameId));
        }
    }
}

