package com.stellarorion.strategy.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stellarorion.strategy.audio.NativeSoundEngine
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.data.local.*
import com.stellarorion.strategy.domain.engine.GameEngine
import kotlin.math.roundToInt
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.ui.theme.OrionColors
import com.stellarorion.strategy.network.DiscoveredHost
import com.stellarorion.strategy.network.MultiplayerSyncManager
import com.stellarorion.strategy.network.MultiplayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class AppTab(val label: String) {
    STARMAP("Starmap"),
    COLONIES("Colonies"),
    TECH("Research"),
    SHIPYARD("Shipyard"),
    FLEETS("Fleets"),
    DIPLOMACY("Diplomacy")
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = OrionDatabase.getInstance(application)
    private val dao = db.orionDao()
    val sound = NativeSoundEngine(application)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.STARMAP)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _selectedSystemId = MutableStateFlow<String?>(null)
    val selectedSystemId: StateFlow<String?> = _selectedSystemId.asStateFlow()

    private val _selectedCombatUnitId = MutableStateFlow<String?>("atk_1")
    val selectedCombatUnitId: StateFlow<String?> = _selectedCombatUnitId.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val prefsStore = AppPreferencesStore(application)
    private val _appPreferences = MutableStateFlow(prefsStore.load())
    val appPreferences: StateFlow<AppPreferences> = _appPreferences.asStateFlow()

    private val _hudThemeMode = MutableStateFlow(_appPreferences.value.hudThemeMode)
    val hudThemeMode: StateFlow<HudThemeMode> = _hudThemeMode.asStateFlow()

    private val _mapOverlayMode = MutableStateFlow(_appPreferences.value.mapOverlayMode)
    val mapOverlayMode: StateFlow<MapOverlayMode> = _mapOverlayMode.asStateFlow()

    init {
        try {
            sound.soundEnabled = _appPreferences.value.soundEnabled
            OrionColors.colorblindMode = _appPreferences.value.colorblindMode
        } catch (e: Exception) {
            android.util.Log.e("OrionVM", "Init sound/theme failed: ${e.message}")
        }
        runCatching { loadModsFromFolder() }
        runCatching { startTurnTimerLoop() }
        viewModelScope.launch {
            try {
                metaStats.collect { stats ->
                    hasAnyCampaign = stats.any { it.id == "games_played" && it.value > 0 }
                }
            } catch (e: Exception) {
                android.util.Log.e("OrionVM", "Meta collect failed: ${e.message}")
            }
        }
    }

    /** Roadmap #27: load *.json mod packs from the external files /mods folder. */
    private fun loadModsFromFolder() {
        runCatching {
            val dir = getApplication<Application>().getExternalFilesDir(null)
                ?.resolve("mods") ?: return
            val files = dir.listFiles { f -> f.name.endsWith(".json") } ?: return
            if (files.isEmpty()) return
            val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
            val packs = files.mapNotNull { f ->
                runCatching { json.decodeFromString<ModPack>(f.readText()) }
                    .onFailure { android.util.Log.w("OrionMods", "Mod ${f.name} failed: ${it.message}") }
                    .getOrNull()
            }
            GameData.installModPacks(packs)
            _statusBanner.value = "Mods loaded: ${packs.size} (${packs.sumOf { it.techs.size + it.buildings.size }} overrides)"
        }
    }

    /** Roadmap #32: rename a task force. */
    fun renameFleet(fleetId: String, name: String) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            fleets = state.fleets.map { if (it.id == fleetId) it.copy(name = name.trim().take(24).ifBlank { null }) else it }
        )
        syncMpState()
    }

    private val _showTurnSummary = MutableStateFlow(false)
    val showTurnSummary: StateFlow<Boolean> = _showTurnSummary.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val mpManager = MultiplayerSyncManager(application) { remoteState ->
        _gameState.value = remoteState
        if (_selectedSystemId.value == null) {
            _selectedSystemId.value = remoteState.systems.firstOrNull()?.id
        }
        _statusBanner.value = "Synced Online Turn ${remoteState.turn}"
    }
    val multiplayerState: StateFlow<MultiplayerUiState> = mpManager.uiState

    private val _turnTimeLeft = MutableStateFlow<Int?>(null)
    val turnTimeLeft: StateFlow<Int?> = _turnTimeLeft.asStateFlow()
    private var timerTurn = -1

    /** Roadmap #43: MP turn timer - auto-resolves the active seat on expiry. */
    fun startTurnTimerLoop() {
        viewModelScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                val st = _gameState.value
                val secs = st.settings.turnTimerSeconds
                val mpOn = mpManager.uiState.value.isConnected
                val busy = st.awaitingHotseatHandoff || st.pendingTalent != null ||
                    st.activeCombat != null || st.activeInvasion != null || st.pendingProposal != null ||
                    st.activeEvent != null
                if (st.status != GameStateStatus.PLAYING || secs <= 0 || !mpOn || busy) {
                    _turnTimeLeft.value = null
                    continue
                }
                if (st.turn != timerTurn) {
                    timerTurn = st.turn
                    _turnTimeLeft.value = secs
                    continue
                }
                val left = _turnTimeLeft.value
                if (left != null && left > 0) {
                    if (left == 1) {
                        _turnTimeLeft.value = 0
                        _statusBanner.value = "Turn timer expired - turn auto-resolved."
                        logMessage("Turn timer expired: auto-resolved.")
                        nextTurn()
                    } else {
                        _turnTimeLeft.value = left - 1
                    }
                }
            }
        }
    }

    /** Roadmap #33: live alert feed derived from the game state. */
    val notifications: StateFlow<List<GameEngine.GameNotification>> =
        gameState.map { GameEngine.collectNotifications(it) }
            .distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Roadmap #21: pre-battle strength estimate. */
    fun previewCombat(systemId: String, enemyEmpireId: String): GameEngine.CombatPreview {
        val state = _gameState.value
        return GameEngine.combatPreview(state, systemId, state.playerEmpireId, enemyEmpireId)
    }

    init {
        // Host-side state source for RESYNC replies (roadmap #41).
        mpManager.stateProvider = { _gameState.value }
    }

    val saveSlots: StateFlow<List<SaveSlotEntity>> = dao.observeSaveSlots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eventLogs: StateFlow<List<EventLogEntity>> = dao.observeEventLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedCustomRaces: StateFlow<List<CustomRaceConfig>> = dao.observeCustomRaces()
        .map { list ->
            list.mapNotNull { entity ->
                runCatching { json.decodeFromString<CustomRaceConfig>(entity.serializedConfig) }.getOrNull()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val metaStats: StateFlow<List<MetaStatEntity>> = dao.observeMetaStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var hasAnyCampaign = false

    /** Roadmap #28: guided tutorial activates for a commander's first campaign. */
    fun ackTutorial(step: Int) {
        val state = _gameState.value
        _gameState.value = state.copy(tutorialAckStep = step)
        syncMpState()
    }

    val achievements: StateFlow<List<AchievementEntity>> = dao.observeAchievements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tab: AppTab) {
        sound.playClick()
        _activeTab.value = tab
    }

    fun setHudTheme(mode: HudThemeMode) {
        sound.playClick()
        updateAppPreferences { it.copy(hudThemeMode = mode) }
    }

    fun setMapOverlay(mode: MapOverlayMode) {
        updateAppPreferences { it.copy(mapOverlayMode = mode) }
    }

    fun toggleSound() {
        updateAppPreferences { it.copy(soundEnabled = !it.soundEnabled) }
        sound.soundEnabled = _appPreferences.value.soundEnabled
    }

    /** Central preference mutation: persists to SharedPreferences and syncs legacy flows. */
    fun updateAppPreferences(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_appPreferences.value)
        _appPreferences.value = next
        prefsStore.save(next)
        _soundEnabled.value = next.soundEnabled
        _hudThemeMode.value = next.hudThemeMode
        _mapOverlayMode.value = next.mapOverlayMode
        OrionColors.colorblindMode = next.colorblindMode
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun dismissTurnSummary() {
        sound.playClick()
        _showTurnSummary.value = false
    }

    fun confirmHotseatHandoff() {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(awaitingHotseatHandoff = false)
        val playerHome = state.systems.firstOrNull { s -> s.planets.any { it.owner == state.playerEmpireId } }
        if (playerHome != null) _selectedSystemId.value = playerHome.id
    }

    // ==================== MULTIPLAYER CONTROLS ====================
    fun hostMultiplayer(name: String, raceId: RaceId, port: Int = 49490) {
        sound.playClick()
        mpManager.hostMatch(name, raceId, port)
    }

    fun joinMultiplayer(ip: String, port: Int, name: String, raceId: RaceId) {
        sound.playClick()
        mpManager.joinMatch(ip, port, name, raceId)
    }

    fun joinRelayMultiplayer(serverIp: String, port: Int, roomCode: String, name: String, raceId: RaceId) {
        sound.playClick()
        mpManager.joinRelay(serverIp, port, roomCode, name, raceId)
    }

    fun approveResync(peerId: String) = mpManager.approveResync(peerId)
    fun denyResync(peerId: String) = mpManager.denyResync(peerId)

    fun startDirectScan() {
        sound.playClick()
        mpManager.startDirectScan()
    }

    fun stopDirectScan() {
        mpManager.stopDirectScan()
    }

    fun joinDiscoveredDevice(host: DiscoveredHost, name: String, raceId: RaceId) {
        sound.playClick()
        mpManager.joinDiscovered(host, name, raceId)
    }

    fun sendMultiplayerChat(msg: String) {
        val sender = _gameState.value.empires.firstOrNull { it.id == _gameState.value.playerEmpireId }?.name ?: "Commander"
        mpManager.sendChat(sender, msg)
    }

    fun disconnectMultiplayer() {
        sound.playClick()
        mpManager.disconnect()
    }

    // ==================== CUSTOM RACES ====================
    fun saveCustomRaceConfig(config: CustomRaceConfig) {
        sound.playClick()
        viewModelScope.launch {
            val payload = withContext(Dispatchers.Default) { json.encodeToString(config) }
            dao.upsertCustomRace(CustomRaceEntity(config.id, config.name, payload))
            _statusBanner.value = "Saved custom empire '${config.name}'."
        }
    }

    fun deleteCustomRaceConfig(id: String) {
        sound.playClick()
        viewModelScope.launch {
            dao.deleteCustomRace(id)
        }
    }

    fun startGame(raceId: RaceId, settings: GameSettings) {
        sound.playVictory()
        val effectiveHumans = if (mpManager.uiState.value.isConnected) {
            max(settings.humanPlayerCount, mpManager.uiState.value.lobbyPlayers.size).coerceIn(1, 4)
        } else settings.humanPlayerCount

        val withTutorial = settings.copy()
        var initial = GameEngine.createNewGame(raceId, settings.copy(humanPlayerCount = effectiveHumans))
        if (!hasAnyCampaign && mpManager.uiState.value.lobbyPlayers.size <= 1) {
            initial = initial.copy(tutorialActive = true)
        }
        // Meta-Entsperrungen (roadmap #16/#39-Rest): Startbonus nach Siegen.
        val wins = metaStats.value.firstOrNull { it.id == "games_won" }?.value ?: 0
        if (wins > 0) {
            val bonusBc = min(1000, wins * 200)
            val bonusIdx = initial.empires.indexOfFirst { it.id == initial.playerEmpireId }
            if (bonusIdx >= 0) {
                val emp = initial.empires[bonusIdx]
                initial = initial.copy(
                    empires = initial.empires.toMutableList().also { it[bonusIdx] = emp.copy(bc = emp.bc + bonusBc) }
                )
                _statusBanner.value = "Veteran bonus: +$bonusBc BC ($wins previous wins)."
            }
        }
        _gameState.value = initial
        sound.playRaceTheme(GameData.RACES[raceId]?.category?.name ?: "BIOLOGICAL")
        _selectedSystemId.value = initial.systems.firstOrNull()?.id
        _activeTab.value = AppTab.STARMAP
        _showTurnSummary.value = false

        if (mpManager.uiState.value.isConnected && mpManager.uiState.value.isHost) {
            mpManager.broadcastCampaignState(initial, isStart = true)
        }

        if (raceId == RaceId.CUSTOM) unlockAchievement("custom_empire")
        if (effectiveHumans > 1) unlockAchievement("hotseat_launch")

        viewModelScope.launch {
            dao.clearLogs()
            val trait = GameData.resolveEffectiveRaceTrait(raceId, settings.customRace)
            dao.insertLogs(
                listOf(
                    EventLogEntity(
                        turn = 1,
                        category = "SYSTEM",
                        message = "Turn 1: ${trait.name} (${settings.galaxyShape.displayName}, ${settings.researchMode.displayName}) launched."
                    )
                )
            )
        }
    }

    fun returnToTitle() {
        sound.playClick()
        _gameState.value = _gameState.value.copy(status = GameStateStatus.TITLE)
    }

    fun selectSystem(systemId: String?) {
        sound.playClick()
        _selectedSystemId.value = systemId
    }

    fun nextTurn() {
        sound.playTurnEnd()
        // Audio-Tiefe (roadmap #37): ereignisbezogene Signatur-Klaenge.
        if (_gameState.value.crisis.isActive || _gameState.value.antares.active) sound.playAlarm()
        val st = _gameState.value
        val prevTurn = st.turn
        val result = GameEngine.processNextTurn(st)
        _gameState.value = result.nextState
        if (result.nextState.status == GameStateStatus.VICTORY) unlockAchievement("victory_achieved")

        if (mpManager.uiState.value.isConnected) {
            mpManager.broadcastCampaignState(result.nextState)
        }

        val prefs = _appPreferences.value
        if (prefs.autosaveEnabled &&
            result.nextState.turn % prefs.autosaveInterval.turns == 0
        ) {
            saveToSlot(AUTOSAVE_SLOT)
            _statusBanner.value = if (prefs.language == AppLanguage.GERMAN) {
                "Autospeichern: Runde ${result.nextState.turn}"
            } else {
                "Autosaved at turn ${result.nextState.turn}"
            }
        }

        val nextCombat = result.nextState.activeCombat
        if (nextCombat != null) {
            _selectedCombatUnitId.value = nextCombat.units.firstOrNull {
                it.empireId == result.nextState.playerEmpireId
            }?.id
        } else if (result.nextState.turn > prevTurn && !result.nextState.awaitingHotseatHandoff) {
            _showTurnSummary.value = true
        }

        // Meta progression (roadmap #16/#39): campaign end recording.
        if (st.status == GameStateStatus.PLAYING &&
            result.nextState.status != GameStateStatus.PLAYING
        ) {
            viewModelScope.launch {
                val played = dao.getMetaStat("games_played")
                val won = dao.getMetaStat("games_won")
                dao.upsertMetaStat(MetaStatEntity("games_played", "Campaigns played", (played?.value ?: 0) + 1))
                if (result.nextState.status == GameStateStatus.VICTORY) {
                    dao.upsertMetaStat(MetaStatEntity("games_won", "Campaigns won", (won?.value ?: 0) + 1))
                }
            }
        }

        // Hard trophies (roadmap #39): engine-checked conditions, first-time unlock with banner.
        val newTrophies = GameEngine.evaluateHardTrophies(result.nextState)
        for (tid in newTrophies) {
            val def = GameData.ACHIEVEMENTS_CATALOG.firstOrNull { it.id == tid } ?: continue
            unlockAchievement(tid)
            logMessage("TROPHY EARNED: ${def.title} — ${def.description}")
        }
        if (newTrophies.isNotEmpty()) {
            _statusBanner.value = "Trophy earned: " + newTrophies.joinToString { tid ->
                GameData.ACHIEVEMENTS_CATALOG.firstOrNull { it.id == tid }?.title ?: tid
            }
        }

        viewModelScope.launch {
            val entities = result.generatedLogs.map { msg ->
                EventLogEntity(
                    turn = result.nextState.turn,
                    category = when {
                        msg.contains("[EVENT]") -> "EVENT"
                        msg.contains("[SENATE]") -> "SENATE"
                        msg.contains("[CRISIS]") -> "CRISIS"
                        msg.contains("[WAR]") || msg.contains("[PEACE]") || msg.contains("[INVASION]") -> "WAR"
                        else -> "TURN"
                    },
                    message = msg
                )
            }
            if (entities.isNotEmpty()) dao.insertLogs(entities)
        }
    }

    // ==================== GOVERNMENT, POLICIES & LEADERS ====================
    fun setGovernment(gov: GovernmentType) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            empires = state.empires.map { if (it.id == state.playerEmpireId) it.copy(government = gov) else it }
        )
        _statusBanner.value = "Adopted ${gov.displayName}."
    }

    fun togglePolicy(edict: PolicyEdict) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                if (emp.id != state.playerEmpireId) emp else {
                    val next = if (emp.activePolicies.contains(edict)) emp.activePolicies - edict
                    else (emp.activePolicies + edict).take(3)
                    emp.copy(activePolicies = next)
                }
            }
        )
    }

    /** Roadmap 1.6: conquest doctrine toggle (Liberation vs Terror). */
    fun setConquestPolicy(policy: ConquestPolicy) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                if (emp.id != state.playerEmpireId) emp else emp.copy(conquestPolicy = policy)
            }
        )
        logMessage("Conquest doctrine set to ${policy.displayName}.")
    }

    fun hireLeader(leaderId: String) {
        sound.playVictory()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val candidate = player.availableLeaders.firstOrNull { it.id == leaderId } ?: return
        if (player.bc < candidate.hireCostBc) {
            _statusBanner.value = "Need ${candidate.hireCostBc} BC to recruit ${candidate.name}."
            return
        }
        val autoTarget = when (candidate.role) {
            LeaderRole.ADMIRAL -> state.fleets.firstOrNull { it.empireId == player.id }?.id
            LeaderRole.GOVERNOR -> state.systems.flatMap { it.planets }.firstOrNull { it.owner == player.id }?.id
            LeaderRole.SCIENTIST -> "empire_science"
        }
        val hired = candidate.copy(assignedTargetId = autoTarget)
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id != player.id) emp else emp.copy(
                bc = emp.bc - candidate.hireCostBc,
                leaders = emp.leaders + hired,
                availableLeaders = emp.availableLeaders.filterNot { it.id == leaderId }
            )
        }
        val updatedFleets = if (hired.role == LeaderRole.ADMIRAL && autoTarget != null) {
            state.fleets.map { if (it.id == autoTarget) it.copy(admiralId = hired.id) else it }
        } else state.fleets
        _gameState.value = state.copy(empires = updatedEmpires, fleets = updatedFleets)
        unlockAchievement("hire_leader")
        _statusBanner.value = "Recruited ${hired.name} (${hired.role.displayName})."
    }

    // ==================== COLONIZATION & STARMAP ====================
    fun colonizePlanet(systemId: String, planetId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        // Colonization requires a colony ship in orbit of the target system; it is consumed on use.
        val targetSystem = state.systems.firstOrNull { it.id == systemId }
        val activeGuardian = targetSystem?.guardian?.takeIf { !it.defeated }
        if (activeGuardian != null) {
            _statusBanner.value = "The ${activeGuardian.name} (power ${activeGuardian.power}) blocks colonization of ${targetSystem.name}. Destroy it first!"
            sound.playClick()
            return
        }
        val carrier = state.fleets.firstOrNull { f ->
            f.empireId == player.id && f.originSystemId == systemId && f.targetSystemId == null &&
                f.ships.any { it.designId == "colony_ship" && it.count > 0 }
        }
        if (carrier == null) {
            _statusBanner.value = "Requires a colony ship in orbit of ${systemName(systemId)} to colonize."
            return
        }
        val updatedSystems = state.systems.map { sys ->
            if (sys.id != systemId) sys
            else sys.copy(
                exploredBy = (sys.exploredBy + player.id).distinct(),
                planets = sys.planets.map { p ->
                    if (p.id != planetId || p.owner != null) p
                    else p.copy(
                        owner = player.id,
                        pops = listOf(
                            PopUnit("pop_${UUID.randomUUID().toString().take(6)}", player.race, PopJob.WORKER, 85),
                            PopUnit("pop_${UUID.randomUUID().toString().take(6)}", player.race, PopJob.SCIENTIST, 85)
                        )
                    )
                }
            )
        }
        val updatedFleets = state.fleets.mapNotNull { f ->
            if (f.id != carrier.id) return@mapNotNull f
            val ships = f.ships.mapNotNull { s ->
                if (s.designId == "colony_ship") {
                    val remaining = s.count - 1
                    if (remaining > 0) s.copy(count = remaining) else null
                } else s
            }
            if (ships.isEmpty()) null else f.copy(ships = ships)
        }
        _gameState.value = state.copy(systems = updatedSystems, fleets = updatedFleets)
        unlockAchievement("first_colony")
        logMessage("Colonized new planet in ${systemName(systemId)} (colony ship consumed).")
        _statusBanner.value = "Colony established in ${systemName(systemId)}."
    }

    fun scanAnomaly(systemId: String) {
        sound.playVictory()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val sys = state.systems.firstOrNull { it.id == systemId } ?: return
        val anomaly = sys.anomaly ?: return
        if (sys.anomalyScannedBy.contains(player.id)) return

        // Ancient artifact discovery (roadmap #15): 30% per anomaly scan.
        var artifactFound: com.stellarorion.strategy.domain.model.ArtifactDef? = null
        if (Random.nextDouble() < 0.30) {
            artifactFound = GameEngine.grantNextArtifact(state, player.id)
        }

        var updatedEmpires = state.empires.map { emp ->
            if (emp.id != player.id) emp else when (anomaly) {
                AnomalyType.PRECURSOR_RUINS -> {
                    val tid = emp.currentTechId
                    val map = emp.techProgress.toMutableMap()
                    if (tid != null) map[tid] = (map[tid] ?: 0) + 180
                    emp.copy(bc = emp.bc + 100, techProgress = map)
                }
                AnomalyType.ANCIENT_SHIPYARD -> emp.copy(alloys = emp.alloys + 80, neutronium = emp.neutronium + 10)
                AnomalyType.XENON_CRYSTAL_VEIN -> emp.copy(xenon = emp.xenon + 15)
                AnomalyType.SUBSPACE_RIFT -> emp.copy(antimatter = emp.antimatter + 10)
                AnomalyType.PIRATE_CACHE -> emp.copy(bc = emp.bc + 250)
            }
        }
        val updatedSystems = state.systems.map {
            if (it.id == systemId) it.copy(anomalyScannedBy = it.anomalyScannedBy + player.id, exploredBy = (it.exploredBy + player.id).distinct())
            else it
        }
                if (artifactFound != null) {
            updatedEmpires = updatedEmpires.map { emp ->
                if (emp.id != player.id) emp else emp.copy(
                    artifacts = emp.artifacts + artifactFound.id,
                    bc = emp.bc + if (artifactFound.id == "art_treasury") 2000 else 0
                )
            }
        }
_gameState.value = state.copy(empires = updatedEmpires, systems = updatedSystems)
        _statusBanner.value = "Anomaly scanned: ${anomaly.rewardDesc}"
        logMessage("Scanned ${anomaly.title} in ${sys.name}: ${anomaly.rewardDesc}.")
        if (artifactFound != null) {
            logMessage("ANCIENT ARTIFACT recovered: ${artifactFound.name} — ${artifactFound.descEn}")
            _statusBanner.value = "ANCIENT ARTIFACT: ${artifactFound.name} discovered!"
            sound.playVictory()
        }
        syncMpState()
    }

    fun buildMiningStation(systemId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val sys = state.systems.firstOrNull { it.id == systemId } ?: return
        if (!sys.hasAsteroidBelt || sys.miningStationOwner != null) return
        if (player.bc < 100) {
            _statusBanner.value = "Requires 100 BC to build an Orbital Mining Rig."
            return
        }
        val updatedSystems = state.systems.map {
            if (it.id == systemId) it.copy(miningStationOwner = player.id) else it
        }
        val updatedEmpires = state.empires.map {
            if (it.id == player.id) it.copy(bc = it.bc - 100) else it
        }
        _gameState.value = state.copy(systems = updatedSystems, empires = updatedEmpires)
        _statusBanner.value = "Asteroid Mining Rig operational (+10 Alloys, +12 BC/turn)."
    }

    fun buildOrUpgradeStarbase(systemId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val sys = state.systems.firstOrNull { it.id == systemId }
        // Starbases guard own colonies only.
        if (sys == null || sys.planets.none { it.owner == player.id }) {
            _statusBanner.value = "Starbases can only be built over your own colonies."
            return
        }
        if (player.bc < 150) {
            _statusBanner.value = "Requires 150 BC to build or upgrade a Starbase."
            return
        }
        val updatedSystems = state.systems.map { s ->
            if (s.id != systemId) s
            else {
                val sb = s.starbase
                val nextSb = if (sb == null) {
                    Starbase("sb_${UUID.randomUUID().toString().take(6)}", systemId, "${s.name} Starbase", 1, 100, 40)
                } else {
                    sb.copy(level = min(3, sb.level + 1), shieldStrength = sb.shieldStrength + 100, weaponPower = sb.weaponPower + 50)
                }
                s.copy(starbase = nextSb)
            }
        }
        val updatedEmpires = state.empires.map { if (it.id == player.id) it.copy(bc = it.bc - 150) else it }
        _gameState.value = state.copy(systems = updatedSystems, empires = updatedEmpires)
        unlockAchievement("first_starbase")
        logMessage("Starbase constructed/upgraded at ${systemName(systemId)}.")
    }

    fun dispatchFleet(fleetId: String, targetSystemId: String) {
        sound.playClick()
        val state = _gameState.value
        val targetSys = state.systems.firstOrNull { it.id == targetSystemId }
        val fleet = state.fleets.firstOrNull { it.id == fleetId } ?: return
        val originSys = state.systems.firstOrNull { it.id == fleet.originSystemId }
        val ownerId = fleet.empireId
        val isWormholeJump = originSys?.wormholeTargetId == targetSystemId ||
            (originSys != null && targetSys != null &&
                GameEngine.systemHasGate(originSys, ownerId) && GameEngine.systemHasGate(targetSys, ownerId))
        val updatedFleets = state.fleets.map { f ->
            if (f.id == fleetId) {
                val dist = if (targetSys != null) hypot(targetSys.x - f.x, targetSys.y - f.y).toFloat() else 0.3f
                val owner = state.empires.firstOrNull { it.id == f.empireId }
                val travelTurns = if (isWormholeJump) 1
                else if (owner != null) GameEngine.travelTurns(dist, owner)
                else max(1, ceil(dist * 7.5f).toInt())
                f.copy(targetSystemId = targetSystemId, progress = 0, currentTurn = 0, totalTurns = travelTurns, autoExplore = false)
            } else f
        }
        _gameState.value = state.copy(fleets = updatedFleets)
        val targetName = targetSys?.name ?: targetSystemId
        _statusBanner.value = if (isWormholeJump) "Gate/wormhole transit to $targetName (1 Turn)!" else "Fleet dispatched toward $targetName."
    }

    fun setFleetFormation(fleetId: String, formation: BattleFormation) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            fleets = state.fleets.map { if (it.id == fleetId) it.copy(formation = formation) else it }
        )
        _statusBanner.value = "Formation set: ${formation.displayName}"
    }

    /** Roadmap #32: pin/clear the empire rally point on the starmap. */
    fun setRallyPoint(systemId: String) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            empires = state.empires.map { if (it.id == state.playerEmpireId) it.copy(rallySystemId = systemId) else it }
        )
        syncMpState()
        _statusBanner.value = "Rally point set: ${systemName(systemId)}. Idle fleets will gather there."
    }

    fun clearRallyPoint() {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            empires = state.empires.map { if (it.id == state.playerEmpireId) it.copy(rallySystemId = null) else it }
        )
        syncMpState()
        _statusBanner.value = "Rally point cleared."
    }

    /** Roadmap #32: scrap a fleet - hulls return to the alloy stockpile. */
    fun scrapFleet(fleetId: String) {
        sound.playClick()
        val state = _gameState.value
        val fleet = state.fleets.firstOrNull { it.id == fleetId } ?: return
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val ships = fleet.ships.sumOf { it.count }
        val scrapAlloys = (ships * 4 + GameEngine.warshipStrength(fleet) / 12).coerceAtLeast(5)
        if (fleet.ships.any { it.designId == "colony_ship" } && ships <= 1) {
            _statusBanner.value = "Cannot scrap: this task force carries the last colony ship."
            return
        }
        _gameState.value = state.copy(
            fleets = state.fleets.filterNot { it.id == fleetId },
            empires = state.empires.map { if (it.id == player.id) it.copy(alloys = it.alloys + scrapAlloys) else it }
        )
        syncMpState()
        logMessage("Scrapped task force at ${systemName(fleet.originSystemId)}: +$scrapAlloys alloys.")
        _statusBanner.value = "Task force scrapped: +$scrapAlloys alloys."
    }

    /** Roadmap #32: dispatch an idle fleet to the most threatened own colony. */
    fun rallyFleetToThreat(fleetId: String) {
        sound.playClick()
        val state = _gameState.value
        val fleet = state.fleets.firstOrNull { it.id == fleetId } ?: return
        if (fleet.targetSystemId != null) {
            _statusBanner.value = "Task force is already underway."
            return
        }
        val pid = state.playerEmpireId
        val origin = state.systems.firstOrNull { it.id == fleet.originSystemId }
        val threats = state.systems.filter { s ->
            s.planets.any { it.owner == pid } &&
                (s.planets.any { it.blockadedBy != null && it.owner == pid } ||
                    state.fleets.any { f ->
                        f.empireId != pid && f.originSystemId == s.id && f.targetSystemId == null &&
                            state.empires.firstOrNull { it.id == f.empireId }?.let { fo -> state.empires.firstOrNull { it.id == pid }?.let { pl -> GameEngine.isAtWar(pl, fo) } } == true &&
                            GameEngine.warshipStrength(f) > 0
                    })
        }
        val target = threats.minByOrNull { sys -> origin?.let { hypot(it.x - sys.x, it.y - sys.y) } ?: 99f }
        if (target == null) {
            _statusBanner.value = "No threatened colonies - empire borders are secure."
            return
        }
        dispatchFleet(fleetId, target.id)
        _statusBanner.value = "Task force rallied to defend ${systemName(target.id)}!"
    }

    fun toggleFleetAutoExplore(fleetId: String) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            fleets = state.fleets.map { if (it.id == fleetId) it.copy(autoExplore = !it.autoExplore) else it }
        )
    }

    fun mergeFleetsInSystem(systemId: String) {
        sound.playClick()
        val state = _gameState.value
        val playerFleetsHere = state.fleets.filter {
            it.empireId == state.playerEmpireId && it.originSystemId == systemId && it.targetSystemId == null
        }
        if (playerFleetsHere.size < 2) {
            _statusBanner.value = "Need at least 2 stationary fleets in system to merge."
            return
        }
        val combinedShips = mutableMapOf<String, Int>()
        playerFleetsHere.forEach { f ->
            f.ships.forEach { s -> combinedShips[s.designId] = (combinedShips[s.designId] ?: 0) + s.count }
        }
        val master = playerFleetsHere.first().copy(
            ships = combinedShips.entries.map { FleetShip(it.key, it.value) }
        )
        val mergedIds = playerFleetsHere.drop(1).map { it.id }.toSet()
        _gameState.value = state.copy(
            fleets = state.fleets.filterNot { mergedIds.contains(it.id) }.map { if (it.id == master.id) master else it }
        )
        _statusBanner.value = "Merged ${playerFleetsHere.size} task forces into Armada ${master.id.takeLast(4).uppercase()}!"
    }

    fun updateColonySliders(planetId: String, food: Int, prod: Int, research: Int) {
        val total = (food + prod + research).coerceAtLeast(1)
        val normFood = ((food * 100f) / total).toInt().coerceIn(0, 100)
        val normProd = ((prod * 100f) / total).toInt().coerceIn(0, 100)
        val normRes = (100 - normFood - normProd).coerceIn(0, 100)
        val state = _gameState.value
        val updatedSystems = state.systems.map { sys ->
            sys.copy(
                planets = sys.planets.map { p ->
                    if (p.id == planetId) p.copy(foodAlloc = normFood, prodAlloc = normProd, researchAlloc = normRes) else p
                }
            )
        }
        _gameState.value = state.copy(systems = updatedSystems)
    }

    fun toggleAutoGovernor(planetId: String) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            systems = state.systems.map { sys ->
                sys.copy(planets = sys.planets.map { p -> if (p.id == planetId) p.copy(autoGovernor = !p.autoGovernor) else p })
            }
        )
    }

    fun queueBuilding(planetId: String, buildingType: BuildingType) {
        sound.playClick()
        val bDef = GameData.BUILDINGS[buildingType] ?: return
        enqueueItem(planetId, BuildQueueItem(BuildItemType.BUILDING, buildingType.name, 0, bDef.cost))
    }

    fun queueShip(planetId: String, hullSize: HullSize) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val hDef = GameData.SHIP_HULLS[hullSize] ?: return
        // Roadmap 5.2: engine-side gate — racial hulls only queue for their owning race.
        if (!GameData.canEmpireDesign(player, hDef)) {
            _statusBanner.value = "This hull belongs to another race."
            return
        }
        enqueueItem(planetId, BuildQueueItem(BuildItemType.SHIP, hullSize.name.lowercase(), 0, hDef.cost))
    }

    fun queueCustomShip(planetId: String, design: ShipDesign) {
        sound.playClick()
        enqueueItem(planetId, BuildQueueItem(BuildItemType.SHIP, design.name, 0, design.cost, designId = design.id))
    }

    fun queueTerraform(planetId: String) {
        sound.playClick()
        enqueueItem(planetId, BuildQueueItem(BuildItemType.TERRAFORM, "Planetary Terraforming", 0, 220))
        unlockAchievement("terraform_world")
    }

    fun queueMegastructure(planetId: String, type: MegastructureType) {
        sound.playVictory()
        val state = _gameState.value
        val planet = state.systems.flatMap { it.planets }.firstOrNull { it.id == planetId }
        val existing = state.systems.map { it.megastructure }.firstOrNull { it != null && it.id == type && it.isComplete }
        if (existing != null && existing.systemId == planet?.systemId) {
            // Era upgrade (roadmap #20): next stage at escalated cost.
            val nextStage = existing.stage + 1
            val upgradeCost = type.cost * existing.stage
            enqueueItem(planetId, BuildQueueItem(BuildItemType.MEGASTRUCTURE, type.name, 0, upgradeCost))
            _statusBanner.value = "Era upgrade queued: ${type.name} -> stage $nextStage ($upgradeCost BC)."
            return
        }
        enqueueItem(planetId, BuildQueueItem(BuildItemType.MEGASTRUCTURE, type.name, 0, type.cost))
        unlockAchievement("megastructure_built")
    }

    private fun enqueueItem(planetId: String, item: BuildQueueItem) {
        val state = _gameState.value
        val updatedSystems = state.systems.map { sys ->
            sys.copy(
                planets = sys.planets.map { p ->
                    if (p.id != planetId) p
                    else if (p.currentBuild == null) p.copy(currentBuild = item)
                    else if (p.buildQueue.size < 5) p.copy(buildQueue = p.buildQueue + item)
                    else p
                }
            )
        }
        _gameState.value = state.copy(systems = updatedSystems)
        _statusBanner.value = "Queued ${item.itemId} on colony."
    }

    fun rushBuyBuild(planetId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val planet = state.systems.flatMap { it.planets }.firstOrNull { it.id == planetId } ?: return
        val cur = planet.currentBuild ?: return
        val remaining = (cur.cost - cur.progress).coerceAtLeast(1)
        val bcCost = remaining * 2
        if (player.bc < bcCost) {
            _statusBanner.value = "Need $bcCost BC to rush-complete ${cur.itemId}."
            return
        }
        val updatedSystems = state.systems.map { sys ->
            sys.copy(
                planets = sys.planets.map { p ->
                    if (p.id == planetId) p.copy(currentBuild = cur.copy(progress = cur.cost)) else p
                }
            )
        }
        val updatedEmpires = state.empires.map { if (it.id == player.id) it.copy(bc = it.bc - bcCost) else it }
        _gameState.value = state.copy(systems = updatedSystems, empires = updatedEmpires)
        _statusBanner.value = "Rush-bought ${cur.itemId} for $bcCost BC! Completes next turn."
    }

    fun setTaxRate(rate: Int) {
        val clamped = rate.coerceIn(0, 50)
        val state = _gameState.value
        _gameState.value = state.copy(
            empires = state.empires.map { if (it.id == state.playerEmpireId) it.copy(taxRate = clamped) else it }
        )
    }

    fun setResearchDirective(directive: ResearchDirective) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            empires = state.empires.map { if (it.id == state.playerEmpireId) it.copy(researchDirective = directive) else it }
        )
    }

    fun selectResearch(techId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val tech = GameData.TECHNOLOGIES.firstOrNull { it.id == techId } ?: return
        if (player.lockedTechIds.contains(techId)) {
            _statusBanner.value = "Tech locked by MoO2 Exclusive Branch Choice."
            return
        }
        val missing = tech.prereqs.filter { !player.researchedTechs.contains(it) }
        if (missing.isNotEmpty()) {
            _statusBanner.value = "Requires: ${missing.joinToString { id -> GameData.TECHNOLOGIES.firstOrNull { it.id == id }?.name ?: id }}"
            return
        }
        val bank = player.researchPoints
        _gameState.value = GameEngine.selectResearch(state, techId)
        _statusBanner.value = if (bank > 0) "Researching ${tech.name} (+$bank banked RP applied)." else "Now researching ${tech.name}."
    }

    fun saveShipDesign(name: String, hull: HullSize, hullTier: Int, components: List<String>, attack: Int, defense: Int, hp: Int, cost: Int) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val hullDef = GameData.SHIP_HULLS[hull]
        // Roadmap 5.2: engine-side gate — racial hulls only design for their owning race.
        if (hullDef != null && !GameData.canEmpireDesign(player, hullDef)) {
            _statusBanner.value = "Only ${hullDef.requiredRace} shipwrights may build the ${hullDef.name}."
            return
        }
        val resolvedComps = components.mapNotNull { id -> GameData.SHIP_COMPONENTS.firstOrNull { it.id == id } }
        val special = resolvedComps.firstOrNull { it.special != SpecialModule.NONE }?.special ?: SpecialModule.NONE
        // Roadmap 5.2: racial hulls fold their signature speed bonus into the design.
        val speed = max(1, resolvedComps.filter { it.type == ComponentType.ENGINE }.sumOf { it.power } + 1 + GameData.SHIP_HULLS.getValue(hull).bonusSpeed)
        val design = ShipDesign(
            id = "design_${UUID.randomUUID().toString().take(6)}",
            empireId = state.playerEmpireId,
            name = name.ifBlank { "Custom ${hull.name}" },
            hull = hull,
            components = components,
            attack = attack,
            defense = defense,
            hp = hp,
            speed = speed,
            cost = cost,
            special = special,
            hullTier = hullTier
        )
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id == state.playerEmpireId) emp.copy(customDesigns = emp.customDesigns + design) else emp
        }
        _gameState.value = state.copy(empires = updatedEmpires)
        _statusBanner.value = "Blueprint '${design.name}' saved to imperial dockyards."
    }

    fun tradeMarketResource(resource: String, buy: Boolean, blackMarket: Boolean = false) {
        sound.playClick()
        val state = _gameState.value
        val result = GameEngine.tradeMarketResource(state, state.playerEmpireId, resource, buy, blackMarket)
        if (result.ok) {
            _gameState.value = result.state
        }
        _statusBanner.value = result.message
    }

    /** Roadmap 3.10: one discounted resource deal per rogue trader post. */
    fun tradeAtRoguePost(systemId: String) {
        sound.playClick()
        val result = GameEngine.tradeAtRoguePost(_gameState.value, _gameState.value.playerEmpireId, systemId)
        if (result.ok) _gameState.value = result.state
        _statusBanner.value = result.message
    }

    /** Roadmap 3.8: buy / use one-shot field supplies. */
    fun buyConsumable(item: ConsumableItem) {
        sound.playClick()
        val result = GameEngine.buyConsumable(_gameState.value, _gameState.value.playerEmpireId, item)
        if (result.ok) _gameState.value = result.state
        _statusBanner.value = result.message
    }

    fun useConsumable(item: ConsumableItem) {
        sound.playVictory()
        val result = GameEngine.useConsumable(_gameState.value, _gameState.value.playerEmpireId, item)
        if (result.ok) _gameState.value = result.state
        _statusBanner.value = result.message
    }

    /** Roadmap 3.9: buy an equippable role item for an active council leader. */
    fun buyLeaderItem(leaderId: String, item: LeaderItem) {
        sound.playClick()
        val result = GameEngine.buyLeaderItem(_gameState.value, _gameState.value.playerEmpireId, leaderId, item)
        if (result.ok) _gameState.value = result.state
        _statusBanner.value = result.message
    }

    fun declareWar(targetEmpireId: String) {
        sound.playClick()
        updateDiplomacy(targetEmpireId, DiplomaticStatus.WAR, -100)
        logMessage("War declared against ${empireName(targetEmpireId)}!")
    }

    fun proposePeace(targetEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val target = state.empires.firstOrNull { it.id == targetEmpireId } ?: return
        // An empire whose fleets hold the upper hand keeps fighting; otherwise it signs.
        val aiStrength = GameEngine.empireWarshipStrength(state.fleets, target.id)
        val ownStrength = GameEngine.empireWarshipStrength(state.fleets, state.playerEmpireId)
        if (!target.isPlayer && aiStrength >= ownStrength * 1.25 && Random.nextFloat() >= 0.3f) {
            _statusBanner.value = "${empireName(targetEmpireId)} rejects peace: their fleets hold the upper hand."
            logMessage("Peace offer rejected by ${empireName(targetEmpireId)}.")
            return
        }
        updateDiplomacy(targetEmpireId, DiplomaticStatus.PEACE, 35)
        logMessage("Peace treaty signed with ${empireName(targetEmpireId)}.")
    }

    fun formAlliance(targetEmpireId: String) {
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val target = state.empires.firstOrNull { it.id == targetEmpireId } ?: return
        val relation = player.relations[target.id] ?: 50
        if (!target.isPlayer && (player.status[target.id] == DiplomaticStatus.WAR || relation < 55)) {
            sound.playClick()
            _statusBanner.value = "${empireName(targetEmpireId)} declines an alliance (relation $relation, needs 55 and peace)."
            return
        }
        sound.playVictory()
        updateDiplomacy(targetEmpireId, DiplomaticStatus.ALLIANCE, max(relation, 85))
        logMessage("Grand Alliance formed with ${empireName(targetEmpireId)}.")
    }

    fun signNonAggressionPact(targetEmpireId: String) {
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val target = state.empires.firstOrNull { it.id == targetEmpireId } ?: return
        val relation = player.relations[target.id] ?: 50
        sound.playClick()
        if (!target.isPlayer && (player.status[target.id] == DiplomaticStatus.WAR || relation < 30)) {
            _statusBanner.value = "${empireName(targetEmpireId)} declines a pact (relation $relation, needs 30 and peace)."
            return
        }
        updateDiplomacy(targetEmpireId, DiplomaticStatus.NON_AGGRESSION, max(relation, 45))
        logMessage("Non-Aggression Pact signed with ${empireName(targetEmpireId)}: no war while it holds.")
    }

    /** Roadmap 2.8: military access — partners share star charts every turn. */
    fun signMilitaryAccessTreaty(targetEmpireId: String) {
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val target = state.empires.firstOrNull { it.id == targetEmpireId } ?: return
        val relation = player.relations[target.id] ?: 50
        sound.playClick()
        if (player.militaryAccessPartners.contains(target.id)) {
            _statusBanner.value = "Military access with ${empireName(targetEmpireId)} already active."
            return
        }
        if (player.status[target.id] == DiplomaticStatus.WAR || relation < 40) {
            _statusBanner.value = "${empireName(targetEmpireId)} refuses military access (relation $relation, needs 40 and peace)."
            return
        }
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                when (emp.id) {
                    player.id -> emp.copy(militaryAccessPartners = emp.militaryAccessPartners + target.id)
                    target.id -> emp.copy(militaryAccessPartners = emp.militaryAccessPartners + player.id)
                    else -> emp
                }
            }
        )
        updateDiplomacy(targetEmpireId, DiplomaticStatus.PEACE, (relation + 10).coerceAtMost(100))
        logMessage("Military Access Treaty with ${empireName(targetEmpireId)}: their star charts now flow to you.")
    }

    fun signTradeTreaty(targetEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val target = state.empires.firstOrNull { it.id == targetEmpireId } ?: return
        val relation = player.relations[targetEmpireId] ?: 50
        if (player.tradeRoutes.any { it.partnerEmpireId == targetEmpireId }) return
        if (targetEmpireId != state.playerEmpireId && !target.isPlayer &&
            (player.status[targetEmpireId] == DiplomaticStatus.WAR || relation < 25)
        ) {
            _statusBanner.value = "${empireName(targetEmpireId)} declines a trade pact (relation $relation, needs 25 and peace)."
            logMessage("Trade pact rejected by ${empireName(targetEmpireId)}.")
            return
        }
        // Roadmap #7: trade capacity grows with the colonial base.
        val colonies = state.systems.sumOf { s -> s.planets.count { it.owner == player.id } }
        val routeCapacity = 2 + colonies / 3
        if (player.tradeRoutes.size >= routeCapacity) {
            _statusBanner.value = "Trade capacity reached: ${player.tradeRoutes.size}/$routeCapacity routes. Colonize more worlds to expand."
            logMessage("Trade pact blocked: route capacity ${player.tradeRoutes.size}/$routeCapacity full.")
            return
        }
        val routeValue = 25 + relation / 4
        val routeId = "tr_${UUID.randomUUID().toString().take(6)}"
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                when (emp.id) {
                    player.id -> emp.copy(
                        bc = emp.bc + 150,
                        tradeRoutes = emp.tradeRoutes + TradeRoute(routeId, emp.id, targetEmpireId, routeValue),
                        relations = emp.relations + (targetEmpireId to max(player.relations[targetEmpireId] ?: 50, 40))
                    )
                    targetEmpireId -> emp.copy(
                        tradeRoutes = emp.tradeRoutes + TradeRoute(routeId, emp.id, player.id, routeValue),
                        relations = emp.relations + (player.id to max(target.relations[player.id] ?: 50, 40))
                    )
                    else -> emp
                }
            }
        )
        syncMpState()
        logMessage("Trade pact signed with ${empireName(targetEmpireId)} (+$routeValue BC/turn). Capacity ${player.tradeRoutes.size + 1}/$routeCapacity.")
        _statusBanner.value = "Trade pact with ${empireName(targetEmpireId)}: +$routeValue BC/turn."
    }

    fun proposeResearchPact(targetEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val target = state.empires.firstOrNull { it.id == targetEmpireId } ?: return
        val relation = player.relations[targetEmpireId] ?: 50
        if (player.researchPactPartners.contains(targetEmpireId)) return
        if (!target.isPlayer && (player.status[targetEmpireId] == DiplomaticStatus.WAR || relation < 40)) {
            _statusBanner.value = "${empireName(targetEmpireId)} declines a research pact (relation $relation, needs 40 and peace)."
            logMessage("Research pact rejected by ${empireName(targetEmpireId)}.")
            return
        }
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                when (emp.id) {
                    player.id -> emp.copy(
                        researchPactPartners = emp.researchPactPartners + targetEmpireId,
                        relations = emp.relations + (targetEmpireId to max(player.relations[targetEmpireId] ?: 50, 50))
                    )
                    targetEmpireId -> emp.copy(
                        researchPactPartners = emp.researchPactPartners + player.id,
                        relations = emp.relations + (player.id to max(target.relations[player.id] ?: 50, 50))
                    )
                    else -> emp
                }
            }
        )
        syncMpState()
        logMessage("Research pact signed with ${empireName(targetEmpireId)} (+8% research per pact).")
        _statusBanner.value = "Research pact with ${empireName(targetEmpireId)}: +8% RP."
    }

    /** Roadmap #4: train an additional spy agent (max 5, 300 BC each). */
    fun trainSpyAgent() {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        if (player.spyAgents >= 5) {
            _statusBanner.value = "Spy network at full strength (5 agents)."
            return
        }
        if (player.bc < 300) {
            _statusBanner.value = "Agent training costs 300 BC (have ${player.bc})."
            return
        }
        _gameState.value = state.copy(
            empires = state.empires.map { if (it.id == player.id) it.copy(bc = it.bc - 300, spyAgents = it.spyAgents + 1) else it }
        )
        syncMpState()
        logMessage("Spy agent trained: network now at ${player.spyAgents + 1} agents (+10% success, +12% counter-espionage).")
        _statusBanner.value = "Spy agent recruited: network at ${player.spyAgents + 1}/5."
    }

    // ==================== HOTKEYS (roadmap #34) ====================
    private val _hotkeyEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val hotkeyEvents: SharedFlow<String> = _hotkeyEvents.asSharedFlow()

    /** Hardware-keyboard hotkeys: N=next turn, 1-6=tabs, M/C/P/S=dialog toggles. */
    fun onHotkey(keyCode: Int, unicodeChar: Char) {
        val st = _gameState.value
        when (unicodeChar.lowercaseChar()) {
            'n' -> if (st.status == GameStateStatus.PLAYING && !st.awaitingHotseatHandoff) nextTurn()
            '1' -> selectTab(AppTab.STARMAP)
            '2' -> selectTab(AppTab.COLONIES)
            '3' -> selectTab(AppTab.TECH)
            '4' -> selectTab(AppTab.SHIPYARD)
            '5' -> selectTab(AppTab.FLEETS)
            '6' -> selectTab(AppTab.DIPLOMACY)
            'm' -> _hotkeyEvents.tryEmit("multiplayer")
            'c' -> _hotkeyEvents.tryEmit("codex")
            'p' -> _hotkeyEvents.tryEmit("photo")
            's' -> _hotkeyEvents.tryEmit("settings")
        }
    }

    /** Batch Q: empire-wide auto-build focus for auto-governor colonies. */
    fun setBuildFocus(focus: BuildFocus) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            empires = state.empires.map { if (it.id == state.playerEmpireId) it.copy(buildFocus = focus) else it }
        )
        syncMpState()
        _statusBanner.value = "Build focus: ${focus.en}."
    }

    /** Roadmap #33: snooze an alert for N turns (resurfaces automatically). */
    fun snoozeAlert(kind: String, title: String, detail: String, tab: String, systemId: String?, turns: Int = 5) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            snoozedAlerts = state.snoozedAlerts + SnoozedAlert(
                kind = kind, title = title, detail = detail, tab = tab,
                systemId = systemId, untilTurn = state.turn + turns
            )
        )
        syncMpState()
        _statusBanner.value = "Alert snoozed for $turns turns."
    }

    /** Roadmap #31: imperial build queue operations. */
    fun queueImperialBuild(type: BuildItemType, itemId: String, cost: Int) {
        sound.playClick()
        val state = _gameState.value
        if (state.empireBuildQueue.size >= 8) {
            _statusBanner.value = "Imperial queue is full (8 items)."
            return
        }
        _gameState.value = state.copy(
            empireBuildQueue = state.empireBuildQueue + BuildQueueItem(type, itemId, 0, cost)
        )
        syncMpState()
        _statusBanner.value = "Imperial queue: $itemId added (${state.empireBuildQueue.size} queued)."
    }

    fun clearEmpireBuildQueue() {
        sound.playClick()
        _gameState.value = _gameState.value.copy(empireBuildQueue = emptyList())
        syncMpState()
        _statusBanner.value = "Imperial queue cleared."
    }

    /** Roadmap #16: pick the talent for the leveled-up admiral. */
    fun chooseTalent(talent: LeaderTalent) {
        sound.playVictory()
        val state = _gameState.value
        val choice = state.pendingTalent ?: return
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id != state.playerEmpireId) emp else emp.copy(
                leaders = emp.leaders.map { ldr ->
                    if (ldr.id == choice.leaderId) ldr.copy(talents = ldr.talents + talent) else ldr
                }
            )
        }
        _gameState.value = state.copy(empires = updatedEmpires, pendingTalent = null)
        syncMpState()
        logMessage("${choice.leaderName} learns ${talent.en}: ${talent.descEn}")
        _statusBanner.value = "${choice.leaderName} gains ${talent.en}!"
    }

    /** Roadmap #6/8: buy a researched tech from a rival empire. */
    fun buyTechFrom(rivalId: String, techId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val rival = state.empires.firstOrNull { it.id == rivalId } ?: return
        val options = GameEngine.techsBuyableFrom(state, player.id, rivalId)
        val entry = options.firstOrNull { it.first.id == techId } ?: return
        val (tech, price) = entry
        if (player.status[rivalId] == DiplomaticStatus.WAR) {
            _statusBanner.value = "No tech sales during war with ${empireName(rivalId)}."
            return
        }
        if (player.bc < price) {
            _statusBanner.value = "Not enough BC: ${tech.name} costs $price (have ${player.bc})."
            return
        }
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                when (emp.id) {
                    player.id -> emp.copy(
                        bc = emp.bc - price,
                        researchedTechs = (emp.researchedTechs + techId).distinct(),
                        relations = emp.relations + (rivalId to ((emp.relations[rivalId] ?: 50) + 6).coerceIn(0, 100))
                    )
                    rivalId -> emp.copy(
                        bc = emp.bc + price,
                        relations = emp.relations + (player.id to ((emp.relations[player.id] ?: 50) + 6).coerceIn(0, 100))
                    )
                    else -> emp
                }
            }
        )
        syncMpState()
        logMessage("Purchased ${tech.name} from ${empireName(rivalId)} for $price BC.")
        _statusBanner.value = "${tech.name} acquired from ${empireName(rivalId)} for $price BC."
    }

    /** Roadmap #6/8: sell one of our techs to a rival for BC (their doctrine decides). */
    fun sellTechTo(rivalId: String, techId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val rival = state.empires.firstOrNull { it.id == rivalId } ?: return
        val options = GameEngine.techsSellableTo(state, player.id, rivalId)
        val entry = options.firstOrNull { it.first.id == techId } ?: return
        val (tech, price) = entry
        if (player.status[rivalId] == DiplomaticStatus.WAR) {
            _statusBanner.value = "No tech sales during war with ${empireName(rivalId)}."
            return
        }
        val minRelation = if (rival.personality == com.stellarorion.strategy.domain.model.AiPersonality.AGGRESSOR) 50 else 20
        val relation = rival.relations[player.id] ?: 50
        if (rival.bc < price) {
            _statusBanner.value = "${empireName(rivalId)} cannot afford $price BC right now."
            return
        }
        if (relation < minRelation) {
            _statusBanner.value = "${empireName(rivalId)} refuses to buy tech at relation $relation (needs $minRelation)."
            return
        }
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                when (emp.id) {
                    player.id -> emp.copy(
                        bc = emp.bc + price,
                        relations = emp.relations + (rivalId to ((emp.relations[rivalId] ?: 50) + 4).coerceIn(0, 100))
                    )
                    rivalId -> emp.copy(
                        bc = emp.bc - price,
                        researchedTechs = (emp.researchedTechs + techId).distinct(),
                        relations = emp.relations + (player.id to ((emp.relations[player.id] ?: 50) + 4).coerceIn(0, 100))
                    )
                    else -> emp
                }
            }
        )
        syncMpState()
        logMessage("Sold ${tech.name} to ${empireName(rivalId)} for $price BC.")
        _statusBanner.value = "${tech.name} sold to ${empireName(rivalId)} for $price BC."
    }

    /** Roadmap #2.5: publicly denounce an empire (reputation damage both ways). */
    fun denounceEmpire(targetEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        if (player.status[targetEmpireId] == DiplomaticStatus.WAR) return
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                when (emp.id) {
                    state.playerEmpireId -> emp.copy(relations = emp.relations + (targetEmpireId to ((emp.relations[targetEmpireId] ?: 50) - 10).coerceIn(0, 100)))
                    targetEmpireId -> emp.copy(relations = emp.relations + (state.playerEmpireId to ((emp.relations[state.playerEmpireId] ?: 50) - 10).coerceIn(0, 100)))
                    else -> emp.copy(relations = emp.relations + (targetEmpireId to ((emp.relations[targetEmpireId] ?: 50) - 5).coerceIn(0, 100)))
                }
            }
        )
        syncMpState()
        logMessage("DENOUNCED ${empireName(targetEmpireId)}: Galaxy-wide reputation hit.")
        _statusBanner.value = "${empireName(targetEmpireId)} publicly denounced! Relations -10."
    }

    /** Betrayal: tear up every treaty with the target. Reputation tanks across the galaxy. */
    fun breakTreaty(targetEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val hadTreaties = player.tradeRoutes.any { it.partnerEmpireId == targetEmpireId } ||
            player.researchPactPartners.contains(targetEmpireId) ||
            player.status[targetEmpireId] in setOf(DiplomaticStatus.NON_AGGRESSION, DiplomaticStatus.ALLIANCE)
        if (!hadTreaties) {
            _statusBanner.value = "No treaties with ${empireName(targetEmpireId)} to break."
            return
        }
        val wasAllied = player.status[targetEmpireId] == DiplomaticStatus.ALLIANCE
        _gameState.value = state.copy(
            empires = state.empires.map { emp ->
                when (emp.id) {
                    player.id -> emp.copy(
                        tradeRoutes = emp.tradeRoutes.filterNot { it.partnerEmpireId == targetEmpireId },
                        researchPactPartners = emp.researchPactPartners - targetEmpireId,
                        status = emp.status + (targetEmpireId to if (wasAllied) DiplomaticStatus.WAR else DiplomaticStatus.PEACE),
                        relations = emp.relations + (targetEmpireId to ((emp.relations[targetEmpireId] ?: 50) - 50).coerceIn(0, 100))
                    )
                    targetEmpireId -> emp.copy(
                        tradeRoutes = emp.tradeRoutes.filterNot { it.partnerEmpireId == player.id },
                        researchPactPartners = emp.researchPactPartners - player.id,
                        status = emp.status + (player.id to if (wasAllied) DiplomaticStatus.WAR else DiplomaticStatus.PEACE),
                        relations = emp.relations + (player.id to 0)
                    )
                    else -> emp.copy(
                        // Casus belli: the whole galaxy takes note of a treaty breaker.
                        relations = emp.relations + (player.id to ((emp.relations[player.id] ?: 50) - 12).coerceIn(0, 100))
                    )
                }
            }
        )
        syncMpState()
        logMessage("TREACHERY: Treaties with ${empireName(targetEmpireId)} broken${if (wasAllied) " — war!" else ""}. Galaxy reputation damaged.")
        _statusBanner.value = "Treaties with ${empireName(targetEmpireId)} broken${if (wasAllied) " — WAR!" else ""}. Other empires distrust you now."
    }

    /** Answer an AI treaty offer (accept = sign the same treaty the player could sign). */
    fun resolveProposal(accept: Boolean) {
        val proposal = _gameState.value.pendingProposal ?: return
        _gameState.value = _gameState.value.copy(pendingProposal = null)
        if (accept) {
            when (proposal.kind) {
                TreatyKind.TRADE -> signTradeTreaty(proposal.fromEmpireId)
                TreatyKind.RESEARCH -> proposeResearchPact(proposal.fromEmpireId)
                TreatyKind.NON_AGGRESSION -> signNonAggressionPact(proposal.fromEmpireId)
                TreatyKind.MILITARY_ACCESS -> signMilitaryAccessTreaty(proposal.fromEmpireId)
                TreatyKind.ALLIANCE -> formAlliance(proposal.fromEmpireId)
                TreatyKind.TECH_TRADE -> {
                    val techId = proposal.techId
                    if (techId != null) {
                        val player = _gameState.value.empires.firstOrNull { it.id == _gameState.value.playerEmpireId }
                        if (player != null && player.bc >= proposal.priceBc) {
                            buyTechFrom(proposal.fromEmpireId, techId)
                        } else {
                            _statusBanner.value = "Cannot afford the ${proposal.priceBc} BC asking price - deal cancelled."
                            logMessage("Tech deal with ${empireName(proposal.fromEmpireId)} cancelled (insufficient BC).")
                        }
                    }
                }
            }
            if (proposal.kind != TreatyKind.TECH_TRADE) {
                logMessage("Accepted ${proposal.kind.title} proposal from ${empireName(proposal.fromEmpireId)}.")
            }
        } else {
            val player = _gameState.value.empires.firstOrNull { it.id == _gameState.value.playerEmpireId }
            val rel = player?.relations?.get(proposal.fromEmpireId) ?: 50
            val currentStatus = player?.status?.get(proposal.fromEmpireId) ?: DiplomaticStatus.PEACE
            updateDiplomacy(proposal.fromEmpireId, currentStatus, rel - 8)
            logMessage("Declined ${proposal.kind.title} proposal from ${empireName(proposal.fromEmpireId)}.")
            _statusBanner.value = "${empireName(proposal.fromEmpireId)} notes your refusal."
        }
    }

    fun executeEspionageMission(targetEmpireId: String, mission: EspionageMission) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        if (player.espionagePoints < mission.costEp) {
            _statusBanner.value = "Requires ${mission.costEp} EP for ${mission.title}."
            return
        }
        val targetEmpire = state.empires.firstOrNull { it.id == targetEmpireId }
        // Roadmap 5.5: pheromone tracking — swarm races spy better on biological empires.
        val successChance = (0.55 + player.spyAgents * 0.10 + player.bonuses.espionageBonus +
            GameEngine.espionageSpecialBonus(player.race, targetEmpire)).coerceIn(0.3, 0.95)
        val success = Random.nextDouble() < successChance
        val counterChance = if (targetEmpire != null && !targetEmpire.isPlayer) (0.10 + targetEmpire.spyAgents * 0.12).coerceAtMost(0.70) else 0.0
        val exposed = !success && Random.nextDouble() < counterChance

        var updatedEmpires = state.empires.map { emp ->
            if (emp.id != player.id) emp else emp.copy(espionagePoints = emp.espionagePoints - mission.costEp)
        }
        var updatedSystems = state.systems

        if (success) {
            when (mission) {
                EspionageMission.STEAL_TECH -> {
                    updatedEmpires = updatedEmpires.map { emp ->
                        if (emp.id != player.id) emp else {
                            val tid = emp.currentTechId
                            val map = emp.techProgress.toMutableMap()
                            if (tid != null) map[tid] = (map[tid] ?: 0) + 120
                            emp.copy(techProgress = map)
                        }
                    }
                }
                EspionageMission.SABOTAGE_INDUSTRY -> {
                    updatedSystems = updatedSystems.map { sys ->
                        sys.copy(planets = sys.planets.map { p ->
                            val curBuild = p.currentBuild
                            if (p.owner == targetEmpireId && curBuild != null) {
                                p.copy(currentBuild = curBuild.copy(progress = max(0, curBuild.progress - 60)))
                            } else p
                        })
                    }
                }
                EspionageMission.INCITE_UNREST -> {
                    updatedSystems = updatedSystems.map { sys ->
                        sys.copy(planets = sys.planets.map { p ->
                            if (p.owner == targetEmpireId) p.copy(morale = max(20, p.morale - 25)) else p
                        })
                    }
                }
                EspionageMission.STEAL_MAPS -> {
                    updatedSystems = updatedSystems.map { sys ->
                        if (sys.exploredBy.contains(targetEmpireId) && !sys.exploredBy.contains(player.id)) {
                            sys.copy(exploredBy = sys.exploredBy + player.id)
                        } else sys
                    }
                }
            }
            unlockAchievement("espionage_op")
            _statusBanner.value = "Espionage Success: ${mission.title} against ${empireName(targetEmpireId)}!"
            logMessage("Shadow Ops: ${mission.title} succeeded against ${empireName(targetEmpireId)}.")
        } else {
            _statusBanner.value = "Agent compromised! ${mission.title} failed (-15 Relations)."
            updatedEmpires = updatedEmpires.map { emp ->
                if (emp.id == targetEmpireId) emp.copy(relations = emp.relations + (player.id to ((emp.relations[player.id] ?: 0) - 15))) else emp
            }
        }
        if (exposed) {
            updatedEmpires = updatedEmpires.map { emp ->
                when (emp.id) {
                    player.id -> emp.copy(relations = emp.relations + (targetEmpireId to ((emp.relations[targetEmpireId] ?: 50) - 10).coerceIn(0, 100)))
                    targetEmpireId -> emp.copy(relations = emp.relations + (player.id to ((emp.relations[player.id] ?: 50) + 5).coerceIn(0, 100)))
                    else -> emp
                }
            }
            logMessage("SPY EXPOSED: ${targetEmpire?.name ?: empireName(targetEmpireId)} caught our ${mission.title} operation! Relations damaged.")
            _statusBanner.value = "Spy network exposed by ${targetEmpire?.name ?: empireName(targetEmpireId)}!"
        }
        _gameState.value = state.copy(empires = updatedEmpires, systems = updatedSystems)
        syncMpState()
    }

    fun voteSenate(inFavor: Boolean) {
        sound.playVictory()
        val state = _gameState.value
        val res = state.senate.activeResolution ?: return
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val president = state.senate.presidentEmpireId
        val topMilitaryId = state.empires.maxByOrNull { GameEngine.empireWarshipStrength(state.fleets, it.id) }?.id

        // Council weight: colonies count; the sitting president counts double.
        var votesFor = res.votesFor
        var votesAgainst = res.votesAgainst
        votesFor += if (inFavor) GameEngine.senateVoteWeight(player, state.systems, president) else 0
        votesAgainst += if (!inFavor) GameEngine.senateVoteWeight(player, state.systems, president) else 0

        state.empires.filter { it.id != player.id }.forEach { ai ->
            val weight = GameEngine.senateVoteWeight(ai, state.systems, president)
            val atWar = GameEngine.isAtWar(ai, player) || state.empires.any { it.id != ai.id && GameEngine.isAtWar(ai, it) }
            val aiInFavor = GameEngine.aiSenateVote(res.effectCode, atWar, ai.id == topMilitaryId)
            if (aiInFavor) votesFor += weight else votesAgainst += weight
        }

        val passed = GameEngine.senatePassesTier(votesFor, votesAgainst, res.tier)
        val nextLaws = if (passed) (state.senate.enactedLaws + res.effectCode).distinct() else state.senate.enactedLaws
        var nextState = state.copy(
            senate = state.senate.copy(activeResolution = null, enactedLaws = nextLaws)
        )
        if (passed && res.effectCode == "res_peace_summit") {
            nextState = GameEngine.enactPeaceSummit(nextState)
        }
        _gameState.value = nextState
        syncMpState()
        unlockAchievement("senate_vote")
        _statusBanner.value = if (passed) "Senate passed '${res.title}' ($votesFor–$votesAgainst)!" else "Senate rejected '${res.title}' ($votesFor–$votesAgainst)."
        logMessage("Galactic Senate ${if (passed) "enacted" else "defeated"} ${res.title} ($votesFor–$votesAgainst). Your weight: ${GameEngine.senateVoteWeight(player, state.systems, president)}.")
    }

    private fun updateDiplomacy(targetEmpireId: String, status: DiplomaticStatus, relationScore: Int) {
        val state = _gameState.value
        val updatedEmpires = state.empires.map { emp ->
            when (emp.id) {
                state.playerEmpireId -> emp.copy(
                    status = emp.status + (targetEmpireId to status),
                    relations = emp.relations + (targetEmpireId to relationScore)
                )
                targetEmpireId -> emp.copy(
                    status = emp.status + (state.playerEmpireId to status),
                    relations = emp.relations + (state.playerEmpireId to relationScore)
                )
                else -> emp
            }
        }
        _gameState.value = state.copy(empires = updatedEmpires)
        syncMpState()
    }

    /** Push the current state to all multiplayer peers (treaties are shared state). */
    private fun syncMpState() {
        if (mpManager.uiState.value.isConnected) {
            mpManager.broadcastCampaignState(_gameState.value)
        }
    }

    // ==================== COMBAT & INVASION ====================
    fun triggerCombat(systemId: String, enemyEmpireId: String) {
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val enemy = state.empires.firstOrNull { it.id == enemyEmpireId } ?: return
        val hasEscort = state.fleets.any {
            it.empireId == player.id && it.originSystemId == systemId && it.targetSystemId == null && GameEngine.warshipStrength(it) > 0
        }
        if (!hasEscort) {
            sound.playClick()
            _statusBanner.value = "Orbit Battle needs one of your fleets with warships in orbit of ${systemName(systemId)}."
            return
        }
        sound.playLaser()
        // Firing on an empire is a declaration of war.
        if (!GameEngine.isAtWar(player, enemy)) updateDiplomacy(enemyEmpireId, DiplomaticStatus.WAR, -100)
        val combat = GameEngine.createCombatState(systemId, player.id, enemyEmpireId, _gameState.value) ?: return
        _selectedCombatUnitId.value = combat.units.firstOrNull { it.empireId == player.id }?.id
        // Roadmap 2.3: GDF peacekeepers committed to the battle are paid from the fund once
        // (commitGdfIntervention returns the state with the charged combat already active).
        _gameState.value = GameEngine.commitGdfIntervention(_gameState.value, combat)
        unlockAchievement("first_battle")
    }

    fun selectCombatUnit(unitId: String) {
        sound.playClick()
        _selectedCombatUnitId.value = unitId
    }

    fun moveCombatUnit(targetX: Int, targetY: Int) {
        val combat = _gameState.value.activeCombat ?: return
        val unitId = _selectedCombatUnitId.value ?: return
        val updated = GameEngine.moveTacticalUnit(combat, unitId, targetX, targetY)
        if (updated != combat) {
            sound.playClick()
            _gameState.value = _gameState.value.copy(activeCombat = updated)
        }
    }

    fun overdriveCombatUnit() {
        val combat = _gameState.value.activeCombat ?: return
        val unitId = _selectedCombatUnitId.value ?: return
        val updated = GameEngine.activateOverdrive(combat, unitId)
        if (updated != combat) {
            sound.playLaser()
            _gameState.value = _gameState.value.copy(activeCombat = updated)
        }
    }

    /** Roadmap #23: set a colony's economic focus. */
    fun setPlanetSpecialization(systemId: String, planetId: String, spec: PlanetSpecialization) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            systems = state.systems.map { sys ->
                if (sys.id != systemId) sys else sys.copy(
                    planets = sys.planets.map { if (it.id == planetId) it.copy(specialization = spec) else it }
                )
            }
        )
        syncMpState()
        _statusBanner.value = "Colony focus set: ${spec.en}."
    }

    /** Roadmap #24: claim an unclaimed system with a colony ship (outpost instead of colony). */
    fun foundOutpost(systemId: String) {
        sound.playVictory()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val sys = state.systems.firstOrNull { it.id == systemId } ?: return
        if (sys.outpostOwnerId != null) {
            _statusBanner.value = "${sys.name} already hosts an outpost."
            return
        }
        if (sys.planets.any { it.owner != null }) {
            _statusBanner.value = "${sys.name} is already claimed by a colony."
            return
        }
        val activeGuardian = sys.guardian?.takeIf { !it.defeated }
        if (activeGuardian != null) {
            _statusBanner.value = "The ${activeGuardian.name} blocks any outpost at ${sys.name}."
            return
        }
        val carrier = state.fleets.firstOrNull { f ->
            f.empireId == player.id && f.originSystemId == systemId && f.targetSystemId == null &&
                f.ships.any { it.designId == "colony_ship" && it.count > 0 }
        }
        if (carrier == null) {
            _statusBanner.value = "Requires a colony ship in orbit of ${systemName(systemId)} to found an outpost."
            return
        }
        _gameState.value = state.copy(
            systems = state.systems.map { s ->
                if (s.id != systemId) s else s.copy(
                    outpostOwnerId = player.id,
                    exploredBy = (s.exploredBy + player.id).distinct(),
                    culturalInfluence = s.culturalInfluence + (player.id to ((s.culturalInfluence[player.id] ?: 0) + 50))
                )
            },
            fleets = state.fleets.mapNotNull { f ->
                if (f.id != carrier.id) return@mapNotNull f
                val ships = f.ships.mapNotNull { s ->
                    if (s.designId == "colony_ship") {
                        val remaining = s.count - 1
                        if (remaining > 0) s.copy(count = remaining) else null
                    } else s
                }
                if (ships.isEmpty()) null else f.copy(ships = ships)
            }
        )
        syncMpState()
        logMessage("Outpost founded at ${sys.name}: +2 BC/turn, extended influence.")
        _statusBanner.value = "Outpost founded at ${sys.name}!"
    }

    fun rotateCombatUnit(clockwise: Boolean) {
        val combat = _gameState.value.activeCombat ?: return
        val unitId = _selectedCombatUnitId.value ?: return
        val updated = GameEngine.rotateTacticalUnit(combat, unitId, clockwise)
        if (updated != combat) {
            sound.playClick()
            _gameState.value = _gameState.value.copy(activeCombat = updated)
        }
    }

    fun attackCombatTarget(targetUnitId: String) {
        val combat = _gameState.value.activeCombat ?: return
        val attackerId = _selectedCombatUnitId.value ?: return
        sound.playLaser()
        sound.playExplosion()
        val updated = GameEngine.resolveTacticalAttack(combat, attackerId, targetUnitId)
        if (updated.winner == _gameState.value.playerEmpireId) sound.playVictory()
        _gameState.value = _gameState.value.copy(activeCombat = updated)
        _selectedCombatUnitId.value = updated.units.firstOrNull { it.empireId == _gameState.value.playerEmpireId && !it.hasActed }?.id
    }

    fun endTacticalTurn() {
        val combat = _gameState.value.activeCombat ?: return
        sound.playClick()
        val updated = GameEngine.endTacticalTurn(combat, _gameState.value.playerEmpireId)
        _gameState.value = _gameState.value.copy(activeCombat = updated)
        _selectedCombatUnitId.value = updated.units.firstOrNull { it.empireId == _gameState.value.playerEmpireId }?.id
    }

    fun concludeCombat() {
        sound.playClick()
        val state = _gameState.value
        val combat = state.activeCombat
        if (combat?.winner != null) {
            val loserId = if (combat.winner == combat.attackerEmpireId) combat.defenderEmpireId else combat.attackerEmpireId
            // Roadmap 4.8: a retreating side breaks contact — its survivors are NOT annihilated.
            val escapedId = combat.retreatedEmpireId
            val updatedFleets = state.fleets.filterNot { f ->
                f.empireId == loserId && f.empireId != escapedId && f.originSystemId == combat.systemId && f.targetSystemId == null
            }.map { f ->
                if (f.empireId == combat.winner && f.originSystemId == combat.systemId) {
                    f.copy(ships = f.ships.map { it.copy(xp = it.xp + 30, vetLevel = min(3, (it.xp + 30) / 30)) })
                } else f
            }
            _gameState.value = state.copy(fleets = updatedFleets, activeCombat = null)
            logMessage(
                if (escapedId != null) "Surviving squadrons retreated from ${systemName(combat.systemId)}."
                else "Orbital battle at ${systemName(combat.systemId)} concluded."
            )
        } else {
            _gameState.value = state.copy(activeCombat = null)
        }
    }

    /** Roadmap 4.8: disengage from the active tactical battle with the surviving sub-fleet. */
    fun retreatCombat() {
        val state = _gameState.value
        val combat = state.activeCombat ?: return
        if (combat.isFinished) return
        sound.playClick()
        _gameState.value = state.copy(
            activeCombat = GameEngine.retreatFromCombat(combat, state.playerEmpireId)
        )
        syncMpState()
    }

    /** Roadmap #11: purchase elite equipment for the pending invasion (20 BC per squad). */
    fun fundInvasionEquipment(amountBc: Int) {
        sound.playClick()
        val state = _gameState.value
        val invasion = state.activeInvasion ?: return
        if (invasion.isFinished) return
        val player = state.empires.firstOrNull { it.id == invasion.attackerEmpireId } ?: return
        if (player.id != state.playerEmpireId) return
        if (player.bc < amountBc) {
            _statusBanner.value = "Not enough BC: equipment package costs $amountBc (have ${player.bc})."
            return
        }
        val squads = amountBc / 20
        _gameState.value = state.copy(
            empires = state.empires.map { if (it.id == player.id) it.copy(bc = it.bc - amountBc) else it },
            activeInvasion = invasion.copy(
                attackerTroops = invasion.attackerTroops + squads,
                equipmentBc = invasion.equipmentBc + amountBc
            )
        )
        syncMpState()
        logMessage("Invasion equipment funded ($amountBc BC): +$squads elite squads at ${systemName(invasion.systemId)}.")
        _statusBanner.value = "Elite equipment deployed: +$squads squads!"
    }

    fun triggerInvasion(systemId: String, planetId: String, enemyEmpireId: String) {
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val planet = state.systems.firstOrNull { it.id == systemId }?.planets?.firstOrNull { it.id == planetId } ?: return
        val orbiting = state.fleets.filter { it.empireId == player.id && it.originSystemId == systemId && it.targetSystemId == null }
        // Troops arrive in Troop Invasion Transports; without them there is nothing to land.
        val transports = orbiting.sumOf { GameEngine.transportCount(it, player.customDesigns) }
        if (transports == 0) {
            sound.playClick()
            _statusBanner.value = "Invasion needs Troop Invasion Transports in orbit (${GameData.TROOPS_PER_TRANSPORT} troops per hull)."
            return
        }
        sound.playClick()
        val shieldStrength = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.shield ?: 0 }
        // DRACONIS doctrine (roadmap #3) + BOARDING admiral talent (roadmap #16)
        val boardingAdmirals = orbiting.count { f ->
            val adm = player.leaders.firstOrNull { it.id == f.admiralId }
            adm?.talents?.contains(LeaderTalent.BOARDING) == true
        }
        val troopMult = (if (player.race == RaceId.DRACONIS) 1.25 else 1.0) + boardingAdmirals * 0.25
        val invasion = InvasionState(
            systemId = systemId,
            planetId = planetId,
            attackerEmpireId = player.id,
            defenderEmpireId = enemyEmpireId,
            attackerTroops = (transports * GameData.TROOPS_PER_TRANSPORT * troopMult).roundToInt(),
            defenderTroops = GameEngine.garrisonTroops(planet),
            shieldRemaining = shieldStrength,
            bombardmentAvailable = orbiting.any { GameEngine.warshipStrength(it) > 0 },
            transportsCommitted = transports,
            log = listOf("Planetary ground invasion commenced!${if (shieldStrength > 0) " Planetary shields active ($shieldStrength)." else ""}")
        )
        _gameState.value = state.copy(activeInvasion = invasion)
    }

    fun setInvasionTactic(tactic: InvasionTactic) {
        sound.playClick()
        val inv = _gameState.value.activeInvasion ?: return
        _gameState.value = _gameState.value.copy(activeInvasion = inv.copy(tactic = tactic))
    }

    fun bombardInvasion() {
        val inv = _gameState.value.activeInvasion ?: return
        sound.playExplosion()
        _gameState.value = _gameState.value.copy(activeInvasion = GameEngine.applyOrbitalBombardment(inv))
    }

    fun stepInvasion() {
        val inv = _gameState.value.activeInvasion ?: return
        sound.playLaser()
        sound.playExplosion()
        val updated = GameEngine.resolveInvasionRound(inv)
        if (updated.isFinished && updated.success) sound.playVictory()
        _gameState.value = _gameState.value.copy(activeInvasion = updated)
    }

    fun concludeInvasion() {
        val inv = _gameState.value.activeInvasion ?: return
        sound.playClick()
        val state = _gameState.value
        val attacker = state.empires.firstOrNull { it.id == inv.attackerEmpireId }
        // Roadmap 1.6: conquest doctrine — LIBERATION integrates (75 morale), TERROR occupies (50, unrest).
        val terror = attacker?.conquestPolicy == ConquestPolicy.TERROR
        val conquestMorale = if (terror) 50 else 75
        // The transports that carried the troops are spent, win or lose.
        var remaining = inv.transportsCommitted
        val updatedFleets = state.fleets.mapNotNull { f ->
            if (remaining == 0 || f.empireId != inv.attackerEmpireId || f.originSystemId != inv.systemId || f.targetSystemId != null) return@mapNotNull f
            val spentHere = min(remaining, GameEngine.transportCount(f, attacker?.customDesigns ?: emptyList()))
            if (spentHere == 0) return@mapNotNull f
            remaining -= spentHere
            var toRemove = spentHere
            val ships = f.ships.mapNotNull { s ->
                val isTransport = GameEngine.hullOf(s.designId, attacker?.customDesigns ?: emptyList()) == HullSize.TRANSPORT_SHIP
                if (!isTransport || toRemove == 0) s
                else {
                    val used = min(toRemove, s.count)
                    toRemove -= used
                    if (s.count > used) s.copy(count = s.count - used) else null
                }
            }
            if (ships.isEmpty()) null else f.copy(ships = ships)
        }
        val updatedSystems = if (!inv.success) state.systems else state.systems.map { sys ->
            if (sys.id != inv.systemId) sys
            else sys.copy(
                planets = sys.planets.map { p ->
                    if (p.id == inv.planetId) {
                        val newPops = p.pops.ifEmpty {
                            listOf(PopUnit("pop_${UUID.randomUUID().toString().take(6)}", attacker?.race ?: RaceId.TERRAN, PopJob.WORKER, 75))
                        }
                        p.copy(owner = inv.attackerEmpireId, pops = newPops, morale = conquestMorale, occupied = terror, currentBuild = null, buildQueue = emptyList(), blockadedBy = null)
                    } else p
                }
            )
        }
        var nextState = state.copy(systems = updatedSystems, fleets = updatedFleets, activeInvasion = null)
        if (inv.success) nextState = GameEngine.applyConquestDiplomacy(nextState, inv.attackerEmpireId)
        _gameState.value = nextState
        if (inv.success) {
            unlockAchievement("first_invasion")
            logMessage("Conquered colony in ${systemName(inv.systemId)} via ground invasion!")
        }
    }

    fun resolveEventChoice(choiceId: String) {
        sound.playSenate()
        _gameState.value = GameEngine.applyEventChoice(_gameState.value, choiceId)
    }

    fun dismissEvent() {
        sound.playClick()
        _gameState.value = _gameState.value.copy(activeEvent = null)
    }

    fun saveToSlot(slotId: Int) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        viewModelScope.launch {
            try {
                val payload = withContext(Dispatchers.Default) { json.encodeToString(state) }
                dao.upsertSaveSlot(
                    SaveSlotEntity(
                        slotId = slotId,
                        empireName = player.name,
                        raceName = GameData.RACES[player.race]?.adjective ?: player.race.name,
                        turn = state.turn,
                        treasuryBc = player.bc,
                        updatedAt = System.currentTimeMillis(),
                        serializedState = payload
                    )
                )
                _statusBanner.value = "Saved campaign to Room SQLite Slot $slotId."
            } catch (_: Exception) {
                _statusBanner.value = "Failed to save campaign to Slot $slotId."
            }
        }
    }

    fun loadFromSlot(slotId: Int) {
        sound.playClick()
        viewModelScope.launch {
            val entity = dao.getSaveSlot(slotId)
            if (entity == null) {
                _statusBanner.value = "Save Slot $slotId is empty."
                return@launch
            }
            try {
                val loaded = withContext(Dispatchers.Default) {
                    json.decodeFromString<GameState>(entity.serializedState)
                }
                _gameState.value = loaded
                _selectedSystemId.value = loaded.systems.firstOrNull()?.id
                _statusBanner.value = "Loaded Turn ${loaded.turn} from Slot $slotId."
            } catch (_: Exception) {
                _statusBanner.value = "Save Slot $slotId data is corrupted."
            }
        }
    }

    fun exportCampaignJson(): String = json.encodeToString(_gameState.value)

    fun importCampaignJson(raw: String): Boolean {
        return try {
            val loaded = json.decodeFromString<GameState>(raw.trim())
            _gameState.value = loaded
            _selectedSystemId.value = loaded.systems.firstOrNull()?.id
            _statusBanner.value = "Imported cross-platform campaign (Turn ${loaded.turn})."
            true
        } catch (_: Exception) {
            _statusBanner.value = "Invalid campaign JSON format."
            false
        }
    }

    private fun unlockAchievement(id: String) {
        val def = GameData.ACHIEVEMENTS_CATALOG.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            dao.unlockAchievement(AchievementEntity(def.id, def.title))
        }
    }

    private fun empireName(id: String): String =
        _gameState.value.empires.firstOrNull { it.id == id }?.name ?: id

    private fun systemName(id: String): String =
        _gameState.value.systems.firstOrNull { it.id == id }?.name ?: id

    private fun logMessage(msg: String) {
        viewModelScope.launch {
            dao.insertLogs(listOf(EventLogEntity(turn = _gameState.value.turn, category = "ACTION", message = msg)))
        }
    }

    companion object {
        /** Dedicated slot for automatic campaign snapshots (not shown as a manual save slot). */
        const val AUTOSAVE_SLOT = 0
    }
}
