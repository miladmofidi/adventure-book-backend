# Adventure Book Backend

A REST API for interactive choose-your-own-adventure books. Players navigate through branching storylines by making choices at each section, with health-based consequences and multiple endings.

## Tech Stack

| Component | Choice |
|-----------|--------|
| Java | 21 |
| Framework | Spring Boot 3.4.5 |
| Build | Maven |
| Persistence | Spring Data JPA + H2 (in-memory) |
| API Docs | SpringDoc OpenAPI (Swagger UI) |
| Validation | Jakarta Bean Validation |
| Code Gen | Lombok |

## Project Structure

```
src/main/java/com/adventure/book/
├── AdventureBookApplication.java
├── config/
│   └── OpenApiConfig.java
├── controller/
│   ├── BookController.java          # Book CRUD & search
│   ├── PlayController.java          # Quick play (no registration)
│   └── PlayerController.java        # Player-scoped sessions
├── dto/
│   ├── BookSummaryDTO.java
│   ├── BookDetailDTO.java
│   ├── GameStateDTO.java
│   ├── ChoiceRequestDTO.java
│   ├── CategoryUpdateRequest.java
│   ├── CreateBookRequest.java
│   └── json/                         # JSON-to-entity mapping records
│       ├── BookRecord.java
│       ├── SectionRecord.java
│       ├── OptionRecord.java
│       └── ConsequenceRecord.java
├── entity/
│   ├── BookEntity.java
│   ├── SectionEntity.java
│   ├── OptionEntity.java
│   ├── ConsequenceEntity.java
│   ├── PlayerEntity.java
│   └── PlayerSessionEntity.java
├── enums/
│   ├── SectionType.java              # BEGIN, NODE, END
│   ├── ConsequenceType.java          # LOSE_HEALTH, GAIN_HEALTH
│   ├── Difficulty.java               # EASY, MEDIUM, HARD
│   ├── Category.java                 # FICTION, HORROR, ADVENTURE, ...
│   └── GameStatus.java               # PLAYING, DEAD, COMPLETED
├── exception/
│   ├── BookNotFoundException.java
│   ├── InvalidBookException.java
│   ├── GameOverException.java
│   ├── SectionNotFoundException.java
│   ├── InvalidChoiceException.java
│   └── GlobalExceptionHandler.java
├── loader/
│   └── BookDataLoader.java           # Loads JSON books at startup
├── mapper/
│   ├── BookMapper.java
│   └── PlayerMapper.java
├── repository/
│   ├── BookRepository.java
│   ├── PlayerRepository.java
│   └── PlayerSessionRepository.java
├── service/
│   ├── BookService.java
│   ├── PlayService.java
│   ├── PlayerService.java
│   └── impl/
│       ├── BookServiceImpl.java
│       ├── PlayServiceImpl.java
│       └── PlayerServiceImpl.java
├── specification/
│   └── BookSpecification.java        # Dynamic search queries
└── validation/
    ├── BookValidator.java
    └── ValidBookConstraint.java
```

## How to Run

**Prerequisites**: Java 21, Maven

```bash
cd code
mvn spring-boot:run
```

The app starts on `http://localhost:8080`. Books from `src/main/resources/books/*.json` are loaded automatically at startup.

## Game Concept

An adventure book is a branching narrative where the reader makes choices at each section. Each choice leads to a different section, and some choices have consequences (health loss/gain). The player starts with 10 health and must reach an END section without dying.

**Book validation rules:**
- Exactly one BEGIN section
- At least one END section
- Every non-END section must have at least one option
- All option `gotoId` references must point to existing sections

## Two Play Flows

### 1. Quick Play (no registration)

Uses in-memory sessions. No player account needed.

```
POST /api/play/{slug}/start          → returns sessionId + initial state
POST /api/play/{slug}/choose?sessionId=1&optionIndex=0  → next state
```

Sessions live in JVM memory and are lost on restart.

### 2. Player Play (with registration)

Uses database-persisted sessions. Requires creating a player first.

```
POST /api/players?name=Alice          → returns playerId
POST /api/players/{playerId}/sessions/{slug}/start   → returns gameState
POST /api/players/{playerId}/sessions/{slug}/choose?optionIndex=0  → next state
POST /api/players/{playerId}/sessions/{slug}/save    → save progress
POST /api/players/{playerId}/sessions/{slug}/resume  → resume saved game
```

Sessions are stored in the `player_sessions` table.

## Playing the Game

Using `demo-adventure` (the valid, fully playable book):

```bash
# Start a game
curl -X POST http://localhost:8080/api/play/demo-adventure/start

# Response includes sessionId and available options:
# { "sessionId": 1, "currentSectionNumber": "1", "options": [
#   { "index": 0, "description": "You try to open the door" },
#   { "index": 1, "description": "You look under the bed" }
# ], "health": 10, ... }

# Make a choice (choose option 1 - look under bed)
curl -X POST "http://localhost:8080/api/play/demo-adventure/choose?sessionId=1&optionIndex=1"

# Continue choosing until you reach an END section or die
```

**Fastest path to freedom** (indices: `1, 0, 1, 0, 0, 0`):

| Step | Section | Index | Action |
|------|---------|-------|--------|
| 1 | 1 | 1 | Look under the bed |
| 2 | 20 | 0 | Scan with hands |
| 3 | 30 | 1 | Keep looking |
| 4 | 40 | 0 | Pull the stone |
| 5 | 200 | 0 | Crawl through |
| 6 | 300 | 0 | Sneak to gate → **FREE** |

## API Endpoints

### Books
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/books` | List/search books (paginated) |
| GET | `/api/books/{slug}` | Get book details (422 if invalid) |
| POST | `/api/books` | Add new book (validates immediately) |
| PATCH | `/api/books/{slug}/categories` | Add/remove categories |

### Play (quick, in-memory)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/play/{slug}/start` | Start game |
| POST | `/api/play/{slug}/choose` | Make choice (sessionId + optionIndex as params) |

### Players (persistent, DB-backed)
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/players?name=` | Create player |
| GET | `/api/players/{playerId}` | Get player info |
| POST | `/api/players/{playerId}/sessions/{slug}/start` | Start session |
| POST | `/api/players/{playerId}/sessions/{slug}/choose` | Make choice |
| POST | `/api/players/{playerId}/sessions/{slug}/save` | Save progress |
| POST | `/api/players/{playerId}/sessions/{slug}/resume` | Resume game |

## Swagger UI

Once the app is running, open:

```
http://localhost:8080/swagger-ui.html
```

The API spec is also available at `http://localhost:8080/v3/api-docs`.

## Loaded Books

| Book | Valid | Notes |
|------|-------|-------|
| `demo-adventure` | Yes | Fully playable, 2 endings |
| `crystal-caverns` | No | Section 666 has no options |
| `the-prisoner` | No | Section 666 has no options |
| `pirates-jade-sea` | No | Section 666 has no options, missing refs |
| `dragon-quest` | No | Empty file |

Invalid books appear in listings but return 422 on detail/play endpoints.
