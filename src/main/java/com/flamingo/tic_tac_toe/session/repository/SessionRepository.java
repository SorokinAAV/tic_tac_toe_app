package com.flamingo.tic_tac_toe.session.repository;

import com.flamingo.tic_tac_toe.session.domain.GameSession;

import java.util.Collection;
import java.util.Optional;

public interface SessionRepository {
    GameSession save(GameSession session);
    Optional<GameSession> findById(String sessionId);
}

