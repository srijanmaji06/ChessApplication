# Chess Application

A full featured online chess platform with local AI gameplay, real-time multiplayer, and Elo rating system.

## Features

### Core Gameplay
- **Full chess rules implementation** - All piece movements, castling, en passant, pawn promotion
- **Move validation** - Legal move generation with check/checkmate detection
- **Game modes**:
  - Local vs AI
  - Online multiplayer with real time move exchange
  - Local multiplayer

### Online Features
- **User authentication** - Registration/login with BCrypt password hashing
- **Elo rating system** - Dynamic rating updates based on game results
- **Matchmaking** - Elo-based pairing with same game format matching
- **Game controls** - Resign, draw offers, chat, time management
- **Leaderboard** - Top 10 players by rating

## Project Structure

```
chess-project/
├── chess-server/         # Server application (Java)
│   ├── network/          # Client connection handling
│   ├── game/             # Game room management
│   ├── matchmaking/      # Queue and Elo-based pairing
│   ├── elo/              # Rating calculations
│   ├── database/         # SQLite persistence
│   └── protocol/         # Message types
├── chess-client/         # Client application (JavaFX)
│   ├── network/          # Server communication
│   ├── state/            # Application state machine
│   └── protocol/         # Message types
└── chess-engine/         # Chess logic library (Java)
    ├── board/            # 8x8 board representation
    ├── model/            # Piece classes (Pawn, Knight, Bishop, Rook, Queen, King)
    ├── moves/            # Move generation and game state analysis
    ├── ai/               # Minimax engine with alpha-beta pruning
    └── pgn/              # PGN format generation
```

## Technology Stack

- **Language**: Java 17
- **UI Framework**: JavaFX
- **Database**: SQLite with JDBC
- **Build Tool**: Maven
- **Networking**: TCP sockets with JSON protocol

## Getting Started

### Prerequisites
- Java 17
- Maven 3.6+

### Build
Go to the root directory
```bash
mvn clean package -DskipTests
```

### Run Server

Go to chess server (cd chess-server)
```bash
java -jar target/chess-server-1.0-jar-with-dependencies.jar
```
Server starts on port 5000.

### Run Client

Go to ches-client (cd chess-client)

For windows
```bash
run-client.bat
```

For Linux
```bash
./run-chess-client.sh
```

## Game Protocol

Client-server communication uses JSON messages with structure:
```json
{
  "type": "MESSAGE_TYPE",
  "seq": 0,
  "payload": { /* message data */ }
}
```

### Key Message Types
- `LOGIN_REQUEST` / `LOGIN_SUCCESS` - Authentication
- `JOIN_QUEUE` / `GAME_START` - Matchmaking
- `MOVE` - Move exchange with time tracking
- `GAME_OVER` - Game completion with Elo updates
- `RESIGN` / `DRAW_OFFER` / `DRAW_RESPONSE` - Game actions
- `LEADERBOARD_REQUEST` - Ranking query

## Database Schema

### Users Table
- `user_id` (PK) - Auto-increment
- `username` - Unique identifier
- `password_hash` - BCrypt hash
- `avatar_id` - Avatar selection

### Player Stats
- `user_id` - Links to users
- `elo_rating` - Current rating (default: 1200)
- `total_games`, `wins`, `losses`, `draws`

### Games
- `game_id` - Auto-increment
- `white_player_id`, `black_player_id`
- `winner_id` - Null for draws
- `result_type` - RESIGNATION, TIMEOUT, DRAW_AGREEMENT, DISCONNECT
- `pgn_string` - Game record
- `played_at` - Timestamp

## Elo Rating System

Uses standard Elo formula with K-factors:
- K=32 for ratings < 2100
- K=24 for ratings 2100-2399
- K=16 for ratings ≥ 2400


## AI Engine

**Minimax with Alpha-Beta Pruning**
- Can do custom search depth
- Position evaluation based on:
  - Material count
  - Piece positioning
  - Pawn structure
  - King safety


## Configuration

### Time Controls
- Default: 10 minutes (600,000 ms) per player
- Configurable in `GameRoom` constructor

### Matchmaking
- Elo tolerance: ±200 rating points
- Wait timeout: 30 seconds (then match any format-compatible player)

### AI Difficulty
- Easy: Depth 2
- Medium: Depth 4
- Hard: Depth 6