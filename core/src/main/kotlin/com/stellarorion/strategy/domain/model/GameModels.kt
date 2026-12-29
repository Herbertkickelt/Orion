package com.stellarorion.strategy.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class GameStateStatus {
    TITLE, PLAYING, COMBAT, INVASION, EVENT, VICTORY, DEFEAT
}

@Serializable
enum class RaceCategory(val displayName: String) {
    BIOLOGICAL("Biological"),
    MECHANICAL("Mechanical"),
    SEMI_MECHANICAL("Semi-Mechanical")
}

@Serializable
enum class RaceId {
    // Original 8
    TERRAN, MECHANOID, PSILON, KLACKON, SILICOID, DRACONIS, ZEEDIAN, ORION_SYNDICATE,
    // 7 Biological
    SYLVARI, AETHERION, VESPERA, SOLARIX, MYKORRHIZA, KAELOR, IGNIS,
    // 6 Mechanical
    CHRONOS_PRIME, AEGIS_BASTION, FERRUM_SWARM, VALHALLA_ENGINES, ARCHIVIST_ZERO, HELIOS_AUTOMATA,
    // 7 Semi-Mechanical
    NEXIS_CYBORG, VALKYRIA_ORDER, SYNAPSE_HIVE, TACHYON_CORSAIRS, XENO_GRAFT, AURELIA_ARISTOCRACY, OBSIDIAN_WALKERS,
    // Custom Point-Buy
    CUSTOM
}

@Serializable
data class RaceBonuses(
    val research: Double = 0.0,
    val production: Double = 0.0,
    val growth: Double = 0.0,
    val combat: Double = 0.0,
    val culture: Double = 0.0,
    val trade: Double = 0.0,
    val diplomacy: Int = 0,
    val upkeepMod: Double = 0.0,
    val shieldBonus: Double = 0.0,
    val empVulnerability: Double = 0.0,
    val espionageBonus: Double = 0.0,
    val sensorBonus: Int = 0,
    val creativeResearch: Boolean = false
)

@Serializable
data class SubspeciesTrait(
    val id: String,
    val name: String,
    val pros: String,
    val cons: String,
    val preferredBiome: PlanetType = PlanetType.TERRAN,
    val bonuses: RaceBonuses = RaceBonuses(),
    /** German localization (roadmap #49). */
    val nameDe: String? = null,
    val prosDe: String? = null,
    val consDe: String? = null
)

@Serializable
data class RaceTrait(
    val id: RaceId,
    val name: String,
    val adjective: String,
    val leader: String,
    val category: RaceCategory,
    val colorHex: Long,
    val description: String,
    /** German localization (roadmap #49); null falls back to [name]/[description]. */
    val nameDe: String? = null,
    val descriptionDe: String? = null,
    val bonuses: RaceBonuses,
    val subspecies: List<SubspeciesTrait> = emptyList()
)

@Serializable
data class CustomTraitOption(
    val id: String,
    val name: String,
    val description: String,
    val pickCost: Int,
    val bonuses: RaceBonuses
)

@Serializable
data class CustomRaceConfig(
    val id: String = "custom_emp",
    val name: String = "Nova Vanguard",
    val adjective: String = "Vanguard",
    val leader: String = "Archon Lyra",
    val category: RaceCategory = RaceCategory.BIOLOGICAL,
    val preferredBiome: PlanetType = PlanetType.TERRAN,
    val colorHex: Long = 0xFF06B6D4,
    val selectedTraitIds: List<String> = listOf("trait_genius")
)

@Serializable
enum class GovernmentType(val displayName: String, val desc: String) {
    DEMOCRACY("Galactic Democracy", "+20% Research, +15% Morale & Trade"),
    OLIGARCHY("Corporate Oligarchy", "+20% Trade, +10% Production"),
    AUTOCRACY("Imperial Autocracy", "+20% Fleet ATK, -15% Upkeep"),
    TECHNOCRACY("Technocratic Directorate", "+25% Research, +10% Shield Bonus"),
    HIVE_MIND("Synthetic Consensus", "+20% Growth, Zero Unrest")
}

@Serializable
enum class PolicyEdict(val title: String, val desc: String, val upkeepBc: Int) {
    FREE_MARKET("Freeport Tariffs", "+25% Trade BC across all colonies", 10),
    WAR_ECONOMY("Total War Mobilization", "+25% Production, -10 Colony Morale", 15),
    SCIENCE_GRANTS("Federal Research Grants", "+25% Science output empire-wide", 20),
    ECO_SUBSIDIES("Biosphere Reclamation", "-40% Pollution, +15% Bio Growth", 12),
    SHADOW_DECREE("Black-Ops Surveillance", "+35% Espionage Generation", 14),
    ENSLAVEMENT("Occupation Drills", "Occupied colonies: +20% production, -12 morale, unrest risk", 18)
}

/** Roadmap 1.6: conquest doctrine — how conquered populations are treated. */
@Serializable
enum class ConquestPolicy(val displayName: String, val desc: String) {
    LIBERATION("Liberation Doctrine", "Conquered colonies integrate fast: +25 morale, no occupation unrest, +5 relations on conquest"),
    TERROR("Terror Occupation", "Conquered colonies: +20% production, -12 morale, unrest risk, -5 relations on conquest")
}

