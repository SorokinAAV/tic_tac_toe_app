package com.flamingo.tic_tac_toe.engine;

import com.flamingo.tic_tac_toe.engine.controller.GameEngineController;
import com.flamingo.tic_tac_toe.engine.dto.GameResponse;
import com.flamingo.tic_tac_toe.engine.dto.MoveRequest;
import com.flamingo.tic_tac_toe.engine.exception.EngineExceptionHandler;
import com.flamingo.tic_tac_toe.engine.exception.GameNotFoundException;
import com.flamingo.tic_tac_toe.engine.exception.InvalidMoveException;
import com.flamingo.tic_tac_toe.engine.service.GameEngineService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {GameEngineController.class, EngineExceptionHandler.class})
class GameEngineControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @MockitoBean
    GameEngineService engineService;

    private GameResponse emptyGame(String id) {
        return new GameResponse(id, Collections.nCopies(9, null), "X", "IN_PROGRESS", null, 0, 0);
    }

    // ── POST /api/engine/games/{gameId} ───────────────────────────────────────

    @Test
    void createGame_returns201() throws Exception {
        when(engineService.createGame("g1")).thenReturn(emptyGame("g1"));

        mockMvc.perform(post("/api/engine/games/g1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value("g1"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    void createGame_assignmentPath_returns201() throws Exception {
        when(engineService.createGame("g2")).thenReturn(emptyGame("g2"));

        mockMvc.perform(post("/games/g2"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.gameId").value("g2"));
    }

    // ── POST /api/engine/games/{gameId}/move ──────────────────────────────────

    @Test
    void makeMove_validMove_returns200() throws Exception {
        List<String> board = new java.util.ArrayList<>(Collections.nCopies(9, null));
        board.set(0, "X");
        GameResponse resp = new GameResponse("g1", board, "O", "IN_PROGRESS", null, 1, 1);
        when(engineService.makeMove(eq("g1"), any())).thenReturn(resp);

        MoveRequest req = new MoveRequest("X", 0, 0);
        mockMvc.perform(post("/api/engine/games/g1/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moveCount").value(1))
                .andExpect(jsonPath("$.currentPlayer").value("O"));
    }

    @Test
    void makeMove_invalidMove_returns400() throws Exception {
        when(engineService.makeMove(eq("g1"), any()))
                .thenThrow(new InvalidMoveException("Cell already occupied"));

        MoveRequest req = new MoveRequest("X", 0, 0);
        mockMvc.perform(post("/api/engine/games/g1/move")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // ── GET /api/engine/games/{gameId} ────────────────────────────────────────

    @Test
    void getGame_returns200() throws Exception {
        when(engineService.getGame("g1")).thenReturn(emptyGame("g1"));

        mockMvc.perform(get("/api/engine/games/g1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value("g1"));
    }

    @Test
    void getGame_notFound_returns404() throws Exception {
        when(engineService.getGame("ghost")).thenThrow(new GameNotFoundException("ghost"));

        mockMvc.perform(get("/api/engine/games/ghost"))
                .andExpect(status().isNotFound());
    }
}

