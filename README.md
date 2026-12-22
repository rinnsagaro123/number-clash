# Number Clash

Competitive 1v1 number-merging puzzle (2048-style) for Android through **Phase 4**: timed matches, milestone cards, boosts, and attacks. Swipe on your board to move tiles; tap cards below your board to activate them.

## Stack

- Kotlin, Jetpack Compose
- Modular game logic under `app/src/main/java/com/numberclash/game/`

## Modules

| Module | Role |
|--------|------|
| `BoardManager` | Grid, moves, spawns, shuffle/upgrade |
| `TileEngine` | Line slide + merge (with block cells) |
| `MilestoneManager` | Per-match secret tier schedule (personal + global races) |
| `CardManager` | Card offers + inventory (max 4) |
| `AbilityManager` | Boost/attack durations and effects |
| `CompetitiveMatch` | Match flow, pause, card pick queue |
| `GameManager` | App-facing match API |

## Build

Open the project in Android Studio (Ladybug or newer), sync Gradle, run on a device or emulator.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## Match flow

1. **Main menu** — Start a 2:00 match.
2. **Play** — Both players swipe; HUD shows timer and scores.
3. **Cards** — Hidden merge tiers per match; merge **?** gifts for surprise picks; **10s** pick window. **Clock events** at **2:00, 1:30, 1:00, 0:30** (random buffs, catch-up twists; hint at 1:30). HUD shows secret counts only.
4. **Cards** — Milestone picks **activate immediately** (boosts on you, attacks on your opponent).
5. **Results** — Highest score wins; see Phase 2 rules for no-move / board-lock forfeits.

### Cards

| Boost | Effect |
|--------|--------|
| 2× Points | Double merge score for 10s |
| Quick | Chain moves without spawn between pairs for 7s |
| Upgrade | Double your highest tile |
| Lucky | Next spawn uses 4/8 instead of 2/4 |

| Attack | Effect |
|--------|--------|
| Freeze | Opponent cannot swipe for 4s |
| Block | Block a random empty cell for 7s |
| Confuse | Opponent controls reversed for 5s |
| Shuffle | Reshuffle opponent tiles (same values) |

## Roadmap

1. Phase 1 — Core puzzle  
2. Phase 2 — Timed match + winner  
3. **Phase 3** — Milestones + card selection (current)  
4. **Phase 4** — Abilities + inventory (current)  
5. Phase 5 — Polish  
6. Phase 6 — Ranking  
7. **Bluetooth 1v1 (two phones)** — RFCOMM host/client (current prototype)

### Bluetooth multiplayer (two phones)

1. Install the app on **two** Android phones.
2. Pair them in **Settings → Bluetooth** (recommended; discovery also lists bonded devices).
3. On phone A: **Bluetooth 1v1** → **Create room (host)**.
4. On phone B: **Find opponent** → tap the host in the list.
5. Both tap **Mark ready** → host taps **Start match**.
6. Each player swipes **only their board**; scores, timer, milestones, and cards are synced by the **host**.

**Permissions:** Android 12+ requests Bluetooth scan/connect/advertise at runtime.

**Note:** This build uses **Bluetooth Classic (RFCOMM)**, not internet matchmaking. Wi‑Fi hotspot can help phones stay nearby but pairing is still via Bluetooth.

### Same-device mode

**Same device · practice** remains available on the home menu for local testing on one phone.

7. Phase 7 — Online matchmaking (not implemented)