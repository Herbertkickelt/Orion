package com.stellarorion.strategy.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stellarorion.strategy.audio.NativeSoundEngine
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.data.local.*
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.network.MultiplayerSyncManager
import com.stellarorion.strategy.network.MultiplayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import kotlin.math.ceil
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

    private val _hudThemeMode = MutableStateFlow(HudThemeMode.OBSIDIAN_CYAN)
    val hudThemeMode: StateFlow<HudThemeMode> = _hudThemeMode.asStateFlow()

    private val _mapOverlayMode = MutableStateFlow(MapOverlayMode.STANDARD)
    val mapOverlayMode: StateFlow<MapOverlayMode> = _mapOverlayMode.asStateFlow()

    private val _showTurnSummary = MutableStateFlow(false)
    val showTurnSummary: StateFlow<Boolean> = _showTurnSummary.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val mpManager = MultiplayerSyncManager { remoteState ->
        _gameState.value = remoteState
        if (_selectedSystemId.value == null) {
            _selectedSystemId.value = remoteState.systems.firstOrNull()?.id
        }
        _statusBanner.value = "Synced Online Turn ${remoteState.turn}"
    }
    val multiplayerState: StateFlow<MultiplayerUiState> = mpManager.uiState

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

    val achievements: StateFlow<List<AchievementEntity>> = dao.observeAchievements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tab: AppTab) {
        sound.playClick()
        _activeTab.value = tab
    }

    fun setHudTheme(mode: HudThemeMode) {
        sound.playClick()
        _hudThemeMode.value = mode
        _statusBanner.value = "HUD Theme set to ${mode.label}"
    }

    fun setMapOverlay(mode: MapOverlayMode) {
        sound.playClick()
        _mapOverlayMode.value = mode
    }

    fun toggleSound() {
        val next = !_soundEnabled.value
        _soundEnabled.value = next
        sound.soundEnabled = next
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

        val initial = GameEngine.createNewGame(raceId, settings.copy(humanPlayerCount = effectiveHumans))
        _gameState.value = initial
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
        val prevTurn = _gameState.value.turn
        val result = GameEngine.processNextTurn(_gameState.value)
        _gameState.value = result.nextState
        if (result.nextState.status == GameStateStatus.VICTORY) unlockAchievement("victory_achieved")

        if (mpManager.uiState.value.isConnected) {
            mpManager.broadcastCampaignState(result.nextState)
        }

        val nextCombat = result.nextState.activeCombat
        if (nextCombat != null) {
            _selectedCombatUnitId.value = nextCombat.units.firstOrNull {
                it.empireId == result.nextState.playerEmpireId
            }?.id
        } else if (result.nextState.turn > prevTurn && !result.nextState.awaitingHotseatHandoff) {
            _showTurnSummary.value = true
        }

        viewModelScope.launch {
            val entities = result.generatedLogs.map { msg ->
                EventLogEntity(
                    turn = result.nextState.turn,
                    category = when {
                        msg.contains("[EVENT]") -> "EVENT"
                        msg.contains("[SENATE]") -> "SENATE"
                        msg.contains("[CRISIS]") -> "CRISIS"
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

        val updatedEmpires = state.empires.map { emp ->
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
        _gameState.value = state.copy(empires = updatedEmpires, systems = updatedSystems)
        _statusBanner.value = "Anomaly scanned: ${anomaly.rewardDesc}"
        logMessage("Scanned ${anomaly.title} in ${sys.name}: ${anomaly.rewardDesc}.")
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
        if (player.bc < 150) {
            _statusBanner.value = "Requires 150 BC to build or upgrade a Starbase."
            return
        }
        val updatedSystems = state.systems.map { sys ->
            if (sys.id != systemId) sys
            else {
                val sb = sys.starbase
                val nextSb = if (sb == null) {
                    Starbase("sb_${UUID.randomUUID().toString().take(6)}", systemId, "${sys.name} Starbase", 1, 100, 40)
                } else {
                    sb.copy(level = min(3, sb.level + 1), shieldStrength = sb.shieldStrength + 100, weaponPower = sb.weaponPower + 50)
                }
                sys.copy(starbase = nextSb)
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
        val isWormholeJump = originSys?.wormholeTargetId == targetSystemId
        val updatedFleets = state.fleets.map { f ->
            if (f.id == fleetId) {
                val dist = if (targetSys != null) hypot(targetSys.x - f.x, targetSys.y - f.y) else 0.3f
                val travelTurns = if (isWormholeJump) 1 else max(1, ceil(dist * 7.5f).toInt())
                f.copy(targetSystemId = targetSystemId, progress = 0, currentTurn = 0, totalTurns = travelTurns, autoExplore = false)
            } else f
        }
        _gameState.value = state.copy(fleets = updatedFleets)
        val targetName = targetSys?.name ?: targetSystemId
        _statusBanner.value = if (isWormholeJump) "Wormhole transit initiated to $targetName (1 Turn)!" else "Fleet dispatched toward $targetName."
    }

    fun setFleetFormation(fleetId: String, formation: BattleFormation) {
        sound.playClick()
        val state = _gameState.value
        _gameState.value = state.copy(
            fleets = state.fleets.map { if (it.id == fleetId) it.copy(formation = formation) else it }
        )
        _statusBanner.value = "Formation set: ${formation.displayName}"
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
        val hDef = GameData.SHIP_HULLS[hullSize] ?: return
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
        if (player.lockedTechIds.contains(techId)) {
            _statusBanner.value = "Tech locked by MoO2 Exclusive Branch Choice."
            return
        }
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id == state.playerEmpireId) emp.copy(currentTechId = techId) else emp
        }
        _gameState.value = state.copy(empires = updatedEmpires)
    }

    fun saveShipDesign(name: String, hull: HullSize, components: List<String>, attack: Int, defense: Int, hp: Int, cost: Int) {
        sound.playClick()
        val state = _gameState.value
        val resolvedComps = components.mapNotNull { id -> GameData.SHIP_COMPONENTS.firstOrNull { it.id == id } }
        val special = resolvedComps.firstOrNull { it.special != SpecialModule.NONE }?.special ?: SpecialModule.NONE
        val speed = max(1, resolvedComps.filter { it.type == ComponentType.ENGINE }.sumOf { it.power } + 1)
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
            special = special
        )
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id == state.playerEmpireId) emp.copy(customDesigns = emp.customDesigns + design) else emp
        }
        _gameState.value = state.copy(empires = updatedEmpires)
        _statusBanner.value = "Blueprint '${design.name}' saved to imperial dockyards."
    }

    fun tradeMarketResource(resource: String, buy: Boolean) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val updated = when (resource) {
            "alloys" -> if (buy && player.bc >= 80) player.copy(bc = player.bc - 80, alloys = player.alloys + 40)
            else if (!buy && player.alloys >= 40) player.copy(bc = player.bc + 60, alloys = player.alloys - 40) else null
            "neutronium" -> if (buy && player.bc >= 120) player.copy(bc = player.bc - 120, neutronium = player.neutronium + 10)
            else if (!buy && player.neutronium >= 10) player.copy(bc = player.bc + 90, neutronium = player.neutronium - 10) else null
            "xenon" -> if (buy && player.bc >= 120) player.copy(bc = player.bc - 120, xenon = player.xenon + 10)
            else if (!buy && player.xenon >= 10) player.copy(bc = player.bc + 90, xenon = player.xenon - 10) else null
            "antimatter" -> if (buy && player.bc >= 160) player.copy(bc = player.bc - 160, antimatter = player.antimatter + 5)
            else if (!buy && player.antimatter >= 5) player.copy(bc = player.bc + 120, antimatter = player.antimatter - 5) else null
            else -> null
        }
        if (updated == null) {
            _statusBanner.value = "Insufficient funds or resource stock for market exchange."
            return
        }
        _gameState.value = state.copy(empires = state.empires.map { if (it.id == player.id) updated else it })
        _statusBanner.value = "${if (buy) "Purchased" else "Sold"} $resource on Galactic Market."
    }

    fun declareWar(targetEmpireId: String) {
        sound.playClick()
        updateDiplomacy(targetEmpireId, DiplomaticStatus.WAR, -100)
        logMessage("War declared against ${empireName(targetEmpireId)}!")
    }

    fun proposePeace(targetEmpireId: String) {
        sound.playClick()
        updateDiplomacy(targetEmpireId, DiplomaticStatus.PEACE, 25)
        logMessage("Peace treaty signed with ${empireName(targetEmpireId)}.")
    }

    fun formAlliance(targetEmpireId: String) {
        sound.playVictory()
        updateDiplomacy(targetEmpireId, DiplomaticStatus.ALLIANCE, 85)
        logMessage("Grand Alliance formed with ${empireName(targetEmpireId)}.")
    }

    fun signTradeTreaty(targetEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id == state.playerEmpireId && emp.tradeRoutes.none { it.partnerEmpireId == targetEmpireId }) {
                emp.copy(
                    bc = emp.bc + 150,
                    tradeRoutes = emp.tradeRoutes + TradeRoute("tr_${UUID.randomUUID().toString().take(6)}", emp.id, targetEmpireId, 35)
                )
            } else emp
        }
        _gameState.value = state.copy(empires = updatedEmpires)
        logMessage("Trade Treaty established with ${empireName(targetEmpireId)} (+35 BC/turn).")
    }

    fun executeEspionageMission(targetEmpireId: String, mission: EspionageMission) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        if (player.espionagePoints < mission.costEp) {
            _statusBanner.value = "Requires ${mission.costEp} EP for ${mission.title}."
            return
        }
        val successChance = (0.70 + player.bonuses.espionageBonus).coerceIn(0.3, 0.95)
        val success = Random.nextDouble() < successChance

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
        _gameState.value = state.copy(empires = updatedEmpires, systems = updatedSystems)
    }

    fun voteSenate(inFavor: Boolean) {
        sound.playVictory()
        val state = _gameState.value
        val res = state.senate.activeResolution ?: return
        val newFor = res.votesFor + (if (inFavor) 2 else 0)
        val newAgainst = res.votesAgainst + (if (!inFavor) 2 else 0)
        val passed = newFor > newAgainst
        val nextLaws = if (passed) (state.senate.enactedLaws + res.effectCode).distinct() else state.senate.enactedLaws
        _gameState.value = state.copy(
            senate = state.senate.copy(activeResolution = null, enactedLaws = nextLaws)
        )
        unlockAchievement("senate_vote")
        _statusBanner.value = if (passed) "Senate passed '${res.title}'!" else "Senate rejected '${res.title}'."
        logMessage("Galactic Senate ${if (passed) "enacted" else "defeated"} ${res.title} ($newFor–$newAgainst).")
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
    }

    // ==================== COMBAT & INVASION ====================
    fun triggerCombat(systemId: String, enemyEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val combat = GameEngine.createCombatState(systemId, state.playerEmpireId, enemyEmpireId, state)
        _selectedCombatUnitId.value = combat.units.firstOrNull { it.empireId == state.playerEmpireId }?.id
        _gameState.value = state.copy(activeCombat = combat)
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
        val updated = GameEngine.endTacticalTurn(combat)
        _gameState.value = _gameState.value.copy(activeCombat = updated)
        _selectedCombatUnitId.value = updated.units.firstOrNull { it.empireId == _gameState.value.playerEmpireId }?.id
    }

    fun concludeCombat() {
        sound.playClick()
        val state = _gameState.value
        val combat = state.activeCombat
        if (combat?.winner != null) {
            val loserId = if (combat.winner == combat.attackerEmpireId) combat.defenderEmpireId else combat.attackerEmpireId
            val updatedFleets = state.fleets.filterNot { f ->
                f.empireId == loserId && f.originSystemId == combat.systemId && f.targetSystemId == null
            }.map { f ->
                if (f.empireId == combat.winner && f.originSystemId == combat.systemId) {
                    f.copy(ships = f.ships.map { it.copy(xp = it.xp + 30, vetLevel = min(3, (it.xp + 30) / 30)) })
                } else f
            }
            _gameState.value = state.copy(fleets = updatedFleets, activeCombat = null)
            logMessage("Orbital battle at ${systemName(combat.systemId)} concluded.")
        } else {
            _gameState.value = state.copy(activeCombat = null)
        }
    }

    fun triggerInvasion(systemId: String, planetId: String, enemyEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val planet = state.systems.firstOrNull { it.id == systemId }?.planets?.firstOrNull { it.id == planetId }
        val shieldStrength = planet?.buildings?.sumOf { GameData.BUILDINGS[it]?.outputBonus?.shield ?: 0 } ?: 0
        val playerFleetInOrbit = state.fleets.any {
            it.empireId == state.playerEmpireId && it.originSystemId == systemId && it.targetSystemId == null
        }
        val invasion = InvasionState(
            systemId = systemId,
            planetId = planetId,
            attackerEmpireId = state.playerEmpireId,
            defenderEmpireId = enemyEmpireId,
            attackerTroops = 16,
            defenderTroops = 10 + (planet?.pops?.size ?: 2),
            shieldRemaining = shieldStrength,
            bombardmentAvailable = playerFleetInOrbit,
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
        sound.playClick()
        val inv = _gameState.value.activeInvasion
        if (inv != null && inv.success) {
            val state = _gameState.value
            val playerRace = state.empires.firstOrNull { it.id == state.playerEmpireId }?.race ?: RaceId.TERRAN
            val updatedSystems = state.systems.map { sys ->
                if (sys.id != inv.systemId) sys
                else sys.copy(
                    planets = sys.planets.map { p ->
                        if (p.id == inv.planetId) {
                            val newPops = p.pops.ifEmpty {
                                listOf(PopUnit("pop_${UUID.randomUUID().toString().take(6)}", playerRace, PopJob.WORKER, 75))
                            }
                            p.copy(owner = state.playerEmpireId, pops = newPops, currentBuild = null, buildQueue = emptyList())
                        } else p
                    }
                )
            }
            _gameState.value = state.copy(systems = updatedSystems, activeInvasion = null)
            unlockAchievement("first_invasion")
            logMessage("Conquered colony in ${systemName(inv.systemId)} via ground invasion!")
        } else {
            _gameState.value = _gameState.value.copy(activeInvasion = null)
        }
    }

    fun resolveEventChoice(choiceId: String) {
        sound.playVictory()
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
}
