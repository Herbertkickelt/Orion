package com.stellarorion.strategy.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stellarorion.strategy.audio.NativeSoundEngine
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.data.local.*
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.*
import com.stellarorion.strategy.domain.view.*
import com.stellarorion.strategy.network.*
import com.stellarorion.strategy.ui.theme.OrionColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.hypot
import kotlin.math.min

enum class AppTab(val label: String) {
    STARMAP("Starmap"), COLONIES("Colonies"), TECH("Research"), SHIPYARD("Shipyard"),
    FLEETS("Fleets"), DIPLOMACY("Diplomacy")
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = OrionDatabase.getInstance(application).orionDao()
    val sound = NativeSoundEngine(application)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private var localRevision = 0L
    private var localState = LocalCampaign.restore(GameState())
        set(value) {
            val next = localBoard(value.world, ++localRevision)
            field = value
            _board.value = next
        }
    private val _board = MutableStateFlow(localBoard(localState.world))
    val board: StateFlow<UiGameBoard> = _board.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.STARMAP)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()
    private val _selectedSystemId = MutableStateFlow<String?>(null)
    val selectedSystemId: StateFlow<String?> = _selectedSystemId.asStateFlow()
    private val _selectedCombatUnitId = MutableStateFlow<String?>(null)
    val selectedCombatUnitId: StateFlow<String?> = _selectedCombatUnitId.asStateFlow()

    private val prefsStore = AppPreferencesStore(application)
    private val _appPreferences = MutableStateFlow(prefsStore.load())
    val appPreferences: StateFlow<AppPreferences> = _appPreferences.asStateFlow()
    private val _soundEnabled = MutableStateFlow(_appPreferences.value.soundEnabled)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()
    private val _hudThemeMode = MutableStateFlow(_appPreferences.value.hudThemeMode)
    val hudThemeMode: StateFlow<HudThemeMode> = _hudThemeMode.asStateFlow()
    private val _mapOverlayMode = MutableStateFlow(_appPreferences.value.mapOverlayMode)
    val mapOverlayMode: StateFlow<MapOverlayMode> = _mapOverlayMode.asStateFlow()
    private val _showTurnSummary = MutableStateFlow(false)
    val showTurnSummary: StateFlow<Boolean> = _showTurnSummary.asStateFlow()
    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val mpManager = MultiplayerSyncManager(application)
    val multiplayerState: StateFlow<MultiplayerUiState> = mpManager.uiState
    val multiplayerLifecycle: StateFlow<MultiplayerLifecycle> = mpManager.lifecycleState
    val multiplayerApplications: StateFlow<List<TableApplication>> = mpManager.applications
    val multiplayerChat: StateFlow<List<TableChat>> = mpManager.chatMessages
    val seatInvitations: StateFlow<Map<GuestSeat, String>> = mpManager.invitations
    private data class OnlinePosition(val generation: Long, val position: TableScreen.Playing)
    private var onlinePosition: OnlinePosition? = null
    private var onlineRevision = -1L
    private val _tableScreen = MutableStateFlow<TableScreen?>(null)
    val tableScreen: StateFlow<TableScreen?> = _tableScreen.asStateFlow()
    private val _pendingOrder = MutableStateFlow(false)
    val pendingOrder: StateFlow<Boolean> = _pendingOrder.asStateFlow()

    private val _turnTimeLeft = MutableStateFlow<Int?>(null)
    val turnTimeLeft: StateFlow<Int?> = _turnTimeLeft.asStateFlow()
    private var timerKey: String? = null

    /** Alert snoozes are presentation state, not authority shared with other seats. */
    private val _snoozedAlerts = MutableStateFlow<List<SnoozedAlert>>(emptyList())

    private val _hotkeyEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val hotkeyEvents: SharedFlow<String> = _hotkeyEvents.asSharedFlow()

    val saveSlots = dao.observeSaveSlots().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val eventLogs = dao.observeEventLogs().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val savedCustomRaces: StateFlow<List<CustomRaceConfig>> = dao.observeCustomRaces()
        .map { list -> list.mapNotNull { runCatching { json.decodeFromString<CustomRaceConfig>(it.serializedConfig) }.getOrNull() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val achievements = dao.observeAchievements().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val metaStats: StateFlow<List<MetaStatEntity>> = dao.observeMetaStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notifications: StateFlow<List<GameEngine.GameNotification>> = combine(_board, _snoozedAlerts) { rendered, snoozed ->
        val state = rendered.gameState
        GameEngine.collectNotifications(state.copy(snoozedAlerts = state.snoozedAlerts + snoozed))
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var hasAnyCampaign = false
    private var recordedResult: String? = null

    init {
        sound.soundEnabled = _appPreferences.value.soundEnabled
        OrionColors.colorblindMode = _appPreferences.value.colorblindMode
        viewModelScope.launch {
            val packs = withContext(Dispatchers.IO) { loadModsFromFolder() }
            if (packs.isNotEmpty()) {
                GameData.installModPacks(packs)
                _statusBanner.value = "Mods loaded: ${packs.size} (${packs.sumOf { it.techs.size + it.buildings.size }} overrides)"
            }
        }
        startTurnTimerLoop()
        viewModelScope.launch {
            metaStats.collect { stats ->
                hasAnyCampaign = stats.any { it.id == "games_played" && it.value > 0 }
            }
        }
        viewModelScope.launch {
            mpManager.activeTable.collectLatest { active ->
                onlinePosition = null
                onlineRevision = -1L
                _pendingOrder.value = false
                _tableScreen.value = null
                _turnTimeLeft.value = null
                timerKey = null
                _snoozedAlerts.value = emptyList()
                recordedResult = null
                _board.value.resetForTableChange(attached = active != null)?.let { localState = LocalCampaign.restore(it) }
                if (active == null) return@collectLatest
                active.table.screen.collect { screen ->
                    if (mpManager.activeTable.value?.generation != active.generation) return@collect
                    _tableScreen.value = screen
                    when (screen) {
                        is TableScreen.Playing -> publishOnline(active, screen)
                        TableScreen.Closed -> {
                            onlinePosition = null
                            _statusBanner.value = "Table closed. Rejoin with a fresh invitation."
                            if (_board.value.source != BoardSource.LOCAL) localState = LocalCampaign.restore(GameState())
                        }
                        else -> onlinePosition = null
                    }
                }
            }
        }
    }

    /** Read optional local data packs off the UI thread with hard resource budgets. */
    private fun loadModsFromFolder(): List<ModPack> {
        val dir = getApplication<Application>().getExternalFilesDir(null)?.resolve("mods") ?: return emptyList()
        val files = dir.listFiles { file -> file.isFile && file.name.endsWith(".json") }
            ?.sortedBy { it.name }
            ?.take(MAX_MOD_FILES)
            ?: return emptyList()
        return files.mapNotNull { file ->
            runCatching {
                val text = readModText(file)
                requireModJsonDepth(text)
                json.decodeFromString<ModPack>(text).also { pack ->
                    require(pack.modName.length <= 128)
                    require(pack.techs.size <= MAX_MOD_ENTRIES)
                    require(pack.buildings.size <= BuildingType.entries.size)
                }
            }.onFailure { android.util.Log.w("OrionMods", "Mod ${file.name} failed: ${it.message}") }
                .getOrNull()
        }
    }

    private fun readModText(file: File): String {
        val output = ByteArrayOutputStream()
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer, 0, minOf(buffer.size, MAX_MOD_BYTES - total + 1))
                if (read < 0) break
                total += read
                require(total <= MAX_MOD_BYTES) { "Mod exceeds $MAX_MOD_BYTES bytes" }
                output.write(buffer, 0, read)
            }
        }
        return String(output.toByteArray(), Charsets.UTF_8)
    }

    private fun requireModJsonDepth(text: String) {
        var depth = 0
        var quoted = false
        var escaped = false
        for (char in text) {
            if (quoted) {
                when {
                    escaped -> escaped = false
                    char == '\\' -> escaped = true
                    char == '"' -> quoted = false
                }
                continue
            }
            when (char) {
                '"' -> quoted = true
                '{', '[' -> {
                    depth++
                    require(depth <= MAX_MOD_JSON_DEPTH) { "Mod JSON is nested too deeply" }
                }
                '}', ']' -> depth--
            }
            require(depth >= 0) { "Malformed mod JSON" }
        }
    }

    /** The server still validates the expiry order and the acting seat. */
    private fun startTurnTimerLoop() {
        viewModelScope.launch {
            while (currentCoroutineContext().isActive) {
                delay(1000)
                val rendered = _board.value
                val state = rendered.gameState
                val active = mpManager.activeTable.value
                val position = onlinePosition?.takeIf { it.generation == active?.generation }?.position
                val seconds = state.settings.turnTimerSeconds
                val busy = state.awaitingHotseatHandoff || state.pendingTalent != null ||
                    state.activeCombat != null || state.activeInvasion != null || state.pendingProposal != null ||
                    state.activeEvent != null
                if (active == null || position == null || state.status != GameStateStatus.PLAYING || seconds <= 0 || busy) {
                    timerKey = null
                    _turnTimeLeft.value = null
                    continue
                }
                val key = "${active.generation}:${state.turn}:${position.view.public.actingSeat}:${position.view.seat}"
                if (key != timerKey) {
                    timerKey = key
                    _turnTimeLeft.value = seconds
                    continue
                }
                val left = _turnTimeLeft.value ?: continue
                if (left > 1) {
                    _turnTimeLeft.value = left - 1
                } else if (left == 1) {
                    _turnTimeLeft.value = 0
                    val interaction = BoardInteraction(rendered, _pendingOrder.value, seatViewFor(rendered))
                    if (interaction.canOrder) {
                        _statusBanner.value = "Turn timer expired - submitting the seat's end-turn order."
                        nextTurn()
                    }
                }
            }
        }
    }

    fun previewCombat(systemId: String, enemyEmpireId: String): GameEngine.CombatPreview {
        val state = _board.value.gameState
        return GameEngine.combatPreview(state, systemId, state.playerEmpireId, enemyEmpireId)
    }

    fun selectTab(tab: AppTab) { sound.playClick(); _activeTab.value = tab }
    fun selectSystem(systemId: String?) { sound.playClick(); _selectedSystemId.value = systemId }
    fun selectCombatUnit(unitId: String) { sound.playClick(); _selectedCombatUnitId.value = unitId }
    fun setHudTheme(mode: HudThemeMode) { sound.playClick(); updateAppPreferences { it.copy(hudThemeMode = mode) } }
    fun setMapOverlay(mode: MapOverlayMode) = updateAppPreferences { it.copy(mapOverlayMode = mode) }
    fun toggleSound() = updateAppPreferences { it.copy(soundEnabled = !it.soundEnabled) }
    fun updateAppPreferences(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_appPreferences.value)
        prefsStore.save(next)
        _appPreferences.value = next
        _soundEnabled.value = next.soundEnabled
        sound.soundEnabled = next.soundEnabled
        _hudThemeMode.value = next.hudThemeMode
        _mapOverlayMode.value = next.mapOverlayMode
        OrionColors.colorblindMode = next.colorblindMode
    }
    fun clearBanner() { _statusBanner.value = null }
    fun dismissTurnSummary() { sound.playClick(); _showTurnSummary.value = false }

    fun onHotkey(keyCode: Int, unicodeChar: Char) {
        when (unicodeChar.lowercaseChar()) {
            'n' -> {
                val rendered = _board.value
                if (BoardInteraction(rendered, _pendingOrder.value, seatViewFor(rendered)).canOrder) nextTurn()
            }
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

    fun confirmHotseatHandoff() {
        sound.playClick()
        val generation = mpManager.localCampaignGeneration() ?: return
        mpManager.runLocalCampaign(generation) {
            val world = localState.world
            if (!world.awaitingHotseatHandoff) return@runLocalCampaign
            localState = localState.confirmHandoff()
            _snoozedAlerts.value = emptyList()
            val commander = world.commanderForDecision()
            _selectedSystemId.value = world.systems.firstOrNull { system -> system.planets.any { it.owner == commander } }?.id
        }
    }

    fun hostDirectMultiplayer(name: String, raceId: RaceId, label: String, bindAddress: String, advertisedAddress: String, port: Int = DirectNet.DEFAULT_SESSION_PORT) {
        sound.playClick()
        if (canOpenTable()) mpManager.hostDirect(label, name, raceId, bindAddress, advertisedAddress, port)
    }
    fun hostRelayMultiplayer(name: String, raceId: RaceId, label: String, relayAddress: String, port: Int = DirectNet.DEFAULT_SESSION_PORT, certificatePin: String, creatorCredential: String) {
        sound.playClick()
        if (canOpenTable()) mpManager.hostRelay(label, name, raceId, relayAddress, port, certificatePin, creatorCredential)
    }
    fun joinMultiplayer(privateInvitation: String, name: String, raceId: RaceId) {
        sound.playClick()
        if (canOpenTable()) mpManager.joinWithInvitation(privateInvitation, name, raceId)
    }
    private fun canOpenTable(): Boolean {
        if (_board.value.gameState.status == GameStateStatus.TITLE) return true
        _statusBanner.value = "Return to the title before opening an online table."
        return false
    }
    fun directAddressHint(): String = mpManager.detectLocalIpAddress()
    fun startDirectScan() { sound.playClick(); mpManager.startDirectScan() }
    fun stopDirectScan() = mpManager.stopDirectScan()
    fun generateSeatInvitation(seat: GuestSeat) = mpManager.createInvitation(seat)
    fun decideMultiplayerApplication(application: TableApplication, decision: Decision) = mpManager.decide(application, decision)
    fun sendMultiplayerChat(msg: String) = mpManager.sendChat(msg)
    fun disconnectMultiplayer() {
        sound.playClick()
        mpManager.disconnect()
        onlinePosition = null
        _pendingOrder.value = false
        _tableScreen.value = null
        _turnTimeLeft.value = null
        timerKey = null
        if (_board.value.source != BoardSource.LOCAL) localState = LocalCampaign.restore(GameState())
    }

    fun saveCustomRaceConfig(config: CustomRaceConfig) {
        sound.playClick()
        viewModelScope.launch {
            val payload = withContext(Dispatchers.Default) { json.encodeToString(config) }
            dao.upsertCustomRace(CustomRaceEntity(config.id, config.name, payload))
            _statusBanner.value = "Saved custom empire '${config.name}'."
        }
    }
    fun deleteCustomRaceConfig(id: String) { sound.playClick(); viewModelScope.launch { dao.deleteCustomRace(id) } }

    fun startGame(raceId: RaceId, settings: GameSettings) {
        sound.playVictory()
        val active = mpManager.activeTable.value
        if (active != null) {
            if (active !is ActiveTable.Hosting) {
                _statusBanner.value = "Only the host can start this campaign."
            } else if (_tableScreen.value !is TableScreen.Lobby) {
                _statusBanner.value = "The online campaign is not waiting in its lobby."
            } else {
                viewModelScope.launch {
                    if (!mpManager.startHosted(raceId, settings)) {
                        _statusBanner.value = "The host could not start the campaign. Resolve pending applications first."
                    } else {
                        recordedResult = null
                        _snoozedAlerts.value = emptyList()
                        sound.playRaceTheme(GameData.RACES[raceId]?.category?.name ?: "BIOLOGICAL")
                    }
                }
            }
            return
        }
        val generation = mpManager.localCampaignGeneration()
        if (generation == null || !mpManager.runLocalCampaign(generation) {
                var campaign = LocalCampaign.start(raceId, settings)
                var initial = campaign.world
                if (!hasAnyCampaign && settings.humanPlayerCount == 1) initial = initial.copy(tutorialActive = true)
                val wins = metaStats.value.firstOrNull { it.id == "games_won" }?.value ?: 0
                if (wins > 0) {
                    val bonusBc = min(1000, wins * 200)
                    initial = initial.copy(empires = initial.empires.map { empire ->
                        if (empire.id == initial.playerEmpireId) empire.copy(bc = empire.bc + bonusBc) else empire
                    })
                    _statusBanner.value = "Veteran bonus: +$bonusBc BC ($wins previous wins)."
                }
                campaign = LocalCampaign.restore(initial)
                localState = campaign
                recordedResult = null
                _snoozedAlerts.value = emptyList()
                _selectedSystemId.value = initial.systems.firstOrNull()?.id
                _activeTab.value = AppTab.STARMAP
                _showTurnSummary.value = false
                sound.playRaceTheme(GameData.RACES[raceId]?.category?.name ?: "BIOLOGICAL")
                if (raceId == RaceId.CUSTOM) unlockAchievement("custom_empire")
                if (settings.humanPlayerCount > 1) unlockAchievement("hotseat_launch")
                viewModelScope.launch {
                    dao.clearLogs()
                    val trait = GameData.resolveEffectiveRaceTrait(raceId, settings.customRace)
                    dao.insertLogs(listOf(EventLogEntity(turn = 1, category = "SYSTEM", message = "Turn 1: ${trait.name} (${settings.galaxyShape.displayName}, ${settings.researchMode.displayName}) launched.")))
                }
            }) {
            _statusBanner.value = "Wait for the online table attempt to finish before starting an offline campaign."
        }
    }

    fun returnToTitle() {
        val wasOnline = mpManager.activeTable.value != null || _board.value.source != BoardSource.LOCAL
        disconnectMultiplayer()
        _snoozedAlerts.value = emptyList()
        recordedResult = null
        if (wasOnline) {
            localState = LocalCampaign.restore(GameState())
            _selectedSystemId.value = null
        } else localState = localState.atTitle()
    }

    fun nextTurn() {
        sound.playTurnEnd()
        if (submitOnline { Order.EndStrategyTurn }) return
        val generation = mpManager.localCampaignGeneration() ?: return
        mpManager.runLocalCampaign(generation) {
            val world = localState.world
            val result = localState.play(Order.EndStrategyTurn) { localState = it }
            if (result !is RuleResult.Accepted) return@runLocalCampaign
            val next = result.next
            if (next.status == GameStateStatus.VICTORY) unlockAchievement("victory_achieved")
            GameEngine.evaluateHardTrophies(next).forEach(::unlockAchievement)
            recordCampaignResult(next)
            val prefs = _appPreferences.value
            if (prefs.autosaveEnabled && next.turn % prefs.autosaveInterval.turns == 0) {
                saveToSlot(AUTOSAVE_SLOT)
                _statusBanner.value = if (prefs.language == AppLanguage.GERMAN) "Autospeichern: Runde ${next.turn}" else "Autosaved at turn ${next.turn}"
            }
            if (next.activeCombat != null) selectLocalCombatUnit(next)
            else if (next.turn > world.turn && !next.awaitingHotseatHandoff) _showTurnSummary.value = true
            val logs = result.localOnlyLogs.map { msg ->
                val category = when {
                    "[EVENT]" in msg -> "EVENT"
                    "[SENATE]" in msg -> "SENATE"
                    "[CRISIS]" in msg -> "CRISIS"
                    "[WAR]" in msg || "[PEACE]" in msg || "[INVASION]" in msg -> "WAR"
                    else -> "TURN"
                }
                EventLogEntity(turn = next.turn, category = category, message = msg)
            }
            if (logs.isNotEmpty()) viewModelScope.launch { dao.insertLogs(logs) }
        }
    }

    private fun recordCampaignResult(state: GameState) {
        if (state.status != GameStateStatus.VICTORY && state.status != GameStateStatus.DEFEAT) return
        val key = "${mpManager.sessionGeneration}:${state.turn}:${state.status}:${state.victoryType}"
        if (recordedResult == key) return
        recordedResult = key
        hasAnyCampaign = true
        viewModelScope.launch {
            val played = (dao.getMetaStat("games_played")?.value ?: 0) + 1
            dao.upsertMetaStat(MetaStatEntity("games_played", "Campaigns played", played))
            if (state.status == GameStateStatus.VICTORY) {
                val won = (dao.getMetaStat("games_won")?.value ?: 0) + 1
                dao.upsertMetaStat(MetaStatEntity("games_won", "Campaigns won", won))
            }
        }
    }

    private fun selectLocalCombatUnit(world: GameState) {
        val commander = world.commanderForDecision()
        val mine = world.activeCombat?.units.orEmpty().filter { it.empireId == commander }
        _selectedCombatUnitId.value = mine.firstOrNull { !it.hasActed }?.id ?: mine.firstOrNull()?.id
    }

    /** The board may supply own IDs and toggle values. Only the ledger or the offline campaign applies an order. */
    private fun dispatch(build: (GameState) -> Order?) {
        if (submitOnline { build(_board.value.gameState) }) return
        val generation = mpManager.localCampaignGeneration() ?: return
        mpManager.runLocalCampaign(generation) {
            val order = try { build(localState.world) } catch (_: IllegalArgumentException) { null }
            if (order == null) {
                _statusBanner.value = "That action is unavailable."
                return@runLocalCampaign
            }
            when (val result = localState.play(order) { localState = it }) {
                is RuleResult.Rejected -> _statusBanner.value = "Order rejected: ${result.reason.name.lowercase()}."
                is RuleResult.Accepted -> {
                    result.issuerOnly?.let { notice ->
                        _statusBanner.value = notice.text
                        notice.achievement?.let(::unlockAchievement)
                    }
                    GameEngine.evaluateHardTrophies(result.next).forEach(::unlockAchievement)
                    recordCampaignResult(result.next)
                    val logs = result.localOnlyLogs.ifEmpty { listOfNotNull(result.issuerOnly?.text) }
                        .map { EventLogEntity(turn = result.next.turn, category = "ACTION", message = it) }
                    if (logs.isNotEmpty()) viewModelScope.launch { dao.insertLogs(logs) }
                    if (order is Order.AtPlanet && order.op == OrbitOp.ENGAGE ||
                        order is Order.Battle && (order.op is BattleOp.Fire || order.op == BattleOp.EndRound)) {
                        selectLocalCombatUnit(result.next)
                    }
                }
            }
        }
    }

    fun setGovernment(gov: GovernmentType) { sound.playClick(); dispatch { Order.Empire(EmpireOp.Government(gov)) } }
    fun togglePolicy(edict: PolicyEdict) {
        sound.playClick()
        dispatch { state -> state.empires.firstOrNull { it.id == state.playerEmpireId }?.let { Order.Empire(EmpireOp.Policy(edict, edict !in it.activePolicies)) } }
    }
    fun hireLeader(leaderId: String) { sound.playVictory(); dispatch { Order.Empire(EmpireOp.Recruit(LeaderId(leaderId))) } }
    fun trainSpyAgent() { sound.playClick(); dispatch { Order.Empire(EmpireOp.TrainSpy) } }
    fun setPlanetSpecialization(planetId: String, spec: PlanetSpecialization) {
        sound.playClick(); dispatch { Order.Colony(PlanetId(planetId), ColonyOp.Specialize(spec)) }
    }
    fun foundOutpost(systemId: String) { sound.playVictory(); dispatch { Order.System(BeaconId(systemId), SystemOp.OUTPOST) } }
    fun colonizePlanet(planetId: String) { sound.playClick(); dispatch { Order.AtPlanet(PlanetId(planetId), OrbitOp.SETTLE) } }
    fun scanAnomaly(systemId: String) { sound.playVictory(); dispatch { Order.System(BeaconId(systemId), SystemOp.SCAN) } }
    fun buildMiningStation(systemId: String) { sound.playClick(); dispatch { Order.System(BeaconId(systemId), SystemOp.MINE) } }
    fun buildOrUpgradeStarbase(systemId: String) { sound.playClick(); dispatch { Order.System(BeaconId(systemId), SystemOp.STARBASE) } }
    fun dispatchFleet(fleetId: String, targetSystemId: String) {
        sound.playClick(); dispatch { Order.Fleet(FleetId(fleetId), FleetOp.Send(BeaconId(targetSystemId))) }
    }
    fun setFleetFormation(fleetId: String, formation: BattleFormation) {
        sound.playClick(); dispatch { Order.Fleet(FleetId(fleetId), FleetOp.Formation(formation)) }
    }
    fun toggleFleetAutoExplore(fleetId: String) {
        sound.playClick()
        dispatch { _board.value.observation.ownFleets.firstOrNull { it.id.value == fleetId }?.let { Order.Fleet(it.id, FleetOp.Explore(!it.exploring)) } }
    }
    fun mergeFleetsInSystem(systemId: String) { sound.playClick(); dispatch { Order.System(BeaconId(systemId), SystemOp.MERGE) } }
    fun updateColonySliders(planetId: String, food: Int, prod: Int, research: Int) = dispatch {
        Order.Colony(PlanetId(planetId), ColonyOp.Allocate(Weight.from(food), Weight.from(prod), Weight.from(research)))
    }
    fun toggleAutoGovernor(planetId: String) {
        sound.playClick()
        dispatch { state -> state.systems.flatMap { it.planets }.firstOrNull { it.id == planetId && it.owner == state.playerEmpireId }?.let {
            Order.Colony(PlanetId(planetId), ColonyOp.Governor(!it.autoGovernor))
        } }
    }
    private fun enqueue(planetId: String, project: Project) = dispatch { Order.Colony(PlanetId(planetId), ColonyOp.Enqueue(project)) }
    fun queueBuilding(planetId: String, building: BuildingType) { sound.playClick(); enqueue(planetId, Project.Building(building)) }
    fun queueShip(planetId: String, hull: HullSize) { sound.playClick(); enqueue(planetId, Project.Hull(hull)) }
    fun queueCustomShip(planetId: String, design: ShipDesign) {
        sound.playClick(); dispatch { Order.Colony(PlanetId(planetId), ColonyOp.Enqueue(Project.Blueprint(DesignId(design.id)))) }
    }
    fun queueTerraform(planetId: String) { sound.playClick(); enqueue(planetId, Project.Terraform) }
    fun queueMegastructure(planetId: String, type: MegastructureType) { sound.playVictory(); enqueue(planetId, Project.Mega(type)) }
    fun rushBuyBuild(planetId: String) { sound.playClick(); dispatch { Order.Colony(PlanetId(planetId), ColonyOp.Rush) } }
    fun setTaxRate(rate: Int) = dispatch { Order.Empire(EmpireOp.Tax(TaxPercent.from(rate))) }
    fun setResearchDirective(value: ResearchDirective) { sound.playClick(); dispatch { Order.Empire(EmpireOp.Directive(value)) } }
    fun selectResearch(techId: String) { sound.playClick(); dispatch { Order.Empire(EmpireOp.Research(TechId(techId))) } }
    fun saveShipDesign(name: String, hull: HullSize, components: List<String>) {
        sound.playClick()
        dispatch { Order.Empire(EmpireOp.Blueprint(BlueprintSpec.from(DisplayName.parse(name.ifBlank { "Custom ${hull.name}" }), hull, components.map(::ComponentId)))) }
    }
    fun tradeMarketResource(resource: String, buy: Boolean) {
        sound.playClick()
        dispatch { Resource.entries.firstOrNull { it.name.equals(resource, ignoreCase = true) }?.let {
            Order.Empire(EmpireOp.Market(it, if (buy) MarketSide.BUY else MarketSide.SELL))
        } }
    }
    private fun treaty(other: String, intent: TreatyIntent) {
        sound.playClick(); dispatch { Order.Contact(EmpireId(other), ForeignOp.Treaty(intent)) }
    }
    fun declareWar(other: String) = treaty(other, TreatyIntent.DECLARE_WAR)
    fun proposePeace(other: String) = treaty(other, TreatyIntent.PROPOSE_PEACE)
    fun formAlliance(other: String) = treaty(other, TreatyIntent.ALLY)
    fun signNonAggressionPact(other: String) = treaty(other, TreatyIntent.NON_AGGRESSION)
    fun signTradeTreaty(other: String) = treaty(other, TreatyIntent.TRADE)
    fun proposeResearchPact(other: String) = treaty(other, TreatyIntent.RESEARCH_PACT)
    fun breakTreaty(other: String) = treaty(other, TreatyIntent.BREAK_TREATY)
    fun buyTechFrom(rival: String, quote: TechQuote) = tradeTech(rival, quote, MarketSide.BUY)
    fun sellTechTo(rival: String, quote: TechQuote) = tradeTech(rival, quote, MarketSide.SELL)
    private fun tradeTech(rival: String, quote: TechQuote, side: MarketSide) {
        sound.playClick()
        dispatch {
            val current = _board.value
            BoardInteraction(current, _pendingOrder.value, seatViewFor(current)).quotedOrder(rival, quote, side)
        }
    }
    fun resolveProposal(shown: DiplomaticProposal, accept: Boolean) {
        sound.playClick()
        dispatch { state -> state.proposalForCommander()?.takeIf { it == shown }?.let {
            Order.Contact(EmpireId(it.fromEmpireId), ForeignOp.Treaty(if (accept) TreatyIntent.ACCEPT_PROPOSAL else TreatyIntent.DECLINE_PROPOSAL))
        } }
    }
    fun executeEspionageMission(other: String, mission: EspionageMission) {
        sound.playClick(); dispatch { Order.Contact(EmpireId(other), ForeignOp.Spy(mission)) }
    }
    fun voteSenate(inFavor: Boolean) {
        sound.playVictory(); dispatch { it.senate.activeResolution?.let { res -> Order.Ballot(ResolutionId(res.id), inFavor) } }
    }

    /** Resolve a previewed contact to the current planet target, then use the normal ledger order. */
    fun triggerCombat(systemId: String, enemyEmpireId: String) {
        val target = _board.value.gameState.systems.firstOrNull { it.id == systemId }
            ?.planets?.firstOrNull { it.owner == enemyEmpireId }
        if (target == null) {
            _statusBanner.value = "The previewed target is no longer visible in this system."
            return
        }
        engagePlanet(target.id)
    }

    fun engagePlanet(planetId: String) { sound.playLaser(); dispatch { Order.AtPlanet(PlanetId(planetId), OrbitOp.ENGAGE) } }
    fun triggerInvasion(planetId: String) { sound.playClick(); dispatch { Order.AtPlanet(PlanetId(planetId), OrbitOp.LAND) } }
    private fun battleUnit(build: (UnitId) -> BattleOp) = dispatch { _selectedCombatUnitId.value?.let { Order.Battle(build(UnitId(it))) } }
    fun moveCombatUnit(x: Int, y: Int) { sound.playClick(); battleUnit { BattleOp.Move(it, Cell.at(x, y)) } }
    fun overdriveCombatUnit() { sound.playLaser(); battleUnit { BattleOp.Boost(it) } }
    fun rotateCombatUnit(clockwise: Boolean) { sound.playClick(); battleUnit { BattleOp.Rotate(it, clockwise) } }
    fun attackCombatTarget(target: String) { sound.playLaser(); battleUnit { BattleOp.Fire(it, UnitId(target)) } }
    fun endTacticalTurn() { sound.playClick(); dispatch { Order.Battle(BattleOp.EndRound) } }
    fun concludeCombat() { sound.playClick(); dispatch { Order.Battle(BattleOp.Close) } }
    fun setInvasionTactic(tactic: InvasionTactic) { sound.playClick(); dispatch { Order.Landing(LandingOp.Tactic(tactic)) } }
    fun bombardInvasion() { sound.playExplosion(); dispatch { Order.Landing(LandingOp.Bombard) } }
    fun stepInvasion() { sound.playLaser(); sound.playExplosion(); dispatch { Order.Landing(LandingOp.Wave) } }
    fun concludeInvasion() { sound.playClick(); dispatch { Order.Landing(LandingOp.Close) } }
    fun resolveEventChoice(choiceId: String) {
        sound.playVictory(); dispatch { it.activeEvent?.let { event -> Order.Event(EventId(event.id), EventOp.Choose(ChoiceId(choiceId))) } }
    }
    fun dismissEvent() { sound.playClick(); dispatch { it.activeEvent?.let { event -> Order.Event(EventId(event.id), EventOp.Acknowledge) } } }

    /** Dispatching to a known threat uses the ordinary fleet order in either mode. */
    fun rallyFleetToThreat(fleetId: String) {
        sound.playClick()
        val state = _board.value.gameState
        val fleet = state.fleets.firstOrNull { it.id == fleetId && it.empireId == state.playerEmpireId }
        if (fleet == null) {
            _statusBanner.value = "That task force is unavailable."
            return
        }
        if (fleet.targetSystemId != null) {
            _statusBanner.value = "Task force is already underway."
            return
        }
        val origin = state.systems.firstOrNull { it.id == fleet.originSystemId }
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId }
        val threats = state.systems.filter { system ->
            system.planets.any { it.owner == state.playerEmpireId } &&
                (system.planets.any { it.owner == state.playerEmpireId && it.blockadedBy != null } ||
                    state.fleets.any { other ->
                        other.empireId != state.playerEmpireId && other.originSystemId == system.id &&
                            other.targetSystemId == null && state.empires.firstOrNull { it.id == other.empireId }
                                ?.let { owner -> player != null && GameEngine.isAtWar(player, owner) && GameEngine.warshipStrength(other, owner) > 0 } == true
                    })
        }
        val target = threats.minByOrNull { system -> origin?.let { hypot(it.x - system.x, it.y - system.y) } ?: 99f }
        if (target == null) {
            _statusBanner.value = "No threatened colonies - empire borders are secure."
            return
        }
        dispatchFleet(fleetId, target.id)
        _statusBanner.value = "Rally order requested for ${target.name}."
    }

    /** Features without a ledger operation remain offline; never mutate a seat's render board. */
    private fun offlineMutation(feature: String, block: () -> Unit) {
        val generation = mpManager.localCampaignGeneration()
        if (generation == null || _board.value.source != BoardSource.LOCAL) {
            _statusBanner.value = "$feature is currently available offline only; the online ledger has no matching order."
            return
        }
        if (!mpManager.runLocalCampaign(generation, block)) {
            _statusBanner.value = "Wait for the current campaign operation to finish."
        }
    }

    private fun replaceOfflineWorld(transform: (GameState) -> GameState) {
        localState = LocalCampaign.restore(transform(localState.world))
    }

    fun renameFleet(fleetId: String, name: String) {
        sound.playClick()
        offlineMutation("Fleet renaming") {
            val state = localState.world
            val actor = state.commanderForDecision()
            if (state.fleets.none { it.id == fleetId && it.empireId == actor }) return@offlineMutation
            replaceOfflineWorld { world ->
                world.copy(fleets = world.fleets.map { fleet ->
                    if (fleet.id == fleetId && fleet.empireId == actor) fleet.copy(name = name.trim().take(24).ifBlank { null }) else fleet
                })
            }
            _statusBanner.value = "Task force renamed."
        }
    }

    fun setRallyPoint(systemId: String) {
        sound.playClick()
        offlineMutation("Rally points") {
            if (localState.world.systems.none { it.id == systemId }) return@offlineMutation
            val actor = localState.world.commanderForDecision()
            replaceOfflineWorld { world ->
                world.copy(empires = world.empires.map { empire ->
                    if (empire.id == actor) empire.copy(rallySystemId = systemId) else empire
                })
            }
            _statusBanner.value = "Rally point set: ${systemName(systemId)}. Idle fleets will gather there."
        }
    }

    fun clearRallyPoint() {
        sound.playClick()
        offlineMutation("Rally points") {
            val actor = localState.world.commanderForDecision()
            replaceOfflineWorld { world ->
                world.copy(empires = world.empires.map { empire ->
                    if (empire.id == actor) empire.copy(rallySystemId = null) else empire
                })
            }
            _statusBanner.value = "Rally point cleared."
        }
    }

    fun scrapFleet(fleetId: String) {
        sound.playClick()
        offlineMutation("Fleet scrapping") {
            val state = localState.world
            val actor = state.commanderForDecision()
            val fleet = state.fleets.firstOrNull { it.id == fleetId && it.empireId == actor } ?: return@offlineMutation
            val player = state.empires.firstOrNull { it.id == actor } ?: return@offlineMutation
            val ships = fleet.ships.sumOf { it.count }
            val scrapAlloys = (ships * 4 + GameEngine.warshipStrength(fleet, player) / 12).coerceAtLeast(5)
            if (fleet.ships.any { it.designId == "colony_ship" } && ships <= 1) {
                _statusBanner.value = "Cannot scrap: this task force carries the last colony ship."
                return@offlineMutation
            }
            replaceOfflineWorld { world ->
                world.copy(
                    fleets = world.fleets.filterNot { it.id == fleetId },
                    empires = world.empires.map { empire ->
                        if (empire.id == player.id) empire.copy(alloys = empire.alloys + scrapAlloys) else empire
                    }
                )
            }
            logMessage("Scrapped task force at ${systemName(fleet.originSystemId)}: +$scrapAlloys alloys.")
            _statusBanner.value = "Task force scrapped: +$scrapAlloys alloys."
        }
    }

    fun ackTutorial(step: Int) {
        offlineMutation("Tutorial acknowledgement") {
            val state = localState.world
            if (!state.tutorialActive || step != state.tutorialStep) return@offlineMutation
            replaceOfflineWorld { it.copy(tutorialAckStep = step) }
        }
    }

    fun setBuildFocus(focus: BuildFocus) {
        sound.playClick()
        offlineMutation("Imperial build focus") {
            val actor = localState.world.commanderForDecision()
            replaceOfflineWorld { world ->
                world.copy(empires = world.empires.map { empire ->
                    if (empire.id == actor) empire.copy(buildFocus = focus) else empire
                })
            }
            _statusBanner.value = "Build focus: ${focus.en}."
        }
    }

    fun snoozeAlert(kind: String, title: String, detail: String, tab: String, systemId: String?, turns: Int = 5) {
        sound.playClick()
        val duration = turns.coerceIn(1, 9_999)
        val snoozed = SnoozedAlert(kind, title, detail, tab, systemId, _board.value.gameState.turn + duration)
        _snoozedAlerts.value = _snoozedAlerts.value.filterNot { it.kind == kind && it.title == title } + snoozed
        _statusBanner.value = "Alert snoozed for $duration turns."
    }

    fun queueImperialBuild(type: BuildItemType, itemId: String, cost: Int) {
        sound.playClick()
        offlineMutation("The imperial build queue") {
            val state = localState.world
            if (state.empires.count { it.isPlayer } > 1) {
                _statusBanner.value = "The shared imperial queue is currently single-commander only."
                return@offlineMutation
            }
            if (state.empireBuildQueue.size >= 8) {
                _statusBanner.value = "Imperial queue is full (8 items)."
                return@offlineMutation
            }
            replaceOfflineWorld { it.copy(empireBuildQueue = it.empireBuildQueue + BuildQueueItem(type, itemId, 0, cost)) }
            _statusBanner.value = "Imperial queue: $itemId added (${state.empireBuildQueue.size + 1} queued)."
        }
    }

    fun clearEmpireBuildQueue() {
        sound.playClick()
        offlineMutation("The imperial build queue") {
            if (localState.world.empires.count { it.isPlayer } > 1) {
                _statusBanner.value = "The shared imperial queue is currently single-commander only."
                return@offlineMutation
            }
            replaceOfflineWorld { it.copy(empireBuildQueue = emptyList()) }
            _statusBanner.value = "Imperial queue cleared."
        }
    }

    fun chooseTalent(talent: LeaderTalent) {
        sound.playVictory()
        offlineMutation("Admiral talents") {
            val state = localState.world
            val choice = state.pendingTalent ?: return@offlineMutation
            if (talent !in choice.options) return@offlineMutation
            val actor = state.commanderForDecision()
            replaceOfflineWorld { world ->
                world.copy(
                    empires = world.empires.map { empire ->
                        if (empire.id != actor) empire else empire.copy(leaders = empire.leaders.map { leader ->
                            if (leader.id == choice.leaderId) leader.copy(talents = (leader.talents + talent).distinct()) else leader
                        })
                    },
                    pendingTalent = null
                )
            }
            logMessage("${choice.leaderName} learns ${talent.en}: ${talent.descEn}")
            _statusBanner.value = "${choice.leaderName} gains ${talent.en}!"
        }
    }

    fun denounceEmpire(targetEmpireId: String) {
        sound.playClick()
        offlineMutation("Denunciation") {
            val state = localState.world
            val actor = state.commanderForDecision()
            val player = state.empires.firstOrNull { it.id == actor } ?: return@offlineMutation
            if (targetEmpireId == player.id || state.empires.none { it.id == targetEmpireId } || player.status[targetEmpireId] == DiplomaticStatus.WAR) return@offlineMutation
            replaceOfflineWorld { world ->
                world.copy(empires = world.empires.map { empire ->
                    when (empire.id) {
                        actor -> empire.copy(relations = empire.relations + (targetEmpireId to ((empire.relations[targetEmpireId] ?: 50) - 10).coerceIn(0, 100)))
                        targetEmpireId -> empire.copy(relations = empire.relations + (actor to ((empire.relations[actor] ?: 50) - 10).coerceIn(0, 100)))
                        else -> empire.copy(relations = empire.relations + (targetEmpireId to ((empire.relations[targetEmpireId] ?: 50) - 5).coerceIn(0, 100)))
                    }
                })
            }
            logMessage("DENOUNCED ${empireName(targetEmpireId)}: Galaxy-wide reputation hit.")
            _statusBanner.value = "${empireName(targetEmpireId)} publicly denounced! Relations -10."
        }
    }

    fun fundInvasionEquipment(amountBc: Int) {
        sound.playClick()
        offlineMutation("Invasion equipment funding") {
            val state = localState.world
            val invasion = state.activeInvasion ?: return@offlineMutation
            if (invasion.isFinished || invasion.attackerEmpireId != state.commanderForDecision() || amountBc < 20) return@offlineMutation
            val player = state.empires.firstOrNull { it.id == invasion.attackerEmpireId } ?: return@offlineMutation
            if (player.bc < amountBc) {
                _statusBanner.value = "Not enough BC: equipment package costs $amountBc (have ${player.bc})."
                return@offlineMutation
            }
            val squads = amountBc / 20
            replaceOfflineWorld { world ->
                world.copy(
                    empires = world.empires.map { empire -> if (empire.id == player.id) empire.copy(bc = empire.bc - amountBc) else empire },
                    activeInvasion = invasion.copy(attackerTroops = invasion.attackerTroops + squads, equipmentBc = invasion.equipmentBc + amountBc)
                )
            }
            logMessage("Invasion equipment funded ($amountBc BC): +$squads elite squads at ${systemName(invasion.systemId)}.")
            _statusBanner.value = "Elite equipment deployed: +$squads squads!"
        }
    }

    private fun archiveAvailable(active: ActiveTable?, source: BoardSource): Boolean = !_pendingOrder.value && when (active) {
        null -> mpManager.localCampaignGeneration() != null && source == BoardSource.LOCAL && localState.world.status != GameStateStatus.TITLE
        is ActiveTable.Hosting -> source == BoardSource.HOSTED_ONLINE && onlinePosition?.generation == active.generation
        is ActiveTable.Joined -> false
    }

    fun saveToSlot(slotId: Int) {
        sound.playClick()
        val source = _board.value.source
        val generation = mpManager.sessionGeneration
        val active = mpManager.activeTable.value
        if (!archiveAvailable(active, source)) {
            _statusBanner.value = "Only an active offline campaign or its host can save."
            return
        }
        val metadataEmpireId = if (active is ActiveTable.Hosting) onlinePosition?.position?.view?.me?.card?.id?.value ?: return else localState.world.playerEmpireId
        val offlineWorld = if (active == null) localState.world else null
        viewModelScope.launch {
            val state = offlineWorld ?: mpManager.snapshotForLocalSave()
            if (state == null || generation != mpManager.sessionGeneration) {
                _statusBanner.value = "The campaign snapshot is no longer available."
                return@launch
            }
            val empire = state.empires.firstOrNull { it.id == metadataEmpireId } ?: return@launch
            try {
                val payload = withContext(Dispatchers.Default) { json.encodeToString(state) }
                if (generation != mpManager.sessionGeneration) return@launch
                dao.upsertSaveSlot(SaveSlotEntity(slotId, empire.name, GameData.RACES[empire.race]?.adjective ?: empire.race.name, state.turn, empire.bc, System.currentTimeMillis(), payload))
                _statusBanner.value = "Saved campaign to Room SQLite Slot $slotId."
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _statusBanner.value = "Failed to save campaign to Slot $slotId."
            }
        }
    }

    fun loadFromSlot(slotId: Int) {
        sound.playClick()
        val generation = mpManager.localCampaignGeneration()
        if (generation == null || !_board.value.canLoad) {
            _statusBanner.value = "Close the online table before loading a campaign."
            return
        }
        viewModelScope.launch {
            val entity = dao.getSaveSlot(slotId)
            if (!mpManager.isLocalCampaignOperationCurrent(generation)) return@launch
            if (entity == null) {
                _statusBanner.value = "Save Slot $slotId is empty."
                return@launch
            }
            try {
                val loaded = withContext(Dispatchers.Default) { LocalCampaign.restore(json.decodeFromString<GameState>(entity.serializedState)) }
                mpManager.runLocalCampaign(generation) {
                    localState = loaded
                    recordedResult = null
                    _snoozedAlerts.value = emptyList()
                    _selectedSystemId.value = loaded.world.systems.firstOrNull()?.id
                    _statusBanner.value = "Loaded Turn ${loaded.world.turn} from Slot $slotId."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _statusBanner.value = "Save Slot $slotId data is corrupted."
            }
        }
    }

    fun exportCampaignJson(onReady: (String) -> Unit) {
        val source = _board.value.source
        val generation = mpManager.sessionGeneration
        val active = mpManager.activeTable.value
        if (!archiveAvailable(active, source)) {
            _statusBanner.value = "Only an active offline campaign or its host can export."
            return
        }
        val offlineWorld = if (active == null) localState.world else null
        viewModelScope.launch {
            val state = offlineWorld ?: mpManager.snapshotForLocalSave()
            if (state == null || generation != mpManager.sessionGeneration) {
                _statusBanner.value = "The authoritative campaign snapshot is unavailable."
                return@launch
            }
            val payload = withContext(Dispatchers.Default) { json.encodeToString(state) }
            if (generation == mpManager.sessionGeneration) onReady(payload)
        }
    }

    fun importCampaignJson(raw: String): Boolean {
        val generation = mpManager.localCampaignGeneration()
        if (generation == null || !_board.value.canImport) {
            _statusBanner.value = "Close the online table before importing a campaign."
            return false
        }
        return try {
            val loaded = LocalCampaign.restore(json.decodeFromString<GameState>(raw.trim()))
            mpManager.runLocalCampaign(generation) {
                localState = loaded
                recordedResult = null
                _snoozedAlerts.value = emptyList()
                _selectedSystemId.value = loaded.world.systems.firstOrNull()?.id
                _statusBanner.value = "Imported cross-platform campaign (Turn ${loaded.world.turn})."
            }
        } catch (_: Exception) {
            _statusBanner.value = "Invalid campaign JSON format."
            false
        }
    }

    internal fun seatViewFor(rendered: UiGameBoard): SeatView? {
        if (rendered.source == BoardSource.LOCAL || rendered !== _board.value) return null
        return onlinePosition?.takeIf {
            it.generation == mpManager.activeTable.value?.generation && it.position.revision == rendered.revision
        }?.position?.view
    }

    private fun publishOnline(active: ActiveTable, position: TableScreen.Playing) {
        if (mpManager.activeTable.value?.generation != active.generation || position.revision < onlineRevision) return
        val source = if (active is ActiveTable.Hosting) BoardSource.HOSTED_ONLINE else BoardSource.JOINED_ONLINE
        onlineRevision = position.revision
        onlinePosition = OnlinePosition(active.generation, position)
        val next = position.view.toUiGameBoard(position.revision, source, canMove = position.move != null)
        _board.value = next
        recordCampaignResult(next.gameState)
        val battle = position.view.decision as? MyDecision.Battle
        if (battle != null && battle.mine.none { it.visible.id.value == _selectedCombatUnitId.value }) {
            _selectedCombatUnitId.value = battle.mine.firstOrNull { !it.acted }?.visible?.id?.value ?: battle.mine.firstOrNull()?.visible?.id?.value
        }
        if (next.gameState.systems.none { it.id == _selectedSystemId.value }) _selectedSystemId.value = next.gameState.systems.firstOrNull()?.id
    }

    private fun submitOnline(build: (TableScreen.Playing) -> Order?): Boolean {
        val active = mpManager.activeTable.value
        if (active == null) {
            if (mayDispatchOffline(mpManager.lifecycleState.value, _board.value.source)) return false
            _statusBanner.value = "Wait for the online table to finish opening or closing."
            return true
        }
        val captured = onlinePosition
        if (_pendingOrder.value) {
            _statusBanner.value = "Waiting for the previous order receipt."
            return true
        }
        if (captured == null || captured.generation != active.generation || captured.position.revision != _board.value.revision || captured.position.move == null) {
            _statusBanner.value = "Wait for a current decision owned by your seat."
            return true
        }
        val order = try { build(captured.position) } catch (_: IllegalArgumentException) { null }
        if (order == null) {
            _statusBanner.value = "That action is unavailable in the current view."
            return true
        }
        val move = requireNotNull(captured.position.move)
        _pendingOrder.value = true
        viewModelScope.launch {
            val receipt = try {
                withContext(Dispatchers.IO) { move.play(order) }
            } catch (cancelled: CancellationException) {
                if (!currentCoroutineContext().isActive) throw cancelled
                null
            } catch (_: Exception) {
                null
            }
            if (mpManager.activeTable.value?.generation != active.generation) return@launch
            _pendingOrder.value = false
            if (receipt == null) {
                _statusBanner.value = "The table closed before the order receipt arrived."
                return@launch
            }
            publishOnline(active, receipt.position)
            when (val result = receipt.result) {
                is MoveResult.Accepted -> {
                    result.notice?.achievement?.let(::unlockAchievement)
                    _statusBanner.value = result.notice?.text ?: "Order accepted."
                }
                is MoveResult.Rejected -> _statusBanner.value = "Order rejected: ${result.reason.name.lowercase()}."
            }
        }
        return true
    }

    override fun onCleared() {
        mpManager.close()
        onlinePosition = null
        _pendingOrder.value = false
        _tableScreen.value = null
        if (_board.value.source != BoardSource.LOCAL) localState = LocalCampaign.restore(GameState())
        super.onCleared()
    }

    private fun unlockAchievement(id: String) {
        val def = GameData.ACHIEVEMENTS_CATALOG.firstOrNull { it.id == id } ?: return
        viewModelScope.launch { dao.unlockAchievement(AchievementEntity(def.id, def.title)) }
    }

    private fun empireName(id: String): String = localState.world.empires.firstOrNull { it.id == id }?.name ?: id

    private fun systemName(id: String): String = localState.world.systems.firstOrNull { it.id == id }?.name ?: id

    private fun logMessage(message: String) {
        viewModelScope.launch {
            dao.insertLogs(listOf(EventLogEntity(turn = localState.world.turn, category = "ACTION", message = message)))
        }
    }

    companion object {
        const val AUTOSAVE_SLOT = 0
        private const val MAX_MOD_FILES = 16
        private const val MAX_MOD_BYTES = 1_048_576
        private const val MAX_MOD_JSON_DEPTH = 64
        private const val MAX_MOD_ENTRIES = 512
    }
}

internal fun mayDispatchOffline(lifecycle: MultiplayerLifecycle, source: BoardSource): Boolean =
    lifecycle is MultiplayerLifecycle.Closed && source == BoardSource.LOCAL

internal fun GameState.proposalForCommander(): DiplomaticProposal? = pendingProposal?.takeIf {
    it.targetEmpireId == playerEmpireId && !awaitingHotseatHandoff && status == GameStateStatus.PLAYING &&
        activeCombat == null && activeEvent == null && activeInvasion == null
}

internal fun UiGameBoard.resetForTableChange(attached: Boolean): GameState? =
    if (attached || source != BoardSource.LOCAL) GameState() else null

internal fun localBoard(state: GameState, revision: Long = 0L): UiGameBoard {
    val commander = state.commanderForDecision()
    val displayed = if (commander == state.playerEmpireId) state else state.copy(playerEmpireId = commander)
    return UiGameBoard(
        revision = revision, source = BoardSource.LOCAL, canMove = !state.awaitingHotseatHandoff, gameState = displayed,
        observation = BoardObservation(
            surveyedSystems = emptySet(), liveSystems = emptySet(), knownOwnership = emptyMap(), currentBiomes = emptyMap(),
            ownFleets = displayed.localPlayerFleets(), sightings = emptyList()
        )
    )
}
