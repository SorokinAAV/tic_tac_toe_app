package com.flamingo.tic_tac_toe.engine.repository;

import com.flamingo.tic_tac_toe.engine.domain.GameEntity;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe, in-memory {@link GameRepository} backed by a {@link ConcurrentHashMap}.
 *
 * <p>Scalability note: in a distributed deployment replace this with a Redis or
 * database-backed store and shard by {@code gameId}.
 */
@Repository
public class InMemoryGameRepository implements GameRepository {

    private final ConcurrentHashMap<String, GameEntity> store = new ConcurrentHashMap<>();

    @Override
    public GameEntity save(GameEntity entity) {
        store.put(entity.getGameId(), entity);
        return entity;
    }

    @Override
    public GameEntity saveIfAbsent(GameEntity entity) {
        return store.putIfAbsent(entity.getGameId(), entity);
    }

    @Override
    public Optional<GameEntity> findById(String gameId) {
        return Optional.ofNullable(store.get(gameId));
    }
}

