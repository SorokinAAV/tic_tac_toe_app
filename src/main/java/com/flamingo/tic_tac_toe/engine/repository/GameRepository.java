package com.flamingo.tic_tac_toe.engine.repository;

import com.flamingo.tic_tac_toe.engine.domain.GameEntity;

import java.util.Collection;
import java.util.Optional;

/**
 * Repository abstraction for {@link GameEntity} storage.
 * The default implementation uses an in-memory {@code ConcurrentHashMap};
 * swap the bean for a JPA/Redis implementation without touching service code.
 */
public interface GameRepository {

    GameEntity save(GameEntity entity);

    GameEntity saveIfAbsent(GameEntity entity);

    Optional<GameEntity> findById(String gameId);
}