@Serializable
enum class LeaderRole(val displayName: String) {
    ADMIRAL("Fleet Admiral"),
    GOVERNOR("Colony Governor"),
    SCIENTIST("Lead Scientist")
}

/** Roadmap 3.9: equippable leader items — one per role, bought with BC,
 *  their passive bonus holds while the item is equipped. */
@Serializable
enum class LeaderItem(val title: String, val description: String, val costBc: Int, val role: LeaderRole) {
    ADMIRALS_FLAGSHIP("Admiral's Flagship", "+10% fleet attack", 220, LeaderRole.ADMIRAL),
    GOVERNORS_SEAL("Governor's Seal", "+10% colony production", 200, LeaderRole.GOVERNOR),
    LAB_COAT("Prototype Lab Coat", "+10% research", 180, LeaderRole.SCIENTIST)
}

@Serializable
data class Leader(
    val id: String,
    val name: String,
    val role: LeaderRole,
    val level: Int = 1,
    val xp: Int = 0,
    val bonusDesc: String,
    val bonusVal: Double,
    val hireCostBc: Int,
    val assignedTargetId: String? = null,
    /** Roadmap 5.10: racial affinity — these races find the candidate especially prominent. */
    val favoredRaces: List<RaceId> = emptyList(),
    /** Roadmap #16: talents picked on each level-up (admirals only). */
    val talents: List<LeaderTalent> = emptyList(),
    /** Roadmap 3.9: equipped role item — passive bonus while worn (null = none). */
    val equippedItem: LeaderItem? = null
)

/** Admiral talents (roadmap #16): each level-up grants one pick. */
@Serializable
enum class LeaderTalent(
    val en: String, val de: String,
    val descEn: String, val descDe: String
) {
    GUNNERY("Gunnery Mastery", "Gunnery-Meisterschaft", "+10% weapon damage from this fleet", "+10% Waffenschaden dieser Flotte"),
    SHIELDGRID("Shield Grid", "Schildgitter", "+15% shield capacity from this fleet", "+15% Schildkapazitaet dieser Flotte"),
    TACTICS("Defensive Tactics", "Defensive Taktik", "+10% defense from this fleet", "+10% Verteidigung dieser Flotte"),
    RAIDER("Raider Maneuvers", "Raidermanoever", "+1 ship speed from this fleet", "+1 Schiffstempo dieser Flotte"),
    LOGISTICS("Fleet Logistics", "Flottenlogistik", "-10% fleet upkeep", "-10% Flottenunterhalt"),
    BOARDING("Assault Boarding", "Sturm-Entern", "+15 troops per transport in invasions", "+15 Truppen pro Transporter bei Invasionen")
}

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
enum class ResearchDirective(val displayName: String) {
    BALANCED("Balanced Science"),
    WEAPONS_FOCUS("Weapons Focus (+25%)"),
    PROPULSION_FOCUS("Propulsion Focus (+25%)"),
    ECONOMY_FOCUS("Economy Focus (+25% Prod/Bio)")
}

@Serializable
enum class ResearchMode(val displayName: String) {
    FULL_TREE("Open Tech Tree"),
    MOO2_EXCLUSIVE("MoO2 Tier Choice")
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
    val unlocks: TechUnlocks = TechUnlocks(),
    val exclusiveGroup: String? = null,
    /** German localization (roadmap #49). */
    val nameDe: String? = null,
    val descriptionDe: String? = null
)

@Serializable
enum class BuildingType {
    FACTORY, ORBITAL_SHIPYARD, RESEARCH_LAB, PLANETARY_SHIELD, MISSILE_BASE,
    HYDROPONICS_FARM, CULTURAL_CENTER, TRADE_EXCHANGE, DEEP_SPACE_SCANNER,
    ECOLOGY_PURIFIER, SPY_ACADEMY, ALLOY_FOUNDRY, MILITARY_ACADEMY, WORMHOLE_GATE,
    DEEP_CORE_MINE,
    // Roadmap 5.6: racial colony buildings — one exclusive structure per race.
    TERRAN_CHARTER_HALL, MECHANOID_FORGE_CORE, PSILON_ARCHIVE_MATRIX, KLACKON_HIVE_WARRENS,
    SILICOID_CRYSTAL_FOUNDRY, DRACONIS_PYRE_CITADEL, ZEEDIAN_TELEPATH_SPIRE, ORION_GUILD_EXCHANGE,
    SYLVARI_BIO_GARDEN, AETHERION_ABYSS_LAB, VESPERA_SHADOW_ROOST, SOLARIX_CORONA_CATHEDRAL,
    MYKORRHIZA_SPORE_NODE, KAELOR_PACK_LODGE, IGNIS_MAGMA_FORGE, CHRONOS_TEMPORAL_ENGINE,
    AEGIS_BULWARK_GRID, FERRUM_NANITE_YARD, VALHALLA_WAR_SHRINE, ARCHIVIST_ZERO_VAULT,
    HELIOS_PHOTON_LATTICE, NEXIS_NEURAL_FOUNDRY, VALKYRIA_CHAPTER_KEEP, SYNAPSE_BIO_REACTOR,
    TACHYON_RAIDER_COVE, XENO_GRAFT_CLINIC, AURELIA_GILDED_PALACE, OBSIDIAN_MONASTERY
}

