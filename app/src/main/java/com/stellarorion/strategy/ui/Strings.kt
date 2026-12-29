package com.stellarorion.strategy.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.stellarorion.strategy.domain.model.AiPersonality
import com.stellarorion.strategy.domain.model.HudThemeMode
import com.stellarorion.strategy.domain.model.MapOverlayMode
import com.stellarorion.strategy.domain.model.PlanetSpecialization

/**
 * Centralized UI strings. Static chrome (navigation, dialogs, settings, buttons)
 * is localized; dynamic game data (race names, tech names, chronicle entries)
 * remains English data content.
 */
data class AppStrings(
    // ===== Common =====
    val ok: String,
    val cancel: String,
    val close: String,
    val on: String,
    val off: String,
    val status: String,
    // ===== Tabs =====
    val tabStarmap: String,
    val tabColonies: String,
    val tabResearch: String,
    val tabShipyard: String,
    val tabFleets: String,
    val tabDiplomacy: String,
    // ===== Top bar =====
    val turn: String,
    val nextTurn: String,
    val chronicleLog: String,
    val codexThemes: String,
    val settings: String,
    val quitToTitle: String,
    val soundOn: String,
    val soundOff: String,
    val multiplayer: String,
    val saveLoadSync: String,
    // ===== Settings dialog =====
    val settingsTitle: String,
    val sectionLanguage: String,
    val sectionAudio: String,
    val sectionInterface: String,
    val sectionGameplay: String,
    val language: String,
    val sound: String,
    val hudAccent: String,
    val mapOverlay: String,
    val uiScale: String,
    val uiScaleDesc: String,
    val autosave: String,
    val autosaveDesc: String,
    val autosaveInterval: String,
    val confirmEndTurn: String,
    val confirmEndTurnDesc: String,
    val animations: String,
    val animationsDesc: String,
    val haptics: String,
    val hapticsDesc: String,
    val resetDefaults: String,
    // Enum labels
    val themeObsidian: String,
    val themeAmber: String,
    val themeEmerald: String,
    val themeCrimson: String,
    val overlayStandard: String,
    val overlaySensors: String,
    val overlayTrade: String,
    val overlayBorders: String,
    val overlayResources: String,
    val overlayPopulation: String,
    val overlaySecurity: String,
    val scaleCompact: String,
    val scaleStandard: String,
    val scaleLarge: String,
    val every5Turns: String,
    val every10Turns: String,
    val every25Turns: String,
    // ===== End turn confirm =====
    val confirmTurnTitle: String,
    val confirmTurnText: String,
    val endTurnNow: String,
    // ===== Title / campaign setup =====
    val empireName: String,
    val leader: String,
    val campaignParameters: String,
    val galaxyScale: String,
    val galaxyTopology: String,
    val difficulty: String,
    val researchRules: String,
    val launchCampaign: String,
    val customRaceArchitect: String,
    val savedTemplates: String,
    val saveCustomTemplate: String,
    val saveGame: String,
    val overwrite: String,
    val load: String,
    // ===== Save / Load =====
    val saveLoadTitle: String,
    val slotLabel: String,
    val crossSync: String,
    val copyJson: String,
    val pasteJsonLabel: String,
    val importJson: String,
    val copiedToClipboard: String,
    val campaignImported: String,
    // ===== Multiplayer =====
    val mpTitle: String,
    val mpSubtitle: String,
    val commanderName: String,
    val hostRelayIp: String,
    val portLabel: String,
    val hostRoom: String,
    val joinIp: String,
    val joinRelayRoom: String,
    val roomCodeLabel: String,
    val relayHint: String,
    val disconnectSession: String,
    val subspaceChat: String,
    val connectedCommanders: String,
    val messageHint: String,
    val turnToken: String,
    val yourMove: String,
    val nearbyDevices: String,
    val scanningNearby: String,
    val scanAgain: String,
    val scanStop: String,
    val scanHint: String,
    val tapToJoin: String,
    // ===== Dialogs =====
    val hotseatHandoff: String,
    val hotseatContinue: String,
    val turnDigest: String,
    val continueCmd: String,
    val victory: String,
    val defeat: String,
    val built: String,
    // ===== Screens =====
    val noColonies: String,
    val imperialColonies: String,
    val workforceEcology: String,
    val constructionQueue: String,
    val sectorDirectory: String,
    val unsurveyedSystem: String,
    val dispatchFleetTo: String,
    val researchPact: String,
    val breakTreaty: String,
    val proposalTitle: String,
    val proposalAccept: String,
    val proposalDecline: String,
    val senatePresident: String,
    val yourVoteWeight: String,
    val voteAye: String,
    val voteNay: String,
    val researchDirective: String,
    val researching: String,
    val locked: String,
    val shipyardDesigner: String,
    val equippedModules: String,
    val shipSystems: String,
    val savedBlueprints: String,
    val activeArmadas: String,
    val galacticSenate: String,
    val treasuryMarket: String,
    val foundOutpost: String,
    val outpostFound: String,
    val colonyFocus: String,
    val techMarket: String,
    val buyLabel: String,
    val sellLabel: String,
    val trainAgent: String,
    val commandPoints: String,
    val colorblind: String,
    val colorblindDesc: String,
    val statisticsTitle: String,
    val notificationsTitle: String,
    val bellDesc: String,
    val previewTitle: String,
    val previewYourStrength: String,
    val previewEnemyStrength: String,
    val previewFavorable: String,
    val previewRisky: String,
    val previewSuicide: String,
    val previewBegin: String,
    val previewCancel: String,
    val noAlerts: String,
    val talentTitle: String,
    val talentPick: String,
    val resyncAwaiting: String,
    val resyncRequests: String,
    val tutorialTitle: String,
    val tutorialObjective: String,
    val tutorialAck: String,
    val photoMode: String,
    val photoModeDesc: String,
    val photoExit: String,
    val hotkeysDesc: String
) {
    fun themeLabel(mode: HudThemeMode): String = when (mode) {
        HudThemeMode.OBSIDIAN_CYAN -> themeObsidian
        HudThemeMode.IMPERIAL_AMBER -> themeAmber
        HudThemeMode.BIO_EMERALD -> themeEmerald
        HudThemeMode.CRIMSON_WAR -> themeCrimson
    }

    fun overlayLabel(mode: MapOverlayMode): String = when (mode) {
        MapOverlayMode.STANDARD -> overlayStandard
        MapOverlayMode.SENSORS -> overlaySensors
        MapOverlayMode.TRADE -> overlayTrade
        MapOverlayMode.DIPLOMACY -> overlayBorders
        MapOverlayMode.RESOURCES -> overlayResources
        MapOverlayMode.POPULATION -> overlayPopulation
        MapOverlayMode.SECURITY -> overlaySecurity
    }

    fun autosaveLabel(interval: AutosaveInterval): String = when (interval) {
        AutosaveInterval.EVERY_5 -> every5Turns
        AutosaveInterval.EVERY_10 -> every10Turns
        AutosaveInterval.EVERY_25 -> every25Turns
    }
}

