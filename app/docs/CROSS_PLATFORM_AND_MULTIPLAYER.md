# Stellar Orion 4X — Cross-Platform (Android, Linux, Windows) & Multiplayer Architecture

## 1. Pure Kotlin Domain Core (Zero Android Dependencies)
The simulation layer (`domain/model/GameModels.kt`, `data/GameData.kt`, and `domain/engine/GameEngine.kt`) uses 100% pure Kotlin and `kotlinx.serialization`.
This enables sharing the exact same 4X simulation kernel across:
- **Android**: Jetpack Compose UI + Room SQLite persistence
- **Linux (`x86_64` / `arm64`)**: Compose Multiplatform Desktop (`jvm` target via Skiko/Vulkan/OpenGL)
- **Windows (`x86_64`)**: Compose Multiplatform Desktop (`.msi` / `.exe` via `jpackage`)

## 2. Cross-Platform Save Sync (Implemented)
In **Save / Load -> Cross-Platform JSON Sync**, players can export their full `GameState` as deterministic JSON to clipboard or file and paste/import it directly on Android, Linux, or Windows without data loss.

## 3. Multiplayer Modes
- **Hotseat Local Multiplayer (Implemented)**: Up to 4 human commanders in `TitleSetupScreen` share one campaign with automatic turn handoff privacy curtains (`HotseatHandoffDialog`) and simultaneous AI turn processing after the final commander finishes their turn.
- **Online Async / Real-Time Blueprint**: Because `GameEngine.processNextTurn` is deterministic and serializable, turns can be synced via WebSockets (`Ktor`) or REST turn-commit endpoints using the same `GameState` JSON snapshot.
