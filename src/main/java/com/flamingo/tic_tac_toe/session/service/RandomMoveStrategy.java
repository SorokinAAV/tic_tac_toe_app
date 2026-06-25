package com.flamingo.tic_tac_toe.session.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Selects a uniformly random empty cell.
 * Use this strategy to produce unpredictable, non-deterministic games.
 */
@Component("randomMoveStrategy")
public class RandomMoveStrategy implements MoveStrategy {

    @Override
    public int selectMove(String[] board, String player) {
        List<Integer> empty = new ArrayList<>(9);
        for (int i = 0; i < board.length; i++) {
            if (board[i] == null) empty.add(i);
        }
        if (empty.isEmpty()) throw new IllegalStateException("No available moves");
        return empty.get(ThreadLocalRandom.current().nextInt(empty.size()));
    }
}

