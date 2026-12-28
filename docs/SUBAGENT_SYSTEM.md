# Stellar Orion 4X — SubAgent Coordination System

## Agent-Rollen

| Agent | Zuständig | Primäre Dateien |
|---|---|---|
| **ENGINE** | Spielmechanik, Formeln, Kampf, Ökonomie, KI | GameEngine.kt, Tests |
| **DATA** | GameData-Einträge, Rassen, Techs, Gebäude, Balance | GameData.kt, GameModels.kt |
| **UI** | Screens, Dialoge, Buttons, Rendering | MainActivity.kt, GameModals.kt, ColonyScreen.kt, StarmapScreen.kt, TechShipFleet.kt, Theme.kt, Strings.kt |
| **AUDIO** | Sound-Effekte, Musik, Haptik | NativeSoundEngine.kt |
| **INFRA** | CI, Build, Deployment, Sicherheit | build.yml, LICENSE, signer.sha256, update-orion.sh |
| **MULTIPLAYER** | Protokoll, Sync, Relay, Networking | MultiplayerProtocol.kt, SyncManager.kt, RelayServer.kt |
| **DB** | Room-Datenbank, Migrationen | OrionDatabase.kt, AppPreferences.kt |

## Regeln
1. Batch = 2+ Features, 2-4 Agents parallel
2. ENGINE → DATA → UI (Reihenfolge)
3. Push nach jeder Batch (CI grün)
4. Bei Compile-Fehler → sofort reverten, nicht iterativ fixen

## Zugeteilte Phasen (autonom ausführbar)

| Agent | Phase | Features | Priorität |
|---|---|---|---|
| ENGINE+DATA | 1 | Ship Hull Upgrades, Component Gates | Hoch |
| ENGINE+DATA+UI | 2 | Senate President, Resolution Tiers, Sanctions, Denounce | Hoch |
| ENGINE+DATA | 2 | Diplomatic Hatred, Racial Government | Mittel |
| ENGINE | 4 | Explosive Damage Type, Auto-Resolve Prediction | Mittel |
| UI | 6 | Planet Rotation, Star Colors, Research Animation | Niedrig |
| ENGINE+DATA+UI | 5 | Racial Espionage, Leader Abilities | Mittel |
| INFRA | 7 | Protected Release Job (CI-only) | Niedrig |
| DB+UI | 8 | Tutorial Tooltips (context hints) | Mittel |

## Nicht autonom (braucht User)
| Feature | Blocker |
|---|---|
| Cloud Sync Account | Backend-Server nötig |
| Voice Alerts | Audio-Dateien nötig |
| Racial Music Themes | Komposition nötig |
| Workshop (Steam) | Plattform-abhängig |
