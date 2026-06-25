package com.flamingo.tic_tac_toe.session.repository;

import com.flamingo.tic_tac_toe.session.domain.GameSession;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemorySessionRepository implements SessionRepository {

    private final ConcurrentHashMap<String, GameSession> store = new ConcurrentHashMap<>();

    @Override
    public GameSession save(GameSession session) {
        store.put(session.getSessionId(), session);
        return session;
    }

    @Override
    public Optional<GameSession> findById(String sessionId) {
        return Optional.ofNullable(store.get(sessionId));
    }
}

