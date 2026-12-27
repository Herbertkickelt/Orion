# Migrationsplan: Von WebView (Capacitor) zu Einer 100% Nativen Android-App (Kotlin & Jetpack Compose)

Dieser Plan beschreibt die schrittweise Architektur-Migration von der bisherigen Web-basierten Capacitor-WebView-App zu einer reinen, performanten **nativen Android-App in Kotlin und Jetpack Compose** ohne jegliche Browser-Engine.

---

## 1. Architektur-Übersicht

| Schicht | Bisher (Web / Capacitor WebView) | Ziel (100% Nativ Android) |
| :--- | :--- | :--- |
| **UI-Rendering** | HTML5 / CSS3 / Tailwind (DOM in WebView) | **Jetpack Compose** (Native UI-Komponenten & Canvas) |
| **Logik & State** | TypeScript / React State | **Kotlin Coroutines & StateFlow** (ViewModel-Architektur) |
| **Datenbank & Save** | `localStorage` (JSON) | **Room Database** (SQLite / Lokale Transaktionen) |
| **Audio** | Web Audio API (`AudioContext`) | **Android `MediaPlayer` / `SoundPool`** |
| **Build-System** | Vite + npm | **Gradle & Android Studio (Kotlin DSL)** |

---

## 2. Migrations-Phasen

### Phase 1: Datenmodelle & Game-Engine in Kotlin
- Portierung des gesamten Spielzustands (`GameState`, `StarSystem`, `Planet`, `Fleet`, `Empire`) von TypeScript nach Kotlin Data Classes.
- Implementierung der Rundenlogik, KI-Runden (`ai.ts`), des Forschungsbaums und der Kampferrechnung in reinen Kotlin-Domain-Use-Cases.

### Phase 2: Lokale Persistenz (Room Database)
- Ersetzung von `localStorage` durch eine relationale Room-Datenbank mit DAO-Schnittstellen für automatische Save/Load-Slots.

### Phase 3: Native Jetpack Compose UI
- **Hauptmenü**: Willkommensbildschirm mit Rassenwahl und Kampagnen-Einstellungen in Jetpack Compose.
- **Starmap**: Interaktive Zoom/Pan-Canvas-Ansicht mit OpenGL oder Compose Graphics für Sternensysteme, Hyperlanes und Flottenanimationen.
- **Kolonie- & Schiffslabor-Ansichten**: Native Listen, Slider und Detailkarten.
- **Taktischer Kampf**: Rundenbasierter Hex-Grid-Kampf als Compose-Canvas-Komponente.

### Phase 4: Native APK Kompilierung & Optimierung
- Direktes Erstellen von Release-APK / App-Bundles (.aab) via Android Studio / Gradle mit ProGuard/R8 Code-Obfuscation und komprimierten Asset-Packs.