@Serializable
data class BuildingOutputBonus(
    val production: Int = 0,
    val research: Int = 0,
    val food: Int = 0,
    val shield: Int = 0,
    val culture: Int = 0,
    val trade: Int = 0,
    val sensor: Int = 0,
    val alloys: Int = 0,
    val cleanup: Int = 0,
    val espionage: Int = 0
)

@Serializable
data class Building(
    val id: BuildingType,
    val name: String,
    val cost: Int,
    val maintenance: Int,
    val outputBonus: BuildingOutputBonus,
    val description: String,
    val requiredTechId: String? = null,
    /** Roadmap 5.6: race-exclusive structure — only this race may build it. */
    val requiredRace: RaceId? = null,
    /** German localization (roadmap #49). */
    val nameDe: String? = null,
    val descriptionDe: String? = null
)

@Serializable
enum class MegastructureType(val displayName: String, val cost: Int, val bonusDesc: String) {
    DYSON_SPHERE("Dyson Sphere", 900, "+150 BC & +30 Alloys/turn"),
    RING_WORLD("Ring World Habitat", 1100, "Max Pop 30 & Gaia Biosphere"),
    SCIENCE_NEXUS("Science Nexus", 850, "+90 Research Points/turn"),
    TITAN_SHIPYARD("Titan Forge Yard", 950, "+45 Alloys/turn & Elite Ship XP")
}

@Serializable
data class Megastructure(
    val id: MegastructureType,
    val name: String,
    val systemId: String,
    val cost: Int,
    val progress: Int,
    val isComplete: Boolean,
    val bonus: String,
    /** Roadmap #20: era upgrade stage - each stage multiplies the structure output. */
    val stage: Int = 1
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
    WORKER, SCIENTIST, ADMINISTRATOR, SOLDIER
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
    BUILDING, SHIP, STARBASE, MEGASTRUCTURE, TERRAFORM
}

@Serializable
data class BuildQueueItem(
    val type: BuildItemType,
    val itemId: String,
    val progress: Int,
    val cost: Int,
    val designId: String? = null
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
    val currentBuild: BuildQueueItem? = null,
    val buildQueue: List<BuildQueueItem> = emptyList(),
    val pollution: Int = 0,
    val morale: Int = 85,
    val autoGovernor: Boolean = false,
    val rarityYield: String? = null,
    /** Roadmap 3.2: luxury resource id this colony yields (empire-wide passive bonus). */
    val luxuryYield: String? = null,
    val landmark: String? = null,
    val blockadedBy: String? = null,
    /** Economic focus chosen by the governor: boosts one output channel. */
    val specialization: PlanetSpecialization = PlanetSpecialization.NONE,
    /** Roadmap #17: conquered by invasion - restless population, unrest events. */
    val occupied: Boolean = false
)

/** Planet economic focus (roadmap #23). */
/** Roadmap 3.2: luxury resource — empire-wide passive bonus for owning a yielding colony. */
@Serializable
data class LuxuryDef(
    val id: String,
    val name: String,
    val nameDe: String?,
    val desc: String,
    val morale: Int = 0,
    val research: Double = 0.0,
    val trade: Double = 0.0,
    val growth: Double = 0.0,
    val espionage: Double = 0.0
)

@Serializable
enum class PlanetSpecialization(val en: String, val de: String) {
    NONE("Balanced", "Ausbalanciert"),
    FACTORY("Factory World (+25% PROD)", "Fabrikwelt (+25% Prod)"),
    RESEARCH("Research World (+25% RP)", "Forschungswelt (+25% FE)"),
    TRADE("Trade Hub (+15 BC/turn)", "Handelszentrum (+15 BC/Runde)")
}

@Serializable
enum class StarSpectralClass {
    BLUE_O, WHITE_A, YELLOW_G, ORANGE_K, RED_M, PULSAR, BLACK_HOLE
}

@Serializable
enum class AnomalyType(val title: String, val rewardDesc: String) {
    PRECURSOR_RUINS("Precursor Monolith", "+180 RP & +100 BC"),
    ANCIENT_SHIPYARD("Derelict Shipyard", "+80 Alloys & +10 Neutronium"),
    XENON_CRYSTAL_VEIN("Xenon Crystal Vein", "+15 Xenon Crystals"),
    SUBSPACE_RIFT("Antimatter Rift", "+10 Antimatter"),
    PIRATE_CACHE("Smuggler Vault", "+250 BC")
}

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
    val spectralClass: StarSpectralClass = StarSpectralClass.YELLOW_G,
    val anomaly: AnomalyType? = null,
    val anomalyScannedBy: List<String> = emptyList(),
    val exploredBy: List<String> = emptyList(),
    val wormholeTargetId: String? = null,
    val hasAsteroidBelt: Boolean = false,
    val miningStationOwner: String? = null,
    val culturalInfluence: Map<String, Int> = emptyMap(),
    /** Ancient guardian monster blocking the system until destroyed. */
    val guardian: PlanetGuardian? = null,
    /** Outpost claim on an otherwise unclaimed system (roadmap #24). */
    val outpostOwnerId: String? = null,
    /** Roadmap 3.10: neutral rogue trader post selling its resource at a discount. */
    val traderPost: RogueTraderPost? = null
)

