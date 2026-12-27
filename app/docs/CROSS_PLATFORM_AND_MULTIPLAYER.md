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
- **LAN / Direct-IP (Implemented)**: `MultiplayerSyncManager` hosts a raw TCP room (`hostMatch`) or joins a host IP (`joinMatch`) using JSON-line `NetEnvelope` frames; lobby snapshots, chat and full `GameState` sync included.
- **Dedicated Relay Server (Implemented)**: `server/OrionRelayServer.kt` provides room-based routing (`RELAY_JOIN` with a room code, e.g. `SECTOR-7`). The first commander to claim a code becomes room host; the relay only routes envelopes inside a room and enforces the turn token (`activePlayerId`). Client entry point: `MultiplayerSyncManager.joinRelay(...)`.
- **Turn Token & Integrity**: Every `STATE_SYNC` / `TURN_COMMIT` carries a CRC32 `checksum` (`NetChecksum`); mismatching payloads are rejected on all peers. After each committed turn the token rotates round-robin through the lobby, preventing simultaneous divergent turn resolution.
