package com.flamingo.tic_tac_toe.engine;

import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.engine.dto.MoveRequest;
import com.flamingo.tic_tac_toe.engine.exception.GameAlreadyFinishedException;
import com.flamingo.tic_tac_toe.engine.exception.GameNotFoundException;
import com.flamingo.tic_tac_toe.engine.exception.InvalidMoveException;
import com.flamingo.tic_tac_toe.engine.repository.InMemoryGameRepository;
import com.flamingo.tic_tac_toe.engine.service.GameEngineServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("GameEngineService – unit tests")
class GameEngineServiceTest {

    private GameEngineServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new GameEngineServiceImpl(new InMemoryGameRepository());
    }

    // ── createGame ────────────────────────────────────────────────────────────

    @Test
    void createGame_returnsEmptyBoard() {
        GameResponse resp = service.createGame("g1");

        assertThat(resp.gameId()).isEqualTo("g1");
        assertThat(resp.status()).isEqualTo("IN_PROGRESS");
        assertThat(resp.board()).hasSize(9).containsOnlyNulls();
        assertThat(resp.currentPlayer()).isEqualTo("X");
    }

    @Test
    void createGame_duplicateId_throws() {
        service.createGame("g1");
        assertThatThrownBy(() -> service.createGame("g1"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── makeMove ──────────────────────────────────────────────────────────────

    @Test
    void makeMove_validMove_updatesBoard() {
        service.createGame("g1");
        GameResponse resp = service.makeMove("g1", new MoveRequest("X", 0, 0));

        assertThat(resp.board().get(0)).isEqualTo("X");
        assertThat(resp.currentPlayer()).isEqualTo("O");
        assertThat(resp.status()).isEqualTo("IN_PROGRESS");
        assertThat(resp.moveCount()).isEqualTo(1);
    }

    @Test
    void makeMove_occupiedCell_throwsInvalidMove() {
        service.createGame("g1");
        service.makeMove("g1", new MoveRequest("X", 0, 0));
        assertThatThrownBy(() -> service.makeMove("g1", new MoveRequest("O", 0, 0)))
                .isInstanceOf(InvalidMoveException.class);
    }

    @Test
    void makeMove_wrongPlayer_throwsInvalidMove() {
        service.createGame("g1");
        assertThatThrownBy(() -> service.makeMove("g1", new MoveRequest("O", 0, 0)))
                .isInstanceOf(InvalidMoveException.class);
    }

    @Test
    void makeMove_outOfBounds_throwsInvalidMove() {
        service.createGame("g1");
        assertThatThrownBy(() -> service.makeMove("g1", new MoveRequest("X", 5, 0)))
                .isInstanceOf(InvalidMoveException.class);
    }

    @Test
    void makeMove_invalidCoordinatesWithInRangeFlatPosition_throwsInvalidMove() {
        service.createGame("g1");
        assertThatThrownBy(() -> service.makeMove("g1", new MoveRequest("X", -1, 5)))
                .isInstanceOf(InvalidMoveException.class);
    }

    @Test
    void makeMove_missingPlayer_throwsInvalidMove() {
        service.createGame("g1");
        assertThatThrownBy(() -> service.makeMove("g1", new MoveRequest(null, 0, 0)))
                .isInstanceOf(InvalidMoveException.class);
    }

    @Test
    void makeMove_unknownGame_throwsNotFound() {
        assertThatThrownBy(() -> service.makeMove("ghost", new MoveRequest("X", 0, 0)))
                .isInstanceOf(GameNotFoundException.class);
    }

    // ── Win detection ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("X wins top row → status X_WON")
    void winTopRow_xWins() {
        service.createGame("g1");
        // X: 0,0 | O: 1,0 | X: 0,1 | O: 1,1 | X: 0,2
        service.makeMove("g1", new MoveRequest("X", 0, 0));
        service.makeMove("g1", new MoveRequest("O", 1, 0));
        service.makeMove("g1", new MoveRequest("X", 0, 1));
        service.makeMove("g1", new MoveRequest("O", 1, 1));
        GameResponse last = service.makeMove("g1", new MoveRequest("X", 0, 2));

        assertThat(last.status()).isEqualTo("X_WON");
        assertThat(last.winner()).isEqualTo("X");
    }

    @Test
    @DisplayName("Full board with no winner → status DRAW")
    void fullBoard_draw() {
        service.createGame("g1");
        // Known draw sequence: X=0,O=1,X=2,O=4,X=3,O=5,X=7,O=6,X=8
        int[][] moves = {{0,0},{0,1},{0,2},{1,1},{1,0},{1,2},{2,1},{2,0},{2,2}};
        String[] players = {"X","O","X","O","X","O","X","O","X"};
        for (int i = 0; i < moves.length; i++) {
            service.makeMove("g1", new MoveRequest(players[i], moves[i][0], moves[i][1]));
        }
        GameResponse state = service.getGame("g1");
        assertThat(state.status()).isEqualTo("DRAW");
    }

    @Test
    void moveOnFinishedGame_throwsGameAlreadyFinished() {
        service.createGame("g1");
        service.makeMove("g1", new MoveRequest("X", 0, 0));
        service.makeMove("g1", new MoveRequest("O", 1, 0));
        service.makeMove("g1", new MoveRequest("X", 0, 1));
        service.makeMove("g1", new MoveRequest("O", 1, 1));
        service.makeMove("g1", new MoveRequest("X", 0, 2)); // X wins

        assertThatThrownBy(() -> service.makeMove("g1", new MoveRequest("O", 2, 0)))
                .isInstanceOf(GameAlreadyFinishedException.class);
    }

    // ── Concurrent safety ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Concurrent game creations with different IDs – no data races")
    void concurrentGameCreations() throws InterruptedException {
        int N = 100;
        Thread[] threads = new Thread[N];
        for (int i = 0; i < N; i++) {
            final String id = "game-" + i;
            threads[i] = Thread.ofVirtual().unstarted(() -> service.createGame(id));
        }
        for (Thread t : threads) t.start();
        for (Thread t : threads) t.join();

        for (int i = 0; i < N; i++) {
            assertThat(service.getGame("game-" + i)).isNotNull();
        }
    }
}

