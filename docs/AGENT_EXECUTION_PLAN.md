# Autonomous SubAgent Execution Plan — Alle verbleibenden Features

## Agent-Zuordnung (alle verbleibenden roadmap items)

| Agent | Items | Phase |
|---|---|---|
| **ENGINE** | Senate President Election, Resolution Tiers, Sanctions Enforcement, Component Gates, Ship Hull Upgrades, Racial Governments, Diplomatic Hatred, Espionage Special, Leader Abilities, Liberation/Terror, Coordinated AI Warfare | 1,2,4,5 |
| **DATA** | Tech DE verification, Building DE verification, New resolution defs, Hatred pairs | 2,49 |
| **UI** | All rendering for new features, planet rotation, ship damage states, resource glow, star colors, UI transitions | 6 |
| **AUDIO** | Race jingles (done), crisis alarm (done) | done |
| **INFRA** | Protected Release Job (CI split), LICENSE | 7 |
| **MULTIPLAYER** | MP Teams, Spectator mode, Turn timer sync | 7 |
| **DB** | Migration verification | done |

## Nicht-autonom (braucht User — am Ende reporten)
- Cloud Sync Account (Backend-Server)
- Voice Alerts (Audio-Dateien)
- Racial Music Themes (Komposition)
- Workshop (Steam Integration)
- Protected Release (Environment + Secret in GitHub UI)

## Execution Order (subagent batches)

| Batch | Agents | Features | Beschreibung |
|---|---|---|---|
| S4-ENGINE | ENGINE | Senate President rotation (20 turns), Resolution Tiers (3 levels), Sanctions enforcement | Senate depth |
| S4-UI | UI | Senate president display, sanctions indicator, resolution tier labels | Senate UI |
| S4-INT | ENGINE+UI | Sanctions trade penalty wired to senate laws | Integration |
| --- | --- | --- | --- |
| S5-ENGINE | ENGINE | Diplomatic hatred enforcement (AI), racial government enforcement | Racial systems |
| S5-UI | UI | Hatred badges, government display | Racial UI |
| --- | --- | --- | --- |
| S6-COMBAT | ENGINE | Explosive damage type, auto-resolve prediction | Combat |
| S6-UI | UI | Combat preview for auto-resolve, explosion polish | Combat UI |
| --- | --- | --- | --- |
| S7-ENGINE | ENGINE | Leader abilities (racial leader pools) | Leaders |
| S7-DATA | DATA | Racial leader catalog entries | Leader data |
| --- | --- | --- | --- |
| S8-ENGINE | ENGINE | Liberation/Terror conquest policy choice | Conquest depth |
| S8-UI | UI | Conquest policy dialog | Conquest UI |
| --- | --- | --- | --- |
| S9-UI | UI | Planet rotation animation, star spectral colors, resource glow | Graphics |
| --- | --- | --- | --- |
| S10-INFRA | INFRA | Protected release job CI split | Security |
| --- | --- | --- | --- |
| S11-MP | MULTIPLAYER | MP Teams, Spectator mode, Turn timer enforcement | MP depth |
| --- | --- | --- | --- |
| FINAL | ALL | Verification: compile, tests, push, report | Wrap-up |

## Push-Zyklen
- Nach S4: Push (Senate + Sanctions)
- Nach S5+S6: Push (Racial + Combat)
- Nach S7+S8: Push (Leaders + Conquest)
- Nach S9: Push (Graphics)
- Nach S10+S11: Push (Infra + MP)
- FINAL: Push (Verification)
