package com.stellarorion.strategy.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class GameStateStatus {
    TITLE, PLAYING, COMBAT, INVASION, EVENT, VICTORY, DEFEAT
}

@Serializable
enum class RaceId {
    TERRAN, MECHANOID, PSILON, KLACKON, SILICOID, DRACONIS, ZEEDIAN, ORION_SYNDICATE
}

@Serializable
data class RaceBonuses(
    val research: Double = 0.0,
    val production: Double = 0.0,
    val growth: Double = 0.0,
    val combat: Double = 0.0,
    val culture: Double = 0.0,
    val trade: Double = 0.0
)

@Serializable
data class RaceTrait(
    val id: RaceId,
    val name: String,
    val adjective: String,
    val leader: String,
    val colorHex: Long,
    val description: String,
    val bonuses: RaceBonuses
)

@Serializable
enum class TechCategory(val displayName: String) {
    COMPUTERS("Computers & AI"),
    CONSTRUCTION("Construction & Armor"),
    FORCE_FIELDS("Force Fields & Shields"),
    PLANETOLOGY("Planetology & Life"),
    PROPULSION("Propulsion & Warp"),
    WEAPONS("Weapons & Artillery"),
    MEGASTRUCTURES("Megastructures")
}

@Serializable
data class TechUnlocks(
    val building: BuildingType? = null,
    val shipComponent: String? = null,
    val hull: HullSize? = null,
    val megastructure: MegastructureType? = null
)

@Serializable
data class TechItem(
    val id: String,
    val name: String,
    val category: TechCategory,
    val tier: Int,
    val cost: Int,
    val description: String,
    val prereqs: List<String> = emptyList(),
    val unlocks: TechUnlocks = TechUnlocks()
)

@Serializable
enum class BuildingType {
    FACTORY, ORBITAL_SHIPYARD, RESEARCH_LAB, PLANETARY_SHIELD, MISSILE_BASE,
    HYDROPONICS_FARM, CULTURAL_CENTER, TRADE_EXCHANGE, DEEP_SPACE_SCANNER
}

@Serializable
data class BuildingOutputBonus(
    val production: Int = 0,
    val research: Int = 0,
    val food: Int = 0,
    val shield: Int = 0,
    val culture: Int = 0,
    val trade: Int = 0,
    val sensor: Int = 0
)

@Serializable
data class Building(
    val id: BuildingType,
    val name: String,
    val cost: Int,
    val maintenance: Int,
    val outputBonus: BuildingOutputBonus,
    val description: String
)

@Serializable
enum class MegastructureType {
    DYSON_SPHERE, RING_WORLD, SCIENCE_NEXUS, TITAN_SHIPYARD
}

@Serializable
data class Megastructure(
    val id: MegastructureType,
    val name: String,
    val systemId: String,
    val cost: Int,
    val progress: Int,
    val isComplete: Boolean,
    val bonus: String
)

@Serializable
data class Starbase(
    val id: String,
    val systemId: String,
    val name: String,
    val level: Int,
    val shieldStrength: Int,
    val weaponPower: Int,
    val modules: List<String> = emptyList()
)

@Serializable
enum class PopJob {
    WORKER, SCIENTIST, ADMINISTRATOR
}

@Serializable
data class PopUnit(
    val id: String,
    val species: RaceId,
    val job: PopJob,
    val happiness: Int
)

@Serializable
enum class PlanetType {
    TERRAN, OCEAN, ARID, BARREN, TUNDRA, VOLCANIC, GAIA
}

@Serializable
enum class MineralRichness {
    POOR, MODERATE, RICH, ULTRA_RICH
}

@Serializable
enum class BuildItemType {
    BUILDING, SHIP, STARBASE, MEGASTRUCTURE
}

@Serializable
data class BuildQueueItem(
    val type: BuildItemType,
    val itemId: String,
    val progress: Int,
    val cost: Int
)

@Serializable
data class Planet(
    val id: String,
    val systemId: String,
    val name: String,
    val type: PlanetType,
    val maxPopulation: Int,
    val mineralRichness: MineralRichness,
    val pops: List<PopUnit>,
    val foodAlloc: Int = 30,
    val prodAlloc: Int = 50,
    val researchAlloc: Int = 20,
    val owner: String? = null,
    val cultureScore: Int = 10,
    val buildings: List<BuildingType> = emptyList(),
    val currentBuild: BuildQueueItem? = null
)

@Serializable
data class StarSystem(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float,
    val planets: List<Planet>,
    val starbase: Starbase? = null,
    val megastructure: Megastructure? = null,
    val isOrion: Boolean = false,
    val nebula: Boolean = false,
    val culturalInfluence: Map<String, Int> = emptyMap()
)