val EnglishStrings = AppStrings(
    ok = "OK", cancel = "Cancel", close = "Close", on = "On", off = "Off", status = "Status",
    tabStarmap = "Starmap", tabColonies = "Colonies", tabResearch = "Research",
    tabShipyard = "Shipyard", tabFleets = "Fleets", tabDiplomacy = "Diplomacy",
    turn = "Turn", nextTurn = "Next Turn", chronicleLog = "Chronicle Log",
    codexThemes = "Codex & Themes", settings = "Settings", quitToTitle = "Quit to Title",
    soundOn = "Sound: On", soundOff = "Sound: Off", multiplayer = "Multiplayer",
    saveLoadSync = "Save / Load / Sync",
    settingsTitle = "SETTINGS", sectionLanguage = "Language", sectionAudio = "Audio",
    sectionInterface = "Interface", sectionGameplay = "Gameplay",
    language = "Language", sound = "Sound", hudAccent = "HUD Accent",
    mapOverlay = "Map Overlay", uiScale = "Text Scale",
    uiScaleDesc = "Scales in-game text for readability",
    autosave = "Autosave", autosaveDesc = "Snapshot to save slot 0 (Auto)",
    autosaveInterval = "Autosave Interval",
    confirmEndTurn = "Confirm End of Turn",
    confirmEndTurnDesc = "Ask before resolving the next round",
    animations = "Animations", animationsDesc = "Nebula shader & planet motion",
    haptics = "Haptic Feedback", hapticsDesc = "Vibration on turns & battles",
    resetDefaults = "Reset to Defaults",
    themeObsidian = "Obsidian Cyan", themeAmber = "Imperial Amber",
    themeEmerald = "Bio Emerald", themeCrimson = "Crimson War",
    overlayStandard = "Standard", overlaySensors = "Sensors",
    overlayTrade = "Trade", overlayBorders = "Borders",
    overlayResources = "Resources", overlayPopulation = "Population", overlaySecurity = "Security",
    scaleCompact = "Compact (90%)", scaleStandard = "Standard (100%)", scaleLarge = "Large (115%)",
    every5Turns = "Every 5 turns", every10Turns = "Every 10 turns", every25Turns = "Every 25 turns",
    confirmTurnTitle = "End of Turn",
    confirmTurnText = "Resolve the next round now? AI empires and ongoing battles will be processed.",
    endTurnNow = "End Turn",
    empireName = "Empire Name", leader = "Leader", campaignParameters = "CAMPAIGN PARAMETERS",
    galaxyScale = "Galaxy Scale", galaxyTopology = "Galaxy Topology",
    difficulty = "Difficulty", researchRules = "Research Rules",
    launchCampaign = "LAUNCH GALACTIC CAMPAIGN",
    customRaceArchitect = "CUSTOM RACE POINT-BUY ARCHITECT",
    savedTemplates = "SAVED TEMPLATES", saveCustomTemplate = "Save Custom Template",
    saveGame = "Save Game", overwrite = "Overwrite", load = "Load",
    saveLoadTitle = "CAMPAIGN ARCHIVES & SYNC", slotLabel = "Slot",
    crossSync = "Cross-Platform JSON Sync (Android / Linux / Windows)",
    copyJson = "Copy Campaign JSON to Clipboard",
    pasteJsonLabel = "Paste Cross-Platform Campaign JSON",
    importJson = "Import JSON Campaign",
    copiedToClipboard = "Campaign JSON copied to clipboard",
    campaignImported = "Campaign imported from JSON",
    mpTitle = "MULTIPLAYER — LAN, RELAY & DIRECT-IP",
    mpSubtitle = "Cross-platform TCP (Android • Linux • Windows) — LAN, Direct-IP or dedicated Relay",
    commanderName = "Commander Name", hostRelayIp = "Host / Relay IP", portLabel = "Port",
    hostRoom = "Host Room", joinIp = "Join IP", joinRelayRoom = "Join Relay Room",
    roomCodeLabel = "Room Code (e.g. SECTOR-7)",
    relayHint = "Relay: first commander with a room code hosts; turn token rotates automatically.",
    disconnectSession = "Disconnect Session", subspaceChat = "SUBSPACE CHAT",
    connectedCommanders = "CONNECTED COMMANDERS", messageHint = "Message...",
    turnToken = "Turn Token", yourMove = "YOUR MOVE",
    nearbyDevices = "DIRECT — NEARBY DEVICES", scanningNearby = "Scanning local network...",
    scanAgain = "Scan", scanStop = "Stop",
    scanHint = "Open this dialog on the second device. The hosting room appears here automatically (same WLAN) — no server, no IP entry needed.",
    tapToJoin = "Tap to join",
    hotseatHandoff = "HOTSEAT COMMAND HANDOFF", hotseatContinue = "Take Command",
    turnDigest = "COMMAND DIGEST", continueCmd = "Continue",
    victory = "VICTORY", defeat = "DEFEAT", built = "Built",
    noColonies = "No controlled colonies remaining.",
    imperialColonies = "IMPERIAL COLONIES", workforceEcology = "WORKFORCE & PLANETARY ECOLOGY",
    constructionQueue = "CONSTRUCTION QUEUE", sectorDirectory = "SECTOR DIRECTORY",
    unsurveyedSystem = "UNSURVEYED SYSTEM", dispatchFleetTo = "DISPATCH FLEET TO",
    researchDirective = "RESEARCH DIRECTIVE", researching = "RESEARCHING", locked = "LOCKED",
    researchPact = "Research Pact (+8% RP)", breakTreaty = "Break Treaties",
    proposalTitle = "DIPLOMATIC PROPOSAL", proposalAccept = "Accept", proposalDecline = "Decline",
    senatePresident = "Council President", yourVoteWeight = "Your vote weight",
    voteAye = "Vote AYE", voteNay = "Vote NAY",
    shipyardDesigner = "IMPERIAL SHIPYARD DESIGNER", equippedModules = "EQUIPPED MODULES",
    shipSystems = "AVAILABLE SHIP SYSTEMS & SPECIAL MODULES",
    savedBlueprints = "SAVED IMPERIAL BLUEPRINTS", activeArmadas = "ACTIVE IMPERIAL ARMADAS",
    galacticSenate = "GALACTIC SENATE COUNCIL", treasuryMarket = "TREASURY, TAXATION & GALACTIC MARKET",
    foundOutpost = "Found Outpost (colony ship)", outpostFound = "OUTPOST", colonyFocus = "COLONY FOCUS",
    techMarket = "TECH MARKET", buyLabel = "Buy", sellLabel = "Sell",
    trainAgent = "Train Agent (300 BC)", commandPoints = "COMMAND",
    colorblind = "Colorblind-friendly signals", colorblindDesc = "Sky blue / vermillion instead of green / red",
    statisticsTitle = "EMPIRE STATISTICS",
    notificationsTitle = "ALERT CENTER", bellDesc = "Alert Center",
    previewTitle = "BATTLE PREVIEW", previewYourStrength = "Your strength", previewEnemyStrength = "Enemy strength",
    previewFavorable = "FAVORABLE", previewRisky = "CONTESTED", previewSuicide = "SUICIDAL",
    previewBegin = "Open Fire", previewCancel = "Hold Position", noAlerts = "All quiet across the empire.",
    resyncAwaiting = "Awaiting host approval for rejoin/resync...",
    resyncRequests = "RESYNC REQUESTS - APPROVE TO RESTORE THE PLAYER",
    tutorialTitle = "FIRST STEPS TUTORIAL",
    tutorialObjective = "OBJECTIVE",
    tutorialAck = "On it!",

    photoMode = "Photo mode", photoModeDesc = "Hide all HUD chrome for clean screenshots (P or settings)",
    photoExit = "Exit photo mode",
    hotkeysDesc = "Hardware keys: N turn • 1-6 tabs • M net • C codex • P photo • S settings",
    talentTitle = "ADMIRAL PROMOTION", talentPick = "Learn"
)

