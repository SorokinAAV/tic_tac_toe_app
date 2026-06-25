package com.flamingo.tic_tac_toe.sse;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * SSE endpoint for real-time game updates.
 *
 * <pre>
 *   GET /sse/games/{gameId}
 * </pre>
 *
 * Clients receive three event types:
 * <ul>
 *   <li>{@code move}     – after each automated move
 *   <li>{@code complete} – when the game ends (win or draw)
 *   <li>{@code error}    – if simulation fails
 * </ul>
 */
@RestController
@RequestMapping("/sse/games")
public class SseController {

    private final SseService sseService;

    public SseController(SseService sseService) {
        this.sseService = sseService;
    }

    /**
     * Opens an SSE stream for the given game.
     * The connection stays open until the game ends or the client disconnects.
     */
    @GetMapping("/{gameId}")
    public SseEmitter subscribe(@PathVariable String gameId) {
        return sseService.subscribe(gameId);
    }
}