/** Ancient war machine guarding a rich system (MoO2 Guardian style). */
@Serializable
data class PlanetGuardian(
    val name: String,
    val power: Int,
    val rewardBc: Int,
    val defeated: Boolean = false,
    val defeatedBy: String? = null
)

/** Roadmap 3.10: neutral rogue trader post — sells its strategic resource
 *  at a discount vs. the galactic market; one deal per empire per turn. */
@Serializable
data class RogueTraderPost(
    val name: String,
    val resource: String,   // "alloys" | "neutronium" | "xenon" | "antimatter"
    val nameDe: String,
    val buyersThisTurn: List<String> = emptyList()
)

@Serializable
enum class HullSize {
    SCOUT, DESTROYER, CRUISER, BATTLESHIP, DREADNOUGHT, COLONY_SHIP, TRANSPORT_SHIP, SCIENCE_VESSEL,
    // Roadmap 5.2: racial signature hulls — one per non-custom race (order follows RaceId), gated via ShipHull.requiredRace.
    TERRAN_FLAGCRUISER, MECHANOID_BULWARK, PSILON_LANCE, KLACKON_HIVE_BASTION,
    SILICOID_CRYSTAL_HULK, DRACONIS_PYRE_DREAD, ZEEDIAN_MINDSPIKE, SYNDICATE_CUTTER,
    SYLVARI_CANOPY, AETHERION_ABYSSAL, VESPERA_NIGHTWING, SOLARIX_CLIPPER,
    MYKORRHIZA_MYCELIUM, KAELOR_PACKHUNTER, IGNIS_MAGMA_FORGE, CHRONOS_ORRERY,
    AEGIS_BULWARK_CARRIER, FERRUM_NANITE_CLOUD, VALHALLA_WARSHRINE, ARCHIVIST_VAULTSHIP,
    HELIOS_PHOTON_BARQUE, NEXIS_NEURAL_BLADE, VALKYRIA_BANNER_SHIP, SYNAPSE_NODE_SHIP,
    TACHYON_SKIFF, XENOGRAFT_CHIRURG, AURELIA_GILDED_FLAGSHIP, OBSIDIAN_ZENITH
}

@Serializable
data class ShipHull(
    val id: HullSize,
    val name: String,
    val cost: Int,
    val alloyCost: Int,
    val upkeepBc: Int,
    val space: Int,
    val hp: Int,
    val defaultSlots: Int,
    val isCivilian: Boolean = false,
    val requiredTechId: String? = null,
    /** Roadmap 5.2: racial signature hull — only this race may design it. */
    val requiredRace: RaceId? = null,
    val bonusAttack: Int = 0,
    val bonusDefense: Int = 0,
    val bonusHp: Int = 0,
    val bonusSpeed: Int = 0,
    val bonusDesc: String? = null,
    val bonusDescDe: String? = null,
    /** German localization (roadmap #49). */
    val nameDe: String? = null
)

/** Roadmap 1.8: named Mk II / Mk III upgrade tier for a combat hull (static catalog entry, gated by tech). */
@Serializable
data class HullUpgrade(
    val hull: HullSize,
    val tier: Int,
    val name: String,
    val cost: Int,
    val alloyCost: Int,
    val upkeepBc: Int,
    val space: Int,
    val hp: Int,
    val requiredTechId: String
)

@Serializable
enum class ComponentType {
    ENGINE, ARMOR, SHIELD, WEAPON, COMPUTER, SPECIAL
}

@Serializable
enum class SpecialModule {
    NONE, CLOAKING, TRACTOR_BEAM, REPAIR_BOTS, EMP_PULSE, PLANETARY_BOMBS, POINT_DEFENSE
}

/** Roadmap 4.1: weapon ordnance class — EXPLOSIVE volleys splash onto adjacent enemy hulls. */
@Serializable
enum class DamageType {
    STANDARD, EXPLOSIVE
}

@Serializable
data class ShipComponent(
    val id: String,
    val name: String,
    val type: ComponentType,
    val space: Int,
    val cost: Int,
    val power: Int,
    val range: Int = 0,
    val special: SpecialModule = SpecialModule.NONE,
    val requiredTechId: String? = null,
    /** Roadmap 1.4: strategic resource this component is gated on (lowercase: neutronium/xenon/antimatter). */
    val requiredResource: String? = null,
    /** Roadmap 1.4: units of the strategic resource consumed per ship commissioning. */
    val resourceCost: Int = 0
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
    val cost: Int,
    val special: SpecialModule = SpecialModule.NONE,
    /** Roadmap 1.8: hull upgrade tier (1 = base, 2 = Heavy, 3 = Nova). */
    val hullTier: Int = 1
)

@Serializable
data class FleetShip(
    val designId: String,
    val count: Int,
    val xp: Int = 0,
    val vetLevel: Int = 0
)

