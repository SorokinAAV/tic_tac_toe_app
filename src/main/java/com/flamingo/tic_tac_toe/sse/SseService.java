package com.flamingo.tic_tac_toe.sse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Manages SSE emitters for in-progress games.
 *
 * <p>One {@link SseEmitter} per browser tab is stored in a {@link CopyOnWriteArrayList}
 * keyed by {@code gameId}.  {@link ConcurrentHashMap} ensures lock-free key lookup.
 * Dead emitters are lazily removed after a failed send.
 *
 * <p>Thread safety: {@code SseEmitter.send()} is internally synchronised; multiple
 * simulation / request threads may call {@link #sendMoveEvent} concurrently.
 */
@Service
public class SseService {

    private static final Logger log = LoggerFactory.getLogger(SseService.class);

    private final ConcurrentHashMap<String, List<SseEmitter>> registry = new ConcurrentHashMap<>();

    // ── Subscription ──────────────────────────────────────────────────────────

    /**
     * Creates and registers a new SSE emitter for {@code gameId}.
     * The emitter lives until the game ends, the client disconnects, or it times out.
     */
    public SseEmitter subscribe(String gameId) {
        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        List<SseEmitter> emitters = registry.computeIfAbsent(gameId, k -> new CopyOnWriteArrayList<>());
        emitters.add(emitter);

        emitter.onCompletion(() -> remove(gameId, emitter));
        emitter.onTimeout(()    -> remove(gameId, emitter));
        emitter.onError(e       -> remove(gameId, emitter));

        log.debug("SSE subscriber added for game {}", gameId);
        return emitter;
    }

    // ── Publishing ────────────────────────────────────────────────────────────

    public void sendMoveEvent(String gameId, GameEvent event) {
        broadcast(gameId, "move", event);
    }

    public void sendCompleteEvent(String gameId, GameEvent event) {
        broadcast(gameId, "complete", event);
        // Complete all emitters – game is over
        List<SseEmitter> emitters = registry.remove(gameId);
        if (emitters != null) emitters.forEach(SseEmitter::complete);
    }

    public void sendErrorEvent(String gameId, String message) {
        broadcast(gameId, "error", GameEvent.error(gameId, message));
        List<SseEmitter> emitters = registry.remove(gameId);
        if (emitters != null) {
            RuntimeException ex = new RuntimeException(message);
            emitters.forEach(e -> e.completeWithError(ex));
        }
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    /**
     * Sends {@code payload} to all subscribers of {@code gameId}.
     * Uses {@code MediaType.APPLICATION_JSON} so Spring MVC serialises the record via Jackson.
     * Dead emitters are removed lazily.
     */
    private void broadcast(String gameId, String eventName, GameEvent payload) {
        List<SseEmitter> emitters = registry.getOrDefault(gameId, List.of());
        if (emitters.isEmpty()) return;

        SseEmitter.SseEventBuilder event = SseEmitter.event()
                .name(eventName)
                .data(payload, MediaType.APPLICATION_JSON);

        emitters.removeIf(emitter -> {
            try {
                emitter.send(event);
                return false; // keep
            } catch (IOException e) {
                log.debug("Removing dead SSE emitter for game {}", gameId);
                return true; // remove
            }
        });
    }

    private void remove(String gameId, SseEmitter emitter) {
        List<SseEmitter> emitters = registry.get(gameId);
        if (emitters != null) emitters.remove(emitter);
    }
}
