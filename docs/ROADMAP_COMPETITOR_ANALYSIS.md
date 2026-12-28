# Stellar Orion 4X — Konkurrenz-Analyse & Roadmap (50 Themen)

Vergleich mit den Top-10-Konkurrenzprodukten im Space-4X-Genre:
**MoO 2, Stellaris, Endless Space 2, Galactic Civilizations IV, Distant Worlds 2,
Master of Orion (2016), Age of Wonders: Planetfall, Stars in Shadow,
Interstellar Space: Genesis, Slipways.**

Sortierung: S-Tier (Kern-Gameplay, höchste Wirkung) → A-Tier (wichtige Systeme)
→ B-Tier (UX & Polish) → C-Tier (Infrastruktur & Langfrist). Status-Vermerke:
✅ vorhanden, 🔶 teilweise, ❌ fehlt.

---

## S-Tier — Kern-Gameplay-Tiefe (höchste Priorität)

| # | Thema | Maßstab (Konkurrenz) | Status |
|---|---|---|---|
| 1 | **Diplomatie-Verträge**: Handelsabkommen, Forschungspakt, NAP, Allianzen, Kriegserklärung mit Casus Belli, Reputation/Kredibilität | Stellaris, ES2, MoO2 | ✅ Kern implementiert: 4 Vertragsarten, KI-Angebote, Verrat mit Galaxie-Reputation; fehlt noch: Vertragshandel (Verträge gegen Zugeständnisse), Drohungen |
| 2 | **Taktischer Kampf mit Richtungsschilden & Schiffsorientation**: 5-Punkte-Schilde, Rückzug, Sonderbefehle pro Schiff | MoO2 (Benchmark) | ✅ Kern implementiert: 4 Richtungsschilde (Heck = halbe Stärke), freie Drehung pro Runde, Nasen-Marker + Schildbögen im HUD, Treffer melden getroffene Seite; fehlt: 6-Seiten-Schilde für große Rümpfe, Rückzugs-Duelle |
| 3 | **Asymmetrische Rassen-Mechaniken**: jede Fraktion verändert REGELN | MoO2, Stellaris, ES2 | ✅ 25 Doctrinen implementiert: 8 (Batch N) + 17 neue — Terran-Diplomatie, Mechanoid-EMP-Immunität, Psilon-Forschung, Syndicate/Aurelia-Handel, Solarix-Tempo, Vespera-Spionage, Kaelor-Garnison, Ignis-Gießereien, Chronos-Präzision, Nexis-Fabriken, Valkyria-Panzer, Synapse-Wachstum, Xeno-Graft-Härte, Tachyon-Blockadeimmunität, Helios-Solar, Obsidian-Unterhalt; Übrige: CUSTOM (Punktkauf) |
| 4 | **Spionage & Infiltration**: Agenten ausbilden, Tech-Diebstahl, Sabotage, Gegen-spionage, Aufdeckungsrisiko | MoO2, GC4, Stellaris | ✅ Kern implementiert: 4 Missionen + Agenten-Ausbildung (bis 5 Agenten: +10% Erfolg je Agent), Gegenspionage (Ziel-Netzwerk kann Aufdeckung erzwingen → Beziehungsschaden), KI-Spionage-Operationen gegen den Spieler mit Aufdeckungs-Meldungen; fehlt: Doppelagenten |
| 5 | **Galaktischer Rat mit Abstimmungen**: Resolutionen (Handelsembargo, Friedens-zwang), Ratspräsident, Vetorechte | MoO2 OGC | ✅ Kern implementiert: 7 Resolutionen mit Effekt-Gesetzen, kolonialbasierte Stimmgewichte, Ratspräsident (2x Gewicht), KI-Abstimmungsverhalten, Auto-Auflösung; fehlt: harte Vetos, Sanktionen gegen Einzelne |
| 6 | **Endgame-Krisen mit Drama**: Extragalaktischer Invasor, Maschinen-Aufstand, Bürgerkrieg — zwingt zu Koalitionen | Stellaris, GC4 | ✅ Kern implementiert: Void-Purge-Krise + Antares-Inkursion (Story-Arc), Koalitions-Dynamik: Bedrohung zwingt alle Imperien in Nichtangriffspakte +25 Beziehung (ohne Victory-Trigger); fehlt: koordinierte KI-Kriegsführung |
| 7 | **Handel & zivile Wirtschaft**: Handelsrouten zwischen Imperien, Frachter, Zoll, Schwarzer Markt | DW2, Stellaris | ✅ Kern implementiert: bilaterale Routen mit beziehungsabhängigem Wert (25+Rel/4 BC), Routen-Kapazität (2 + 1 pro 3 Kolonien), Galaktischer Markt vorhanden; fehlt: Frachter-Einheiten |
| 8 | **Tech-Trading & Schrott-Salvage**: Forschung handeln, Wracks bergen für Einmal-Techs | MoO2, ISG | ✅ Kern implementiert: Tech-Kauf/Verkauf über den Technologie-Markt im Diplomatie-Tab (Preis abhängig von Beziehung + Verkäufer-Doctrine: SCIENTIST +25%, TRADER −10%, AGGRESSOR +40% und nur ab Rel 50), KI bietet Tech-Sales als Angebote an; fehlt: Wrack-Salvage |
| 9 | **Rassen-Übergreifende Population**: Fremde Pops in Kolonien, Migration, Assimilation, Cloning | MoO2, Stellaris | ✅ Kern implementiert: interne Migration (vorhanden) + Assimilation: besetzte Kolonien mit Moral ≥ 50 wandeln fremde Pops in eigene Spezies um (15%/Runde); fehlt: Cloning beyond Klonierungs-Queue |
| 10 | **FTL-Vielfalt**: Wurmloch-Löcher im Hyperlanen-Netz, Sprungbruch-Ausnahmen, Gate-Bau | Stellaris, ES2 | ✅ Kern implementiert: Wurmlöcher (1-Runden-Transit, alle Fraktionen) + **Wurmloch-Tor als Bauwerk** (prop_11, 400 BC): Flotten springen zwischen eigenen Toren in 1 Runde (Spieler-Dispatch, Auto-Explore & KI); fehlt: Gate-zu-Gate-Fernzielung über mehrere Tore |
| 11 | **Planeten-Invasion-Tiefe**: Bodentruppen rekrutieren, Ausrüstung, Taktiken | MoO2 | ✅ Kern implementiert: 3 Taktiken + Bombardement (vorhanden), Kriegsakademie (+25% Garnison, const_31), Ausrüstungs-Fondierung (400 BC → +20 Elite-Squads, −1 Verlust/Runde); fehlt: Befreiungs-/Terror-Mechanik |
| 12 | **Raummonster & Wächter**: Guardian of Orion, Amöben, Kristall-Schwärme als Risiken/Chancen | MoO2, Stellaris | ✅ Kern implementiert: Guardian of Orion (PWR 180/2500 BC) + 2 Zufalls-Wächter, Flottenvernichtung bei Unterlegenheit, Kolonisierungs-Sperre, KI meidet schwache Ziele, Map-Marker (Android + Desktop); fehlt: taktische Wächter-Kämpfe, wandernde Monster |
| 13 | **Story-Arcs & Questketten**: Fraktions-Kampagnen mit Entscheidungen über 50+ Runden | ES2 (Faction Quests) | ✅ Kern implementiert: Story-Arc „Der Antares-Schlüssel" (4 Stufen: 3 Anomalien vermessen → Wächter töten → 3 Verträge → 6 Kolonien, je 500–1000 BC Belohnung, Öffnet das Antares-Portal); fehlt: mehrere parallele Arcts, Fraktions-spezifische Ketten |
| 14 | **Antares-Attacken**: periodische Invasionen aus dem Antares-Portal, Belohnungs-Tech | MoO2 | ✅ Kern implementiert: Wellen alle 8 Runden nach Arc-Abschluss (PWR 100+40/Welle), Sieg → BC-Salvat, jede 2. Welle → dauerhafte Antares-Tech (+10% Kampf); Niederlage → Kolonialüberfall; fehlt: taktische Portal-Schlacht |
| 15 | **Artefakte & Vorläufer-Ruinen**: einmalige Mega-Boni beim Survey | MoO2 (Artifacts), ISG | ✅ Kern implementiert: 6 Artefakte mit permanenten Imperiums-Boni (Schild/Krieg/Hort/Prod/Forschung/Wachstum), 30% Fundchance pro Anomalie-Scan, 40% bei Wächtertötung, Codex-Fundstatus DE/EN |