@Serializable
enum class BattleFormation(val displayName: String) {
    STANDARD("Balanced Line"),
    WEDGE("Spearhead Wedge (+20% ATK)"),
    PHALANX("Shield Phalanx (+25% DEF)"),
    FLANK("Pincer Flank (+1 SPD)")
}

@Serializable
data class Fleet(
    val id: String,
    val empireId: String,
    /** Roadmap #32: commander-assigned task force name. */
    val name: String? = null,
    val x: Float,
    val y: Float,
    val targetSystemId: String? = null,
    val originSystemId: String,
    val progress: Int,
    val totalTurns: Int,
    val currentTurn: Int,
    val ships: List<FleetShip>,
    val formation: BattleFormation = BattleFormation.STANDARD,
    val admiralId: String? = null,
    val autoExplore: Boolean = false,
    /** Roadmap 6.10: turn of the last completed jump — drives the warp flash on the map. */
    val arrivalTurn: Int = -1
)

@Serializable
data class TradeRoute(
    val id: String,
    val empireId: String,
    val partnerEmpireId: String,
    val value: Int,
    /** Roadmap 3.3: turns of halted income after a pirate raid (0 = lane open). */
    val raidTurns: Int = 0
)

@Serializable
enum class DiplomaticStatus {
    PEACE, WAR, ALLIANCE, NON_AGGRESSION, VASSAL
}

/** Bilateral agreement kinds that can be proposed, signed and broken. */
@Serializable
enum class TreatyKind(val title: String) {
    TRADE("Trade Pact"),
    RESEARCH("Research Pact"),
    NON_AGGRESSION("Non-Aggression Pact"),
    ALLIANCE("Alliance"),
    TECH_TRADE("Technology Sale"),
    MILITARY_ACCESS("Military Access Pact")
}

/** Roadmap 3.8: one-shot field supplies from the galactic market. */
@Serializable
enum class ConsumableItem(val title: String, val desc: String, val costBc: Int) {
    RESEARCH_DATA_CUBE("Research Data Cube", "+300 RP instantly to the active project", 150),
    DIPLOMATIC_GIFT("Diplomatic Gift", "+15 relations with every empire", 120),
    REINFORCEMENT_KIT("Reinforcement Kit", "+50 Alloys, +5 Neutronium, +3 Antimatter", 100)
}

/** An offer from an AI empire awaiting the commander's answer. */
@Serializable
data class DiplomaticProposal(
    val fromEmpireId: String,
    val kind: TreatyKind,
    val createdTurn: Int,
    /** For TECH_TRADE offers: the tech on sale and the asking price in BC. */
    val techId: String? = null,
    val priceBc: Int = 0
)

@Serializable
enum class EspionageMission(val title: String, val costEp: Int, val description: String) {
    STEAL_TECH("Steal Technology", 40, "Infiltrate research vaults for +120 RP progress."),
    SABOTAGE_INDUSTRY("Sabotage Industry", 35, "Disrupt enemy colony build progress & morale."),
    INCITE_UNREST("Incite Unrest", 45, "Drop target colony morale by 25 points."),
    STEAL_MAPS("Steal Star Charts", 25, "Reveal systems explored by the target empire.")
}

@Serializable
data class SenateResolution(
    val id: String,
    val title: String,
    val description: String,
    val effectCode: String,
    val votesFor: Int = 0,
    val votesAgainst: Int = 0,
    val playerVoted: Boolean = false,
    /** Turn the resolution was brought to the floor; auto-resolves next turn. */
    val sessionTurn: Int = 0,
    /** Roadmap 2.2: motion tier — higher tiers need broader council approval. */
    val tier: SenateTier = SenateTier.RESOLUTION
)

/** Roadmap 2.2: Resolution >50% • Directive ≥2/3 • Galactic Law ≥4/5 (exact integer fractions). */
@Serializable
enum class SenateTier(val label: String, val num: Int, val den: Int) {
    RESOLUTION("Resolution", 1, 2),
    DIRECTIVE("Directive", 2, 3),
    LAW("Galactic Law", 4, 5);

    /** Rounded-up approval percentage for UI display. */
    val thresholdPct: Int get() = (num * 100 + den - 1) / den
}

@Serializable
data class SenateState(
    val nextSessionTurn: Int = 6,
    val activeResolution: SenateResolution? = null,
    val enactedLaws: List<String> = emptyList(),
    /** Empire currently chairing the council (highest empire score) — double vote weight. */
    val presidentEmpireId: String = "",
    /** Sanctioned empires: trade -30% while sanctions active (roadmap #2.4). */
    val sanctionedEmpireIds: List<String> = emptyList(),
    /** Roadmap 2.3: Galactic Defense Force — joint flotilla fund financed by member levies. */
    val gdfFund: Int = 0
)

@Serializable
data class CrisisState(
    val isActive: Boolean = false,
    val name: String = "Cybernetic Purge",
    val waveCount: Int = 0,
    val targetSystemId: String? = null
)

