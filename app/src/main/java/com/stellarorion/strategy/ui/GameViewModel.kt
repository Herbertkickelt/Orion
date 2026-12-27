package com.stellarorion.strategy.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stellarorion.strategy.audio.NativeSoundEngine
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.data.local.EventLogEntity
import com.stellarorion.strategy.data.local.OrionDatabase
import com.stellarorion.strategy.data.local.SaveSlotEntity
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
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

    private val _selectedCombatUnitId = MutableStateFlow<String?>("u1")
    val selectedCombatUnitId: StateFlow<String?> = _selectedCombatUnitId.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val saveSlots: StateFlow<List<SaveSlotEntity>> = dao.observeSaveSlots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val eventLogs: StateFlow<List<EventLogEntity>> = dao.observeEventLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tab: AppTab) {
        sound.playClick()
        _activeTab.value = tab
    }

    fun toggleSound() {
        val next = !_soundEnabled.value
        _soundEnabled.value = next
        sound.soundEnabled = next
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun startGame(raceId: RaceId, settings: GameSettings) {
        sound.playVictory()
        val initial = GameEngine.createNewGame(raceId, settings)
        _gameState.value = initial
        _selectedSystemId.value = initial.systems.firstOrNull()?.id
        _activeTab.value = AppTab.STARMAP

        viewModelScope.launch {
            dao.clearLogs()
            val raceName = GameData.RACES.getValue(raceId).name
            dao.insertLogs(
                listOf(
                    EventLogEntity(
                        turn = 1,
                        category = "SYSTEM",
                        message = "Turn 1: $raceName launched campaign (${settings.galaxySize.name} galaxy, ${settings.difficulty.name})."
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
        val result = GameEngine.processNextTurn(_gameState.value)
        _gameState.value = result.nextState
        if (result.nextState.activeCombat != null) {
            _selectedCombatUnitId.value = result.nextState.activeCombat.units.firstOrNull {
                it.empireId == result.nextState.playerEmpireId
            }?.id
        }
        viewModelScope.launch {
            val entities = result.generatedLogs.map { msg ->
                EventLogEntity(
                    turn = result.nextState.turn,
                    category = if (msg.contains("[EVENT]")) "EVENT" else "TURN",
                    message = msg
                )
            }
            if (entities.isNotEmpty()) dao.insertLogs(entities)
        }
    }

    fun colonizePlanet(systemId: String, planetId: String) {
        sound.playClick()
        val state = _gameState.value
        val player = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return
        val updatedSystems = state.systems.map { sys ->
            if (sys.id != systemId) sys
            else sys.copy(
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
        _gameState.value = state.copy(systems = updatedSystems)
        logMessage("Colonized new planet in ${updatedSystems.firstOrNull { it.id == systemId }?.name ?: systemId}.")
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
        logMessage("Starbase constructed/upgraded at ${updatedSystems.firstOrNull { it.id == systemId }?.name ?: systemId}.")
    }

    fun dispatchFleet(fleetId: String, targetSystemId: String) {
        sound.playClick()
        val state = _gameState.value
        val targetSys = state.systems.firstOrNull { it.id == targetSystemId }
        val updatedFleets = state.fleets.map { f ->
            if (f.id == fleetId) {
                val dist = if (targetSys != null) hypot(targetSys.x - f.x, targetSys.y - f.y) else 0.3f
                val travelTurns = max(1, ceil(dist * 8f).toInt())
                f.copy(targetSystemId = targetSystemId, progress = 0, currentTurn = 0, totalTurns = travelTurns)
            } else f
        }
        _gameState.value = state.copy(fleets = updatedFleets)
        val targetName = targetSys?.name ?: targetSystemId
        _statusBanner.value = "Fleet dispatched toward $targetName."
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

    fun queueBuilding(planetId: String, buildingType: BuildingType) {
        sound.playClick()
        val bDef = GameData.BUILDINGS[buildingType] ?: return
        val state = _gameState.value
        val updatedSystems = state.systems.map { sys ->
            sys.copy(
                planets = sys.planets.map { p ->
                    if (p.id == planetId) {
                        p.copy(currentBuild = BuildQueueItem(BuildItemType.BUILDING, buildingType.name, 0, bDef.cost))
                    } else p
                }
            )
        }
        _gameState.value = state.copy(systems = updatedSystems)
    }

    fun queueShip(planetId: String, hullSize: HullSize) {
        sound.playClick()
        val hDef = GameData.SHIP_HULLS[hullSize] ?: return
        val state = _gameState.value
        val updatedSystems = state.systems.map { sys ->
            sys.copy(
                planets = sys.planets.map { p ->
                    if (p.id == planetId) {
                        p.copy(currentBuild = BuildQueueItem(BuildItemType.SHIP, hullSize.name.lowercase(), 0, hDef.cost))
                    } else p
                }
            )
        }
        _gameState.value = state.copy(systems = updatedSystems)
    }

    fun selectResearch(techId: String) {
        sound.playClick()
        val state = _gameState.value
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id == state.playerEmpireId) emp.copy(currentTechId = techId) else emp
        }
        _gameState.value = state.copy(empires = updatedEmpires)
    }

    fun saveShipDesign(name: String, hull: HullSize, components: List<String>, attack: Int, defense: Int, hp: Int, cost: Int) {
        sound.playClick()
        val state = _gameState.value
        val design = ShipDesign(
            id = "design_${UUID.randomUUID().toString().take(6)}",
            empireId = state.playerEmpireId,
            name = name.ifBlank { "Custom ${hull.name}" },
            hull = hull,
            components = components,
            attack = attack,
            defense = defense,
            hp = hp,
            speed = 3,
            cost = cost
        )
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id == state.playerEmpireId) emp.copy(customDesigns = emp.customDesigns + design) else emp
        }
        _gameState.value = state.copy(empires = updatedEmpires)
        _statusBanner.value = "Blueprint '${design.name}' saved to imperial dockyards."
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

    fun signTradeTreaty(targetEmpireId: String) {
        sound.playClick()
        val state = _gameState.value
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id == state.playerEmpireId && emp.tradeRoutes.none { it.partnerEmpireId == targetEmpireId }) {
                emp.copy(
                    bc = emp.bc + 150,
                    tradeRoutes = emp.tradeRoutes + TradeRoute("tr_${UUID.randomUUID().toString().take(6)}", emp.id, targetEmpireId, 30)
                )
            } else emp
        }
        _gameState.value = state.copy(empires = updatedEmpires)
        logMessage("Trade Treaty established with ${empireName(targetEmpireId)} (+30 BC/turn).")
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

    fun triggerCombat(systemId: String, enemyEmpireId: String) {
        sound.playClick()
        val combat = GameEngine.createCombatState(systemId, _gameState.value.playerEmpireId, enemyEmpireId)
        _selectedCombatUnitId.value = combat.units.firstOrNull { it.empireId == _gameState.value.playerEmpireId }?.id
        _gameState.value = _gameState.value.copy(activeCombat = combat)
    }

    fun selectCombatUnit(unitId: String) {
        sound.playClick()
        _selectedCombatUnitId.value = unitId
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
            }
            _gameState.value = state.copy(fleets = updatedFleets, activeCombat = null)
            logMessage("Orbital battle at ${systemName(combat.systemId)} concluded.")
        } else {
            _gameState.value = state.copy(activeCombat = null)
        }
    }

    fun triggerInvasion(systemId: String, planetId: String, enemyEmpireId: String) {
        sound.playClick()
        val invasion = InvasionState(
            systemId = systemId,
            planetId = planetId,
            attackerEmpireId = _gameState.value.playerEmpireId,
            defenderEmpireId = enemyEmpireId,
            attackerTroops = 14,
            defenderTroops = 12,
            log = listOf("Planetary ground invasion commenced! Troop transports landing imperial divisions.")
        )
        _gameState.value = _gameState.value.copy(activeInvasion = invasion)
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
                            p.copy(owner = state.playerEmpireId, pops = newPops, currentBuild = null)
                        } else p
                    }
                )
            }
            _gameState.value = state.copy(systems = updatedSystems, activeInvasion = null)
            logMessage("Conquered colony in ${systemName(inv.systemId)} via ground invasion!")
        } else {
            _gameState.value = _gameState.value.copy(activeInvasion = null)
        }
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
