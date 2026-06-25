# Distributed Tic-Tac-Toe

A Spring Boot 4 / Java 25 application implementing an automated Tic-Tac-Toe game played by two microservice components in the same process.

---

## Architecture

```
┌──────────────────────────────────────────────────────────┐
│                   Single Spring Boot App                  │
│                                                          │
│  ┌─────────────────────┐    HTTP (loopback)              │
│  │  Game Session Svc   │ ──────────────────►             │
│  │  POST /api/session/ │ ◄──────────────────             │
│  │  sessions           │    RestClient                   │
│  └─────────────────────┘                                 │
│           │ SSE push                                      │
│           ▼                                               │
│  ┌─────────────────────┐                                 │
│  │    SSE Controller   │ ──► Browser (EventSource)       │
│  │    /sse/games/{id}  │                                 │
│  └─────────────────────┘                                 │
│                                                          │
│  ┌─────────────────────┐                                 │
│  │  Game Engine Svc    │                                 │
│  │  POST /api/engine/  │                                 │
│  │  games/{id}/move    │                                 │
│  └─────────────────────┘                                 │
│                                                          │
│  ┌─────────────────────┐                                 │
│  │       UI            │ ◄── Static HTML/CSS/JS          │
│  │   GET /             │     SSE EventSource             │
│  └─────────────────────┘                                 │
└──────────────────────────────────────────────────────────┘
```

### Key Packages

| Package | Role |
|---------|------|
| `engine.controller` | REST: `POST /api/engine/games/{id}`, `/move`, `GET` |
| `engine.service` | Board validation, win/draw detection |
| `engine.domain` | `GameEntity` (locked), `GameStatus` (sealed), `Player` |
| `session.controller` | REST: `POST /api/session/sessions`, `/simulate`, `GET` |
| `session.service` | Session lifecycle, simulation loop on virtual thread |
| `session.client` | `GameEngineClient` – HTTP client via `RestClient` |
| `session.service.*Strategy` | `RandomMoveStrategy`, `MinimaxMoveStrategy` |
| `sse` | `SseService` + `SseController` – push events to browser |
| `config` | `AppConfig` (RestClient, MoveStrategy), `WebConfig` (CORS) |

---

## Java 25 Features Used

| Feature | Where |
|---------|-------|
| **Records** | All DTOs: `MoveRequest`, `GameResponse`, `SessionResponse`, `MoveRecord`, `GameEvent` |
| **Sealed interfaces + record patterns** | `GameStatus` (InProgress / Won / Draw) with exhaustive switch |
| **Pattern-matching switch** | `GameStatus.toStatusString()`, `AppConfig.moveStrategy()` |
| **Virtual threads** | `Thread.ofVirtual().start(...)` for simulation; Tomcat via `spring.threads.virtual.enabled` |
| **`String.formatted()`** | Error messages throughout |
| **Text blocks** | Embedded in tests / comments |

---

## Move Strategies

| Strategy | Behaviour |
|----------|-----------|
| `minimax` | Optimal play via Minimax + alpha-beta pruning. Both players are unbeatable → always Draw |
| `random` | Random empty cell. Produces varied win/draw outcomes |

Switch via `simulation.strategy` in `application.yaml`. The current project configuration uses `minimax`.

---

## API Reference

### Game Engine Service

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/engine/games/{gameId}` or `/games/{gameId}` | Create a new game (201) |
| `POST` | `/api/engine/games/{gameId}/move` or `/games/{gameId}/move` | Submit a move (200) |
| `GET`  | `/api/engine/games/{gameId}` or `/games/{gameId}` | Get current state (200) |

**MoveRequest body**
```json
{ "player": "X", "row": 0, "col": 2 }
```

### Game Session Service

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/session/sessions` or `/sessions` | Create session (201) |
| `POST` | `/api/session/sessions/{id}/simulate` or `/sessions/{id}/simulate` | Start automated play (202) |
| `GET`  | `/api/session/sessions/{id}` or `/sessions/{id}` | Session state + move history (200) |

### Server-Sent Events

| Path | Events |
|------|--------|
| `GET /sse/games/{gameId}` | `move`, `complete`, `error` |

---

## Build & Run

```powershell
# Build
./gradlew.bat build

# Run (visit http://localhost:8080)
./gradlew.bat bootRun

# Tests only
./gradlew.bat test
```

> Java 25 is required. Preview features are enabled via `--enable-preview` in `build.gradle`.

---

## Testing

```powershell
./gradlew.bat test
```

| Test class | What it covers |
|-----------|----------------|
| `GameEngineServiceTest` | Win detection, invalid moves, concurrency |
| `GameEngineControllerTest` | REST responses via MockMvc (service mocked) |
| `GameSessionServiceTest` | Session lifecycle (engine client mocked) |
| `FullGameFlowIntegrationTest` | End-to-end on port 8099 (real HTTP loopback) |

---

## Concurrency & Scalability Notes

- **Per-entity locking**: each `GameEntity` and `GameSession` carries a `ReentrantLock` – no global bottleneck.
- **Virtual threads**: simulation loops block on HTTP calls without consuming platform threads.
- **`ConcurrentHashMap`**: lock-free repository lookups.
- **`CopyOnWriteArrayList`**: lock-free reads of move history.
- **Horizontal scale**: swap `InMemoryGameRepository` / `InMemorySessionRepository` for Redis/DB; `game-engine.base-url` for a load-balanced host.

---

## Optional Improvements

- Spring Cloud Gateway + Eureka for service discovery
- Redis for distributed session/game storage
- WebSocket upgrade for bidirectional control (currently SSE one-way)
- Persistent H2 / PostgreSQL with Spring Data JPA
- OpenAPI / Springdoc UI at `/swagger-ui`