/** Visible AI doctrine: shapes war appetite, treaty offers and trade income. */
@Serializable
enum class AiPersonality(
    val en: String, val de: String,
    val descEn: String, val descDe: String,
    val warThresholdDelta: Int = 0,
    val proposalChanceMult: Float = 1.0f,
    val tradeBonus: Float = 0.0f
) {
    AGGRESSOR("Aggressor", "Aggressor",
        "Builds war fleets early, strikes below -25 relations.",
        "Baut früh Kriegsflotten, greift unter -25 Beziehung an.",
        warThresholdDelta = 20, proposalChanceMult = 0.5f),
    TRADER("Trader", "Händler",
        "Loves trade pacts, +10% trade income, rarely wars.",
        "Liebt Handelspakete, +10% Handelseinkommen, selten Kriege.",
        warThresholdDelta = -10, proposalChanceMult = 1.5f, tradeBonus = 0.10f),
    SCIENTIST("Scientist", "Wissenschaftler",
        "Offers research pacts, values knowledge over conquest.",
        "Bietet Forschungspakte an, schätzt Wissen mehr als Eroberung.",
        warThresholdDelta = -15, proposalChanceMult = 1.2f),
    DIPLOMAT("Diplomat", "Diplomat",
        "Brokery pacts and alliances, avoids conflicts.",
        "Vermittelt Pakte und Allianzen, vermeidet Konflikte.",
        warThresholdDelta = -20, proposalChanceMult = 1.4f),
    EXPANSIONIST("Expansionist", "Expansionist",
        "Rapid colonizer, contests border systems aggressively.",
        "Rascher Kolonisator, beansprucht Grenzsysteme aggressiv.",
        warThresholdDelta = 10, proposalChanceMult = 0.8f)
}

/** Empire-wide auto-build focus for auto-governor colonies (roadmap batch Q). */
@Serializable
enum class BuildFocus(val en: String, val de: String) {
    BALANCED("Balanced", "Ausbalanciert"),
    INFRASTRUCTURE("Infrastructure", "Infrastruktur"),
    MILITARY("Military", "Militär"),
    COLONIZATION("Colonization", "Kolonisation")
}

@Serializable
data class Empire(
    val id: String,
    val name: String,
    val race: RaceId,
    val category: RaceCategory = RaceCategory.BIOLOGICAL,
    val subspeciesId: String? = null,
    val leader: String,
    val colorHex: Long,
    val isPlayer: Boolean,
    val bc: Int,
    val alloys: Int = 120,
    val neutronium: Int = 10,
    val xenon: Int = 10,
    val antimatter: Int = 5,
    val taxRate: Int = 20,
    val government: GovernmentType = GovernmentType.OLIGARCHY,
    /** Roadmap 1.6: doctrine applied to freshly conquered colonies. */
    val conquestPolicy: ConquestPolicy = ConquestPolicy.LIBERATION,
    val activePolicies: List<PolicyEdict> = emptyList(),
    val leaders: List<Leader> = emptyList(),
    val availableLeaders: List<Leader> = emptyList(),
    val researchPoints: Int = 0,
    val researchDirective: ResearchDirective = ResearchDirective.BALANCED,
    val currentTechId: String? = null,
    val researchedTechs: List<String> = emptyList(),
    val lockedTechIds: List<String> = emptyList(),
    val techProgress: Map<String, Int> = emptyMap(),
    val customDesigns: List<ShipDesign> = emptyList(),
    val personality: AiPersonality = AiPersonality.DIPLOMAT,
    /** Antares salvage tech: +10% combat once a wave of the Antares incursion is beaten. */
    val antaresTech: Boolean = false,
    /** Discovered ancient artifacts (roadmap #15) - each grants a permanent passive bonus. */
    val artifacts: List<String> = emptyList(),
    /** Auto-governor build focus (roadmap batch Q): steers auto-queued items. */
    val buildFocus: BuildFocus = BuildFocus.BALANCED,
    /** Roadmap #32: persistent rally point - idle fleets auto-dispatch here. */
    val rallySystemId: String? = null,
    val relations: Map<String, Int> = emptyMap(),
    val status: Map<String, DiplomaticStatus> = emptyMap(),
    val tradeRoutes: List<TradeRoute> = emptyList(),
    val researchPactPartners: List<String> = emptyList(),
    /** Roadmap 2.8: military access — partners share star charts each turn. */
    val militaryAccessPartners: List<String> = emptyList(),
    /** Roadmap 3.8: one-shot field supplies owned by the empire. */
    val consumables: Map<String, Int> = emptyMap(),
    val embargoedEmpires: List<String> = emptyList(),
    val spyAgents: Int = 1,
    val espionagePoints: Int = 20,
    val empireScore: Int = 100,
    val bonuses: RaceBonuses = RaceBonuses()
)

