# Number Clash

Competitive 1v1 number-merging puzzle (2048-style) for Android. Phase 2 adds a **2-minute match**, simultaneous play on two boards, score-based winner, and start/end screens. Swipe on a board to move that player's tiles.

## Stack

- Kotlin, Jetpack Compose
- Modular game logic under `app/src/main/java/com/numberclash/game/`

## Modules

| Module | Role |
|--------|------|
| `BoardManager` | Grid, moves, spawns |
| `TileEngine` | Line slide + merge |
| `ScoreManager` | Merge points |
| `LocalDualBoardSession` | Two independent boards |
| `MatchTimer` | 120s countdown |
| `CompetitiveMatch` | Phase, timer, moves, winner |
| `GameManager` | App-facing match API |

## Build

Open the project in Android Studio (Ladybug or newer), sync Gradle, run on a device or emulator.

From the command line (with Android SDK and wrapper):

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## Phase 2 flow

1. **Main menu** — Start a 2:00 match.
2. **In match** — Both players swipe their boards; HUD shows timer, scores, and who is leading.
3. **Results** — Highest score wins (draw if tied). Play again or return to main menu.

## Roadmap

1. Phase 1 — Core puzzle
2. **Phase 2** — 2-minute match + winner (current)
3. Phase 3 — Milestones + card pick
4. Phase 4 — Abilities
5. Phase 5 — Polish
6. Phase 6 — Ranking
7. Phase 7 — Bluetooth multiplayer (priority before online)