val GermanStrings = AppStrings(
    ok = "OK", cancel = "Abbrechen", close = "Schließen", on = "Ein", off = "Aus", status = "Status",
    tabStarmap = "Sternkarte", tabColonies = "Kolonien", tabResearch = "Forschung",
    tabShipyard = "Werft", tabFleets = "Flotten", tabDiplomacy = "Diplomatie",
    turn = "Runde", nextTurn = "Runde beenden", chronicleLog = "Chronik",
    codexThemes = "Codex & Themes", settings = "Einstellungen", quitToTitle = "Zum Hauptmenü",
    soundOn = "Ton: An", soundOff = "Ton: Aus", multiplayer = "Mehrspieler",
    saveLoadSync = "Speichern / Laden / Sync",
    settingsTitle = "EINSTELLUNGEN", sectionLanguage = "Sprache", sectionAudio = "Audio",
    sectionInterface = "Oberfläche", sectionGameplay = "Spielweise",
    language = "Sprache", sound = "Ton", hudAccent = "HUD-Akzentfarbe",
    mapOverlay = "Karten-Overlay", uiScale = "Textskalierung",
    uiScaleDesc = "Skaliert die Schriftgröße im Spiel",
    autosave = "Autospeichern", autosaveDesc = "Schnappschuss in Slot 0 (Auto)",
    autosaveInterval = "Autospeicher-Intervall",
    confirmEndTurn = "Rundenende bestätigen",
    confirmEndTurnDesc = "Vor der nächsten Runde nachfragen",
    animations = "Animationen", animationsDesc = "Nebel-Shader & Planetenbewegung",
    haptics = "Vibrationsfeedback", hapticsDesc = "Vibration bei Runden & Schlachten",
    resetDefaults = "Zurücksetzen auf Standard",
    themeObsidian = "Obsidian-Cyan", themeAmber = "Imperial-Amber",
    themeEmerald = "Bio-Smaragd", themeCrimson = "Karmesin-Krieg",
    overlayStandard = "Standard", overlaySensors = "Sensoren",
    overlayTrade = "Handel", overlayBorders = "Grenzen",
    overlayResources = "Ressourcen", overlayPopulation = "Bevölkerung", overlaySecurity = "Sicherheit",
    scaleCompact = "Kompakt (90 %)", scaleStandard = "Standard (100 %)", scaleLarge = "Groß (115 %)",
    every5Turns = "Alle 5 Runden", every10Turns = "Alle 10 Runden", every25Turns = "Alle 25 Runden",
    confirmTurnTitle = "Rundenende",
    confirmTurnText = "Nächste Runde jetzt auflösen? KI-Imperien und laufende Schlachten werden abgerechnet.",
    endTurnNow = "Runde beenden",
    empireName = "Imperiumsname", leader = "Anführer", campaignParameters = "KAMPAGNEN-PARAMETER",
    galaxyScale = "Galaxiegröße", galaxyTopology = "Galaxie-Topologie",
    difficulty = "Schwierigkeit", researchRules = "Forschungsregeln",
    launchCampaign = "GALAKTISCHE KAMPAGNE STARTEN",
    customRaceArchitect = "RASSEN-ARCHITEKT (PUNKTEVERGABE)",
    savedTemplates = "GESPEICHERTE VORLAGEN", saveCustomTemplate = "Eigene Vorlage speichern",
    saveGame = "Spiel speichern", overwrite = "Überschreiben", load = "Laden",
    saveLoadTitle = "KAMPAGNEN-ARCHIV & SYNC", slotLabel = "Slot",
    crossSync = "Plattformübergreifender JSON-Sync (Android / Linux / Windows)",
    copyJson = "Kampagnen-JSON in Zwischenablage kopieren",
    pasteJsonLabel = "Plattformübergreifendes Kampagnen-JSON einfügen",
    importJson = "JSON-Kampagne importieren",
    copiedToClipboard = "Kampagnen-JSON in die Zwischenablage kopiert",
    campaignImported = "Kampagne aus JSON importiert",
    mpTitle = "MEHRSPIELER — LAN, RELAY & DIRECT-IP",
    mpSubtitle = "Plattformübergreifendes TCP (Android • Linux • Windows) — LAN, Direct-IP oder dediziertes Relay",
    commanderName = "Kommandantenname", hostRelayIp = "Host-/Relay-IP", portLabel = "Port",
    hostRoom = "Raum erstellen", joinIp = "Per IP beitreten", joinRelayRoom = "Relay-Raum beitreten",
    roomCodeLabel = "Raumcode (z. B. SEKTOR-7)",
    relayHint = "Relay: Der erste Kommandant mit einem Raumcode ist Host; der Runden-Token rotiert automatisch.",
    disconnectSession = "Sitzung trennen", subspaceChat = "SUBRAUM-FUNK",
    connectedCommanders = "VERBUNDENE KOMMANDANTEN", messageHint = "Nachricht...",
    turnToken = "Runden-Token", yourMove = "DEIN ZUG",
    nearbyDevices = "DIREKT — GERÄTE IN DER NÄHE", scanningNearby = "Suche lokales Netzwerk...",
    scanAgain = "Suchen", scanStop = "Stopp",
    scanHint = "Öffne diesen Dialog auf dem zweiten Gerät. Der gehostete Raum erscheint hier automatisch (gleiches WLAN) — kein Server, keine IP-Eingabe nötig.",
    tapToJoin = "Antippen zum Beitreten",
    hotseatHandoff = "HOTSEAT-KOMMANDO-ÜBERGABE", hotseatContinue = "Kommando übernehmen",
    turnDigest = "LAGEBERICHT", continueCmd = "Weiter",
    victory = "SIEG", defeat = "NIEDERLAGE", built = "Errichtet",
    noColonies = "Keine kontrollierten Kolonien vorhanden.",
    imperialColonies = "IMPERIALE KOLONIEN", workforceEcology = "ARBEITSKRÄFTE & PLANETARE ÖKOLOGIE",
    constructionQueue = "BAUWARTESCHLANGE", sectorDirectory = "SEKTORVERZEICHNIS",
    unsurveyedSystem = "UNVERMESSENES SYSTEM", dispatchFleetTo = "FLOTTE ENTFERNEN NACH",
    researchDirective = "FORSCHUNGSDIREKTIVE", researching = "IN FORSCHUNG", locked = "GESPERRT",
    researchPact = "Forschungspakt (+8 % FE)", breakTreaty = "Verträge brechen",
    proposalTitle = "DIPLOMATISCHES ANGEBOT", proposalAccept = "Annehmen", proposalDecline = "Ablehnen",
    senatePresident = "Ratspräsident", yourVoteWeight = "Dein Stimmgewicht",
    voteAye = "Dafür", voteNay = "Dagegen",
    shipyardDesigner = "IMPERIALE WERFT-DESIGNER", equippedModules = "MONTIERTE MODULE",
    shipSystems = "VERFÜGBARE SCHIFFSSYSTEME & SPEZIALMODULE",
    savedBlueprints = "GESPEICHERTE IMPERIALE BLAUPAUSEN", activeArmadas = "AKTIVE IMPERIALE ARMADAS",
    galacticSenate = "GALAKTISCHER SENATSRAT", treasuryMarket = "SCHATZAMT, STEUERN & GALAKTISCHER MARKT",
    foundOutpost = "Außenposten gründen (Kolonieschiff)", outpostFound = "AUSSENPOSTEN", colonyFocus = "KOLONIE-FOKUS",
    techMarket = "TECHNOLOGIE-MARKT", buyLabel = "Kaufen", sellLabel = "Verkaufen",
    trainAgent = "Agent ausbilden (300 BC)", commandPoints = "KOMMANDO",
    colorblind = "Farbblind-freundliche Signale", colorblindDesc = "Himmelblau / Zinnober statt Grün / Rot",
    statisticsTitle = "IMPERIUMS-STATISTIK",
    notificationsTitle = "MELDUNGEN", bellDesc = "Meldungszentrale",
    previewTitle = "GEFECHTS-VORSCHAU", previewYourStrength = "Deine Stärke", previewEnemyStrength = "Feindstärke",
    previewFavorable = "GÜNSTIG", previewRisky = "UMKÄMPFT", previewSuicide = "SELBSTMORD",
    previewBegin = "Feuer eröffnen", previewCancel = "Position halten", noAlerts = "Im Imperium herrscht Ruhe.",
    resyncAwaiting = "Warte auf Freigabe des Hosts für Rejoin/Resync...",
    resyncRequests = "RESYNC-ANFRAGEN - FREIGEBEN, UM DEN SPIELER WIEDERHERZUSTELLEN",
    tutorialTitle = "ERSTE-SCHRITTE-TUTORIAL",
    tutorialObjective = "ZIEL",
    tutorialAck = "Verstanden!",

    photoMode = "Fotomodus", photoModeDesc = "Blendet die gesamte Oberfläche für saubere Screenshots aus (Taste P)",
    photoExit = "Fotomodus beenden",
    hotkeysDesc = "Hardwaretasten: N Runde • 1-6 Tabs • M Netz • C Codex • P Foto • S Optionen",
    talentTitle = "ADMIRALSBEFÖRDERUNG", talentPick = "Lernen"
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.GERMAN -> GermanStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

fun AiPersonality.localizedTitle(l: AppLanguage): String = if (l == AppLanguage.GERMAN) de else en
fun AiPersonality.localizedDesc(l: AppLanguage): String = if (l == AppLanguage.GERMAN) descDe else descEn
fun PlanetSpecialization.localized(l: AppLanguage): String = if (l == AppLanguage.GERMAN) de else en

fun com.stellarorion.strategy.domain.model.RaceTrait.localizedName(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (nameDe ?: name) else name

fun com.stellarorion.strategy.domain.model.RaceTrait.localizedDescription(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (descriptionDe ?: description) else description

fun com.stellarorion.strategy.domain.model.SubspeciesTrait.localizedPros(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (prosDe ?: pros) else pros

fun com.stellarorion.strategy.domain.model.SubspeciesTrait.localizedCons(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (consDe ?: cons) else cons

fun com.stellarorion.strategy.domain.model.TechItem.techName(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (nameDe ?: name) else name

fun com.stellarorion.strategy.domain.model.BuildFocus.localized(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) de else en

fun tutorialObjectiveText(step: Int, l: AppLanguage): String = when (l) {
    AppLanguage.GERMAN -> when (step) {
        0 -> "Kolonisiere eine zweite Welt"
        1 -> "Schliesse ein Forschungsprojekt ab (+200 BC)"
        2 -> "Baue eine Fabrik auf einer Kolonie"
        3 -> "Entsende eine Flotte zur Erkundung (+300 BC)"
        else -> "Tutorial abgeschlossen — die Galaxis gehört dir!"
    }
    AppLanguage.ENGLISH -> when (step) {
        0 -> "Colonize a second world"
        1 -> "Complete a research project (+200 BC)"
        2 -> "Build a Factory on a colony"
        3 -> "Dispatch a fleet to explore (+300 BC)"
        else -> "Tutorial complete — the galaxy is yours!"
    }
}

fun com.stellarorion.strategy.domain.model.LeaderTalent.localizedTitle(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) de else en

fun com.stellarorion.strategy.domain.model.LeaderTalent.localizedDescription(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) descDe else descEn

fun com.stellarorion.strategy.domain.model.Building.localizedName(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (nameDe ?: name) else name

fun com.stellarorion.strategy.domain.model.ShipHull.localizedName(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (nameDe ?: name) else name

/** Roadmap 5.2: racial hull bonus flavor line (EN fallback if no DE text exists). */
fun com.stellarorion.strategy.domain.model.ShipHull.localizedBonusDesc(l: AppLanguage): String? =
    if (l == AppLanguage.GERMAN) (bonusDescDe ?: bonusDesc) else bonusDesc

fun com.stellarorion.strategy.domain.model.RandomEvent.localizedTitle(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (titleDe ?: title) else title

fun com.stellarorion.strategy.domain.model.RandomEvent.localizedDescription(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (descriptionDe ?: description) else description

fun com.stellarorion.strategy.domain.model.EventChoice.localizedLabel(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (labelDe ?: label) else label

fun com.stellarorion.strategy.domain.model.EventChoice.localizedEffectSummary(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (effectSummaryDe ?: effectSummary) else effectSummary

fun com.stellarorion.strategy.domain.model.Building.localizedDescription(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (descriptionDe ?: description) else description

fun com.stellarorion.strategy.domain.model.TechItem.techDescription(l: AppLanguage): String =
    if (l == AppLanguage.GERMAN) (descriptionDe ?: description) else description

/** Whether decorative animations should run (settings toggle). */
val LocalAnimationsEnabled = staticCompositionLocalOf { true }

/** Whether haptic feedback should fire on key events (settings toggle). */
val LocalHapticsEnabled = staticCompositionLocalOf { true }