@Serializable
data class TacticalUnit(
    val id: String,
    val designId: String,
    val name: String,
    val empireId: String,
    val hull: HullSize = HullSize.DESTROYER,
    val x: Int,
    val y: Int,
    val hp: Int,
    val maxHp: Int,
    val shield: Int = 30,
    val maxShield: Int = 30,
    val shieldRegen: Int = 8,
    val attack: Int,
    val defense: Int,
    val range: Int,
    val speed: Int = 2,
    val special: SpecialModule = SpecialModule.NONE,
    /** Roadmap 4.1: ordnance class — EXPLOSIVE = AOE splash on units adjacent to the target. */
    val damageType: DamageType = DamageType.STANDARD,
    val pointDefense: Int = 0,
    val vetLevel: Int = 0,
    val isStarbase: Boolean = false,
    /** Ship orientation: 0=N, 1=E, 2=S, 3=W — defines the rear shield arc. */
    val facing: Int = 0,
    /** Remaining shield points per absolute facing [N, E, S, W]. Empty = legacy single-shield. */
    val shieldFacings: List<Int> = emptyList(),
    val hasMoved: Boolean = false,
    val hasActed: Boolean = false,
    /** Free rotation already used this combat round. */
    val hasRotated: Boolean = false,
    /** MECHANOID doctrine: immune to EMP stuns (roadmap #3). */
    val empImmune: Boolean = false,
    val empStunned: Boolean = false,
    val overdriveUsed: Boolean = false
)

@Serializable
data class CombatState(
    val systemId: String,
    val attackerEmpireId: String,
    val defenderEmpireId: String,
    val units: List<TacticalUnit>,
    val log: List<String>,
    val turn: Int,
    val isNebula: Boolean = false,
    val isFinished: Boolean = false,
    val winner: String? = null,
    /** Roadmap 4.8: side that disengaged - surviving fleets escape annihilation. */
    val retreatedEmpireId: String? = null,
    /** Roadmap 2.3: GDF peacekeepers for this battle were already billed to the senate fund. */
    val gdfCharged: Boolean = false,
    val lastBeamFromX: Int? = null,
    val lastBeamFromY: Int? = null,
    val lastBeamToX: Int? = null,
    val lastBeamToY: Int? = null,
    val lastActionType: String = "BEAM"
)

/** Roadmap 3.4: galactic market — per-resource price multiplier drifting with war/peace/crisis. */
@Serializable
data class GalacticMarketState(
    val priceMod: Map<String, Double> = emptyMap()
) {
    fun mod(resource: String): Double = (priceMod[resource] ?: 1.0).coerceIn(0.6, 1.8)
}

@Serializable
enum class InvasionTactic(val displayName: String, val desc: String) {
    STANDARD("Combined Arms", "Balanced attrition & shield assault"),
    BLITZ("Blitz Drop", "+35% Assault DMG, +25% Drop Losses"),
    SIEGE("Orbital Siege", "-30% Troop Losses, steady shield drain")
}

@Serializable
data class InvasionState(
    val systemId: String,
    val planetId: String,
    val attackerEmpireId: String,
    val defenderEmpireId: String,
    val attackerTroops: Int,
    val defenderTroops: Int,
    val shieldRemaining: Int = 0,
    val tactic: InvasionTactic = InvasionTactic.STANDARD,
    val bombardmentAvailable: Boolean = false,
    // Transport hulls that carried the troops; they are consumed when the invasion concludes.
    val transportsCommitted: Int = 0,
    /** Roadmap #11: BC-funded troop equipment already applied to [attackerTroops]. */
    val equipmentBc: Int = 0,
    val log: List<String>,
    val isFinished: Boolean = false,
    val success: Boolean = false
)

@Serializable
data class EventChoice(
    val id: String,
    val label: String,
    val effectSummary: String,
    /** German localization (roadmap #49). */
    val labelDe: String? = null,
    val effectSummaryDe: String? = null,
    val bcDelta: Int = 0,
    val alloysDelta: Int = 0,
    val rpDelta: Int = 0,
    val moraleDelta: Int = 0,
    val epDelta: Int = 0
)

@Serializable
enum class RandomEventEffect {
    BONUS_BC, TECH_BOOST, PIRATE_ATTACK, COMET_DISCOVERY, ALLOY_CACHE, ANTIMATTER_SURGE, PLAGUE_OUTBREAK, CHOICE_DILEMMA
}

@Serializable
data class RandomEvent(
    val id: String,
    val title: String,
    val description: String,
    /** German localization (roadmap #49). */
    val titleDe: String? = null,
    val descriptionDe: String? = null,
    val effectType: RandomEventEffect,
    val effectValue: Int,
    val choices: List<EventChoice> = emptyList()
)

@Serializable
enum class GalaxySize {
    SMALL, MEDIUM, MASSIVE
}

@Serializable
enum class GalaxyShape(val displayName: String) {
    SPIRAL("Spiral Galaxy"),
    RING("Ring Halo"),
    CLUSTER("Dense Clusters"),
    ELLIPTICAL("Elliptical Core"),
    NEIGHBORHOOD("Solar Neighborhood (real star positions)")
}

@Serializable
enum class Difficulty {
    EASY, NORMAL, HARD
}

@Serializable
enum class MapOverlayMode(val label: String) {
    STANDARD("Standard"),
    SENSORS("Sensors"),
    TRADE("Trade"),
    DIPLOMACY("Borders"),
    RESOURCES("Resources"),
    POPULATION("Population"),
    SECURITY("Security")
}