## A-Tier — Wichtige Systeme (zweite Priorität)

| # | Thema | Maßstab | Status |
|---|---|---|---|
| 16 | **Helden/Admiral-Talente mit Meta-Progression** über Kampagnen (Rogue-like) | ES2, ISG | ✅ Kern implementiert: Admiral-Talente (Batch K) + **Meta-Progression**: Room-Tabelle meta_stats (Migration v2→v3, Saves bleiben), Codex-Tab „Meta" mit Kampagnen gesamt/gewonnen/Win-Rate/Trophäen; Tutorial aktiv bei erster Kampagne |
| 17 | **Moral/Unruhe & Sklaverei**: eroberte Pops rebellieren, Polizei-Edikte | MoO2 | ✅ Kern implementiert: Occupied-Flag bei Eroberung, Unruhe-Events (20%/Runde −8 Moral), Aufstände bei Moral < 25 (Garnison unterdrückt oder Pop-Verluste), Occupation-Drills-Edikt (+20% Prod, −12 Moral auf besetzten Welten) |
| 18 | **Flottenkommando-Punkte & Führungslimit**: verhindert Flotten-Spam | MoO2 | ✅ implementiert: Kapazität 20 + 5/Kolonie, Kriegsschiffe darüber kosten +3 BC Unterhalt each, Fleet-Screen zeigt KOMMANDO x/y mit Over-Limit-Warnung |
| 19 | **Strategische Ressourcen**: Exotic Materials schalten Schiffskomponenten frei | Stellaris, GC4 | ✅ Kern implementiert: Neutronium/Xenon/Antimatter-Vorkommen auf Planeten (Trickle 2/Runde, +1 auf ULTRA_RICH), UI in Kolonie/Inspector; fehlt: Komponenten-Gates an Vorkommen koppeln |
| 20 | **Megastruktur-Ökonomie**: Dyson-Sphäre, Ringwelt mit Bau-Fortschritt über Ären | Stellaris, GC4 | ✅ Era-Projekte implementiert: erneutes Queuen einer fertigen Struktur = nächste Ära-Stufe (eskalierte Kosten), Name zeigt „[Stage n]", Output ×Stufe für Dyson/Nexus/Titan/Ringwelt |
| 21 | **Auto-Kampf-Simulation** mit vorhersehbarem, fairem Ergebnis + Kampfvorschau | MoO2 Auto-Combat | ✅ implementiert: Gefechts-Vorschau vor jeder Kriegserklärung (eigene Stärke vs. Feindstärke inkl. Garnison/Starbase, Urteil GÜNSTIG/UMKÄMPFT/SELBSTMORD); fehlt: Vorschau für Auto-Auflösung ohne Taktikkampf |
| 21 | **Auto-Kampf-Simulation** mit vorhersehbarem, fairem Ergebnis + Kampfvorschau | MoO2 Auto-Combat | ✅ implementiert: Gefechts-Vorschau vor jeder Kriegserklärung (eigene Stärke vs. Feindstärke inkl. Garnison/Starbase, Urteil GÜNSTIG/UMKÄMPFT/SELBSTMORD); fehlt: Vorschau für Auto-Auflösung ohne Taktikkampf |
| Q | **Automatisches Forschen & Bauen mit Schwerpunkt** (nutzeranfragt) | MoO2 Auto-Governor | ✅ implementiert: Auto-Forschung (leere Projektwahl → günstigste Tech passend zur Direktive, manuelle Wahl überschreibt jederzeit) + Auto-Governor-Bau mit Empire-Build-Focus (Balanced wechselt Gebäude/Schiffe, Infrastruktur = günstigstes Gebäude zuerst, Militär = Zerstörer, Kolonisation = Kolonieschiff zuerst), Fokus-Chips in der Kolonie-Ansicht (DE/EN), MP-synced |
| 22 | **KI-Persönlichkeiten sichtbar**: Aggressor/Händler/Wissenschaftler mit erkennbarem Verhalten & Diplomatie-Stil | Stellaris, MoO2 | ✅ implementiert: 5 Doctrinen (Aggressor/Trader/Wissenschaftler/Diplomat/Expansionist) mit messbaren Effekten (Kriegsschwelle ±20, Angebots-Frequenz ×0.5–1.5, Handel +10%) + Anzeige im Diplomatie-UI (DE/EN) |
| 23 | **Terraforming-Stufen & Planeten-Spezialisierung** (Fabrikwelt/Forschungswelt) | MoO2, GC4 | ✅ Spezialisierung implementiert: Fabrikwelt (+25% Prod), Forschungswelt (+25% RP), Handelszentrum (+15 BC) mit Umschalter; Terraforming-Queue bereits vorhanden |
| 24 | **Grenzen & Outpost-Expansion**: Einfluss-Zonen, Outposts auf leeren Systemen | GC4, Stellaris | ✅ Kern implementiert: Outposts (vorhanden) + **Border Creep**: Kultur fließt in Nachbar-Systeme ab, bei 60+ Einfluss und Führung wird das System automatisch als Grenz-Außenposten beansprucht (Chronik-Meldung); fehlt: kartografische Grenzlinien |
| 25 | **Victory-Refinement**: Diplomatie-Sieg per Rat, Wissens-Sieg, Besitz-Sieg mit Anteils-% | MoO2, Stellaris | ✅ mehrere Pfade vorhanden |
| 26 | **Replay & Statistik-Grafiken**: Pop/Forschung/Produktion-Verlauf pro Imperium | Stellaris, GC4 | ✅ Kern implementiert: Score-Verlaufskurven aller Imperien pro Runde (bis 240 Runden History) im Codex-Tab „Charts"; fehlt: Replay-Playback |
| 27 | **Datgetriebene Moddbarkeit**: Engine datenbasiert, kein Mod-Ordner | Stellaris (Kläranlage der Genrefähigkeit) | ✅ Kern implementiert: Mod-Ordner `<externalFiles>/mods/*.json` — ModPacks überschreiben Techs/Gebäude per ID oder hängen neue Techs an (techs/buildings Schema, DE-Felder unterstützt), geladen beim App-Start mit Banner; fehlt: UI-Mod-Manager, eigene Events |
| 28 | **Tutorial-Kampagne** (geführte 10 Runden) + Kontext-Hilfe überall | Stellaris, ES2 | ✅ Kern implementiert: First-Steps-Tutorial (auto bei erster Kampagne, 4 Ziele: 2. Kolonie → Forschung (+200 BC) → Fabrik → Flotten-Entsendung (+300 BC)), Ziele-Dialog DE/EN mit Bestätigung, Fortschritt im State (MP-synced); fehlt: kontextuelle Hilfe-Tooltips überall |
| 29 | **In-Game-Enzyklopädie mit Querverweisen** (Codex vertiefen: „Wer hat X?") | MoO2, Stellaris Wiki-Ersatz | 🔶 Codex vorhanden, Querverweise fehlen |
| 30 | **Leistungs-Schutz für Spätspiel**: 200-Runden-Perf-Test im CI | DW2-Kritikpunkt | ✅ implementiert: LateGameBenchmarkTest — 200 Runden grosse Galaxie mit 7 KI (Seed), Zeitbudget 120s, + Save-Roundtrip-Checksum-Test; läuft automatisch im :core:test CI-Job |

## B-Tier — UX & Polish

| # | Thema | Maßstab | Status |
|---|---|---|---|
| 31 | **Cross-Planet-Bau-Queue**: eine globale Queue für alle Welten | GC4 | ✅ implementiert: Imperiale Queue (max 8, MP-synced) in der Kolonie-Ansicht — Schnell-Add-Chips (Fabrik/Lab/Kolonieschiff/Zerstörer), Clear-Button, Live-Anzeige; Engine: untätige Kolonien ziehen Queue-Items automatisch bei der Rundenverarbeitung, Chronik protokolliert jede Zuweisung |
| 32 | **Flotten-Manager**: Verstärkung-Button, Merge-Vorlagen, Sammelpunkt | Stellaris | ✅ Kern vertieft: Manager-Übersicht (Task Forces/Schiffe/Idle-Count), **Umbenennen-Dialog** pro Flotte, Rally/Scrap/Sync (vorhanden); fehlt: Sammelpunkt-System |
| 33 | **Benachrichtigungs-Zentrale**: aufgeschobene Meldungen, Filter, „Später erledigen" | Stellaris | ✅ Snooze implementiert: Uhr-Button pro Meldung (+5 Runden, MP-synced, resurfaces automatisch), Kriegs-/Blockade-Filter per Farbe; fehlt: „Später erledigen"-Wiedervorlagespezifik je Aktion |
| 34 | **Hotkeys & Power-User-Steuerung**: Tastatur-Navigation, Schnellbefehle | alle PC-4X | ✅ Kern implementiert: Hardwaretastatur — N Runde, 1-6 Tabs, M Mehrspieler, C Codex, S Optionen, P Fotomodus; Übersicht in den Optionen (DE/EN); fehlt: volle Maus+Tastatur-Kombos |
| 35 | **Galaxie-Generator-Optionen**: Alter, Anomalie-Dichte, Monster an/aus, Ressourcen-Reichtum | Stellaris, ISG | ✅ Kern implementiert: Wurmlöcher an/aus, Wächter an/aus, Anomalie-Dichte OFF/NORMAL/HIGH (Umschalter) in den Kampagnen-Parametern; fehlt: Ressourcen-Reichtum-Regler, Galaxie-Alter |
| 36 | **Kart-Overlays erweitern**: Ressourcen-, Sicherheits-, Bevölkerungs-Dichte-Ansicht | GC4 | ✅ implementiert: 7 Overlays (Standard/Sensoren/Handel/Grenzen + Neu: Ressourcen-Ringe nach Reichtum, Bevölkerungs-Heatmap, Sicherheits-Ringe grün/rot) |
| 37 | **Audio-Tiefe**: pro-Rasse-Themes, taktische Kampf-Musik, Voice-Alerts | MoO2 (Remaster), ES2 | ✅ Kern implementiert: 4 neue Signatur-Klaenge (Espionage-Stinger, Senats-Gong, Krisen-Sirene x3, Discovery-Arpeggio) an Ereignisse/Invasionen/Krisen gekoppelt + Haptik; fehlt: pro-Rasse-Themes, Voice |
| 38 | **Farbblind-Modus & Symbol-Unterscheidung** | moderne UX | ✅ implementiert: Einstellungen → Farbblind-freundliche Signale (Okabe-Ito Himmelblau/Zinnober statt Grün/Rot, global wirksam) |
| 39 | **Achievement-Meta mit hart zu bekommenden Trophaeen** | Stellaris, Paradox | ✅ implementiert: 6 harte Trophaeen mit Engine-Pruefung pro Runde — Solo Vanguard (7 KI auf HARD schlagen), Orion's Bane (Wachter von Orion toeten), Stellar Overlord (30 Kolonien), Omniscient Mind (40 Techs), Merchant Prince (4 Handelsrouten), Antares Champion (4 Wellen) |
| 40 | **Screenshot/Fotomodus mit HUD-Frei** | Stellaris, ES2 | ✅ implementiert: Fotomodus (Taste P oder Optionen) blendet Top-Bar/Navigation/Banner aus, nur Karteninhalt mit dezentem Exit-Button; Hardware-Hotkeys N/1-6/M/C/S ebenfalls aktiv |

## C-Tier — Infrastruktur & Langfrist

| # | Thema | Maßstab | Status |
|---|---|---|---|
| 41 | **MP: Rejoin & Resync** bei Verbindungsabbruch (Zustand neu anfordern) | Stellaris MP | ✅ implementiert: RESYNC_REQUEST-Protokoll — wiederverbindende Clients fordern nach HELLO automatisch den aktuellen State an; Host (Android + Desktop + Relay-Raum) antwortet mit checksum-geprüftem STATE_SYNC inkl. Sitz-Zuweisung |
| 42 | **MP: Teams & Allianz-Sieg, Zuschauer-Modus** | alle 4X-MP | ❌ fehlend |
| 43 | **MP: Zug-Timer & Async-Pausen-Spiel** (Play-by-Email-Stil) | zivilisierte MP-Runden | ✅ Kern implementiert: Zug-Timer OFF/60/180/300s in den Kampagnen-Parametern (synced), Countdown-Chip in der Top-Bar (rot < 30s), Auto-Auflösung bei Ablauf mit Chronik-Eintrag; pausiert bei Dialogen/Kämpfen |
| 44 | **Determinismus-Validierung**: Seed-basierter CI-Test (gleicher Seed = gleiche 200 Runden) | Paradox-Standards | ✅ implementiert: seedbare Engine-RNG (alle 54 Zufallsquellen) + deterministische IDs; CI-Test prüft 30-Runden-Kampagne auf identische Checksums (UUID-Desync-Bug gefunden & behoben) |
| 45 | **Controller/Steam-Deck-Support** | Stellaris | ❌ fehlend |
| 46 | **Save-Kompatibilitäts-Migration** (alte Saves auto-upgraden bei Feature-Release) | Paradox | ✅ abgesichert: destructive Migration nur noch bei Downgrade — Upgrades ohne Migration crashen in Dev statt Saves zu löschen |
| 47 | **Cloud-Sync-Account** (optional, geräteübergreifend ohne manuelles JSON) | moderne Erwartung | 🔶 JSON-Sync manuell vorhanden |
| 48 | **Mod-Ordner & Workshop-Anbindung** | Stellaris | ❌ fehlend |
| 49 | **Übersetzung der Spieldaten** | zivilisierte Localisierung | ✅ abgeschlossen: 211 Techs, 14 Gebäude, 29 Rassen + Unterarten, 10 Ereignisse + Optionen DE; Chronik-Engine-Meldungen bleiben bewusst EN (Determinismus/Tests) |
| 50 | **Szenario-Editor & Custom-Maps** (Galaxien teilen, Start-Szenarien) | GC4, alte MoO2-Community-Tools | ❌ fehlend |

---

## Empfohlene Reihenfolge (Impact × Aufwand)

1. **Diplomatie-Verträge (#1)** — größtes sichtbares Feature-Loch, mittlerer Aufwand
2. **Spionage (#4)** —Genre-Erwartung „MoO2-artig", hoher Wiedererkennungswert
3. **Galaktischer Rat (#5)** — UI existiert, Mechanik halbfertig → schneller Win
4. **Richtungsschilde (#2)** — macht den taktischen Kampf zur echten Tiefe
5. **Wurmloch-Objekte (#10) + Wächter (#12)** — Map-Content-Sprint
6. **Tech-Trading (#8)** — nach #1 natürliche Erweiterung des Diplo-Systems
7. **MP-Rejoin (#41)** — robuster direkter Modus → Turnier-tauglich
8. **Rassen-Mechaniken (#3)** — Differenzierung vs. Stellaris schärfen
9. Statistik-Grafiken (#26) + Tutorial (#28) — Neuling-Retention
10. Moddbarkeit (#27, #48) — Community-Aufbau langfristig