@Serializable
enum class HullSize {
    SCOUT, DESTROYER, CRUISER, BATTLESHIP, DREADNOUGHT, COLONY_SHIP, TRANSPORT_SHIP
}

@Serializable
data class ShipHull(
    val id: HullSize,
    val name: String,
    val cost: Int,
    val space: Int,
    val hp: Int,
    val defaultSlots: Int,
    val isCivilian: Boolean = false
)

@Serializable
enum class ComponentType {
    ENGINE, ARMOR, SHIELD, WEAPON, COMPUTER
}

@Serializable
data class ShipComponent(
    val id: String,
    val name: String,
    val type: ComponentType,
    val space: Int,
    val cost: Int,
    val power: Int,
    val range: Int = 0
)

@Serializable
data class ShipDesign(
    val id: String,
    val empireId: String,
    val name: String,
    val hull: HullSize,
    val components: List<String>,
    val attack: Int,
    val defense: Int,
    val hp: Int,
    val speed: Int,
    val cost: Int
)

@Serializable
data class FleetShip(
    val designId: String,
    val count: Int
)

@Serializable
data class Fleet(
    val id: String,
    val empireId: String,
    val x: Float,
    val y: Float,
    val targetSystemId: String? = null,
    val originSystemId: String,
    val progress: Int,
    val totalTurns: Int,
    val currentTurn: Int,
    val ships: List<FleetShip>
)

@Serializable
data class TradeRoute(
    val id: String,
    val empireId: String,
    val partnerEmpireId: String,
    val value: Int
)

@Serializable
enum class DiplomaticStatus {
    PEACE, WAR, ALLIANCE, NON_AGGRESSION
}

@Serializable
data class Empire(
    val id: String,
    val name: String,
    val race: RaceId,
    val leader: String,
    val colorHex: Long,
    val isPlayer: Boolean,
    val bc: Int,
    val researchPoints: Int = 0,
    val currentTechId: String? = null,
    val researchedTechs: List<String> = emptyList(),
    val techProgress: Map<String, Int> = emptyMap(),
    val customDesigns: List<ShipDesign> = emptyList(),
    val relations: Map<String, Int> = emptyMap(),
    val status: Map<String, DiplomaticStatus> = emptyMap(),
    val tradeRoutes: List<TradeRoute> = emptyList()
)

@Serializable
data class TacticalUnit(
    val id: String,
    val designId: String,
    val name: String,
    val empireId: String,
    val x: Int,
    val y: Int,
    val hp: Int,
    val maxHp: Int,
    val attack: Int,
    val defense: Int,
    val range: Int,
    val hasActed: Boolean = false
)

@Serializable
data class CombatState(
    val systemId: String,
    val attackerEmpireId: String,
    val defenderEmpireId: String,
    val units: List<TacticalUnit>,
    val log: List<String>,
    val turn: Int,
    val isFinished: Boolean = false,
    val winner: String? = null
)

@Serializable
data class InvasionState(
    val systemId: String,
    val planetId: String,
    val attackerEmpireId: String,
    val defenderEmpireId: String,
    val attackerTroops: Int,
    val defenderTroops: Int,
    val log: List<String>,
    val isFinished: Boolean = false,
    val success: Boolean = false
)

@Serializable
enum class RandomEventEffect {
    BONUS_BC, TECH_BOOST, PIRATE_ATTACK, COMET_DISCOVERY
}

@Serializable
data class RandomEvent(
    val id: String,
    val title: String,
    val description: String,
    val effectType: RandomEventEffect,
    val effectValue: Int
)

@Serializable
enum class GalaxySize {
    SMALL, MEDIUM, MASSIVE
}

@Serializable
enum class Difficulty {
    EASY, NORMAL, HARD
}

@Serializable
data class GameSettings(
    val galaxySize: GalaxySize = GalaxySize.MASSIVE,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val aiCount: Int = 2,
    val randomEventsEnabled: Boolean = true
)

@Serializable
data class GameState(
    val status: GameStateStatus = GameStateStatus.TITLE,
    val turn: Int = 1,
    val playerEmpireId: String = "emp_player",
    val empires: List<Empire> = emptyList(),
    val systems: List<StarSystem> = emptyList(),
    val fleets: List<Fleet> = emptyList(),
    val activeCombat: CombatState? = null,
    val activeInvasion: InvasionState? = null,
    val activeEvent: RandomEvent? = null,
    val settings: GameSettings = GameSettings(),
    val victoryType: String? = null
)