@Serializable
enum class HudThemeMode(val label: String, val accentHex: Long) {
    OBSIDIAN_CYAN("Obsidian Cyan", 0xFF06B6D4),
    IMPERIAL_AMBER("Imperial Amber", 0xFFF59E0B),
    BIO_EMERALD("Bio Emerald", 0xFF10B981),
    CRIMSON_WAR("Crimson War", 0xFFEF4444)
}

@Serializable
data class GameSettings(
    val galaxySize: GalaxySize = GalaxySize.MEDIUM,
    val galaxyShape: GalaxyShape = GalaxyShape.SPIRAL,
    val difficulty: Difficulty = Difficulty.NORMAL,
    val aiCount: Int = 3,
    val humanPlayerCount: Int = 1,
    val randomEventsEnabled: Boolean = true,
    val enableFogOfWar: Boolean = true,
    val enableCrisis: Boolean = true,
    val researchMode: ResearchMode = ResearchMode.FULL_TREE,
    /** Galaxy generation options (roadmap #35). */
    val wormholesEnabled: Boolean = true,
    /** Roadmap #43: MP turn timer in seconds (0 = off). */
    val turnTimerSeconds: Int = 0,
    val guardiansEnabled: Boolean = true,
    val anomalyDensity: Int = 1,
    val maxTurnsScoreLimit: Int = 80,
    val subspeciesId: String? = null,
    val customRace: CustomRaceConfig? = null
)

@Serializable
data class GameState(
    val status: GameStateStatus = GameStateStatus.TITLE,
    val turn: Int = 1,
    val playerEmpireId: String = "emp_player_1",
    val activeHumanIndex: Int = 0,
    val awaitingHotseatHandoff: Boolean = false,
    val empires: List<Empire> = emptyList(),
    val systems: List<StarSystem> = emptyList(),
    val fleets: List<Fleet> = emptyList(),
    val activeCombat: CombatState? = null,
    val activeInvasion: InvasionState? = null,
    val activeEvent: RandomEvent? = null,
    val senate: SenateState = SenateState(),
    val crisis: CrisisState = CrisisState(),
    /** Roadmap 3.4: live galactic market multipliers. */
    val market: GalacticMarketState = GalacticMarketState(),
    val lastTurnSummary: List<String> = emptyList(),
    val settings: GameSettings = GameSettings(),
    val victoryType: String? = null,
    val pendingProposal: DiplomaticProposal? = null,
    /** Fraktion quest chain (roadmap #13). */
    val storyArc: StoryArcState = StoryArcState(),
    /** Antares incursion waves (roadmap #14). */
    val antares: AntaresState = AntaresState(),
    /** Roadmap #16: an admiral leveled up - the player picks a talent. */
    val pendingTalent: PendingTalentChoice? = null,
    /** Roadmap #33: snoozed alerts resurface when turn >= untilTurn. */
    val snoozedAlerts: List<SnoozedAlert> = emptyList(),
    /** Roadmap #28: guided first-campaign tutorial (auto on first campaign). */
    val tutorialActive: Boolean = false,
    /** Highest tutorial step reached. */
    val tutorialStep: Int = 0,
    /** Highest step the player acknowledged. */
    val tutorialAckStep: Int = -1,
    /** Per-turn empire snapshots for the statistics charts (roadmap #26). */
    val statsHistory: List<TurnStat> = emptyList(),
    /** Roadmap #31: imperial build queue - items auto-assign to idle colonies. */
    val empireBuildQueue: List<BuildQueueItem> = emptyList()
)

/**
 * Roadmap #27: mod pack JSON schema. Mods override existing entries by id
 * (same id = replacement) or append new techs. Buildings can only override
 * existing enum entries; new techs extend the tree freely.
 */
@Serializable
data class ModPack(
    val modName: String = "unnamed mod",
    val techs: List<TechItem> = emptyList(),
    val buildings: List<Building> = emptyList()
)

/** Ancient artifact (roadmap #15): one-time unique empire bonus. */
@Serializable
data class ArtifactDef(
    val id: String,
    val name: String,
    val nameDe: String,
    val descEn: String,
    val descDe: String
)

/** One snapshot row per empire per turn (capped by the engine). */
@Serializable
data class TurnStat(
    val turn: Int,
    val empireId: String,
    val bc: Int,
    val pops: Int,
    val techs: Int,
    val score: Int
)

/** Roadmap #33: a snoozed alert resurfaces automatically after the hide period. */
@Serializable
data class SnoozedAlert(
    val kind: String,
    val title: String,
    val detail: String,
    val tab: String,
    val systemId: String? = null,
    val untilTurn: Int
)

/** Staged quest chain: "The Antares Key". */
@Serializable
data class StoryArcState(
    val arcId: String = "antares_key",
    val stageIndex: Int = 0,
    val completed: Boolean = false
)

/** Talent pick offered when the player's admiral levels up. */
@Serializable
data class PendingTalentChoice(
    val leaderId: String,
    val leaderName: String,
    val options: List<LeaderTalent>
)

/** Antares portal waves: periodic raids with escalating power and salvage tech rewards. */
@Serializable
data class AntaresState(
    val active: Boolean = false,
    val wave: Int = 0,
    val nextWaveTurn: Int = 0,
    val wavesDefeated: Int = 0
)
