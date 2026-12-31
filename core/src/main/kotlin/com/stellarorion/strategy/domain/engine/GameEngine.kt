package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Roadmap #44: pluggable randomness source. Defaults to the global Random;
 * tests and multiplayer hosts seed it to guarantee identical state evolution.
 */
var engineRandom: Random = Random

/** Deterministic id counter: content-stable ids keep serialized checksums reproducible. */
var engineIdCounter: Int = 0
fun nextEngineId(): Int = ++engineIdCounter


data class TurnResult(
    val nextState: GameState,
    val generatedLogs: List<String>
)

object GameEngine {

    private val systemNames = listOf(
        "Sol", "Vega", "Altair", "Sirius", "Rigel", "Orion", "Centauri", "Deneb", "Antares", "Capella",
        "Polaris", "Canopus", "Arcturus", "Spica", "Betelgeuse", "Aldebaran", "Procyon", "Fomalhaut",
        "Regulus", "Castor", "Pollux", "Bellatrix", "Alnitak", "Saiph", "Mirfak", "Achernar",
        "Diphda", "Hamal", "Rastaban", "Eltanin", "Sadr", "Alpheratz", "Nunki", "Shaula", "Girtab", "Enif"
    )

    /** Real spectral classes for the catalog stars (astronomy: Sol G2V, Sirius A1V,
     *  Betelgeuse M1Ia, Rigel B8Ia, Arcturus K1.5III...). Wormhole endpoints stay PULSAR. */
    private val realStarClasses = mapOf(
        "Sol" to StarSpectralClass.YELLOW_G, "Vega" to StarSpectralClass.WHITE_A,
        "Altair" to StarSpectralClass.WHITE_A, "Sirius" to StarSpectralClass.WHITE_A,
        "Rigel" to StarSpectralClass.BLUE_O, "Orion" to StarSpectralClass.BLUE_O,
        "Centauri" to StarSpectralClass.YELLOW_G, "Deneb" to StarSpectralClass.WHITE_A,
        "Antares" to StarSpectralClass.RED_M, "Capella" to StarSpectralClass.YELLOW_G,
        "Polaris" to StarSpectralClass.YELLOW_G, "Canopus" to StarSpectralClass.WHITE_A,
        "Arcturus" to StarSpectralClass.ORANGE_K, "Spica" to StarSpectralClass.BLUE_O,
        "Betelgeuse" to StarSpectralClass.RED_M, "Aldebaran" to StarSpectralClass.ORANGE_K,
        "Procyon" to StarSpectralClass.YELLOW_G, "Fomalhaut" to StarSpectralClass.WHITE_A,
        "Regulus" to StarSpectralClass.BLUE_O, "Castor" to StarSpectralClass.WHITE_A,
        "Pollux" to StarSpectralClass.ORANGE_K, "Bellatrix" to StarSpectralClass.BLUE_O,
        "Alnitak" to StarSpectralClass.BLUE_O, "Saiph" to StarSpectralClass.BLUE_O,
        "Mirfak" to StarSpectralClass.YELLOW_G, "Achernar" to StarSpectralClass.BLUE_O,
        "Diphda" to StarSpectralClass.ORANGE_K, "Hamal" to StarSpectralClass.ORANGE_K,
        "Rastaban" to StarSpectralClass.YELLOW_G, "Eltanin" to StarSpectralClass.ORANGE_K,
        "Sadr" to StarSpectralClass.YELLOW_G, "Alpheratz" to StarSpectralClass.BLUE_O,
        "Nunki" to StarSpectralClass.BLUE_O, "Shaula" to StarSpectralClass.BLUE_O,
        "Girtab" to StarSpectralClass.BLUE_O, "Enif" to StarSpectralClass.ORANGE_K
    )

    /** Roadmap 2.2: senate motions carry a tier — Resolution >50%, Directive ≥2/3, Law ≥4/5. */
    private data class SenateMotion(val id: String, val title: String, val desc: String, val tier: SenateTier)

    private val senatePool = listOf(
        SenateMotion("res_free_trade", "Galactic Free Trade Charter", "All empires gain +15% Trade BC & lower tariffs.", SenateTier.LAW),
        SenateMotion("res_eco_accord", "Biosphere Preservation Accord", "Reduces colony pollution generation by 35%.", SenateTier.LAW),
        SenateMotion("res_open_science", "Interstellar Science Exchange", "All active research gains +15% RP speed.", SenateTier.DIRECTIVE),
        SenateMotion("res_fleet_limit", "Orbital Arms Limitation", "Increases warship upkeep by 15% to curb warmongers.", SenateTier.LAW),
        SenateMotion("res_peace_summit", "Galactic Peace Summit", "All ongoing wars between council members end at once.", SenateTier.RESOLUTION),
        SenateMotion("res_colonial_fund", "Colonial Development Fund", "Every empire gains +3 BC per colony each turn.", SenateTier.RESOLUTION),
        SenateMotion("res_mutual_defense", "Mutual Defense Doctrine", "Alliance partners grant +10% bonus trade income.", SenateTier.DIRECTIVE),
        SenateMotion("res_sanctions", "Galactic Trade Sanctions", "Sanctioned empires suffer -30% trade income.", SenateTier.RESOLUTION),
        SenateMotion("res_denounce", "Denounce Warmongers", "All empires gain +5 relations when denouncing war.", SenateTier.RESOLUTION),
        SenateMotion("res_joint_research", "Joint Research Initiative", "All empires gain +200 RP to current research.", SenateTier.DIRECTIVE),
        SenateMotion("res_military_access", "Military Access Treaty", "All fleets may pass through allied territory freely.", SenateTier.LAW),
        SenateMotion("res_trade_league", "Grand Trade League", "All empires gain +10% production and +10% trade.", SenateTier.LAW),
        SenateMotion("res_expel_crisis", "Expel Crisis Empire", "Crisis empire loses all starbases and fleets are weakened.", SenateTier.RESOLUTION),
        SenateMotion("res_forced_peace", "Forced Peace Decree", "Forces immediate peace between all warring members.", SenateTier.DIRECTIVE),
        SenateMotion("res_coalition_war", "Coalition War Decree", "The council declares joint war on the most aggressive empire — every member attacks.", SenateTier.DIRECTIVE),
        SenateMotion("res_defense_force", "Galactic Defense Force", "All council members fund a joint peacekeeping flotilla that defends any member colony under attack.", SenateTier.LAW)
    )

    /** Roadmap 2.2: exact-fraction tier check — aye must also outnumber nay. */
    fun senatePassesTier(votesFor: Int, votesAgainst: Int, tier: SenateTier): Boolean {
        if (votesFor <= votesAgainst || votesFor + votesAgainst <= 0) return false
        return votesFor * tier.den >= (votesFor + votesAgainst) * tier.num
    }

    // ==================== GALACTIC DEFENSE FORCE (roadmap 2.3) ====================

    /** Deployment cost of one GDF peacekeeper, paid from the fund at combat start. */
    private const val GDF_UNIT_COST = 50

    /** Council membership: every empire takes part — only the crisis intruder stands outside. */
    fun isSenateMember(empireId: String): Boolean = empireId != "emp_crisis"

    /** Does the joint flotilla sortie for this defender? Law enacted, fund stocked, defender a
     *  paying member — and the flotilla never fires on its own financiers, so it stays neutral
     *  whenever the attacker is a paying member too (sanctioned aggressors lose that shield). */
    fun gdfDefends(senate: SenateState, defenderId: String, attackerId: String): Boolean {
        if (!senate.enactedLaws.contains("res_defense_force")) return false
        if (senate.gdfFund < GDF_UNIT_COST) return false
        if (!isSenateMember(defenderId) || senate.sanctionedEmpireIds.contains(defenderId)) return false
        return !isSenateMember(attackerId) || senate.sanctionedEmpireIds.contains(attackerId)
    }

    /** Roadmap 2.3: peacekeepers committed to a battle are paid from the fund exactly once -
     *  the charged flag on the combat guards against double billing the same engagement. */
    fun commitGdfIntervention(senate: SenateState, combat: CombatState): Pair<SenateState, CombatState> {
        val committed = combat.units.count { it.designId == "gdf_peacekeeper" }
        if (committed <= 0 || combat.gdfCharged) return senate to combat
        return senate.copy(gdfFund = max(0, senate.gdfFund - committed * GDF_UNIT_COST)) to combat.copy(gdfCharged = true)
    }

    fun commitGdfIntervention(state: GameState, combat: CombatState): GameState {
        val (senate, chargedCombat) = commitGdfIntervention(state.senate, combat)
        return state.copy(senate = senate, activeCombat = chargedCombat)
    }

    private val civilianHulls = setOf("colony_ship", "transport_ship", "science_vessel")

    // Relations at or below this value let an AI declare war once it is strong enough.
    private fun warRelationThreshold(difficulty: Difficulty): Int = when (difficulty) {
        Difficulty.EASY -> 10
        Difficulty.NORMAL -> 20
        Difficulty.HARD -> 30
    }

    // Required fleet strength ratio (AI over target) before an AI starts a war.
    private fun warStrengthRatio(difficulty: Difficulty): Double = when (difficulty) {
        Difficulty.EASY -> 1.5
        Difficulty.NORMAL -> 1.2
        Difficulty.HARD -> 1.0
    }

    /** Turns a fleet needs for a map distance; better drives shorten every jump. */
    fun travelTurns(distance: Float, empire: Empire): Int {
        val driveMult = when {
            empire.researchedTechs.contains("prop_3") -> 0.55
            empire.researchedTechs.contains("prop_2") -> 0.75
            else -> 1.0
        }
        return max(1, ceil(distance * 7.5f * driveMult).toInt())
    }

    // ==================== FLEET COMMAND LIMIT (roadmap #18) ====================

    /** Total warship hulls under command - every hull burns one command point. */
    fun commandPointsUsed(fleets: List<Fleet>, empireId: String): Int =
        fleets.filter { it.empireId == empireId }
            .sumOf { f -> f.ships.sumOf { s -> if (isWarship(s.designId)) s.count else 0 } }

    /** Capacity grows with the colonial base: 20 + 5 per colony. */
    fun commandCapacity(colonies: Int): Int = 20 + colonies * 5

    // ==================== TECH TRADING (roadmap #6/8) ====================

    /** Price a seller asks for a tech: tech cost scaled by relations and seller doctrine. */
    fun techTradePrice(techCost: Int, relation: Int, seller: Empire): Int {
        val relFactor = 1.0 - (relation.coerceIn(0, 100) - 50) / 250.0
        val personalityMult = when (seller.personality) {
            AiPersonality.SCIENTIST -> 1.25
            AiPersonality.AGGRESSOR -> 1.40
            AiPersonality.TRADER -> 0.90
            else -> 1.0
        }
        return max(50, (techCost * 0.45 * relFactor * personalityMult).roundToInt())
    }

    private fun prereqsMet(tech: TechItem, researched: List<String>): Boolean =
        tech.prereqs.all { researched.contains(it) }

    /** Techs the buyer may purchase: seller knows them, buyer lacks them but meets the prereqs. */
    fun techsBuyableFrom(state: GameState, buyerId: String, sellerId: String): List<Pair<TechItem, Int>> {
        val buyer = state.empires.firstOrNull { it.id == buyerId } ?: return emptyList()
        val seller = state.empires.firstOrNull { it.id == sellerId } ?: return emptyList()
        val relation = buyer.relations[sellerId] ?: 50
        return GameData.TECHNOLOGIES.mapNotNull { tech ->
            if (!seller.researchedTechs.contains(tech.id)) return@mapNotNull null
            if (buyer.researchedTechs.contains(tech.id)) return@mapNotNull null
            if (!prereqsMet(tech, buyer.researchedTechs)) return@mapNotNull null
            tech to techTradePrice(tech.cost, relation, seller)
        }
    }

    /** AI-side variant used during the AI turn (returns tech + asking price). */
    private fun techsSellableFromAi(ai: Empire, buyer: Empire): List<Pair<TechItem, Int>> {
        val relation = buyer.relations[ai.id] ?: 50
        return GameData.TECHNOLOGIES.mapNotNull { tech ->
            if (!ai.researchedTechs.contains(tech.id)) return@mapNotNull null
            if (buyer.researchedTechs.contains(tech.id)) return@mapNotNull null
            if (!prereqsMet(tech, buyer.researchedTechs)) return@mapNotNull null
            tech to techTradePrice(tech.cost, relation, ai)
        }
    }

    /** Techs the player may sell: buyer (AI) lacks them but meets the prereqs. */
    fun techsSellableTo(state: GameState, sellerId: String, buyerId: String): List<Pair<TechItem, Int>> {
        val seller = state.empires.firstOrNull { it.id == sellerId } ?: return emptyList()
        val buyer = state.empires.firstOrNull { it.id == buyerId } ?: return emptyList()
        val relation = buyer.relations[sellerId] ?: 50
        return GameData.TECHNOLOGIES.mapNotNull { tech ->
            if (!seller.researchedTechs.contains(tech.id)) return@mapNotNull null
            if (buyer.researchedTechs.contains(tech.id)) return@mapNotNull null
            if (!prereqsMet(tech, buyer.researchedTechs)) return@mapNotNull null
            tech to techTradePrice(tech.cost, relation, seller)
        }
    }

    /** Wormhole-linked systems are always a 1-turn hop, regardless of distance. */
    fun travelTurnsBetween(from: StarSystem?, to: StarSystem?, empire: Empire, allSystems: List<StarSystem> = emptyList()): Int {
        if (from != null && to != null && (from.wormholeTargetId == to.id || to.wormholeTargetId == from.id)) return 1
        // Wormhole Gates (roadmap #10): both endpoints hosting an empire gate = instant lane.
        if (from != null && to != null && allSystems.isNotEmpty() &&
            systemHasGate(from, empire.id) && systemHasGate(to, empire.id)
        ) return 1
        if (from == null || to == null) return 1
        return travelTurns(hypot(to.x - from.x, to.y - from.y), empire)
    }

    /** A system hosts this empire's Wormhole Gate if an owned colony built one. */
    fun systemHasGate(sys: StarSystem, empireId: String): Boolean =
        sys.planets.any { it.owner == empireId && it.buildings.contains(BuildingType.WORMHOLE_GATE) }

    fun isWarship(designId: String): Boolean = designId.lowercase() !in civilianHulls

    /** Combat value of the warships in a fleet; civilians count as zero. */
    fun warshipStrength(fleet: Fleet): Int = fleet.ships.sumOf { s ->
        if (!isWarship(s.designId)) 0 else {
            val slots = GameData.hullForShip(s.designId)?.defaultSlots ?: 5
            slots * 6 * s.count
        }
    }

    fun empireWarshipStrength(fleets: List<Fleet>, empireId: String): Int =
        fleets.filter { it.empireId == empireId }.sumOf { warshipStrength(it) }

    /** Hull behind a fleet slot: the standard hull with that id, else the custom design's hull. */
    fun hullOf(designId: String, customDesigns: List<ShipDesign>): HullSize? =
        GameData.hullForShip(designId)?.id ?: customDesigns.firstOrNull { it.id == designId }?.hull

    /** Troop transports in a fleet: the standard hull or custom designs built on it. */
    fun transportCount(fleet: Fleet, customDesigns: List<ShipDesign> = emptyList()): Int =
        fleet.ships.filter { hullOf(it.designId, customDesigns) == HullSize.TRANSPORT_SHIP }.sumOf { it.count }

    /** Garrison a colony fields against a landing: its people, plus twice as much for every soldier. */
    fun garrisonTroops(planet: Planet, empire: Empire? = null): Int {
        val base = 6 + planet.pops.size + planet.pops.count { it.job == PopJob.SOLDIER } * 2
        var garrison = base + (if (empire?.race == RaceId.KAELOR) 3 else 0)
        // War Academy (roadmap #11): elite drill instructors harden the garrison.
        if (planet.buildings.contains(BuildingType.MILITARY_ACADEMY)) garrison = (garrison * 1.25 + 4).roundToInt()
        if (empire != null) garrison = (garrison * (1.0 + techCount(empire, "const_14", "const_16", "const_17") * 0.10)).roundToInt()
        return garrison
    }

    fun isAtWar(a: Empire, b: Empire): Boolean =
        a.status[b.id] == DiplomaticStatus.WAR || b.status[a.id] == DiplomaticStatus.WAR

    // ==================== DIRECTIONAL SHIELDS ====================
    // Facings: 0 = North, 1 = East, 2 = South, 3 = West. Rear facing carries
    // only half the shield value, MoO2-style: positioning matters.

    fun facingIndexToward(fromX: Int, fromY: Int, toX: Int, toY: Int): Int {
        val dx = toX - fromX
        val dy = toY - fromY
        return if (abs(dx) >= abs(dy)) (if (dx >= 0) 1 else 3) else (if (dy >= 0) 2 else 0)
    }

    fun facingName(dir: Int): String = when (dir) {
        0 -> "NORTH"; 1 -> "EAST"; 2 -> "SOUTH"; else -> "WEST"
    }

    fun shieldCapFor(unit: TacticalUnit, dir: Int): Int =
        if (dir == (unit.facing + 2) % 4) (unit.maxShield + 1) / 2 else unit.maxShield

    fun spawnShieldFacings(maxShield: Int, facing: Int): List<Int> =
        List(4) { d -> if (d == (facing + 2) % 4) (maxShield + 1) / 2 else maxShield }

    /** Roadmap 4.4: formation tactics steer the shield layout automatically —
     *  WEDGE boosts the spearhead arc, PHALANX drops the rear penalty, FLANK
     *  reinforces the side arcs. */
    fun formationShieldFacings(maxShield: Int, facing: Int, formation: BattleFormation): List<Int> {
        val rear = (facing + 2) % 4
        return List(4) { d ->
            when {
                formation == BattleFormation.PHALANX -> maxShield
                formation == BattleFormation.WEDGE && d == facing -> (maxShield * 1.25).roundToInt()
                formation == BattleFormation.FLANK && d != facing && d != rear -> (maxShield * 1.15).roundToInt()
                d == rear -> (maxShield + 1) / 2
                else -> maxShield
            }
        }
    }

    fun facingsOf(unit: TacticalUnit): List<Int> =
        unit.shieldFacings.ifEmpty { List(4) { unit.shield } }

    /** Applies raw damage to the shield facing that points toward the attacker. */
    private fun absorbFacingDamage(unit: TacticalUnit, attackerX: Int, attackerY: Int, rawDmg: Int): TacticalUnit {
        val dir = facingIndexToward(unit.x, unit.y, attackerX, attackerY)
        val facings = facingsOf(unit).toMutableList()
        val before = facings[dir]
        facings[dir] = (before - rawDmg).coerceAtLeast(0)
        return unit.copy(shieldFacings = facings, shield = facings.sum())
    }

    /** Shield regeneration refills every facing toward its cap (rear caps at half). */
    private fun regenFacings(unit: TacticalUnit): TacticalUnit {
        val facings = facingsOf(unit).toMutableList()
        for (d in 0 until 4) facings[d] = min(shieldCapFor(unit, d), facings[d] + unit.shieldRegen)
        return unit.copy(shieldFacings = facings, shield = facings.sum())
    }

    // ==================== HARD TROPHIES (roadmap #39) ====================

    /** Engine-checked hard trophies earned by the current player this turn. */
    fun evaluateHardTrophies(state: GameState): List<String> {
        val earned = mutableListOf<String>()
        val pid = state.playerEmpireId
        val player = state.empires.firstOrNull { it.id == pid } ?: return earned
        val colonies = state.systems.sumOf { s -> s.planets.count { it.owner == pid } }

        if (state.settings.aiCount >= 7 && state.settings.difficulty == Difficulty.HARD &&
            state.status == GameStateStatus.VICTORY
        ) earned += "solo_seven"
        if (state.systems.any { s -> s.isOrion && s.guardian?.defeated == true && s.guardian.defeatedBy == pid })
            earned += "orion_guardian"
        if (colonies >= 30) earned += "empire_30"
        if (player.researchedTechs.size >= 40) earned += "tech_omniscience"
        if (player.tradeRoutes.size >= 4) earned += "trade_web"
        if (state.antares.wavesDefeated >= 4) earned += "antares_champion"
        return earned
    }

    // ==================== COALITION DYNAMICS (roadmap #6) ====================

    /**
     * Threats unite the galaxy: every empire (except the threat) signs a
     * non-aggression pact with every other and warms up relations. Existing
     * alliances are preserved; peace-only pairs are upgraded.
     */
    fun formCoalitionAgainst(empires: MutableList<Empire>, threatId: String, threatName: String, logs: MutableList<String>, summary: MutableList<String>, turn: Int) {
        val members = empires.filter { it.id != threatId && it.id != "emp_crisis" }
        val updated = mutableMapOf<String, Empire>()
        empires.forEach { emp -> updated[emp.id] = emp }
        var pairs = 0
        for (a in members) {
            for (b in members) {
                if (a.id == b.id) continue
                val curA = updated[a.id]!!
                val current = curA.status[b.id]
                val next = when (current) {
                    DiplomaticStatus.ALLIANCE, DiplomaticStatus.NON_AGGRESSION -> current
                    else -> DiplomaticStatus.NON_AGGRESSION
                }
                val newRel = ((curA.relations[b.id] ?: 50) + 25).coerceIn(0, 100)
                if (current != next) pairs++
                updated[a.id] = curA.copy(status = curA.status + (b.id to next), relations = curA.relations + (b.id to newRel))
            }
        }
        empires.replaceAll { updated[it.id] ?: it }
        logs.add("Turn $turn [COALITION]: $pairs pacts signed against $threatName. The galaxy stands together!")
        summary.add("COALITION formed against $threatName (${members.size} members)!")
    }

    // ==================== ANCIENT ARTIFACTS (roadmap #15) ====================

    /** Whether the empire owns a given artifact. */
    private fun hasArtifact(emp: Empire, artifactId: String): Boolean = emp.artifacts.contains(artifactId)

    /** Grants the first artifact the empire does not yet own; null if all owned. */
    fun grantNextArtifact(state: GameState, empireId: String): ArtifactDef? {
        val emp = state.empires.firstOrNull { it.id == empireId } ?: return null
        val next = GameData.ARTIFACTS.firstOrNull { !emp.artifacts.contains(it.id) } ?: return null
        return next
    }

    /** Roadmap 3.4: fixed base market rates — resource to (buy BC, sell BC, quantity). */
    val MARKET_BASE: Map<String, Triple<Int, Int, Int>> = mapOf(
        "alloys" to Triple(80, 60, 40),
        "neutronium" to Triple(120, 90, 10),
        "xenon" to Triple(120, 90, 10),
        "antimatter" to Triple(160, 120, 5)
    )

    /** Roadmap 3.4: current buy cost under live market pressure. */
    fun marketBuyCost(resource: String, market: GalacticMarketState): Int {
        val base = MARKET_BASE[resource] ?: return 0
        return (base.first * market.mod(resource)).roundToInt().coerceAtLeast(1)
    }

    /** Roadmap 3.4: current sell revenue under live market pressure. */
    fun marketSellRevenue(resource: String, market: GalacticMarketState): Int {
        val base = MARKET_BASE[resource] ?: return 0
        return (base.second * market.mod(resource)).roundToInt().coerceAtLeast(1)
    }

    /** Roadmap 3.4: war demand and the endgame crisis inflate strategic prices,
     *  peace lets them drift back toward par. Fully deterministic (no RNG). */
    private fun updateGalacticMarket(
        empires: List<Empire>,
        crisis: CrisisState,
        previous: GalacticMarketState,
        nextTurn: Int,
        logs: MutableList<String>
    ): GalacticMarketState {
        val warPairs = empires.sumOf { e -> e.status.values.count { it == DiplomaticStatus.WAR } } / 2
        val targets = mapOf(
            "alloys" to 1.0 + warPairs * 0.08,
            "antimatter" to 1.0 + warPairs * 0.08 + (if (crisis.isActive) 0.25 else 0.0),
            "neutronium" to 1.0 + warPairs * 0.04,
            "xenon" to 1.0 + warPairs * 0.03
        )
        val next = targets.mapValues { (res, target) ->
            val old = previous.mod(res)
            (old + (target - old) * 0.35).coerceIn(0.6, 1.8)
        }
        val notable = next.filterKeys { res ->
            abs((next[res] ?: 1.0) - previous.mod(res)) > 0.10
        }
        if (notable.isNotEmpty() && nextTurn % 3 == 0) {
            val hottest = notable.maxByOrNull { it.value } ?: notable.entries.first()
            val direction = if (hottest.value > previous.mod(hottest.key)) "rising" else "falling"
            logs.add("Turn $nextTurn [MARKET]: $direction demand — ${hottest.key.replaceFirstChar { it.uppercase() }} now at ${(hottest.value * 100).roundToInt()}% of par.")
        }
        return GalacticMarketState(priceMod = next)
    }

    /** Roadmap 3.4 + 3.5: engine-authoritative market trade; the black market
     *  delivers +30% cargo on purchases but costs 10 relations with everyone. */
    data class MarketTradeResult(val state: GameState, val message: String, val ok: Boolean)

    fun tradeMarketResource(
        state: GameState,
        empireId: String,
        resource: String,
        buy: Boolean,
        blackMarket: Boolean = false
    ): MarketTradeResult {
        val base = MARKET_BASE[resource] ?: return MarketTradeResult(state, "Unknown resource: $resource", false)
        val emp = state.empires.firstOrNull { it.id == empireId }
            ?: return MarketTradeResult(state, "Unknown empire", false)
        if (!buy && blackMarket) return MarketTradeResult(state, "The black market only handles purchases.", false)
        val mod = state.market.mod(resource)
        return if (buy) {
            val qty = (base.third * (if (blackMarket) 1.3 else 1.0)).roundToInt()
            val cost = (base.first * mod).roundToInt()
            if (emp.bc < cost) MarketTradeResult(state, "Need $cost BC to buy $qty $resource.", false)
            else {
                val updatedEmpires = if (blackMarket) {
                    state.empires.map { e ->
                        if (e.id == empireId) e.copy(bc = e.bc - cost, alloys = e.alloys + if (resource == "alloys") qty else 0,
                            neutronium = e.neutronium + if (resource == "neutronium") qty else 0,
                            xenon = e.xenon + if (resource == "xenon") qty else 0,
                            antimatter = e.antimatter + if (resource == "antimatter") qty else 0) // Roadmap 3.4 fix: buying one resource must not duplicate the others.
                        else e.copy(relations = e.relations + (empireId to ((e.relations[empireId] ?: 50) - 10).coerceIn(0, 100)))
                    }
                } else {
                    state.empires.map { e ->
                        if (e.id == empireId) e.copy(bc = e.bc - cost, alloys = e.alloys + if (resource == "alloys") qty else 0,
                            neutronium = e.neutronium + if (resource == "neutronium") qty else 0,
                            xenon = e.xenon + if (resource == "xenon") qty else 0,
                            antimatter = e.antimatter + if (resource == "antimatter") qty else 0) // Roadmap 3.4 fix: buying one resource must not duplicate the others.
                        else e
                    }
                }
                val tag = if (blackMarket) " on the black market (relations -10)" else " on the Galactic Market"
                MarketTradeResult(
                    state.copy(empires = updatedEmpires),
                    "Purchased $qty $resource for $cost BC$tag.",
                    true
                )
            }
        } else {
            val qty = base.third
            val stock = when (resource) {
                "alloys" -> emp.alloys
                "neutronium" -> emp.neutronium
                "xenon" -> emp.xenon
                "antimatter" -> emp.antimatter
                else -> 0
            }
            if (stock < qty) MarketTradeResult(state, "Need $qty $resource in stock to sell.", false)
            else {
                val revenue = (base.second * mod).roundToInt()
                val updatedEmpires = state.empires.map { e ->
                    if (e.id == empireId) e.copy(
                        bc = e.bc + revenue,
                        alloys = e.alloys - if (resource == "alloys") qty else 0,
                        neutronium = e.neutronium - if (resource == "neutronium") qty else 0,
                        xenon = e.xenon - if (resource == "xenon") qty else 0,
                        antimatter = e.antimatter - if (resource == "antimatter") qty else 0
                    ) else e
                }
                MarketTradeResult(state.copy(empires = updatedEmpires), "Sold $qty $resource for $revenue BC.", true)
            }
        }
    }

    /** Roadmap 3.10: rogue posts sell at 25% below the live market price (minimum 1 BC). */
    fun roguePostDealCost(resource: String, market: GalacticMarketState): Int =
        (marketBuyCost(resource, market) * 0.75).roundToInt().coerceAtLeast(1)

    /** Roadmap 3.10: buy the post's strategic resource at a 25% discount vs. the live market —
     *  one purchase per empire per post per turn. Requires the system to be explored. */
    fun tradeAtRoguePost(state: GameState, empireId: String, systemId: String): MarketTradeResult {
        val system = state.systems.firstOrNull { it.id == systemId }
            ?: return MarketTradeResult(state, "Unknown system", false)
        val post = system.traderPost ?: return MarketTradeResult(state, "No rogue trader post here", false)
        if (!system.exploredBy.contains(empireId)) return MarketTradeResult(state, "Unexplored system", false)
        if (post.buyersThisTurn.contains(empireId)) return MarketTradeResult(state, "Only one deal per trading cycle.", false)
        val emp = state.empires.firstOrNull { it.id == empireId }
            ?: return MarketTradeResult(state, "Unknown empire", false)
        val base = MARKET_BASE[post.resource] ?: return MarketTradeResult(state, "Unknown resource: ${post.resource}", false)
        val qty = base.third
        val cost = roguePostDealCost(post.resource, state.market)
        if (emp.bc < cost) return MarketTradeResult(state, "Need $cost BC to buy $qty ${post.resource} from ${post.name}.", false)
        val updatedEmpires = state.empires.map { e ->
            if (e.id == empireId) e.copy(
                bc = e.bc - cost,
                alloys = e.alloys + if (post.resource == "alloys") qty else 0,
                neutronium = e.neutronium + if (post.resource == "neutronium") qty else 0,
                xenon = e.xenon + if (post.resource == "xenon") qty else 0,
                antimatter = e.antimatter + if (post.resource == "antimatter") qty else 0
            ) else e
        }
        val updatedSystems = state.systems.map { s ->
            if (s.id == systemId) s.copy(traderPost = post.copy(buyersThisTurn = post.buyersThisTurn + empireId)) else s
        }
        return MarketTradeResult(
            state.copy(empires = updatedEmpires, systems = updatedSystems),
            "Rogue trader deal: +$qty ${post.resource} for $cost BC (25% below market).",
            true
        )
    }

    /** Roadmap 2.8: military access — every treaty partner shares its star charts.
     *  A system counts as explored for an empire once any explorer is its partner. */
    fun shareAccessCharts(systems: List<StarSystem>, empires: List<Empire>): List<StarSystem> {
        val partnersOf = empires.associate { emp -> emp.id to emp.militaryAccessPartners.toSet() }
        if (partnersOf.values.all { it.isEmpty() }) return systems
        return systems.map { sys ->
            val additions = empires.mapNotNull { emp ->
                if (sys.exploredBy.any { explorer -> explorer in (partnersOf[emp.id] ?: emptySet()) }) emp.id else null
            }
            if (additions.isEmpty()) sys else sys.copy(exploredBy = (sys.exploredBy + additions).distinct())
        }
    }

    /** Roadmap 3.8: buy a consumable field supply with BC. */
    fun buyConsumable(state: GameState, empireId: String, item: ConsumableItem): MarketTradeResult {
        val emp = state.empires.firstOrNull { it.id == empireId }
            ?: return MarketTradeResult(state, "Unknown empire", false)
        if (emp.bc < item.costBc) return MarketTradeResult(state, "Need ${item.costBc} BC for the ${item.title}.", false)
        val updated = state.empires.map {
            if (it.id == empireId) it.copy(
                bc = it.bc - item.costBc,
                consumables = it.consumables + (item.name to (it.consumables[item.name] ?: 0) + 1)
            ) else it
        }
        return MarketTradeResult(state.copy(empires = updated), "Purchased ${item.title} for ${item.costBc} BC.", true)
    }

    /** Roadmap 3.8: consume a field supply for its one-shot effect. */
    fun useConsumable(state: GameState, empireId: String, item: ConsumableItem): MarketTradeResult {
        val emp = state.empires.firstOrNull { it.id == empireId }
            ?: return MarketTradeResult(state, "Unknown empire", false)
        val count = emp.consumables[item.name] ?: 0
        if (count <= 0) return MarketTradeResult(state, "No ${item.title} in stock — buy one first.", false)
        val spendOne = emp.copy(consumables = emp.consumables + (item.name to count - 1))
        return when (item) {
            ConsumableItem.RESEARCH_DATA_CUBE -> {
                val techId = emp.currentTechId
                    ?: return MarketTradeResult(state, "No active research project for the data cube.", false)
                val progress = (spendOne.techProgress[techId] ?: 0) + 300
                val updated = spendOne.copy(techProgress = spendOne.techProgress + (techId to progress))
                MarketTradeResult(
                    state.copy(empires = state.empires.map { if (it.id == empireId) updated else it }),
                    "Data cube integrated: +300 RP on the active project ($progress RP banked).",
                    true
                )
            }
            ConsumableItem.DIPLOMATIC_GIFT -> {
                val updatedEmpires = state.empires.map { e ->
                    if (e.id == empireId) spendOne
                    else e.copy(relations = e.relations + (empireId to ((e.relations[empireId] ?: 50) + 15).coerceIn(0, 100)))
                }
                MarketTradeResult(state.copy(empires = updatedEmpires), "Diplomatic gift delivered: +15 relations empire-wide.", true)
            }
            ConsumableItem.REINFORCEMENT_KIT -> {
                val updated = spendOne.copy(alloys = spendOne.alloys + 50, neutronium = spendOne.neutronium + 5, antimatter = spendOne.antimatter + 3)
                MarketTradeResult(
                    state.copy(empires = state.empires.map { if (it.id == empireId) updated else it }),
                    "Reinforcement kit cracked open: +50 Alloys, +5 Neutronium, +3 Antimatter.",
                    true
                )
            }
        }
    }

    /** Roadmap 3.9: buy a leader role item with BC and equip it at once —
     *  its passive bonus holds as long as the leader wears it. */
    fun buyLeaderItem(state: GameState, empireId: String, leaderId: String, item: LeaderItem): MarketTradeResult {
        val emp = state.empires.firstOrNull { it.id == empireId }
            ?: return MarketTradeResult(state, "Unknown empire", false)
        val leader = emp.leaders.firstOrNull { it.id == leaderId }
            ?: return MarketTradeResult(state, "Unknown leader", false)
        if (leader.role != item.role) return MarketTradeResult(state, "The ${item.title} fits a ${item.role.displayName} only.", false)
        if (leader.equippedItem != null) return MarketTradeResult(state, "${leader.name} already carries the ${leader.equippedItem?.title}.", false)
        if (emp.bc < item.costBc) return MarketTradeResult(state, "Need ${item.costBc} BC for the ${item.title}.", false)
        val updated = state.empires.map {
            if (it.id == empireId) it.copy(
                bc = it.bc - item.costBc,
                leaders = it.leaders.map { l -> if (l.id == leaderId) l.copy(equippedItem = item) else l }
            ) else it
        }
        return MarketTradeResult(state.copy(empires = updated), "${leader.name} equipped the ${item.title}: ${item.description}.", true)
    }

    /** Roadmap 2.6: coalition war — the council unites against the most aggressive
     *  empire (most active wars, ties broken by lowest average relations). */
    fun enactCoalitionWar(
        empires: MutableList<Empire>,
        logs: MutableList<String>,
        summary: MutableList<String>,
        nextTurn: Int
    ) {
        val members = empires.filter { it.id != "emp_crisis" }
        if (members.size < 2) return
        val target = members.maxWithOrNull(
            compareBy<Empire> { it.status.values.count { s -> s == DiplomaticStatus.WAR } }
                .thenByDescending { it.relations.values.sum() }
        ) ?: return
        if (target.status.values.count { it == DiplomaticStatus.WAR } == 0 &&
            members.none { m -> m.id != target.id && m.relations[target.id]?.let { r -> r < 35 } == true }
        ) {
            logs.add("Turn $nextTurn [SENATE]: Coalition War motion carried, but no aggressor stands accused — decree stays symbolic.")
            return
        }
        empires.replaceAll { e ->
            if (e.id == target.id || e.id == "emp_crisis") e
            else e.copy(
                status = e.status + (target.id to DiplomaticStatus.WAR),
                relations = e.relations + (target.id to ((e.relations[target.id] ?: 50) - 40).coerceIn(0, 100))
            )
        }
        logs.add("Turn $nextTurn [SENATE][COALITION]: The council declares joint war on ${target.name}!")
        summary.add("COALITION WAR: the senate unites against ${target.name}.")
    }

    /** Roadmap 5.4: ancient racial hatred — lore-enemy pairs (Draconis↔Sylvari...) ignite
     *  their war at first contact: WAR both ways, relations floor at 10. */
    fun applyRacialHatred(empires: List<Empire>, logs: MutableList<String>, turn: Int): List<Empire> {
        val out = empires.toMutableList()
        for (i in out.indices) {
            for (j in i + 1 until out.size) {
                val a = out[i]
                val b = out[j]
                if ((a.race to b.race) !in GameData.DIPLOMATIC_HATRED) continue
                out[i] = a.copy(
                    status = a.status + (b.id to DiplomaticStatus.WAR),
                    relations = a.relations + (b.id to minOf(a.relations[b.id] ?: 50, 10))
                )
                out[j] = b.copy(
                    status = b.status + (a.id to DiplomaticStatus.WAR),
                    relations = b.relations + (a.id to minOf(b.relations[a.id] ?: 50, 10))
                )
                logs.add("Turn $turn: Ancient racial hatred ignites war between ${a.name} and ${b.name}.")
            }
        }
        return out
    }

    /** Roadmap 5.5: pheromone tracking — swarm races (Klackon, Mykorrhiza, Synapse Hive,
     *  Vespera) gain their espionage bonus on missions against BIOLOGICAL empires only. */
    fun espionageSpecialBonus(spyRace: RaceId, target: Empire?): Double =
        if (target?.category == RaceCategory.BIOLOGICAL) GameData.RACIAL_ESPIONAGE_SPECIALS[spyRace] ?: 0.0 else 0.0

    /** Roadmap 3.2: luxury resources currently enjoyed by an empire. */
    fun luxuryBonuses(state: GameState, empireId: String): List<LuxuryDef> =
        state.systems.flatMap { it.planets }
            .filter { it.owner == empireId && it.luxuryYield != null }
            .mapNotNull { p -> GameData.LUXURY_RESOURCES.firstOrNull { it.id == p.luxuryYield } }

    /** Roadmap 3.7: colony food convoys — surplus farms (foodAlloc >= 60) feed
     *  deficit colonies (foodAlloc < 25), boosting their growth automatically. */
    fun foodConvoyBonus(planet: Planet, systems: List<StarSystem>, empireId: String): Float {
        if (planet.owner != empireId || planet.foodAlloc >= 25) return 0f
        val hasSurplusFarm = systems.any { s ->
            s.planets.any { p -> p.owner == empireId && p.foodAlloc >= 60 }
        }
        return if (hasSurplusFarm) 0.06f else 0f
    }

    /** Roadmap 3.3: pirates raid unescorted trade lanes — 3 turns of halted income;
     *  warships orbiting either endpoint count as escort and hunt the raiders. */
    fun processTradeRaids(
        empires: List<Empire>,
        systems: List<StarSystem>,
        fleets: List<Fleet>,
        turn: Int,
        logs: MutableList<String>
    ): List<Empire> {
        return empires.map { emp ->
            if (emp.tradeRoutes.isEmpty()) emp
            else {
                val routes = emp.tradeRoutes.map { route ->
                    if (route.raidTurns > 0) {
                        route.copy(raidTurns = route.raidTurns - 1)
                    } else {
                        val endpointSysIds = systems
                            .filter { s -> s.planets.any { it.owner == route.partnerEmpireId } }
                            .map { it.id } + systems.filter { s -> s.planets.any { it.owner == emp.id } }.map { it.id }
                        val escorted = fleets.any { f ->
                            f.empireId == emp.id && f.targetSystemId == null &&
                                f.originSystemId in endpointSysIds && warshipStrength(f) > 0
                        }
                        if (!escorted && engineRandom.nextFloat() < 0.08f) {
                            logs.add("Turn $turn [PIRACY]: Raiders struck a trade lane of ${emp.name} — income halted for 3 turns. Station warships at an endpoint to hunt them.")
                            route.copy(raidTurns = 3)
                        } else route
                    }
                }
                emp.copy(tradeRoutes = routes)
            }
        }
    }

    fun applyArtifact(state: GameState, empireId: String, artifact: ArtifactDef): GameState {
        val updated = state.empires.map { emp ->
            if (emp.id != empireId) emp else emp.copy(
                artifacts = emp.artifacts + artifact.id,
                bc = emp.bc + if (artifact.id == "art_treasury") 2000 else 0
            )
        }
        return state.copy(empires = updated)
    }

    // ==================== CONQUEST DOCTRINE (roadmap 1.6) ====================

    /** Conquest doctrine shifts galactic opinion: LIBERATION +5, TERROR -5 relations with everyone. */
    fun applyConquestDiplomacy(state: GameState, conquerorId: String): GameState {
        val conqueror = state.empires.firstOrNull { it.id == conquerorId } ?: return state
        val shift = if (conqueror.conquestPolicy == ConquestPolicy.TERROR) -5 else 5
        return state.copy(
            empires = state.empires.map { e ->
                if (e.id == conquerorId) e
                else e.copy(relations = e.relations + (conquerorId to ((e.relations[conquerorId] ?: 50) + shift).coerceIn(0, 100)))
            }
        )
    }

    // ==================== COMBAT PREVIEW (roadmap #21) ====================

    data class CombatPreview(
        val playerStrength: Int,
        val enemyStrength: Int,
        val verdict: String,     // FAVORABLE / CONTESTED / SUICIDE
        val ratio: Double
    )

    /** Pre-battle strength estimate: orbiting fleets + starbase on both sides. */
    fun combatPreview(state: GameState, systemId: String, attackerId: String, defenderId: String): CombatPreview {
        val sys = state.systems.firstOrNull { it.id == systemId }
        val orbital = { empireId: String ->
            state.fleets.filter { it.empireId == empireId && it.originSystemId == systemId && it.targetSystemId == null }
                .sumOf { warshipStrength(it) } +
                (sys?.starbase?.takeIf { empireId == state.empires.firstOrNull { e -> e.id == empireId }?.id && sys.planets.any { it.owner == empireId } }?.let { it.weaponPower + it.level * 20 } ?: 0)
        }
        val playerStrength = orbital(attackerId)
        val enemyStrength = orbital(defenderId) + (sys?.planets?.filter { it.owner == defenderId }
            ?.sumOf { p -> garrisonTroops(p, state.empires.firstOrNull { it.id == defenderId }) } ?: 0)
        val ratio = if (enemyStrength <= 0) 9.99 else playerStrength.toDouble() / enemyStrength
        val verdict = when {
            enemyStrength <= 0 -> "FAVORABLE"
            ratio >= 1.25 -> "FAVORABLE"
            ratio >= 0.8 -> "CONTESTED"
            else -> "SUICIDE"
        }
        return CombatPreview(playerStrength, enemyStrength, verdict, ratio)
    }

    // ==================== NOTIFICATION CENTER (roadmap #33) ====================

    data class GameNotification(
        val kind: String,     // FLEET / COLONY / BLOCKADE / MORALE / DIPLOMACY / SENATE / WAR
        val title: String,
        val detail: String,
        val tab: String,      // AppTab target
        val systemId: String? = null
    )

    /** Collects all actionable alerts for the player (roadmap #33). */
    fun collectNotifications(state: GameState): List<GameNotification> {
        val out = mutableListOf<GameNotification>()
        val pid = state.playerEmpireId
        val player = state.empires.firstOrNull { it.id == pid } ?: return out
        // Roadmap #33: gesnoozte Meldungen ausblenden; abgelaufene aufräumen.
        val activeSnoozeKeys = state.snoozedAlerts.filter { it.untilTurn > state.turn }
            .map { it.kind + "|" + it.title }.toSet()
        val snoozeTurnByKey = state.snoozedAlerts.associate { it.kind + "|" + it.title to it.untilTurn }

        // Idle warship fleets
        state.fleets.filter { it.empireId == pid && it.targetSystemId == null && warshipStrength(it) > 0 }
            .forEach { f ->
                val sys = state.systems.firstOrNull { it.id == f.originSystemId }
                out += GameNotification("FLEET", "Idle fleet at ${sys?.name ?: f.originSystemId}",
                    "${f.ships.sumOf { it.count }} ships • strength ${warshipStrength(f)}", "FLEETS", f.originSystemId)
            }
        // Empty build queues
        state.systems.flatMap { s -> s.planets.filter { it.owner == pid } }.forEach { p ->
            if (p.currentBuild == null && p.buildQueue.isEmpty()) {
                out += GameNotification("COLONY", "${p.name}: build queue empty",
                    "Production is idle - queue a building, ship or megastructure.", "COLONIES", p.systemId)
            }
            if (p.blockadedBy != null) {
                out += GameNotification("BLOCKADE", "${p.name}: ORBITAL BLOCKADE",
                    "Trade and blockaded lanes cut output by 35%. Break the siege fleet!", "STARMAP", p.systemId)
            }
            if (p.morale < 40) {
                out += GameNotification("MORALE", "${p.name}: morale critical (${p.morale})",
                    "Lower taxes, add cultural buildings or the colony may revolt.", "COLONIES", p.systemId)
            }
        }
        // Diplomacy & politics
        if (state.pendingProposal != null) {
            val from = state.empires.firstOrNull { it.id == state.pendingProposal.fromEmpireId }
            out += GameNotification("DIPLOMACY", "Diplomatic proposal from ${from?.name ?: "an empire"}",
                "${state.pendingProposal.kind.title} awaits your answer.", "DIPLOMACY")
        }
        if (state.senate.activeResolution != null) {
            out += GameNotification("SENATE", "Senate vote open: ${state.senate.activeResolution.title}",
                "Your weighted vote decides the resolution.", "DIPLOMACY")
        }
        // Wars & invasions
        state.empires.firstOrNull { other -> other.id != pid && isAtWar(player, other) }?.let {
            out += GameNotification("WAR", "At war with ${it.name}",
                "Mobilize fleets or negotiate peace.", "DIPLOMACY")
        }
        if (state.activeInvasion != null) {
            out += GameNotification("WAR", "Ground invasion in progress!",
                "Troops are fighting at the landing zone.", "STARMAP", state.activeInvasion.systemId)
        }
        if (state.crisis.isActive) {
            val crisisFleetLoc = state.fleets.firstOrNull { it.empireId == "emp_crisis" }
                ?.let { f -> state.systems.firstOrNull { it.id == (f.targetSystemId ?: f.originSystemId) }?.name }
            out += GameNotification("WAR", "CRISIS: ${state.crisis.name}",
                "Wave ${state.crisis.waveCount} - strike at ${crisisFleetLoc ?: "the outer rim"}!", "STARMAP", state.crisis.targetSystemId)
        }
        // Snooze-Filter: Meldungen mit aktiver Snooze ausblenden (abgelaufene wirken nicht mehr).
        return out.filter { n -> (n.kind + "|" + n.title) !in activeSnoozeKeys }
    }

    // ==================== RESEARCH PASSIVE BONUSES (roadmap #6: tech tree depth) ====================

    /** How many of the listed techs the empire has researched (each instance stacks). */
    private fun techCount(emp: Empire, vararg techIds: String): Int =
        techIds.count { emp.researchedTechs.contains(it) }

    // ==================== GALACTIC SENATE ====================

    /** Colonies owned by an empire (vote weight basis). */
    fun colonyCountOf(systems: List<StarSystem>, empireId: String): Int =
        systems.sumOf { s -> s.planets.count { it.owner == empireId } }

    /**
     * AI stance on a resolution: warmongers resist arms limits and peace summits,
     * everyone likes development funds. Deterministic-ish via bias + randomness.
     */
    fun aiSenateVote(effectCode: String, atWar: Boolean, isTopMilitary: Boolean): Boolean {
        val supportChance = when (effectCode) {
            "res_free_trade" -> 0.60
            "res_eco_accord" -> 0.55
            "res_open_science" -> 0.65
            "res_fleet_limit" -> when {
                isTopMilitary -> 0.10
                atWar -> 0.15
                else -> 0.50
            }
            "res_peace_summit" -> if (atWar) 0.25 else 0.70
            "res_colonial_fund" -> 0.70
            "res_mutual_defense" -> 0.50
            // Roadmap 2.3: the weak and the embattled want council protection,
            // undisputed military powers resist a shared flotilla.
            "res_defense_force" -> when {
                isTopMilitary && !atWar -> 0.15
                else -> 0.75
            }
            else -> 0.50
        }
        return engineRandom.nextFloat() < supportChance
    }

    /** Weighted vote weight: colonies, council president counts double. */
    fun senateVoteWeight(empire: Empire, systems: List<StarSystem>, presidentEmpireId: String): Int {
        val base = colonyCountOf(systems, empire.id).coerceAtLeast(1)
        return if (empire.id == presidentEmpireId) base * 2 else base
    }

    /**
     * Resolves a session the player never voted on: the AI votes decide alone.
     * Called from processNextTurn for sessions left open across the turn flip.
     */
    private fun resolveStaleSenateSession(
        senateIn: SenateState,
        empires: MutableList<Empire>,
        systems: List<StarSystem>,
        fleets: List<Fleet>,
        nextTurn: Int,
        logs: MutableList<String>,
        summary: MutableList<String>
    ): SenateState {
        val res = senateIn.activeResolution ?: return senateIn
        if (res.sessionTurn <= 0 || nextTurn <= res.sessionTurn) return senateIn

        val president = senateIn.presidentEmpireId
        val topMilitaryId = empires.maxByOrNull { empireWarshipStrength(fleets, it.id) }?.id
        var votesFor = res.votesFor
        var votesAgainst = res.votesAgainst
        empires.filter { !it.isPlayer }.forEach { ai ->
            val weight = senateVoteWeight(ai, systems, president)
            val atWar = empires.any { other -> other.id != ai.id && isAtWar(ai, other) }
            val inFavor = aiSenateVote(res.effectCode, atWar, ai.id == topMilitaryId)
            if (inFavor) votesFor += weight else votesAgainst += weight
        }
        val passed = senatePassesTier(votesFor, votesAgainst, res.tier)
        val nextLaws = if (passed) (senateIn.enactedLaws + res.effectCode).distinct() else senateIn.enactedLaws
        logs.add("Turn $nextTurn [SENATE]: ${res.title} ${if (passed) "passed" else "defeated"} $votesFor–$votesAgainst (${res.tier.label}, ≥${res.tier.thresholdPct}%).")
        summary.add("Senate: ${res.title} ${if (passed) "PASSED" else "REJECTED"} (${res.tier.label}, $votesFor–$votesAgainst).")
        // Roadmap 2.6: a passed coalition war decree instantly unites the council.
        if (passed && res.effectCode == "res_coalition_war") {
            enactCoalitionWar(empires, logs, summary, nextTurn)
        }
        return senateIn.copy(
            activeResolution = null,
            enactedLaws = nextLaws
        )
    }

    /** Instant effect of the Peace Summit: every war ends,relations warm up. */
    fun enactPeaceSummit(state: GameState): GameState {
        val updatedEmpires = state.empires.map { emp ->
            val newStatus = emp.status.mapValues { if (it.value == DiplomaticStatus.WAR) DiplomaticStatus.PEACE else it.value }
            val newRelations = emp.relations.mapValues { (it.value + 15).coerceIn(0, 100) }
            emp.copy(status = newStatus, relations = newRelations)
        }
        return state.copy(empires = updatedEmpires)
    }

    /**
     * Fog of War: every colony reveals the systems around it. A Deep Space Scanner Array
     * on any planet of the colony extends that colony's sensor range.
     */
    /** Sensor radius for a colony; deep-space scanners and late sensor techs extend it. */
    fun sensorRangeFor(home: StarSystem, owner: String, empires: List<Empire> = emptyList()): Double {
        val scanner = home.planets.any { it.owner == owner && it.buildings.contains(BuildingType.DEEP_SPACE_SCANNER) }
        val empire = empires.firstOrNull { it.id == owner }
        val techBonus = empire?.let { techCount(it, "prop_20", "prop_21", "prop_30") } ?: 0
        val base = if (scanner) GameData.SENSOR_RANGE_SCANNER else GameData.SENSOR_RANGE_COLONY
        return base + techBonus * 6.0
    }

    fun revealAroundColonies(systems: List<StarSystem>, empires: List<Empire> = emptyList()): List<StarSystem> {
        val owners = systems.flatMap { sys -> sys.planets.mapNotNull { it.owner }.map { it to sys } }
        return systems.map { sys ->
            val revealedBy = owners.filter { (owner, home) ->
                home.id != sys.id && !sys.exploredBy.contains(owner) &&
                    hypot(home.x - sys.x, home.y - sys.y) <= sensorRangeFor(home, owner, empires)
            }.map { it.first }.distinct()
            if (revealedBy.isEmpty()) sys else sys.copy(exploredBy = sys.exploredBy + revealedBy)
        }
    }

    /** Alloys a queued hull costs when it leaves the yard; custom designs pay their effective (tier-upgraded) hull's price. */
    internal fun alloyCostOf(item: BuildQueueItem, empire: Empire): Int {
        val design = item.designId?.let { id -> empire.customDesigns.firstOrNull { it.id == id } }
        if (design != null) {
            // Roadmap 1.8: a Heavy/Nova hull frame costs its upgrade tier's alloy price.
            return GameData.effectiveHull(design.hull, design.hullTier, empire.researchedTechs.toSet()).alloyCost
        }
        val hull = GameData.hullForShip(item.itemId)?.id
        return hull?.let { GameData.SHIP_HULLS[it]?.alloyCost } ?: 0
    }

    /**
     * A finished tech joins the researched list; in MoO2 mode its exclusive siblings are locked away
     * unless the empire's biologies are creative. Returns the new researched and locked lists.
     */
    private fun withCompletedTech(
        researched: List<String>,
        locked: List<String>,
        tech: TechItem,
        creative: Boolean,
        exclusiveMode: Boolean
    ): Pair<List<String>, List<String>> {
        var nextLocked = locked
        if (exclusiveMode && !creative && tech.exclusiveGroup != null) {
            nextLocked = locked + GameData.TECHNOLOGIES
                .filter { it.exclusiveGroup == tech.exclusiveGroup && it.id != tech.id }
                .map { it.id }
                .filter { !locked.contains(it) }
        }
        return (researched + tech.id) to nextLocked
    }

    /**
     * Sets the empire's research project. Locked techs and techs with missing prerequisites are refused
     * (state unchanged). Points banked while nothing was selected flow into the new project at once,
     * completing it outright if they cover its cost.
     */
    fun selectResearch(state: GameState, techId: String): GameState {
        val emp = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return state
        val tech = GameData.TECHNOLOGIES.firstOrNull { it.id == techId } ?: return state
        if (emp.lockedTechIds.contains(tech.id) || !tech.prereqs.all { emp.researchedTechs.contains(it) }) return state

        val bank = emp.researchPoints
        var researched = emp.researchedTechs
        var locked = emp.lockedTechIds
        var currentTechId: String? = tech.id
        val progress = emp.techProgress.toMutableMap()
        val withBank = (progress[tech.id] ?: 0) + bank
        progress[tech.id] = withBank
        if (withBank >= tech.cost) {
            val done = withCompletedTech(researched, locked, tech, emp.bonuses.creativeResearch, state.settings.researchMode == ResearchMode.MOO2_EXCLUSIVE)
            researched = done.first
            locked = done.second
            currentTechId = null
        }
        val updated = emp.copy(
            currentTechId = currentTechId,
            researchedTechs = researched,
            lockedTechIds = locked,
            techProgress = progress,
            researchPoints = 0
        )
        return state.copy(empires = state.empires.map { if (it.id == emp.id) updated else it })
    }

    fun createNewGame(raceId: RaceId, settings: GameSettings): GameState {
        val humanCount = settings.humanPlayerCount.coerceIn(1, 4)
        val availableBuiltIn = GameData.RACES.keys.filter { it != RaceId.CUSTOM }

        val usedRaces = mutableSetOf<RaceId>()
        val humanEmpires = (0 until humanCount).map { hIdx ->
            val rId = if (hIdx == 0) raceId else {
                availableBuiltIn.firstOrNull { !usedRaces.contains(it) } ?: RaceId.TERRAN
            }
            if (rId != RaceId.CUSTOM) usedRaces.add(rId)

            val trait = GameData.resolveEffectiveRaceTrait(rId, if (hIdx == 0) settings.customRace else null)
            val sub = if (hIdx == 0 && rId != RaceId.CUSTOM) {
                trait.subspecies.firstOrNull { it.id == settings.subspeciesId } ?: trait.subspecies.firstOrNull()
            } else {
                trait.subspecies.firstOrNull()
            }
            val effectiveBonuses = GameData.combineBonuses(trait.bonuses, sub)
            val startBc = when (settings.difficulty) {
                Difficulty.EASY -> 1400
                Difficulty.HARD -> 750
                Difficulty.NORMAL -> 1050
            }
            val defaultGov = startingGovernment(rId, trait.category)

            Empire(
                id = if (hIdx == 0) "emp_player_1" else "emp_player_${hIdx + 1}",
                name = if (humanCount > 1 && rId != RaceId.CUSTOM) "P${hIdx + 1} ${trait.name}" else trait.name,
                race = rId,
                category = trait.category,
                subspeciesId = sub?.id,
                leader = trait.leader,
                colorHex = trait.colorHex,
                isPlayer = true,
                bc = startBc,
                alloys = 150,
                neutronium = 15,
                xenon = 15,
                antimatter = 5,
                government = defaultGov,
                availableLeaders = GameData.racialLeaderPool(rId, engineRandom),
                currentTechId = "comp_1",
                bonuses = effectiveBonuses
            )
        }

        val aiCandidateRaces = availableBuiltIn.filter { !usedRaces.contains(it) }.shuffled(engineRandom)
        val aiEmpires = (0 until min(settings.aiCount, aiCandidateRaces.size)).map { idx ->
            val rId = aiCandidateRaces[idx]
            val trait = GameData.RACES.getValue(rId)
            val sub = trait.subspecies.firstOrNull()
            Empire(
                id = "emp_ai_${idx + 1}",
                name = trait.name,
                race = rId,
                category = trait.category,
                subspeciesId = sub?.id,
                leader = trait.leader,
                colorHex = trait.colorHex,
                isPlayer = false,
                personality = AiPersonality.entries[(idx + 1) % AiPersonality.entries.size],
                // Roadmap 1.6: warmongering AI regimes rule by fear, diplomats liberate.
                conquestPolicy = if (AiPersonality.entries[(idx + 1) % AiPersonality.entries.size].warThresholdDelta >= 10) ConquestPolicy.TERROR else ConquestPolicy.LIBERATION,
                // Roadmap 5.3: races bring their lore government to the table.
                government = startingGovernment(rId, trait.category),
                bc = if (settings.difficulty == Difficulty.HARD) 1300 else 950,
                alloys = 140,
                bonuses = GameData.combineBonuses(trait.bonuses, sub)
            )
        }

        val allEmpiresRaw = humanEmpires + aiEmpires
        // Roadmap 5.4: lore-enemies open the campaign at war — "war at first contact".
        val hatredLogs = mutableListOf<String>()
        val allEmpires = applyRacialHatred(
            allEmpiresRaw.mapIndexed { idx, emp ->
                val others = allEmpiresRaw.filter { it.id != emp.id }
                emp.copy(
                    relations = others.associate { it.id to (50 - (idx * 8) + engineRandom.nextInt(-10, 11)) },
                    status = others.associate { it.id to DiplomaticStatus.PEACE }
                )
            },
            hatredLogs,
            1
        )

        val systemCount = when (settings.galaxySize) {
            GalaxySize.SMALL -> 14
            GalaxySize.MEDIUM -> 24
            GalaxySize.MASSIVE -> 34
        }

        val coords = generateGalaxyCoordinates(systemCount, settings.galaxyShape)
        val wormholePairA = if (systemCount >= 18 && settings.wormholesEnabled) 3 else -1
        val wormholePairB = if (systemCount >= 18) systemCount - 3 else -1

        val spectralPool = StarSpectralClass.entries
        val rarities = listOf("Neutronium", "Xenon", "Antimatter", null, null, null)
        // Roadmap 3.2: luxury resource pool (12 luxuries + gaps, deterministic stride).
        val luxuryPool = listOf(
            null, "lux_silks", null, "lux_spices", "lux_chrono", null, "lux_orchids", null, "lux_coral",
            "lux_psi", null, "lux_honey", "lux_wine", null, "lux_ivory", null, "lux_truffles",
            "lux_pearls", null, "lux_lace", null, null
        )

        val systems = (0 until systemCount).map { i ->
            val sysName = systemNames.getOrNull(i) ?: "Sector ${i + 1}"
            val ownerEmpire = allEmpires.getOrNull(i)
            val isHomeworld = ownerEmpire != null

            val homeBiome = if (isHomeworld) {
                val trait = GameData.resolveEffectiveRaceTrait(ownerEmpire!!.race, if (i == 0) settings.customRace else null)
                val sub = trait.subspecies.firstOrNull { it.id == ownerEmpire.subspeciesId }
                sub?.preferredBiome ?: settings.customRace?.preferredBiome ?: PlanetType.TERRAN
            } else null

            val planetsInSystem = if (isHomeworld) 1 else if (i % 3 == 0) 2 else 1
            val planets = (0 until planetsInSystem).map { pIdx ->
                val pTypes = PlanetType.entries
                val pType = if (isHomeworld && homeBiome != null) homeBiome else pTypes[(i * 3 + pIdx) % pTypes.size]
                val pops = if (isHomeworld && pIdx == 0) {
                    listOf(
                        PopUnit("pop_${i}_1", ownerEmpire!!.race, PopJob.WORKER, 88),
                        PopUnit("pop_${i}_2", ownerEmpire.race, PopJob.SCIENTIST, 90),
                        PopUnit("pop_${i}_3", ownerEmpire.race, PopJob.ADMINISTRATOR, 86)
                    )
                } else emptyList()

                val landmark = if (!isHomeworld && (i + pIdx) % 3 == 0) {
                    GameData.PLANETARY_LANDMARKS[(i + pIdx) % GameData.PLANETARY_LANDMARKS.size]
                } else null

                Planet(
                    id = "planet_${i}_${pIdx + 1}",
                    systemId = "sys_$i",
                    name = if (planetsInSystem == 1) "$sysName Prime" else "$sysName ${roman(pIdx + 1)}",
                    type = pType,
                    maxPopulation = if (isHomeworld) 16 else engineRandom.nextInt(10, 18),
                    mineralRichness = when {
                        isHomeworld || sysName == "Orion" -> MineralRichness.RICH
                        (i + pIdx) % 5 == 0 -> MineralRichness.ULTRA_RICH
                        (i + pIdx) % 4 == 0 -> MineralRichness.POOR
                        else -> MineralRichness.MODERATE
                    },
                    pops = pops,
                    owner = if (pIdx == 0) ownerEmpire?.id else null,
                    cultureScore = if (isHomeworld) 60 else 10,
                    buildings = if (isHomeworld) listOf(BuildingType.FACTORY, BuildingType.RESEARCH_LAB) else emptyList(),
                    rarityYield = if (!isHomeworld) rarities[(i + pIdx) % rarities.size] else null,
                    luxuryYield = if (!isHomeworld) luxuryPool[(i * 2 + pIdx * 3 + 5) % luxuryPool.size] else null,
                    landmark = landmark
                )
            }

            val wormholeTarget = when (i) {
                wormholePairA -> "sys_$wormholePairB"
                wormholePairB -> "sys_$wormholePairA"
                else -> null
            }

            val anomaly = if (!isHomeworld && i % (if (settings.anomalyDensity == 0) 9999 else if (settings.anomalyDensity >= 2) 2 else 3) == 1) {
                AnomalyType.entries[i % AnomalyType.entries.size]
            } else null

            val sysGuardian = when {
                !settings.guardiansEnabled -> null
                sysName == "Orion" -> PlanetGuardian("Guardian of Orion", power = 180, rewardBc = 2500)
                wormholeTarget == null && !isHomeworld && i >= systemCount / 2 && i % 7 == 3 ->
                    PlanetGuardian("Ancient War Drone", power = 90, rewardBc = 900)
                wormholeTarget == null && !isHomeworld && i >= systemCount / 2 && i % 7 == 5 ->
                    PlanetGuardian("Derelict Battlestation", power = 120, rewardBc = 1400)
                else -> null
            }

            // Roadmap 3.10: neutral rogue trader posts — stride placement, resource & name cycle deterministically.
            // No post on homeworlds and none in guardian-held systems (the monster deters merchants).
            val traderPost = if (!isHomeworld && sysGuardian == null && i % 6 == 4) {
                val traderPostIdx = i / 6
                val res = listOf("alloys", "neutronium", "xenon", "antimatter")[traderPostIdx % 4]
                val (nEn, nDe) = GameData.ROGUE_TRADER_POSTS[traderPostIdx % GameData.ROGUE_TRADER_POSTS.size]
                RogueTraderPost(name = nEn, resource = res, nameDe = nDe)
            } else null

            StarSystem(
                id = "sys_$i",
                name = sysName,
                x = coords[i].first,
                y = coords[i].second,
                planets = planets,
                isOrion = sysName == "Orion",
                nebula = i % 5 == 0,
                spectralClass = if (wormholeTarget != null) StarSpectralClass.PULSAR else realStarClasses[sysName] ?: spectralPool[i % spectralPool.size],
                anomaly = anomaly,
                exploredBy = if (isHomeworld) listOf(ownerEmpire!!.id) else emptyList(),
                wormholeTargetId = wormholeTarget,
                hasAsteroidBelt = !isHomeworld && i % 4 == 2,
                culturalInfluence = if (isHomeworld) mapOf(ownerEmpire!!.id to 100) else emptyMap(),
                guardian = sysGuardian,
                traderPost = traderPost
            )
        }

        val initialFleets = allEmpires.mapIndexed { idx, emp ->
            val homeSys = systems[idx]
            Fleet(
                id = "fleet_${emp.id}_1",
                empireId = emp.id,
                x = homeSys.x,
                y = homeSys.y,
                originSystemId = homeSys.id,
                targetSystemId = null,
                progress = 100,
                totalTurns = 1,
                currentTurn = 1,
                ships = listOf(
                    FleetShip("destroyer", 3),
                    FleetShip("science_vessel", 1),
                    FleetShip("colony_ship", 1)
                )
            )
        }

        val firstHuman = allEmpires.first { it.isPlayer }
        return GameState(
            status = GameStateStatus.PLAYING,
            turn = 1,
            playerEmpireId = firstHuman.id,
            activeHumanIndex = 0,
            awaitingHotseatHandoff = false,
            empires = allEmpires,
            systems = revealAroundColonies(systems, allEmpires),
            fleets = initialFleets,
            settings = settings,
            lastTurnSummary = listOf("Campaign initialized across ${systems.size} charted star systems (${settings.researchMode.displayName}).") + hatredLogs
        )
    }

    /** Solar neighborhood catalog (same order as [systemNames]): RA in degrees,
     *  approximate distance in light years. Drives the NEIGHBORHOOD galaxy layout. */
    private val neighborhoodStarData = listOf(
        0f to 0f,         // Sol
        279.4f to 25f,    // Vega
        297.7f to 16.7f,  // Altair
        101.3f to 8.6f,   // Sirius
        78.6f to 860f,    // Rigel
        83.6f to 1300f,   // Orion (Trapezium)
        220.0f to 4.4f,   // Alpha Centauri
        310.3f to 2600f,  // Deneb
        247.3f to 550f,   // Antares
        79.2f to 43f,     // Capella
        37.9f to 433f,    // Polaris
        95.9f to 310f,    // Canopus
        214.2f to 36.7f,  // Arcturus
        201.3f to 250f,   // Spica
        88.8f to 640f,    // Betelgeuse
        68.9f to 65f,     // Aldebaran
        114.8f to 11.5f,  // Procyon
        344.4f to 25f,    // Fomalhaut
        152.1f to 79f,    // Regulus
        113.6f to 51f,    // Castor
        116.3f to 34f,    // Pollux
        81.3f to 250f,    // Bellatrix
        85.2f to 1200f,   // Alnitak
        86.9f to 650f,    // Saiph
        51.1f to 510f,    // Mirfak
        24.4f to 139f,    // Achernar
        10.9f to 96f,     // Diphda
        31.6f to 66f,     // Hamal
        262.7f to 380f,   // Rastaban
        269.2f to 154f,   // Eltanin
        305.6f to 1800f,  // Sadr
        2.1f to 97f,      // Alpheratz
        283.8f to 228f,   // Nunki
        263.4f to 570f,   // Shaula
        265.5f to 480f,   // Girtab
        326.0f to 690f    // Enif
    )

    /** Roadmap 5.3: race-locked start government, category fallback otherwise. */
    private fun startingGovernment(race: RaceId, category: RaceCategory): GovernmentType =
        GameData.RACIAL_GOVERNMENTS[race] ?: when (category) {
            RaceCategory.MECHANICAL -> GovernmentType.TECHNOCRACY
            RaceCategory.SEMI_MECHANICAL -> GovernmentType.OLIGARCHY
            RaceCategory.BIOLOGICAL -> GovernmentType.DEMOCRACY
        }

    private fun generateGalaxyCoordinates(count: Int, shape: GalaxyShape): List<Pair<Float, Float>> {
        if (shape == GalaxyShape.NEIGHBORHOOD) return neighborhoodLayout(count)
        val placed = mutableListOf<Pair<Float, Float>>()
        for (i in 0 until count) {
            var bestX = 0.5f
            var bestY = 0.5f
            for (attempt in 0 until 70) {
                val (cx, cy) = when (shape) {
                    GalaxyShape.SPIRAL -> {
                        val arm = i % 3
                        val t = (i.toFloat() / count.coerceAtLeast(1)) * 2.5f + engineRandom.nextFloat() * 0.4f
                        val angle = arm * (2f * PI.toFloat() / 3f) + t * 1.4f
                        val radius = 0.08f + (t / 3.1f) * 0.36f
                        val x = (0.5f + cos(angle) * radius + (engineRandom.nextFloat() - 0.5f) * 0.06f).coerceIn(0.08f, 0.92f)
                        val y = (0.5f + sin(angle) * radius + (engineRandom.nextFloat() - 0.5f) * 0.06f).coerceIn(0.08f, 0.92f)
                        x to y
                    }
                    GalaxyShape.RING -> {
                        val angle = (i.toFloat() / count.coerceAtLeast(1)) * 2f * PI.toFloat() + engineRandom.nextFloat() * 0.25f
                        val radius = 0.27f + engineRandom.nextFloat() * 0.14f
                        val x = (0.5f + cos(angle) * radius).coerceIn(0.08f, 0.92f)
                        val y = (0.5f + sin(angle) * radius).coerceIn(0.08f, 0.92f)
                        x to y
                    }
                    GalaxyShape.CLUSTER -> {
                        val clusters = listOf(0.24f to 0.28f, 0.76f to 0.26f, 0.25f to 0.74f, 0.75f to 0.74f, 0.5f to 0.5f)
                        val center = clusters[i % clusters.size]
                        val x = (center.first + (engineRandom.nextFloat() - 0.5f) * 0.24f).coerceIn(0.08f, 0.92f)
                        val y = (center.second + (engineRandom.nextFloat() - 0.5f) * 0.24f).coerceIn(0.08f, 0.92f)
                        x to y
                    }
                    GalaxyShape.ELLIPTICAL -> {
                        val angle = engineRandom.nextFloat() * 2f * PI.toFloat()
                        val rx = 0.08f + engineRandom.nextFloat() * 0.34f
                        val ry = 0.06f + engineRandom.nextFloat() * 0.26f
                        val x = (0.5f + cos(angle) * rx).coerceIn(0.08f, 0.92f)
                        val y = (0.5f + sin(angle) * ry).coerceIn(0.08f, 0.92f)
                        x to y
                    }
                    // Handled by the early return above; branch kept for exhaustiveness.
                    GalaxyShape.NEIGHBORHOOD -> 0.5f to 0.5f
                }
                if (placed.all { (px, py) -> hypot(cx - px, cy - py) >= 0.095f }) {
                    bestX = cx
                    bestY = cy
                    break
                }
                if (attempt == 69) {
                    bestX = cx
                    bestY = cy
                }
            }
            placed.add(bestX to bestY)
        }
        return placed
    }

    /** Real solar-neighborhood layout: RA as angle, log-scaled distance from Sol,
     *  plus a deterministic repulsion pass so projected neighbors (Sirius/Procyon)
     *  keep map separation. Fixed data — fully deterministic, no RNG. */
    private fun neighborhoodLayout(count: Int): List<Pair<Float, Float>> {
        val maxLog = log10(2601.0)
        val pts = (0 until count).map { i ->
            val (ra, dist) = neighborhoodStarData[i % neighborhoodStarData.size]
            val radius = if (dist <= 0f) 0f else (log10(1.0 + dist) / maxLog).toFloat() * 0.42f
            val ang = (ra * PI / 180.0).toFloat()
            (0.5f + cos(ang) * radius) to (0.5f + sin(ang) * radius)
        }.toMutableList()
        val minSep = 0.075f
        repeat(24) {
            for (a in pts.indices) for (b in a + 1 until pts.size) {
                val dx = pts[b].first - pts[a].first
                val dy = pts[b].second - pts[a].second
                val d = hypot(dx, dy)
                if (d in 1e-4f..(minSep - 1e-4f)) {
                    val push = (minSep - d) / 2f
                    val ux = dx / d
                    val uy = dy / d
                    pts[a] = (pts[a].first - ux * push) to (pts[a].second - uy * push)
                    pts[b] = (pts[b].first + ux * push) to (pts[b].second + uy * push)
                } else if (d <= 1e-4f) {
                    pts[b] = (pts[b].first + minSep / 2f) to pts[b].second
                }
            }
            for (i in pts.indices) {
                pts[i] = pts[i].first.coerceIn(0.08f, 0.92f) to pts[i].second.coerceIn(0.08f, 0.92f)
            }
        }
        return pts
    }

    private fun roman(n: Int): String = when (n) {
        1 -> "I"
        2 -> "II"
        3 -> "III"
        else -> "$n"
    }

    fun processNextTurn(state: GameState): TurnResult {
        val humanEmpires = state.empires.filter { it.isPlayer }
        val nextHumanIdx = state.activeHumanIndex + 1

        if (humanEmpires.size > 1 && nextHumanIdx < humanEmpires.size) {
            val nextHuman = humanEmpires[nextHumanIdx]
            val handoffState = state.copy(
                activeHumanIndex = nextHumanIdx,
                playerEmpireId = nextHuman.id,
                awaitingHotseatHandoff = true
            )
            return TurnResult(handoffState, listOf("Hotseat handoff to ${nextHuman.name}."))
        }

        val summary = mutableListOf<String>()
        val logs = mutableListOf<String>()
        val nextTurn = state.turn + 1

        val empires = state.empires.toMutableList()
        var systems = state.systems.toMutableList()
        var fleets = state.fleets.toMutableList()
        var senate = state.senate
        var market = state.market
        var storyArc = state.storyArc
        var antares = state.antares
        var pendingTalent = state.pendingTalent
        var pendingTutorial = state.tutorialStep
        var crisis = state.crisis

        val freeTradeActive = senate.enactedLaws.contains("res_free_trade")
        val ecoAccordActive = senate.enactedLaws.contains("res_eco_accord")
        val openScienceActive = senate.enactedLaws.contains("res_open_science")
        val armsLimitActive = senate.enactedLaws.contains("res_fleet_limit")

        // Imperial build queue (roadmap #31): declared outside the per-empire loop.
        var empireQueue = state.empireBuildQueue.toMutableList()
        // Roadmap 2.3: GDF levies collected this turn (human share + AI share).
        var gdfLevyCollected = 0
                for (hEmp in humanEmpires) {
            var emp = empires.first { it.id == hEmp.id }
            var totalBcDelta = 0
            var totalAlloysGain = 0
            var totalNeutroniumGain = 0
            var totalXenonGain = 0
            var totalAntimatterGain = 0
            var totalEpGain = 4
            var totalRpGain = 20
            var alloysSpent = 0
            // Roadmap 1.4: strategic resources (neutronium/xenon/antimatter) spent on gated ship components.
            val resourceSpent = mutableMapOf<String, Int>()
            // Research points earned while no project was selected wait here until one is.
            var bankedRp = emp.researchPoints
            val stalledShips = mutableListOf<String>()

            // Government & Policy modifiers
            val govRes = when (emp.government) {
                GovernmentType.DEMOCRACY -> 0.20
                GovernmentType.TECHNOCRACY -> 0.25
                else -> 0.0
            }
            val govProd = if (emp.government == GovernmentType.OLIGARCHY) 0.10 else 0.0
            val govTrade = when (emp.government) {
                GovernmentType.DEMOCRACY -> 0.15
                GovernmentType.OLIGARCHY -> 0.20
                else -> 0.0
            }
            val govUpkeep = if (emp.government == GovernmentType.AUTOCRACY) -0.15 else 0.0
            val govMorale = if (emp.government == GovernmentType.DEMOCRACY || emp.government == GovernmentType.HIVE_MIND) 10 else 0

            val polTrade = if (emp.activePolicies.contains(PolicyEdict.FREE_MARKET)) 0.25 else 0.0
            val polProd = if (emp.activePolicies.contains(PolicyEdict.WAR_ECONOMY)) 0.25 else 0.0
            val polRes = if (emp.activePolicies.contains(PolicyEdict.SCIENCE_GRANTS)) 0.25 else 0.0
            val polEco = if (emp.activePolicies.contains(PolicyEdict.ECO_SUBSIDIES)) 0.40 else 0.0
            val polShadow = if (emp.activePolicies.contains(PolicyEdict.SHADOW_DECREE)) 0.35 else 0.0
            val polMorale = if (emp.activePolicies.contains(PolicyEdict.WAR_ECONOMY)) -10 else 0
            val policyUpkeep = emp.activePolicies.sumOf { it.upkeepBc }
            totalBcDelta -= policyUpkeep

            // Lead Scientists bonus (roadmap 3.9: Prototype Lab Coat adds +10% research)
            val leadSciBonus = emp.leaders.filter { it.role == LeaderRole.SCIENTIST }.sumOf { it.bonusVal * (1.0 + (it.level - 1) * 0.25) + (if (it.equippedItem == LeaderItem.LAB_COAT) 0.10 else 0.0) }

            // Mining Stations & Completed Megastructures bonus
            systems.forEach { sys ->
                if (sys.miningStationOwner == emp.id) {
                    totalAlloysGain += 10
                    totalBcDelta += 12
                }
                val ms = sys.megastructure
                if (ms != null && ms.isComplete && sys.planets.any { it.owner == emp.id }) {
                    // Era stages (roadmap #20): each stage multiplies the output.
                    val stageMult = ms.stage
                    when (ms.id) {
                        MegastructureType.DYSON_SPHERE -> {
                            totalBcDelta += 150 * stageMult
                            totalAlloysGain += 30 * stageMult
                        }
                        MegastructureType.SCIENCE_NEXUS -> totalRpGain += 90 * stageMult
                        MegastructureType.TITAN_SHIPYARD -> totalAlloysGain += 45 * stageMult
                        MegastructureType.RING_WORLD -> totalBcDelta += 40 * stageMult
                        else -> {}
                    }
                }
            }

            // Colonies
            val enslavementActive = emp.activePolicies.contains(PolicyEdict.ENSLAVEMENT)
            // Roadmap 3.2: luxury resource yields — owning a colony grants the passive.
            val ownedLuxuries = systems.flatMap { it.planets }
                .filter { it.owner == emp.id && it.luxuryYield != null }
                .mapNotNull { p -> GameData.LUXURY_RESOURCES.firstOrNull { it.id == p.luxuryYield } }
            val luxMorale = ownedLuxuries.sumOf { it.morale }
            val luxResearch = ownedLuxuries.sumOf { it.research }
            val luxTrade = ownedLuxuries.sumOf { it.trade }
            val luxGrowth = ownedLuxuries.sumOf { it.growth }.toFloat()
            val luxEspionage = ownedLuxuries.sumOf { it.espionage }
            // Roadmap 1.6: terror occupation doctrine (stacks with ENSLAVEMENT effects).
            val terrorOccupation = emp.conquestPolicy == ConquestPolicy.TERROR
            val liberationDoctrine = emp.conquestPolicy == ConquestPolicy.LIBERATION
            var unrestProdMult = 1.0
            var colonyCount = 0
            systems = systems.map { sys ->
                var changed = false
                var nextMega = sys.megastructure
                val hostileBlockader = fleets.firstOrNull { f ->
                    f.originSystemId == sys.id && f.targetSystemId == null && f.empireId != emp.id &&
                        emp.status[f.empireId] == DiplomaticStatus.WAR
                }?.empireId

                val updatedPlanets = sys.planets.map { planet ->
                    if (planet.owner != emp.id) return@map planet
                    changed = true
                    colonyCount++

                    val governor = emp.leaders.firstOrNull { it.role == LeaderRole.GOVERNOR && it.assignedTargetId == planet.id }
                    // Roadmap 3.9: Governor's Seal adds a flat +10% colony production.
                    val govBonus = (governor?.bonusVal ?: 0.0) * (1.0 + ((governor?.level ?: 1) - 1) * 0.2) + (if (governor?.equippedItem == LeaderItem.GOVERNORS_SEAL) 0.10 else 0.0)
                    val landmarkBonus = if (planet.landmark != null) 0.15 else 0.0
                    val blockadeMult = if (hostileBlockader != null && emp.race != RaceId.TACHYON_CORSAIRS) 0.55 else 1.0

                    val popCount = planet.pops.size
                    val buildingProd = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.production ?: 0 }
                    val buildingRes = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.research ?: 0 }
                    val buildingFood = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.food ?: 0 }
                    val buildingTrade = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.trade ?: 0 }
                    val buildingAlloys = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.alloys ?: 0 }
                    val buildingCleanup = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.cleanup ?: 0 }
                    val buildingEp = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.espionage ?: 0 }
                    var buildingCulture = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.culture ?: 0 }
                    // ARCHIVIST doctrine (roadmap #3): galactic culture +25%.
                    if (emp.race == RaceId.ARCHIVIST_ZERO) buildingCulture = (buildingCulture * 1.25).roundToInt()
                    val buildingUpkeep = planet.buildings.sumOf { GameData.BUILDINGS[it]?.maintenance ?: 0 }

                    val richnessMult = when (planet.mineralRichness) {
                        MineralRichness.POOR -> 0.75
                        MineralRichness.MODERATE -> 1.0
                        MineralRichness.RICH -> 1.3
                        MineralRichness.ULTRA_RICH -> 1.65
                    }

                    val tradeMult = (1.0 + emp.bonuses.trade + govTrade + polTrade + (if (freeTradeActive) 0.15 else 0.0)) * blockadeMult
                    // Unrest shrinks output: morale 100 keeps it whole, morale 25 costs about a third.
                    // Asymmetric doctrines (roadmap #3): machines ignore morale, Silicoids ignore pollution.
                    val moraleFactor = if (emp.category == RaceCategory.MECHANICAL) 1.0 else 0.7 + 0.3 * (planet.morale / 100.0)
                    val taxGain = (((popCount * (emp.taxRate / 4.0)) + buildingTrade * tradeMult) * moraleFactor).roundToInt()
                    val upkeepCost = (buildingUpkeep * (1.0 + emp.bonuses.upkeepMod + govUpkeep) * (if (emp.race == RaceId.MYKORRHIZA) 0.90 else 1.0)).roundToInt().coerceAtLeast(0)
                    totalBcDelta += (taxGain - upkeepCost)

                    totalAlloysGain += buildingAlloys + (if (planet.mineralRichness == MineralRichness.ULTRA_RICH) 6 else 3)
                    // FERRUM doctrine (roadmap #3): nanites strip asteroid belts for alloys.
                    if (emp.race == RaceId.FERRUM_SWARM && sys.hasAsteroidBelt) totalAlloysGain += 5
                    // IGNIS doctrine (roadmap #3): volcanic foundries add +1 alloy per colony.
                    if (emp.race == RaceId.IGNIS) totalAlloysGain += 1
                    // SILICOID doctrine (roadmap #3): lithovore converts minerals at +25%.
                    if (emp.race == RaceId.SILICOID) totalAlloysGain = (totalAlloysGain * 1.25).roundToInt()
                    // HELIOS doctrine (roadmap #3): photovoltaic skin adds +1 BC per colony.
                    if (emp.race == RaceId.HELIOS_AUTOMATA) totalBcDelta += colonyCount
                    when (planet.rarityYield) {
                        "Neutronium" -> totalNeutroniumGain += 2 + (if (planet.mineralRichness == MineralRichness.ULTRA_RICH) 1 else 0)
                        "Xenon" -> totalXenonGain += 2 + (if (planet.mineralRichness == MineralRichness.ULTRA_RICH) 1 else 0)
                        "Antimatter" -> totalAntimatterGain += 1 + (if (planet.mineralRichness == MineralRichness.ULTRA_RICH) 1 else 0)
                    }
                    totalEpGain += buildingEp
                    totalRpGain += ((buildingRes + (planet.pops.count { it.job == PopJob.SCIENTIST } * 10) + (planet.researchAlloc / 2)) * (1.0 + landmarkBonus) * (if (planet.specialization == PlanetSpecialization.RESEARCH) 1.25 else 1.0)).roundToInt()

                    val rawPollution = if (emp.race == RaceId.SILICOID) 0 else ((popCount * 2 + buildingProd / 2) * (if (ecoAccordActive) 0.65 else 1.0) * (1.0 - polEco)).roundToInt()
                    val nextPollution = if (emp.category == RaceCategory.MECHANICAL || emp.race == RaceId.SILICOID) {
                        0
                    } else {
                        (planet.pollution + max(0, (rawPollution * (if (emp.researchedTechs.contains("planet_9")) 0.8 else 1.0)).roundToInt() - 8 - buildingCleanup)).coerceIn(0, 100)
                    }
                    val bioAscend = if (emp.researchedTechs.contains("planet_4")) 15 else 0
                    val targetMorale = (100 - emp.taxRate / 2 - nextPollution / 3 + buildingCulture / 3 + govMorale + polMorale + bioAscend + luxMorale).coerceIn(25, 100)
                    var nextMorale = targetMorale

                    val growthChance = when (emp.category) {
                        RaceCategory.BIOLOGICAL -> (0.14f + (planet.foodAlloc + buildingFood) / 220f + emp.bonuses.growth.toFloat() + luxGrowth + foodConvoyBonus(planet, systems, emp.id) + (if (polEco > 0) 0.12f else 0f) - nextPollution / 300f)
                        RaceCategory.MECHANICAL -> (0.16f + (planet.prodAlloc + buildingProd) / 240f + emp.bonuses.growth.toFloat() + luxGrowth + foodConvoyBonus(planet, systems, emp.id))
                        RaceCategory.SEMI_MECHANICAL -> (0.15f + (planet.foodAlloc + planet.prodAlloc) / 420f + emp.bonuses.growth.toFloat() - nextPollution / 400f)
                    } .let {
                        (it + techCount(emp, "planet_5", "planet_6") * 0.05f +
                            (if (hasArtifact(emp, "art_seed")) 0.05f else 0f) +
                            (if (emp.race == RaceId.KLACKON) 0.08f else 0f) +
                            (if (emp.race == RaceId.SYNAPSE_HIVE) 0.05f else 0f) +
                            (if (emp.race == RaceId.XENO_GRAFT && (planet.type == PlanetType.VOLCANIC || planet.type == PlanetType.BARREN)) 0.10f else 0f)
                        ).coerceIn(0.05f, 0.78f)
                    }

                    var newPops = if (popCount < planet.maxPopulation && engineRandom.nextFloat() < growthChance) {
                        planet.pops + PopUnit(
                            id = "pop_${nextEngineId()}_${planet.id}",
                            species = emp.race,
                            job = PopJob.entries[popCount % PopJob.entries.size],
                            happiness = targetMorale
                        )
                    } else planet.pops

                    // Internal migration (roadmap #9): overcrowded, unhappy colonists
                    // relocate to roomier, stable colonies of the same empire.
                    if (popCount >= planet.maxPopulation && planet.morale < 60 && engineRandom.nextFloat() < 0.30f) {
                        val destination = systems.firstOrNull { cand ->
                            cand.id != sys.id && cand.planets.any { dp ->
                                dp.owner == emp.id && dp.morale >= 60 && dp.pops.size < dp.maxPopulation
                            }
                        }
                        if (destination != null) {
                            newPops = newPops.dropLast(1)
                            systems = systems.map { s ->
                                if (s.id != destination.id) s else s.copy(
                                    planets = s.planets.map { dp ->
                                        if (dp.owner == emp.id && dp.morale >= 60 && dp.pops.size < dp.maxPopulation) {
                                            dp.copy(pops = dp.pops + PopUnit("pop_${nextEngineId()}_${dp.id}", emp.race, PopJob.WORKER, dp.morale))
                                        } else dp
                                    }
                                )
                            }.toMutableList()
                            logs.add("Turn $nextTurn: Migrants left overcrowded ${planet.name} for ${destination.planets.firstOrNull { it.owner == emp.id && it.morale >= 60 && it.pops.size < it.maxPopulation }?.name ?: "a colony"}.")
                        }
                    }

                    // Occupation unrest (roadmap #17): conquered populations simmer.
                    // Roadmap 1.6: LIBERATION doctrine assimilates occupied colonies — no unrest at all.
                    if (planet.occupied && !liberationDoctrine) {
                        var unrestMorale = targetMorale - (if (enslavementActive || terrorOccupation) 12 else 0)
                        if (enslavementActive || terrorOccupation) unrestProdMult += 0.20
                        if (engineRandom.nextFloat() < 0.20f) {
                            unrestMorale -= 8
                            logs.add("Turn $nextTurn: Unrest on occupied ${planet.name} (-8 morale).")
                        }
                        if (unrestMorale < 25 && engineRandom.nextFloat() < 0.25f) {
                            // Revolt: garrison crackdown or successful uprising
                            if (planet.buildings.contains(BuildingType.MILITARY_ACADEMY) || planet.pops.count { it.job == PopJob.SOLDIER } >= 2) {
                                unrestMorale = 30
                                logs.add("Turn $nextTurn: Revolt crushed by the garrison on ${planet.name}.")
                            } else {
                                newPops = newPops.dropLast(max(0, newPops.size / 3))
                                unrestMorale = 35
                                summary.add("REVOLT on occupied ${planet.name}: a third of the population perished!")
                                logs.add("Turn $nextTurn [REVOLT]: Uprising on occupied ${planet.name}! Population decimated.")
                            }
                        }
                        nextMorale = unrestMorale.coerceIn(10, 100)
                    }

                    // Assimilation (roadmap #9): stable occupation converts foreign pops.
                    // Roadmap 1.6: LIBERATION converts twice as fast, TERROR occupation rarely.
                    if (planet.occupied && nextMorale >= 50 && newPops.any { it.species != emp.race }) {
                        val convertChance = if (liberationDoctrine) 0.30f else 0.15f
                        if (engineRandom.nextFloat() < convertChance) {
                            var converted = false
                            newPops = newPops.map { p ->
                                if (!converted && p.species != emp.race) { converted = true; p.copy(species = emp.race) } else p
                            }
                            logs.add("Turn $nextTurn: Assimilation on ${planet.name} - a native population embraced ${emp.race.name}.")
                        }
                    }

                    // M2 Governor-KI: distribute pops per directive (55/30/15).
                    if (planet.autoGovernor && newPops.isNotEmpty()) {
                        val targetWorkers = (newPops.size * 0.55).roundToInt()
                        val targetScientists = (newPops.size * 0.30).roundToInt()
                        newPops = newPops.mapIndexed { pi, pop ->
                            val targetJob = when {
                                pi < targetWorkers -> PopJob.WORKER
                                pi < targetWorkers + targetScientists -> PopJob.SCIENTIST
                                else -> PopJob.ADMINISTRATOR
                            }
                            if (pop.job != targetJob) pop.copy(job = targetJob) else pop
                        }
                    }

                    var curBuild = planet.currentBuild
                    var nextQueue = planet.buildQueue
                    // Cross-planet queue: idle colony pulls the first queued item.
                    if (curBuild == null && nextQueue.isEmpty() && empireQueue.isNotEmpty()) {
                        curBuild = empireQueue.removeAt(0).copy(progress = 0)
                        logs.add("Turn $nextTurn: Imperial queue assigned ${curBuild.itemId} to ${planet.name}.")
                    }
                    var updatedBuildings = planet.buildings
                    var updatedType = planet.type
                    var updatedMaxPop = planet.maxPopulation +
                        // SYLVARI doctrine (roadmap #3): lush worlds grow beyond normal limits.
                        (if (emp.race == RaceId.SYLVARI && (planet.type == PlanetType.TERRAN || planet.type == PlanetType.GAIA)) 2 else 0)

                    if (curBuild != null) {
                        val prodRaw = max(6, ((popCount * 6 + buildingProd + (planet.prodAlloc / 3)) * richnessMult * (1.0 + emp.bonuses.production + govProd + polProd + govBonus + landmarkBonus) * blockadeMult * moraleFactor * (if (planet.specialization == PlanetSpecialization.FACTORY) 1.25 else 1.0) * (if (senate.enactedLaws.contains("res_trade_league")) 1.10 else 1.0) * (1.0 + techCount(emp, "const_4", "const_5", "const_11") * 0.10 + (if (hasArtifact(emp, "art_factory")) 0.10 else 0.0) + (if (planet.occupied && (enslavementActive || terrorOccupation)) 0.20 else 0.0) + (if (emp.race == RaceId.NEXIS_CYBORG) 0.10 else 0.0)) * unrestProdMult).roundToInt())
                        val nextProg = curBuild.progress + prodRaw
                        if (nextProg >= curBuild.cost) {
                            var completed = true
                            when (curBuild.type) {
                                BuildItemType.BUILDING -> {
                                    val bType = BuildingType.valueOf(curBuild.itemId)
                                    updatedBuildings = (updatedBuildings + bType).distinct()
                                    val bName = GameData.BUILDINGS[bType]?.name ?: bType.name
                                    logs.add("Turn $nextTurn: Completed $bName on ${planet.name}.")
                                    summary.add("${planet.name}: Built $bName")
                                }
                                BuildItemType.SHIP -> {
                                    // Hulls are paid in alloys when they leave the yard; an unpaid hull waits fully assembled.
                                    val design = curBuild.designId?.let { id -> emp.customDesigns.firstOrNull { it.id == id } }
                                    val alloyCost = alloyCostOf(curBuild, emp)
                                    val shipName = design?.name ?: GameData.shipDisplayName(curBuild.itemId)
                                    // Roadmap 1.4: gated components consume strategic resources on commissioning.
                                    val neededResources = mutableMapOf<String, Int>()
                                    design?.components?.forEach { cid ->
                                        GameData.SHIP_COMPONENTS.firstOrNull { it.id == cid }?.let { comp ->
                                            comp.requiredResource?.let { neededResources.merge(it, comp.resourceCost, Int::plus) }
                                        }
                                    }
                                    val missing = mutableListOf<String>()
                                    if (emp.alloys + totalAlloysGain - alloysSpent < alloyCost) {
                                        missing.add("$alloyCost Alloys (${emp.alloys + totalAlloysGain - alloysSpent} available)")
                                    }
                                    neededResources.forEach { (res, need) ->
                                        val stock = (when (res.lowercase()) {
                                            "neutronium" -> emp.neutronium + totalNeutroniumGain
                                            "xenon" -> emp.xenon + totalXenonGain
                                            "antimatter" -> emp.antimatter + totalAntimatterGain
                                            else -> 0
                                        }) - (resourceSpent[res] ?: 0)
                                        if (stock < need) missing.add("$need ${res.replaceFirstChar { it.uppercase() }} ($stock available)")
                                    }
                                    if (missing.isEmpty()) {
                                        alloysSpent += alloyCost
                                        neededResources.forEach { (res, need) -> resourceSpent.merge(res, need, Int::plus) }
                                        val shipKey = curBuild.designId ?: curBuild.itemId
                                        fleets = addShipToSystemFleet(fleets, emp.id, sys, shipKey)
                                        logs.add("Turn $nextTurn: Commissioned $shipName at ${planet.name}.")
                                        val resourceNote = neededResources.entries.joinToString("") { " -${it.value} ${it.key.replaceFirstChar { c -> c.uppercase() }}" }
                                        summary.add("${planet.name}: Commissioned $shipName (-$alloyCost Alloys$resourceNote)")
                                    } else {
                                        completed = false
                                        curBuild = curBuild.copy(progress = curBuild.cost)
                                        stalledShips.add("${planet.name}: $shipName waits for ${missing.joinToString(" & ")}")
                                    }
                                }
                                BuildItemType.TERRAFORM -> {
                                    updatedType = when (planet.type) {
                                        PlanetType.BARREN, PlanetType.VOLCANIC, PlanetType.ARID, PlanetType.TUNDRA -> PlanetType.TERRAN
                                        PlanetType.TERRAN, PlanetType.OCEAN -> PlanetType.GAIA
                                        PlanetType.GAIA -> PlanetType.GAIA
                                    }
                                    updatedMaxPop = min(22, updatedMaxPop + 3)
                                    logs.add("Turn $nextTurn: Terraformed ${planet.name} to ${updatedType.name}!")
                                    summary.add("${planet.name}: Terraformed to ${updatedType.name}")
                                }
                                BuildItemType.MEGASTRUCTURE -> {
                                    val mType = MegastructureType.valueOf(curBuild.itemId)
                                    // Era upgrade (roadmap #20): if the structure already exists here, this completes the next stage.
                                    val existingStage = nextMega?.takeIf { it.id == mType && it.isComplete }?.stage ?: 0
                                    val newStage = (existingStage + 1).coerceAtLeast(1)
                                    nextMega = Megastructure(mType, mType.displayName + (if (newStage > 1) " [Stage $newStage]" else ""), sys.id, mType.cost, mType.cost, true, mType.bonusDesc, stage = newStage)
                                    if (newStage > 1) {
                                        logs.add("Turn $nextTurn: ${mType.displayName} upgraded to stage $newStage!")
                                        summary.add("${mType.displayName} -> Stage $newStage")
                                    }
                                    if (mType == MegastructureType.RING_WORLD) {
                                        updatedType = PlanetType.GAIA
                                        updatedMaxPop = 30
                                    }
                                    logs.add("Turn $nextTurn: Completed Megastructure ${mType.displayName} in ${sys.name}!")
                                    summary.add("MEGASTRUCTURE: ${mType.displayName} online in ${sys.name}")
                                }
                                else -> {}
                            }
                            if (completed) {
                                curBuild = nextQueue.firstOrNull()
                                nextQueue = if (nextQueue.isNotEmpty()) nextQueue.drop(1) else emptyList()
                            }
                        } else {
                            curBuild = curBuild.copy(progress = nextProg)
                        }
                    }

                    if (curBuild == null && planet.autoGovernor) {
                        // Batch Q: focus-driven auto-build (buildings AND ships).
                        val focus = emp.buildFocus
                        val unbuiltBuildings = BuildingType.entries.mapNotNull { GameData.BUILDINGS[it] }
                            .filter { b ->
                                !updatedBuildings.contains(b.id) &&
                                    (b.requiredTechId == null || emp.researchedTechs.contains(b.requiredTechId)) &&
                                    GameData.canEmpireBuild(emp, b)
                            }
                            .sortedBy { it.cost }
                        val hasColonyShip = fleets.any { f ->
                            f.empireId == emp.id && f.originSystemId == sys.id && f.targetSystemId == null &&
                                f.ships.any { it.designId == "colony_ship" }
                        }
                        val colonyQueued = nextQueue.any { it.itemId == "colony_ship" }
                        val atWar = empires.any { other -> other.id != emp.id && isAtWar(emp, other) }
                        val warCost = GameData.SHIP_HULLS.getValue(HullSize.DESTROYER).cost
                        val nextAuto: BuildQueueItem? = when (focus) {
                            BuildFocus.INFRASTRUCTURE ->
                                unbuiltBuildings.firstOrNull()?.let {
                                    BuildQueueItem(BuildItemType.BUILDING, it.id.name, 0, it.cost)
                                } ?: BuildQueueItem(BuildItemType.SHIP, "destroyer", 0, warCost)
                            BuildFocus.MILITARY ->
                                BuildQueueItem(BuildItemType.SHIP, "destroyer", 0, warCost)
                            BuildFocus.COLONIZATION ->
                                if (!hasColonyShip && !colonyQueued) {
                                    BuildQueueItem(BuildItemType.SHIP, "colony_ship", 0, GameData.SHIP_HULLS.getValue(HullSize.SCOUT).cost)
                                } else unbuiltBuildings.firstOrNull()?.let {
                                    BuildQueueItem(BuildItemType.BUILDING, it.id.name, 0, it.cost)
                                }
                            BuildFocus.BALANCED ->
                                if (nextTurn % 2 == 0 && unbuiltBuildings.isNotEmpty()) {
                                    unbuiltBuildings.first().let { BuildQueueItem(BuildItemType.BUILDING, it.id.name, 0, it.cost) }
                                } else BuildQueueItem(BuildItemType.SHIP, "destroyer", 0, warCost)
                        }
                        if (nextAuto != null) {
                            curBuild = nextAuto
                            logs.add("Turn $nextTurn: Auto-governor queued ${nextAuto.itemId} on ${planet.name} ($focus).")
                        }
                    }

                    planet.copy(
                        type = updatedType,
                        maxPopulation = updatedMaxPop,
                        pops = newPops,
                        buildings = updatedBuildings,
                        currentBuild = curBuild,
                        buildQueue = nextQueue,
                        pollution = nextPollution,
                        morale = if (planet.occupied && !liberationDoctrine) nextMorale else targetMorale,
                        blockadedBy = hostileBlockader
                    )
                }
                if (changed) {
                    sys.copy(
                        planets = updatedPlanets,
                        megastructure = nextMega,
                        culturalInfluence = sys.culturalInfluence + (emp.id to ((sys.culturalInfluence[emp.id] ?: 0) + 12))
                    )
                } else sys
            }.toMutableList()

            // Border creep (roadmap #24): culture spills into adjacent unclaimed systems.
            // At 60+ influence the empire claims the system as a border outpost.
            val colonySystems = systems.filter { s -> s.planets.any { it.owner == emp.id } }
            var claimedNow = mutableListOf<String>()
            systems = systems.map { tgt ->
                if (tgt.planets.any { it.owner != null } || tgt.outpostOwnerId != null ||
                    tgt.guardian?.defeated == false
                ) return@map tgt
                if (colonySystems.none { hypot(it.x - tgt.x, it.y - tgt.y) < 0.30 }) return@map tgt
                val influence = (tgt.culturalInfluence[emp.id] ?: 0) + 6
                val rivalLead = tgt.culturalInfluence.maxOfOrNull { (other, v) ->
                    if (other != emp.id) v else 0
                } ?: 0
                if (influence >= 60 && influence > rivalLead) {
                    claimedNow.add(tgt.id)
                    tgt.copy(
                        outpostOwnerId = emp.id,
                        culturalInfluence = tgt.culturalInfluence + (emp.id to influence),
                        exploredBy = (tgt.exploredBy + emp.id).distinct()
                    )
                } else {
                    tgt.copy(culturalInfluence = tgt.culturalInfluence + (emp.id to influence))
                }
            }.toMutableList()
            claimedNow.forEach { sid ->
                val sysName = systems.firstOrNull { it.id == sid }?.name ?: sid
                logs.add("Turn $nextTurn [BORDER]: Cultural influence claimed $sysName as a border outpost.")
                summary.add("Border claimed: $sysName")
            }

            // Leader XP gain & auto-leveling
            var admiralLeveled: String? = null
            val updatedLeaders = emp.leaders.map { ldr ->
                val newXp = ldr.xp + 15
                if (newXp >= 100 && ldr.level < 5) {
                    if (ldr.role == LeaderRole.ADMIRAL && emp.isPlayer && pendingTalent == null) {
                        admiralLeveled = ldr.id
                    }
                    ldr.copy(xp = newXp - 100, level = ldr.level + 1)
                } else ldr.copy(xp = newXp)
            }

            // Fleet Upkeep
            val empFleets = fleets.filter { it.empireId == emp.id }
            val fleetUpkeepRaw = empFleets.sumOf { f ->
                f.ships.sumOf { s ->
                    // Roadmap 1.8: custom designs pay the upkeep of their effective (tier-upgraded) hull.
                    val custom = emp.customDesigns.firstOrNull { it.id == s.designId }
                    val upkeep = custom?.let {
                        GameData.effectiveHull(it.hull, it.hullTier, emp.researchedTechs.toSet()).upkeepBc
                    } ?: HullSize.entries.firstOrNull { it.name.equals(s.designId, true) }?.let { GameData.SHIP_HULLS[it]?.upkeepBc }
                        ?: 2
                    upkeep * s.count
                }
            }
            // Command limit (roadmap #18): every warship beyond capacity burns +3 BC upkeep.
            val cpUsed = empFleets.sumOf { f -> f.ships.sumOf { s -> if (isWarship(s.designId)) s.count else 0 } }
            val commandCapacityNow = 20 + colonyCount * 5
            val overCommandLimit = max(0, cpUsed - commandCapacityNow)
            if (overCommandLimit > 0) {
                summary.add("COMMAND LIMIT: $cpUsed/$commandCapacityNow warships (+$overCommandLimit over). Overflow upkeep +${overCommandLimit * 3} BC.")
            }
            val logisticsAdmirals = emp.leaders.count { it.role == LeaderRole.ADMIRAL && it.talents.contains(LeaderTalent.LOGISTICS) }
            val obsidianDiscount = if (emp.race == RaceId.OBSIDIAN_WALKERS) 0.15 else 0.0
            val fleetUpkeep = ((fleetUpkeepRaw + overCommandLimit * 3) * (1.0 + emp.bonuses.upkeepMod + govUpkeep + (if (armsLimitActive) 0.15 else 0.0) - obsidianDiscount) * (1.0 - logisticsAdmirals * 0.10)).roundToInt().coerceAtLeast(0)
            val outpostCount = systems.count { it.outpostOwnerId == emp.id }
            val tradeRouteIncome = (emp.tradeRoutes.filter { it.raidTurns == 0 }.sumOf { it.value } * (1.0 + emp.bonuses.trade + govTrade + polTrade + luxTrade + (if (freeTradeActive) 0.15 else 0.0) + emp.personality.tradeBonus + techCount(emp, "comp_10", "prop_4", "prop_29") * 0.10 +
                (if (emp.race == RaceId.ORION_SYNDICATE) 0.25 else 0.0) + (if (emp.race == RaceId.AURELIA_ARISTOCRACY) 0.10 else 0.0)) * (if (senate.enactedLaws.contains("res_sanctions") && senate.sanctionedEmpireIds.contains(emp.id)) 0.7 else 1.0)).roundToInt() +
                outpostCount * 2 +
                systems.sumOf { s -> s.planets.count { it.owner == emp.id && it.specialization == PlanetSpecialization.TRADE } } * 15
            // Senate laws: Colonial Development Fund & Mutual Defense Doctrine.
            val colonialFundIncome = if (senate.enactedLaws.contains("res_colonial_fund")) colonyCount * 3 else 0
            // Roadmap 2.3: Galactic Defense Force levy — every council member funds the joint flotilla
            // (sanctioned empires are frozen out of council benefits and pay nothing).
            val gdfLevy = if (senate.enactedLaws.contains("res_defense_force") && hEmp.id !in senate.sanctionedEmpireIds) 2 + colonyCount else 0
            gdfLevyCollected += gdfLevy
            val tradeLeagueBonus = if (senate.enactedLaws.contains("res_trade_league")) 0.10 else 0.0
            val mutualDefenseActive = senate.enactedLaws.contains("res_mutual_defense")
            val alliedTradeBonus = if (mutualDefenseActive) {
                emp.tradeRoutes.count { route ->
                    (emp.status[route.partnerEmpireId] == DiplomaticStatus.ALLIANCE ||
                        empires.firstOrNull { it.id == route.partnerEmpireId }?.status?.get(emp.id) == DiplomaticStatus.ALLIANCE)
                } * 0.10
            } else 0.0

            // Research calculation with MoO2 Exclusive Lockouts
            var updatedTechId = emp.currentTechId
            var updatedResearched: List<String> = emp.researchedTechs
            var updatedLocked: List<String> = emp.lockedTechIds
            val updatedProgress = emp.techProgress.toMutableMap()

            val openSciBonus = if (openScienceActive) 0.15 else 0.0

            val rpMult = 1.0 + emp.bonuses.research + govRes + polRes + leadSciBonus + openSciBonus +
                emp.researchPactPartners.size * 0.08 +
                luxResearch +
                techCount(emp, "comp_5", "comp_9") * 0.10 + (if (hasArtifact(emp, "art_archive")) 0.10 else 0.0) +
                (if (emp.race == RaceId.PSILON) 0.15 else 0.0)
            val rpBase = totalRpGain + emp.researchedTechs.size * 4
            val tech = updatedTechId?.let { id -> GameData.TECHNOLOGIES.firstOrNull { it.id == id } }
            if (tech != null) {
                val doctrineMult = if (emp.race == RaceId.CHRONOS_PRIME) 2.0 else 1.0
                val dirBonus = when (emp.researchDirective) {
                    ResearchDirective.WEAPONS_FOCUS -> if (tech.category == TechCategory.WEAPONS) 0.25 else -0.05
                    ResearchDirective.PROPULSION_FOCUS -> if (tech.category == TechCategory.PROPULSION) 0.25 else -0.05
                    ResearchDirective.ECONOMY_FOCUS -> if (tech.category == TechCategory.CONSTRUCTION || tech.category == TechCategory.PLANETOLOGY) 0.25 else -0.05
                    ResearchDirective.BALANCED -> 0.0
                }
                val effectiveRp = max(20, (rpBase * (rpMult + dirBonus * doctrineMult)).roundToInt())
                val newProg = (updatedProgress[tech.id] ?: 0) + effectiveRp + bankedRp
                bankedRp = 0
                updatedProgress[tech.id] = newProg
                if (newProg >= tech.cost) {
                    val done = withCompletedTech(updatedResearched, updatedLocked, tech, emp.bonuses.creativeResearch, state.settings.researchMode == ResearchMode.MOO2_EXCLUSIVE)
                    updatedResearched = done.first
                    updatedLocked = done.second
                    updatedTechId = null
                    logs.add("Turn $nextTurn: ${emp.name} researched ${tech.name}!")
                    summary.add("Breakthrough: ${tech.name}")
                }
            } else {
                bankedRp += max(20, (rpBase * rpMult).roundToInt())
                summary.add("No research project selected: RP banked (choose one in Research).")
            }
            summary.addAll(stalledShips)

            val epGain = (totalEpGain * (1.0 + emp.bonuses.espionageBonus + luxEspionage + polShadow + techCount(emp, "comp_16") * 0.15 +
                (if (emp.race == RaceId.ZEEDIAN) 0.35 else 0.0) + (if (emp.race == RaceId.VESPERA) 0.25 else 0.0))).roundToInt()
            val netBc = totalBcDelta + tradeRouteIncome + colonialFundIncome + (tradeRouteIncome * alliedTradeBonus).roundToInt() - fleetUpkeep - gdfLevy
            val nextScore = (colonyCount * 50) + (updatedResearched.size * 35) + (empFleets.sumOf { f -> f.ships.sumOf { it.count } } * 15) + ((emp.bc + netBc) / 25)

            emp = emp.copy(
                bc = max(0, emp.bc + netBc),
                alloys = emp.alloys + totalAlloysGain - alloysSpent,
                neutronium = emp.neutronium + totalNeutroniumGain - (resourceSpent["neutronium"] ?: 0),
                xenon = emp.xenon + totalXenonGain - (resourceSpent["xenon"] ?: 0),
                antimatter = emp.antimatter + totalAntimatterGain - (resourceSpent["antimatter"] ?: 0),
                espionagePoints = emp.espionagePoints + epGain,
                leaders = updatedLeaders,
                currentTechId = updatedTechId,
                researchedTechs = updatedResearched,
                lockedTechIds = updatedLocked,
                techProgress = updatedProgress,
                researchPoints = bankedRp,
                empireScore = nextScore
            )
            if (admiralLeveled != null) {
                val leveledLeader = updatedLeaders.firstOrNull { it.id == admiralLeveled }
                if (leveledLeader != null) {
                    pendingTalent = PendingTalentChoice(
                        leaderId = leveledLeader.id,
                        leaderName = leveledLeader.name,
                        options = LeaderTalent.entries.shuffled(engineRandom).take(3)
                    )
                    logs.add("Turn $nextTurn [FLEET]: ${leveledLeader.name} promoted - choose a talent!")
                    summary.add("${leveledLeader.name} (Lv ${leveledLeader.level}) awaits a talent choice.")
                }
            }
            val empIdx = empires.indexOfFirst { it.id == emp.id }
            if (empIdx >= 0) empires[empIdx] = emp
            if (emp.id == humanEmpires.first().id) {
                summary.add("Economy: ${if (netBc >= 0) "+$netBc" else "$netBc"} BC, +$totalAlloysGain Alloys • Score $nextScore")
            }
        }

        // 2. Human Fleet Movements, Auto-Explore & Fog of War Exploration
        var combatTriggeredSystem: StarSystem? = null
        var combatAttackerId: String? = null
        var combatEnemyId: String? = null

        val humanIds = humanEmpires.map { it.id }.toSet()
        val empireById = empires.associateBy { it.id }
        fun atWarWith(empireId: String, otherId: String): Boolean {
            val a = empireById[empireId] ?: return false
            val b = empireById[otherId] ?: return false
            return isAtWar(a, b)
        }
        val guardianRewards = mutableMapOf<String, Int>()
        fleets = fleets.map { fleet ->
            if (!humanIds.contains(fleet.empireId)) return@map fleet
            val fleetEmpire = empireById[fleet.empireId] ?: return@map fleet
            // Accumulates guardian salvage claims during this map loop (credited below).

            // Auto-Explore assignment if idle & toggled
            var activeFleet = fleet
            // Rally point (roadmap #32): idle fleets answer the rally before auto-explore.
            if (activeFleet.targetSystemId == null && !activeFleet.autoExplore &&
                fleetEmpire.rallySystemId != null && fleetEmpire.rallySystemId != activeFleet.originSystemId
            ) {
                val rallySys = systems.firstOrNull { it.id == fleetEmpire.rallySystemId }
                if (rallySys != null) {
                    val origin = systems.firstOrNull { it.id == activeFleet.originSystemId }
                    activeFleet = activeFleet.copy(
                        targetSystemId = rallySys.id,
                        progress = 0,
                        currentTurn = 0,
                        totalTurns = travelTurnsBetween(origin, rallySys, fleetEmpire, systems)
                    )
                }
            }
            if (activeFleet.autoExplore && activeFleet.targetSystemId == null) {
                val nearestUnexplored = systems
                    .filter { !it.exploredBy.contains(activeFleet.empireId) && it.id != activeFleet.originSystemId }
                    .minByOrNull { hypot(it.x - activeFleet.x, it.y - activeFleet.y) }
                if (nearestUnexplored != null) {
                    val origin = systems.firstOrNull { it.id == activeFleet.originSystemId }
                    activeFleet = activeFleet.copy(
                        targetSystemId = nearestUnexplored.id,
                        progress = 0,
                        currentTurn = 0,
                        totalTurns = travelTurnsBetween(origin, nearestUnexplored, fleetEmpire, systems)
                    )
                }
            }

            if (activeFleet.targetSystemId == null) return@map activeFleet
            val nextCur = activeFleet.currentTurn + 1
            val prog = min(100, (nextCur * 100) / max(1, activeFleet.totalTurns))
            val targetSys = systems.firstOrNull { it.id == activeFleet.targetSystemId }

            if (nextCur >= activeFleet.totalTurns && targetSys != null) {
                systems = systems.map { s ->
                    if (s.id == targetSys.id && !s.exploredBy.contains(activeFleet.empireId)) {
                        s.copy(exploredBy = s.exploredBy + activeFleet.empireId)
                    } else s
                }.toMutableList()

                // Ancient guardians: weak fleets are destroyed, strong ones claim the reward.
                val activeGuardian = targetSys.guardian?.takeIf { !it.defeated }
                if (activeGuardian != null) {
                    val strength = warshipStrength(activeFleet)
                    if (strength >= activeGuardian.power) {
                        systems = systems.map { s ->
                            if (s.id == targetSys.id) {
                                s.copy(guardian = activeGuardian.copy(defeated = true, defeatedBy = activeFleet.empireId))
                            } else s
                        }.toMutableList()
                        guardianRewards[activeFleet.empireId] = (guardianRewards[activeFleet.empireId] ?: 0) + activeGuardian.rewardBc
                        var artifactNote = ""
                        if (engineRandom.nextFloat() < 0.40f) {
                            val artifact = grantNextArtifact(state.copy(empires = empires), activeFleet.empireId)
                            if (artifact != null) {
                                val aid = artifact.id
                                empires.replaceAll { e ->
                                    if (e.id == activeFleet.empireId) {
                                        e.copy(artifacts = e.artifacts + aid, bc = e.bc + if (aid == "art_treasury") 2000 else 0)
                                    } else e
                                }
                                artifactNote = " Also recovered the ${artifact.name}!"
                            }
                        }
                        logs.add("Turn $nextTurn [GUARDIAN]: ${activeFleet.empireId} destroyed the ${activeGuardian.name} at ${targetSys.name}! Salvage: ${activeGuardian.rewardBc} BC.$artifactNote")
                        summary.add("GUARDIAN SLAIN at ${targetSys.name}: +${activeGuardian.rewardBc} BC salvage!$artifactNote")
                    } else {
                        logs.add("Turn $nextTurn [GUARDIAN]: The ${activeGuardian.name} at ${targetSys.name} obliterated a ${activeFleet.empireId} fleet (strength $strength < ${activeGuardian.power}).")
                        summary.add("Fleet lost to the ${activeGuardian.name} at ${targetSys.name}!")
                        return@map null
                    }
                }

                // Only war lets a fleet open fire on sight; at peace rival fleets share a system.
                val hostileFleet = fleets.firstOrNull {
                    it.originSystemId == targetSys.id && it.targetSystemId == null &&
                        it.empireId != activeFleet.empireId && atWarWith(activeFleet.empireId, it.empireId)
                }
                val hostilePlanetOwner = targetSys.planets.firstNotNullOfOrNull { p ->
                    p.owner?.takeIf { it != activeFleet.empireId && atWarWith(activeFleet.empireId, it) }
                }
                val enemyOwner = hostileFleet?.empireId ?: hostilePlanetOwner
                val arrivedWithEscorts = warshipStrength(activeFleet) > 0
                if (enemyOwner != null && combatTriggeredSystem == null && arrivedWithEscorts) {
                    combatTriggeredSystem = targetSys
                    combatAttackerId = activeFleet.empireId
                    combatEnemyId = enemyOwner
                }
                logs.add("Turn $nextTurn: Fleet arrived at ${targetSys.name}.")
                summary.add("Fleet arrived at ${targetSys.name}")
                if (hostileFleet != null && !arrivedWithEscorts && warshipStrength(hostileFleet) > 0) {
                    // Unarmed ships that jump into a hostile battle fleet are lost with all hands.
                    val hostileName = empireById[hostileFleet.empireId]?.name ?: "hostile fleet"
                    logs.add("Turn $nextTurn: Unarmed fleet destroyed at ${targetSys.name} by the $hostileName.")
                    summary.add("Fleet lost: unarmed ships destroyed at ${targetSys.name} by $hostileName")
                    null
                } else {
                    activeFleet.copy(
                        x = targetSys.x,
                        y = targetSys.y,
                        originSystemId = targetSys.id,
                        targetSystemId = null,
                        progress = 100,
                        currentTurn = 0,
                        arrivalTurn = nextTurn
                    )
                }
            } else if (targetSys != null) {
                val remaining = max(1, activeFleet.totalTurns - activeFleet.currentTurn)
                val stepFraction = 1f / remaining.toFloat()
                activeFleet.copy(
                    x = activeFleet.x + (targetSys.x - activeFleet.x) * stepFraction,
                    y = activeFleet.y + (targetSys.y - activeFleet.y) * stepFraction,
                    currentTurn = nextCur,
                    progress = prog
                )
            } else activeFleet
        }.filterNotNull().toMutableList()

        // 2.5 Roadmap 3.3: trade lane piracy — unescorted routes get raided
        // (warships in orbit at either endpoint hunt the raiders and prevent losses).
        val raidedEmpires = processTradeRaids(empires, systems, fleets, nextTurn, logs)
        empires.clear()
        empires.addAll(raidedEmpires)

        // Credit guardian salvage to the victors.
        if (guardianRewards.isNotEmpty()) {
            empires.replaceAll { emp ->
                guardianRewards[emp.id]?.let { bonus -> emp.copy(bc = emp.bc + bonus) } ?: emp
            }
        }

        // 3. AI Empires Turn
        val aiOutcome = runAITurn(empires, systems, fleets, nextTurn, state.settings.difficulty, senate)
        empires.clear()
        empires.addAll(aiOutcome.empires)
        systems = aiOutcome.systems.toMutableList()
        fleets = aiOutcome.fleets.toMutableList()
        logs.addAll(aiOutcome.logs)
        summary.addAll(aiOutcome.summary)
        // A human-initiated battle this turn takes the table; otherwise an AI raid opens one.
        if (combatTriggeredSystem == null && aiOutcome.attack != null) {
            combatTriggeredSystem = systems.firstOrNull { it.id == aiOutcome.attack?.systemId }
            combatAttackerId = aiOutcome.attack?.attackerId
            combatEnemyId = aiOutcome.attack?.defenderId
        }
        // Colonies are sensor posts: everything in their range is surveyed.
        systems = revealAroundColonies(systems, empires).toMutableList()
        // Roadmap 2.8: military access partners share their star charts.
        systems = shareAccessCharts(systems, empires).toMutableList()

        // Roadmap 2.3: the collected GDF levies flow into the joint flotilla fund.
        val gdfLevyTotal = gdfLevyCollected + aiOutcome.gdfLevy
        if (senate.enactedLaws.contains("res_defense_force") && gdfLevyTotal > 0) {
            senate = senate.copy(gdfFund = senate.gdfFund + gdfLevyTotal)
            logs.add("Turn $nextTurn [SENATE]: Galactic Defense Force levy collected: +$gdfLevyTotal BC (fund: ${senate.gdfFund} BC).")
            summary.add("GDF LEVY: $gdfLevyTotal BC — defense fund at ${senate.gdfFund} BC.")
        }

        // 4. Galactic Senate: auto-resolve stale sessions, then open new ones.
        senate = resolveStaleSenateSession(senate, empires, systems, fleets, nextTurn, logs, summary)
        if (senate.activeResolution == null && nextTurn >= senate.nextSessionTurn) {
            val resDef = senatePool[(nextTurn / 6) % senatePool.size]
            val president = if (nextTurn % 20 == 0 || senate.presidentEmpireId.isBlank() ||
                empires.none { it.id == senate.presidentEmpireId }
            ) empires.maxByOrNull { it.empireScore } else empires.firstOrNull { it.id == senate.presidentEmpireId }
            senate = senate.copy(
                activeResolution = SenateResolution(
                    id = resDef.id,
                    title = resDef.title,
                    description = resDef.desc,
                    effectCode = resDef.id,
                    votesFor = 0,
                    votesAgainst = 0,
                    playerVoted = false,
                    sessionTurn = nextTurn,
                    tier = resDef.tier
                ),
                nextSessionTurn = nextTurn + 6,
                presidentEmpireId = president?.id ?: ""
            )
            summary.add("Senate Session: ${resDef.title} [${resDef.tier.label}]")
            logs.add("Turn $nextTurn [SENATE]: ${resDef.title} brought to Galactic Vote as ${resDef.tier.label} (≥${resDef.tier.thresholdPct}%). President: ${president?.name ?: "—"}.")
        }

        // 4.5 Galactic Market (roadmap 3.4): war demand & crisis repricing.
        market = updateGalacticMarket(empires, crisis, market, nextTurn, logs)

        // 5. Endgame Crisis Trigger
        if (state.settings.enableCrisis && !crisis.isActive && nextTurn >= 24) {
            val outerSys = systems.lastOrNull()
            if (outerSys != null) {
                crisis = CrisisState(
                    isActive = true,
                    name = "The Cybernetic Void Purge",
                    waveCount = 1,
                    targetSystemId = outerSys.id
                )
                val crisisEmpireId = "emp_crisis"
                val humans = empires.filter { it.isPlayer }
                if (empires.none { it.id == crisisEmpireId }) {
                    empires.add(
                        Empire(
                            id = crisisEmpireId,
                            name = "Void Purge Vanguard",
                            race = RaceId.VALHALLA_ENGINES,
                            category = RaceCategory.MECHANICAL,
                            leader = "Harbinger-Omega",
                            colorHex = 0xFFFF0055,
                            isPlayer = false,
                            bc = 9999,
                            status = empires.associate { it.id to DiplomaticStatus.WAR },
                            relations = empires.associate { it.id to -100 }
                        )
                    )
                }
                // Every empire is at war with the Purge: blockades, battle on sight and the diplomacy screen follow from that.
                empires.replaceAll { it.copy(status = it.status + (crisisEmpireId to DiplomaticStatus.WAR), relations = it.relations + (crisisEmpireId to -100)) }
                // Coalition dynamics (roadmap #6): the threat unites former rivals.
                formCoalitionAgainst(empires, crisisEmpireId, state.crisis.name, logs, summary, nextTurn)
                // The armada carries troops and heads for the nearest human colony.
                // Coalition warfare (roadmap #6): crisis raids ANY empire's colony.
                val crisisTarget = systems
                    .filter { s -> s.planets.any { p -> p.owner != null && p.owner != crisisEmpireId } }
                    .minByOrNull { hypot(it.x - outerSys.x, it.y - outerSys.y) } ?: systems.first()
                fleets.add(
                    Fleet(
                        id = "fleet_crisis_$nextTurn",
                        empireId = crisisEmpireId,
                        x = outerSys.x,
                        y = outerSys.y,
                        originSystemId = outerSys.id,
                        targetSystemId = crisisTarget.id,
                        progress = 0,
                        totalTurns = 4,
                        currentTurn = 0,
                        ships = listOf(FleetShip("dreadnought", 2), FleetShip("cruiser", 4), FleetShip("transport_ship", 3))
                    )
                )
                summary.add("CRISIS: Void Purge Armada detected at ${outerSys.name}!")
                logs.add("Turn $nextTurn [CRISIS]: Cybernetic Void Purge vanguard entered ${outerSys.name}!")
            }
        }

        // 6. Random & Choice Events
        var triggeredEvent: RandomEvent? = null
        if (state.settings.randomEventsEnabled && engineRandom.nextFloat() < 0.18f) {
            val ev = GameData.RANDOM_EVENTS.random(engineRandom)
            triggeredEvent = ev
            logs.add("Turn $nextTurn [EVENT]: ${ev.title}")
            if (ev.effectType != RandomEventEffect.CHOICE_DILEMMA) {
                empires.replaceAll { emp ->
                    if (!emp.isPlayer) return@replaceAll emp
                    when (ev.effectType) {
                        RandomEventEffect.BONUS_BC, RandomEventEffect.COMET_DISCOVERY -> emp.copy(bc = emp.bc + ev.effectValue)
                        RandomEventEffect.PIRATE_ATTACK, RandomEventEffect.PLAGUE_OUTBREAK -> emp.copy(bc = max(0, emp.bc - ev.effectValue))
                        RandomEventEffect.ALLOY_CACHE -> emp.copy(alloys = emp.alloys + ev.effectValue)
                        RandomEventEffect.ANTIMATTER_SURGE -> emp.copy(antimatter = emp.antimatter + ev.effectValue)
                        RandomEventEffect.TECH_BOOST -> {
                            val tid = emp.currentTechId
                            if (tid != null) {
                                val newMap = emp.techProgress.toMutableMap()
                                newMap[tid] = (newMap[tid] ?: 0) + ev.effectValue
                                emp.copy(techProgress = newMap)
                            } else emp
                        }
                        RandomEventEffect.CHOICE_DILEMMA -> emp
                    }
                }
            }
        }

        // 7. 4X Multi-Victory Check
        val firstPlayerId = humanEmpires.first().id
        val firstPlayer = empires.first { it.id == firstPlayerId }
        val playerPlanets = systems.sumOf { sys -> sys.planets.count { it.owner == firstPlayerId } }
        val totalPlanets = systems.sumOf { it.planets.size }
        // The Nexus only counts when it stands in one of the player's own systems.
        val hasScienceVictory = firstPlayer.researchedTechs.contains("mega_2") &&
            systems.any { s ->
                val ms = s.megastructure
                ms != null && ms.id == MegastructureType.SCIENCE_NEXUS && ms.isComplete && s.planets.any { it.owner == firstPlayerId }
            }
        val hasEcoVictory = firstPlayer.bc >= 15000 && firstPlayer.tradeRoutes.size >= 2
        val nonCrisisRivals = empires.filter { !it.isPlayer && it.id != "emp_crisis" }
        val hasDiploVictory = nonCrisisRivals.isNotEmpty() && nonCrisisRivals.all { firstPlayer.status[it.id] == DiplomaticStatus.ALLIANCE }
        val scoreLimitReached = nextTurn >= state.settings.maxTurnsScoreLimit
        val topScoreEmpire = empires.maxByOrNull { it.empireScore }

        var detectedVictoryType: String? = state.victoryType
        val newStatus = when {
            humanEmpires.all { h -> systems.sumOf { s -> s.planets.count { it.owner == h.id } } == 0 } -> GameStateStatus.DEFEAT
            totalPlanets > 0 && playerPlanets >= ceil(totalPlanets * 0.7) -> {
                detectedVictoryType = "Galactic Conquest"
                GameStateStatus.VICTORY
            }
            hasScienceVictory -> {
                detectedVictoryType = "Scientific Ascension"
                GameStateStatus.VICTORY
            }
            hasEcoVictory -> {
                detectedVictoryType = "Economic Hegemony"
                GameStateStatus.VICTORY
            }
            hasDiploVictory -> {
                detectedVictoryType = "Diplomatic Federation"
                GameStateStatus.VICTORY
            }
            scoreLimitReached -> {
                if (topScoreEmpire?.isPlayer == true) {
                    detectedVictoryType = "Score Supremacy (${topScoreEmpire.empireScore} pts)"
                    GameStateStatus.VICTORY
                } else GameStateStatus.DEFEAT
            }
            else -> state.status
        }

        var activeCombat = if (combatTriggeredSystem != null && combatAttackerId != null && combatEnemyId != null) {
            createCombatState(combatTriggeredSystem!!.id, combatAttackerId!!, combatEnemyId!!, state.copy(empires = empires, systems = systems, fleets = fleets, senate = senate))
        } else null

        // Roadmap 2.3: peacekeepers committed to this battle are paid from the GDF fund exactly once.
        if (activeCombat != null && !activeCombat.gdfCharged) {
            val gdfCommitted = activeCombat.units.count { it.designId == "gdf_peacekeeper" }
            if (gdfCommitted > 0) {
                val charged = commitGdfIntervention(senate, activeCombat)
                senate = charged.first
                activeCombat = charged.second
                logs.add("Turn $nextTurn [SENATE]: Galactic Defense Force intervention — $gdfCommitted peacekeepers deployed (fund: ${senate.gdfFund} BC).")
                summary.add("GDF INTERVENTION: $gdfCommitted peacekeepers defend the member colony!")
            }
        }

        // 6. Story arc "The Antares Key" (roadmap #13): staged objectives with rewards.
        if (!storyArc.completed) {
            val pid = firstPlayerId
            val anomalyCount = systems.count { it.anomalyScannedBy.contains(pid) }
            val guardianKills = systems.count { it.guardian?.defeatedBy == pid }
            val treatyCount = state.empires.firstOrNull { it.id == pid }?.let {
                it.tradeRoutes.size + it.researchPactPartners.size
            } ?: 0
            val colonyTotal = systems.sumOf { s -> s.planets.count { it.owner == pid } }
            when (storyArc.stageIndex) {
                0 -> if (anomalyCount >= 3) {
                    storyArc = storyArc.copy(stageIndex = 1)
                    empires.replaceAll { if (it.id == pid) it.copy(bc = it.bc + 500) else it }
                    logs.add("Turn $nextTurn [ARC]: Antares Key 1/4 - Survey 3 anomalies. DONE (+500 BC). Next: slay a guardian.")
                    summary.add("Story: Antares Key stage 2 unlocked (+500 BC).")
                }
                1 -> if (guardianKills >= 1) {
                    storyArc = storyArc.copy(stageIndex = 2)
                    empires.replaceAll { if (it.id == pid) it.copy(bc = it.bc + 800) else it }
                    logs.add("Turn $nextTurn [ARC]: Antares Key 2/4 - Guardian slain. DONE (+800 BC). Next: hold 3 treaties.")
                    summary.add("Story: Antares Key stage 3 unlocked (+800 BC).")
                }
                2 -> if (treatyCount >= 3) {
                    storyArc = storyArc.copy(stageIndex = 3)
                    empires.replaceAll { if (it.id == pid) it.copy(bc = it.bc + 1000) else it }
                    logs.add("Turn $nextTurn [ARC]: Antares Key 3/4 - 3 treaties held. DONE (+1000 BC). Next: control 6 colonies.")
                    summary.add("Story: Antares Key stage 4 unlocked (+1000 BC).")
                }
                3 -> if (colonyTotal >= 6) {
                    storyArc = storyArc.copy(stageIndex = 4, completed = true)
                    antares = AntaresState(active = true, wave = 1, nextWaveTurn = nextTurn + 6, wavesDefeated = 0)
                    formCoalitionAgainst(empires, "emp_antares", "the Antares incursion", logs, summary, nextTurn)
                    logs.add("Turn $nextTurn [ARC]: THE ANTARES KEY IS COMPLETE - the portal at the galactic rim opens! Incursion waves incoming.")
                    summary.add("STORY COMPLETE: The Antares portal has opened!")
                }
            }
        }

        // 7. Antares incursion waves (roadmap #14): periodic raids, salvage tech rewards.
        if (antares.active && nextTurn >= antares.nextWaveTurn) {
            val wavePower = 100 + antares.wave * 40
            val colonySys = systems.firstOrNull { s -> s.planets.any { it.owner == firstPlayerId } }
            if (colonySys == null) {
                antares = antares.copy(nextWaveTurn = nextTurn + 4)
            } else {
                val orbitalStrength = (colonySys.starbase?.let { it.level * 40 + it.shieldStrength } ?: 0) +
                    fleets.filter { it.empireId == firstPlayerId && it.originSystemId == colonySys.id && it.targetSystemId == null }
                        .sumOf { warshipStrength(it) }
                if (orbitalStrength >= wavePower) {
                    antares = antares.copy(wave = antares.wave + 1, nextWaveTurn = nextTurn + 8, wavesDefeated = antares.wavesDefeated + 1)
                    if ((antares.wavesDefeated) % 2 == 0) {
                        empires.replaceAll { if (it.id == firstPlayerId) it.copy(antaresTech = true) else it }
                        logs.add("Turn $nextTurn [ANTARES]: Wave ${antares.wavesDefeated} repelled at ${colonySys.name}! Salvaged ANTARES TECH: +10% combat power, permanently.")
                        summary.add("ANTARES TECH ACQUIRED: +10% combat, permanent!")
                    } else {
                        logs.add("Turn $nextTurn [ANTARES]: Wave ${antares.wavesDefeated} repelled at ${colonySys.name} (+${wavePower / 2} BC salvage). Next wave on turn ${nextTurn + 8}.")
                        summary.add("Antares wave repelled at ${colonySys.name}!")
                    }
                } else {
                    val hitPlanet = colonySys.planets.firstOrNull { it.owner == firstPlayerId }
                    systems = systems.map { s ->
                        if (s.id != colonySys.id) s else s.copy(planets = s.planets.map { pl ->
                            if (pl.id == hitPlanet?.id) pl.copy(morale = (pl.morale - 25).coerceAtLeast(15), pops = pl.pops.dropLast(1))
                            else pl
                        })
                    }.toMutableList()
                    antares = antares.copy(wave = antares.wave + 1, nextWaveTurn = nextTurn + 8)
                    empires.replaceAll { if (it.id == firstPlayerId) it.copy(bc = max(0, it.bc - 100)) else it }
                    logs.add("Turn $nextTurn [ANTARES]: Wave ${antares.wave} broke through at ${colonySys.name}! Colony hit (-1 pop, -25 morale, -100 BC). Fortify: need $wavePower orbital strength.")
                    summary.add("ANTARES INCURSION: ${colonySys.name} was raided! Fortify your defenses.")
                }
            }
        }

        // 8. Statistics history (roadmap #26): one snapshot per empire, capped at 240 turns.
        val statsHistory = buildList {
            addAll(state.statsHistory)
            empires.forEach { emp ->
                add(
                    TurnStat(
                        turn = nextTurn,
                        empireId = emp.id,
                        bc = emp.bc,
                        pops = systems.sumOf { s -> s.planets.filter { it.owner == emp.id }.sumOf { it.pops.size } },
                        techs = emp.researchedTechs.size,
                        score = emp.empireScore
                    )
                )
            }
        }.let { if (it.size > 240 * max(1, empires.size)) it.takeLast(240 * empires.size) else it }

        // 9. Tutorial progression (roadmap #28): guided first-campaign objectives.
        if (state.tutorialActive && state.tutorialStep < 4) {
            val pid = firstPlayerId
            val tutorialColonies = systems.sumOf { s -> s.planets.count { it.owner == pid } }
            val tutorialTechs = empires.firstOrNull { it.id == pid }?.researchedTechs?.size ?: 0
            val tutorialFactory = systems.any { s ->
                s.planets.any { p -> p.owner == pid && p.buildings.contains(BuildingType.FACTORY) }
            }
            val tutorialDispatch = fleets.any { f -> f.empireId == pid && f.targetSystemId != null }
            var step = state.tutorialStep
            when (state.tutorialStep) {
                0 -> if (tutorialColonies >= 2) { step = 1; logs.add("Turn $nextTurn [TUTORIAL]: Colony founded! Next: complete a research project."); summary.add("Tutorial: research objective unlocked") }
                1 -> if (tutorialTechs >= 1) { step = 2; empires.replaceAll { if (it.id == pid) it.copy(bc = it.bc + 200) else it }; logs.add("Turn $nextTurn [TUTORIAL]: Research done! (+200 BC) Next: build a Factory."); summary.add("Tutorial: build objective unlocked (+200 BC)") }
                2 -> if (tutorialFactory) { step = 3; logs.add("Turn $nextTurn [TUTORIAL]: Factory built! Next: dispatch a fleet to explore."); summary.add("Tutorial: explore objective unlocked") }
                3 -> if (tutorialDispatch) {
                    step = 4
                    empires.replaceAll { if (it.id == pid) it.copy(bc = it.bc + 300) else it }
                    logs.add("Turn $nextTurn [TUTORIAL COMPLETE]: The galaxy is yours to command! (+300 BC)")
                    summary.add("TUTORIAL COMPLETE: +300 BC")
                }
            }
            pendingTutorial = step
        }

        // Roadmap 3.10: rogue trader posts refresh their deal slots each turn.
        systems = systems.map { sys ->
            if (sys.traderPost != null && sys.traderPost.buyersThisTurn.isNotEmpty())
                sys.copy(traderPost = sys.traderPost.copy(buyersThisTurn = emptyList()))
            else sys
        }.toMutableList()

        val nextState = state.copy(
            turn = nextTurn,
            playerEmpireId = firstPlayerId,
            activeHumanIndex = 0,
            awaitingHotseatHandoff = humanEmpires.size > 1,
            empires = empires,
            systems = systems,
            fleets = fleets,
            status = newStatus,
            victoryType = detectedVictoryType,
            activeEvent = triggeredEvent,
            activeCombat = activeCombat,
            pendingProposal = aiOutcome.proposal,
            pendingTalent = pendingTalent,
            tutorialActive = state.tutorialActive,
            tutorialStep = pendingTutorial,
            tutorialAckStep = state.tutorialAckStep,
            empireBuildQueue = empireQueue,
            senate = senate,
            crisis = crisis,
            market = market,
            storyArc = storyArc,
            antares = antares,
            statsHistory = statsHistory,
            lastTurnSummary = summary.ifEmpty { listOf("Turn $nextTurn processed smoothly.") }
        )
        return TurnResult(nextState, logs)
    }

    fun applyEventChoice(state: GameState, choiceId: String): GameState {
        val ev = state.activeEvent ?: return state
        val choice = ev.choices.firstOrNull { it.id == choiceId } ?: return state.copy(activeEvent = null)
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id != state.playerEmpireId) emp
            else {
                val tid = emp.currentTechId
                val prog = emp.techProgress.toMutableMap()
                if (tid != null && choice.rpDelta != 0) prog[tid] = (prog[tid] ?: 0) + choice.rpDelta
                emp.copy(
                    bc = max(0, emp.bc + choice.bcDelta),
                    alloys = max(0, emp.alloys + choice.alloysDelta),
                    espionagePoints = max(0, emp.espionagePoints + choice.epDelta),
                    techProgress = prog
                )
            }
        }
        val updatedSystems = if (choice.moraleDelta != 0) {
            state.systems.map { sys ->
                sys.copy(planets = sys.planets.map { p ->
                    if (p.owner == state.playerEmpireId) p.copy(morale = (p.morale + choice.moraleDelta).coerceIn(15, 100)) else p
                })
            }
        } else state.systems

        return state.copy(
            empires = updatedEmpires,
            systems = updatedSystems,
            activeEvent = null,
            lastTurnSummary = state.lastTurnSummary + "${ev.title}: ${choice.effectSummary}"
        )
    }

    private fun addShipToSystemFleet(
        fleets: MutableList<Fleet>,
        empireId: String,
        sys: StarSystem,
        designId: String
    ): MutableList<Fleet> {
        val existingIdx = fleets.indexOfFirst { it.empireId == empireId && it.originSystemId == sys.id && it.targetSystemId == null }
        if (existingIdx >= 0) {
            val existing = fleets[existingIdx]
            val ships = existing.ships.toMutableList()
            val shipIdx = ships.indexOfFirst { it.designId == designId }
            if (shipIdx >= 0) {
                ships[shipIdx] = ships[shipIdx].copy(count = ships[shipIdx].count + 1)
            } else {
                ships.add(FleetShip(designId, 1))
            }
            fleets[existingIdx] = existing.copy(ships = ships)
        } else {
            fleets.add(
                Fleet(
                    id = "fleet_${nextEngineId()}_${sys.id}",
                    empireId = empireId,
                    x = sys.x,
                    y = sys.y,
                    originSystemId = sys.id,
                    targetSystemId = null,
                    progress = 100,
                    totalTurns = 1,
                    currentTurn = 1,
                    ships = listOf(FleetShip(designId, 1))
                )
            )
        }
        return fleets
    }

    // A battle the AI opened against a human colony this turn: where, by whom, against whom.
    private data class AIAttack(val systemId: String, val attackerId: String, val defenderId: String)

    private data class AIOutcome(
        val empires: List<Empire>,
        val systems: List<StarSystem>,
        val fleets: List<Fleet>,
        val logs: List<String>,
        val summary: List<String>,
        val attack: AIAttack?,
        val proposal: DiplomaticProposal? = null,
        /** Roadmap 2.3: total GDF levy paid by AI council members this turn. */
        val gdfLevy: Int = 0
    )

    private fun runAITurn(
        inputEmpires: List<Empire>,
        inputSystems: List<StarSystem>,
        inputFleets: List<Fleet>,
        turnNum: Int,
        difficulty: Difficulty,
        senate: SenateState
    ): AIOutcome {
        val empires = inputEmpires.toMutableList()
        var systems = inputSystems.toMutableList()
        var fleets = inputFleets.toMutableList()
        val logs = mutableListOf<String>()
        val summary = mutableListOf<String>()
        var attack: AIAttack? = null
        val humans = empires.filter { it.isPlayer }
        val humanIds = humans.map { it.id }.toSet()
        var proposal: DiplomaticProposal? = null
        // Roadmap 2.3: GDF levy basis — colony counts as the turn opens (mirrors the human economy loop).
        val coloniesAtStart = inputEmpires.associate { it.id to colonyCountOf(inputSystems, it.id) }
        var gdfLevyTotal = 0

        // Coalition coordination (roadmap #6): crisis fleet position for swarm tactics.
        val crisisFleetSystem = fleets.firstOrNull { f -> f.empireId == "emp_crisis" }?.let { f ->
            f.targetSystemId?.let { tid -> systems.firstOrNull { it.id == tid } }
                ?: systems.firstOrNull { it.id == f.originSystemId }
        }
        for (i in empires.indices) {
            val emp = empires[i]
            if (emp.isPlayer) continue
            val isCrisis = emp.id == "emp_crisis"

            // Diplomacy: relations drift with the balance of power, and a weak neighbour looks like prey.
            var status = emp.status
            var relations = emp.relations
            if (!isCrisis) {
                val aiStrength = empireWarshipStrength(fleets, emp.id)
                for (human in humans) {
                    val hStrength = empireWarshipStrength(fleets, human.id)
                    val atWar = status[human.id] == DiplomaticStatus.WAR
                    val stance = status[human.id]
                    var rel = (relations[human.id] ?: 50).toFloat()
                    when (stance) {
                        DiplomaticStatus.ALLIANCE -> rel += 2f
                        DiplomaticStatus.NON_AGGRESSION -> rel += 1f
                        else -> {}
                    }
                    if (emp.tradeRoutes.any { it.partnerEmpireId == human.id } || human.tradeRoutes.any { it.partnerEmpireId == emp.id }) rel += 1f
                    val playerStrong = hStrength >= aiStrength * 1.5
                    val playerWeak = aiStrength >= hStrength * 1.5
                    when (difficulty) {
                        Difficulty.EASY -> if (playerStrong) rel += 1f
                        Difficulty.NORMAL -> {
                            if (playerStrong) rel += 1f
                            if (playerWeak) rel -= 2f
                        }
                        Difficulty.HARD -> {
                            rel -= 1f
                            if (playerStrong) rel += 1f
                            if (playerWeak) rel -= 2f
                        }
                    }
                    // TERRAN doctrine (roadmap #3): diplomatic envoys warm relations each turn.
                    if (human.race == RaceId.TERRAN) rel += 1f
                    // Diplomatic hatred (roadmap #5.4): lore-enemies start hostile.
                    if (GameData.DIPLOMATIC_HATRED.contains(emp.race to human.race) ||
                        GameData.DIPLOMATIC_HATRED.contains(human.race to emp.race)) {
                        rel -= 5f
                        if (turnNum <= 5 && rel < 25 && !atWar) {
                            status = status + (human.id to DiplomaticStatus.WAR)
                            empires.replaceAll { e -> if (e.id == human.id) e.copy(status = e.status + (emp.id to DiplomaticStatus.WAR)) else e }
                            logs.add("Turn $turnNum [WAR]: ${emp.name} and ${human.name} declare war at first contact (racial hatred)!")
                            summary.add("RACIAL WAR: ${emp.name} vs ${human.name}!")
                        }
                    }
                    rel = rel.coerceIn(0f, 100f)
                    relations = relations + (human.id to rel.toInt())
                    val pactProtected = stance == DiplomaticStatus.NON_AGGRESSION || stance == DiplomaticStatus.ALLIANCE ||
                        human.status[emp.id] == DiplomaticStatus.NON_AGGRESSION || human.status[emp.id] == DiplomaticStatus.ALLIANCE
                    if (!atWar && !pactProtected && turnNum >= 10 && aiStrength > 0 && rel <= warRelationThreshold(difficulty) + emp.personality.warThresholdDelta && aiStrength >= hStrength * warStrengthRatio(difficulty)) {
                        status = status + (human.id to DiplomaticStatus.WAR)
                        empires.replaceAll { if (it.id == human.id) it.copy(status = it.status + (emp.id to DiplomaticStatus.WAR)) else it }
                        logs.add("Turn $turnNum [WAR]: ${emp.name} declared war on ${human.name}!")
                        summary.add("WAR: ${emp.name} declared war on ${human.name}!")
                    } else if (atWar && hStrength > 0 && aiStrength < hStrength * 0.5) {
                        // Beaten back, the AI sues for peace.
                        status = status + (human.id to DiplomaticStatus.PEACE)
                        relations = relations + (human.id to 35)
                        empires.replaceAll { if (it.id == human.id) it.copy(status = it.status + (emp.id to DiplomaticStatus.PEACE)) else it }
                        logs.add("Turn $turnNum [PEACE]: ${emp.name} sued for peace with ${human.name}.")
                        summary.add("PEACE: ${emp.name} sued for peace with ${human.name}.")
                    }

                    // Diplomatic outreach: with warm relations the AI may offer a treaty.
                    if (proposal == null && !atWar) {
                        val pMult = emp.personality.proposalChanceMult
                        val myTrade = emp.tradeRoutes.any { it.partnerEmpireId == human.id }
                        val theirTrade = human.tradeRoutes.any { it.partnerEmpireId == emp.id }
                        val myResearch = emp.researchPactPartners.contains(human.id)
                        // Tech sale offer: doctrine-driven, seller picks a tech the human can learn.
                        var techOffer: DiplomaticProposal? = null
                        if (rel >= 50) {
                            val sellables = techsSellableFromAi(emp, human)
                            val candidate = sellables.randomOrNull(engineRandom)
                            if (candidate != null && engineRandom.nextFloat() < 0.12f * pMult) {
                                techOffer = DiplomaticProposal(
                                    fromEmpireId = emp.id,
                                    kind = TreatyKind.TECH_TRADE,
                                    createdTurn = turnNum,
                                    techId = candidate.first.id,
                                    priceBc = candidate.second
                                )
                            }
                        }
                        val offerKind = when {
                            stance != DiplomaticStatus.ALLIANCE && rel >= 75 && engineRandom.nextFloat() < 0.10f * pMult -> TreatyKind.ALLIANCE
                            stance != DiplomaticStatus.NON_AGGRESSION && rel >= 55 && engineRandom.nextFloat() < 0.15f * pMult -> TreatyKind.NON_AGGRESSION
                            !theirTrade && rel >= 45 && engineRandom.nextFloat() < 0.15f * pMult -> TreatyKind.TRADE
                            !myResearch && rel >= 40 && engineRandom.nextFloat() < 0.15f * pMult -> TreatyKind.RESEARCH
                            else -> null
                        }
                        if (techOffer != null) {
                            proposal = techOffer
                            val techName = GameData.TECHNOLOGIES.firstOrNull { it.id == techOffer.techId }?.name ?: techOffer.techId
                            logs.add("Turn $turnNum [DIPLOMACY]: ${emp.name} offers the $techName manual for ${techOffer.priceBc} BC!")
                        } else if (offerKind != null) {
                            proposal = DiplomaticProposal(fromEmpireId = emp.id, kind = offerKind, createdTurn = turnNum)
                            logs.add("Turn $turnNum [DIPLOMACY]: ${emp.name} proposes a ${offerKind.title}!")
                        }
                    }
                }
            }

            var currentTechId = emp.currentTechId
            val researched = emp.researchedTechs.toMutableList()
            val progress = emp.techProgress.toMutableMap()
            if (currentTechId == null) {
                val available = GameData.TECHNOLOGIES.filter { t ->
                    !researched.contains(t.id) && !emp.lockedTechIds.contains(t.id) && t.prereqs.all { researched.contains(it) }
                }
                if (available.isNotEmpty()) currentTechId = available.random(engineRandom).id
            } else {
                val tech = GameData.TECHNOLOGIES.firstOrNull { it.id == currentTechId }
                if (tech != null) {
                    val gain = ((24 + engineRandom.nextInt(14)) * (1.0 + emp.bonuses.research + emp.researchPactPartners.size * 0.08)).roundToInt()
                    val cur = (progress[tech.id] ?: 0) + gain
                    progress[tech.id] = cur
                    if (cur >= tech.cost) {
                        researched.add(tech.id)
                        currentTechId = null
                    }
                }
            }

            var bcDelta = 0
            var alloyDelta = 0
            var alloysSpent = 0
            // The AI keeps a colony ship in stock so it can keep expanding
            // (colonization consumes the ship).
            val hasColonyShip = fleets.any { f -> f.empireId == emp.id && f.ships.any { it.designId == "colony_ship" && it.count > 0 } }
            var colonyShipQueued = systems.any { s -> s.planets.any { p -> p.owner == emp.id && p.currentBuild?.itemId == "colony_ship" } }
            // From turn 12 a warring AI adds troop transports so its raids can take colonies.
            val atWarWithHuman = humans.any { status[it.id] == DiplomaticStatus.WAR }
            var transportQueued = systems.any { s -> s.planets.any { p -> p.owner == emp.id && p.currentBuild?.itemId == "transport_ship" } }
            systems = systems.map { sys ->
                val newPlanets = sys.planets.map { planet ->
                    if (planet.owner != emp.id) return@map planet

                    val newPops = if (planet.pops.size < planet.maxPopulation && engineRandom.nextFloat() < 0.30f) {
                        planet.pops + PopUnit("pop_${nextEngineId()}_${planet.id}", emp.race, PopJob.WORKER, 85)
                    } else planet.pops
                    bcDelta += newPops.size * 4
                    alloyDelta += 3 + (if (planet.mineralRichness == MineralRichness.ULTRA_RICH) 6 else 0)

                    val curBuild = planet.currentBuild
                    if (curBuild == null) {
                        val unbuilt = if (planet.buildings.size < 4) {
                            listOf(BuildingType.FACTORY, BuildingType.ORBITAL_SHIPYARD, BuildingType.RESEARCH_LAB, BuildingType.HYDROPONICS_FARM)
                                .firstOrNull { !planet.buildings.contains(it) }
                        } else null
                        val nextBuild = when {
                            unbuilt != null -> BuildQueueItem(BuildItemType.BUILDING, unbuilt.name, 0, GameData.BUILDINGS.getValue(unbuilt).cost)
                            !hasColonyShip && !colonyShipQueued -> {
                                colonyShipQueued = true
                                BuildQueueItem(BuildItemType.SHIP, "colony_ship", 0, GameData.SHIP_HULLS.getValue(HullSize.COLONY_SHIP).cost)
                            }
                            atWarWithHuman && turnNum >= 12 && !transportQueued -> {
                                transportQueued = true
                                BuildQueueItem(BuildItemType.SHIP, "transport_ship", 0, GameData.SHIP_HULLS.getValue(HullSize.TRANSPORT_SHIP).cost)
                            }
                            else -> BuildQueueItem(BuildItemType.SHIP, "destroyer", 0, GameData.SHIP_HULLS.getValue(HullSize.DESTROYER).cost)
                        }
                        planet.copy(pops = newPops, currentBuild = nextBuild)
                    } else {
                        val nextProg = curBuild.progress + max(5, newPops.size * 4)
                        if (nextProg >= curBuild.cost) {
                            if (curBuild.type == BuildItemType.BUILDING) {
                                planet.copy(
                                    pops = newPops,
                                    buildings = planet.buildings + BuildingType.valueOf(curBuild.itemId),
                                    currentBuild = null
                                )
                            } else {
                                // AI hulls are paid in alloys like the player's; an unpaid hull waits fully assembled.
                                val alloyCost = GameData.hullForShip(curBuild.itemId)?.alloyCost ?: 0
                                if (alloyDelta - alloysSpent >= alloyCost) {
                                    alloysSpent += alloyCost
                                    fleets = addShipToSystemFleet(fleets, emp.id, sys, curBuild.itemId)
                                    planet.copy(pops = newPops, currentBuild = null)
                                } else {
                                    planet.copy(pops = newPops, currentBuild = curBuild.copy(progress = curBuild.cost))
                                }
                            }
                        } else {
                            planet.copy(pops = newPops, currentBuild = curBuild.copy(progress = nextProg))
                        }
                    }
                }
                sys.copy(planets = newPlanets)
            }.toMutableList()

            // A warring AI with spare credits raises a starbase over its home system.
            val homeSystem = systems.firstOrNull { s -> s.planets.any { it.owner == emp.id } }
            if (!isCrisis && atWarWithHuman && emp.bc >= 500 && homeSystem?.starbase == null && homeSystem != null) {
                systems = systems.map { s -> if (s.id == homeSystem.id) s.copy(starbase = Starbase("sb_${nextEngineId()}_${homeSystem.id}", homeSystem.id, "${homeSystem.name} Starbase", 1, 100, 40)) else s }.toMutableList()
                bcDelta -= 150
                logs.add("Turn $turnNum: ${emp.name} raised a starbase over ${homeSystem.name}.")
            }

            fleets = fleets.mapNotNull { fleet ->
                if (fleet.empireId != emp.id) return@mapNotNull fleet
                if (fleet.targetSystemId == null) {
                    // Idle: raid the nearest enemy colony when at war (the one it sits over counts, its troops
                    // land next turn), else claim the nearest free system none of this empire's fleets heads for.
                    val targeted = fleets.filter { it.empireId == emp.id && it.targetSystemId != null }.mapNotNull { it.targetSystemId }.toSet()
                    val enemies = humans.filter { status[it.id] == DiplomaticStatus.WAR }.map { it.id }.toSet()
                    val aiFleetPower = warshipStrength(fleet)
                    val guardianBlocks = { s: StarSystem -> s.guardian != null && !s.guardian.defeated && aiFleetPower < s.guardian.power }
                    // Coalition warfare (roadmap #6): ALL coalition fleets converge on the
                    // SAME crisis fleet location (swarm tactics) before other targets.
                    val crisisSys = if (!isCrisis && crisisFleetSystem != null &&
                        status["emp_crisis"] == DiplomaticStatus.WAR
                    ) crisisFleetSystem else null
                    val enemyColony = if (enemies.isEmpty()) null else systems
                        .filter { s -> s.planets.any { p -> p.owner != null && enemies.contains(p.owner) } && !guardianBlocks(s) }
                        .minByOrNull { hypot(it.x - fleet.x, it.y - fleet.y) }
                    val unclaimedSys = systems
                        .filter { s -> s.id != fleet.originSystemId && s.planets.any { it.owner == null } && !targeted.contains(s.id) && !guardianBlocks(s) }
                        .minByOrNull { hypot(it.x - fleet.x, it.y - fleet.y) }
                    val nextDest = crisisSys ?: enemyColony ?: unclaimedSys
                    if (nextDest != null) {
                        val origin = systems.firstOrNull { it.id == fleet.originSystemId }
                        val turns = travelTurnsBetween(origin, nextDest, emp, systems)
                        fleet.copy(targetSystemId = nextDest.id, progress = 0, totalTurns = turns, currentTurn = 0)
                    } else fleet
                } else {
                    val nextTurnCnt = fleet.currentTurn + 1
                    if (nextTurnCnt >= fleet.totalTurns) {
                        val targetSys = systems.firstOrNull { it.id == fleet.targetSystemId }
                        if (targetSys != null) {
                            val uncol = targetSys.planets.firstOrNull { it.owner == null }
                            val colonyShip = fleet.ships.firstOrNull { it.designId == "colony_ship" && it.count > 0 }
                            if (uncol != null && colonyShip != null && !isCrisis) {
                                systems = systems.map { s ->
                                    if (s.id == targetSys.id) {
                                        s.copy(planets = s.planets.map { p ->
                                            if (p.id == uncol.id) {
                                                p.copy(owner = emp.id, occupied = true, pops = listOf(PopUnit("pop_${nextEngineId()}_${targetSys.id}", emp.race, PopJob.WORKER, 80)))
                                            } else p
                                        })
                                    } else s
                                }.toMutableList()
                                logs.add("Turn $turnNum: ${emp.name} colonized ${uncol.name}.")
                            }
                            var remainingShips = fleet.ships.mapNotNull { s ->
                                if (uncol != null && colonyShip != null && s.designId == "colony_ship") {
                                    val next = s.count - 1
                                    if (next > 0) s.copy(count = next) else null
                                } else s
                            }

                            // Raid: a human colony this empire is at war with. Defended colonies get a battle
                            // the human fights out; undefended ones are stormed by any transports present.
                            val raidTarget = targetSys.planets.firstOrNull { p ->
                                p.owner != null && humanIds.contains(p.owner) && status[p.owner] == DiplomaticStatus.WAR
                            }
                            val raidOwner = raidTarget?.owner
                            if (raidTarget != null && raidOwner != null) {
                                val defenderId = raidOwner
                                // Roadmap 2.3: a funded Galactic Defense Force counts as orbital defense —
                                // the raid becomes a battle (GDF peacekeepers included) instead of an auto-invasion.
                                val defended = fleets.any { it.empireId == defenderId && it.originSystemId == targetSys.id && it.targetSystemId == null && warshipStrength(it) > 0 } ||
                                    targetSys.starbase != null ||
                                    targetSys.planets.any { it.owner == defenderId && it.buildings.contains(BuildingType.MISSILE_BASE) } ||
                                    gdfDefends(senate, defenderId, emp.id)
                                val transports = remainingShips.filter { it.designId == "transport_ship" }.sumOf { it.count }
                                if (defended || transports == 0) {
                                    if (defended && warshipStrength(fleet) > 0 && attack == null) {
                                        attack = AIAttack(targetSys.id, emp.id, defenderId)
                                        summary.add("${emp.name} fleet arrived at ${targetSys.name}: orbital battle!")
                                    }
                                } else {
                                    var inv = InvasionState(
                                        systemId = targetSys.id,
                                        planetId = raidTarget.id,
                                        attackerEmpireId = emp.id,
                                        defenderEmpireId = defenderId,
                                        attackerTroops = transports * GameData.TROOPS_PER_TRANSPORT,
                                        defenderTroops = garrisonTroops(raidTarget),
                                        log = listOf("${emp.name} troops land on ${raidTarget.name}.")
                                    )
                                    while (!inv.isFinished) inv = resolveInvasionRound(inv)
                                    if (inv.success) {
                                        systems = systems.map { s ->
                                            if (s.id != targetSys.id) s
                                            else s.copy(planets = s.planets.map { p ->
                                                if (p.id == raidTarget.id) p.copy(owner = emp.id, morale = if (emp.conquestPolicy == ConquestPolicy.TERROR) 50 else 75, currentBuild = null, buildQueue = emptyList(), blockadedBy = null) else p
                                            })
                                        }.toMutableList()
                                        logs.add("Turn $turnNum [INVASION]: ${emp.name} conquered ${raidTarget.name} from ${humans.firstOrNull { it.id == defenderId }?.name ?: defenderId}!")
                                        summary.add("COLONY LOST: ${raidTarget.name} fell to ${emp.name}!")
                                    } else {
                                        logs.add("Turn $turnNum [INVASION]: Garrison of ${raidTarget.name} repelled ${emp.name}.")
                                        summary.add("${raidTarget.name}: garrison repelled ${emp.name}!")
                                    }
                                    remainingShips = remainingShips.mapNotNull { s ->
                                        if (s.designId == "transport_ship") null else s
                                    }
                                }
                            }

                            if (remainingShips.isEmpty()) null
                            else fleet.copy(
                                ships = remainingShips,
                                x = targetSys.x,
                                y = targetSys.y,
                                originSystemId = targetSys.id,
                                targetSystemId = null,
                                progress = 100,
                                currentTurn = 0,
                                arrivalTurn = turnNum
                            )
                        } else fleet
                    } else {
                        fleet.copy(currentTurn = nextTurnCnt, progress = (nextTurnCnt * 100) / max(1, fleet.totalTurns))
                    }
                }
            }.toMutableList()

            // Score is kept the same way for every empire: colonies, techs, ships, credits.
            val colonies = systems.sumOf { s -> s.planets.count { it.owner == emp.id } }
            val shipCount = fleets.filter { it.empireId == emp.id }.sumOf { f -> f.ships.sumOf { it.count } }
            // Senate law: Colonial Development Fund (+3 BC per colony, all empires).
            val senateFundIncome = if (senate.enactedLaws.contains("res_colonial_fund")) colonies * 3 else 0
            // Roadmap 2.3: GDF levy — AI council members pay their share (turn-start colony basis).
            val gdfLevy = if (senate.enactedLaws.contains("res_defense_force") && emp.id != "emp_crisis" &&
                !senate.sanctionedEmpireIds.contains(emp.id)) 2 + (coloniesAtStart[emp.id] ?: 0) else 0
            gdfLevyTotal += gdfLevy
            val aiOutpostIncome = systems.count { it.outpostOwnerId == emp.id } * 2
            val aiTradeHubIncome = systems.sumOf { s -> s.planets.count { it.owner == emp.id && it.specialization == PlanetSpecialization.TRADE } } * 15
            val aiRouteIncome = (emp.tradeRoutes.sumOf { it.value } * (1.0 + emp.personality.tradeBonus)).roundToInt()
            val nextScore = (colonies * 50) + (researched.size * 35) + (shipCount * 15) + ((emp.bc + bcDelta + senateFundIncome + aiOutpostIncome + aiTradeHubIncome + aiRouteIncome - gdfLevy) / 25)
            empires[i] = emp.copy(
                bc = emp.bc + bcDelta + senateFundIncome + aiOutpostIncome + aiTradeHubIncome + aiRouteIncome - gdfLevy,
                alloys = emp.alloys + alloyDelta - alloysSpent,
                status = status,
                relations = relations,
                currentTechId = currentTechId,
                researchedTechs = researched,
                techProgress = progress,
                empireScore = nextScore
            )
        }

        // Espionage ops against humans (roadmap #4): cheap doctrines spy often.
        if (engineRandom.nextFloat() < 0.35f) {
            val spy = empires.filter { ai ->
                !ai.isPlayer && ai.id != "emp_crisis" && ai.espionagePoints >= 40 &&
                    humans.any { h -> (ai.relations[h.id] ?: 50) < 45 && ai.status[h.id] != DiplomaticStatus.ALLIANCE }
            }.randomOrNull(engineRandom)
            if (spy != null) {
                val target = humans.filter { h -> (spy.relations[h.id] ?: 50) < 45 && spy.status[h.id] != DiplomaticStatus.ALLIANCE }.randomOrNull(engineRandom)
                if (target != null) {
                    val mission = EspionageMission.entries.random(engineRandom)
                    // Roadmap 5.5: pheromone tracking — swarm spies slip past biological counter-intel.
                    val counterChance = ((0.10 + target.spyAgents * 0.12) - espionageSpecialBonus(spy.race, target)).coerceIn(0.02, 0.70)
                    if (engineRandom.nextFloat() < counterChance) {
                        // Counter-espionage: the network is exposed.
                        empires.replaceAll { e ->
                            when (e.id) {
                                spy.id -> e.copy(
                                    espionagePoints = max(0, e.espionagePoints - mission.costEp),
                                    relations = e.relations + (target.id to ((e.relations[target.id] ?: 50) - 12).coerceIn(0, 100))
                                )
                                target.id -> e.copy(relations = e.relations + (spy.id to ((e.relations[spy.id] ?: 50) + 5).coerceIn(0, 100)))
                                else -> e
                            }
                        }
                        logs.add("Turn $turnNum [SPY CAUGHT]: ${target.name} exposed an ${spy.name} ${mission.title} operation! Relations damaged.")
                        summary.add("SPY CAUGHT: ${spy.name}'s ${mission.title} agents were exposed by ${target.name}!")
                    } else {
                        empires.replaceAll { e ->
                            if (e.id != spy.id) e else when (mission) {
                                EspionageMission.STEAL_TECH -> {
                                    val tid = e.currentTechId
                                    val map = e.techProgress.toMutableMap()
                                    if (tid != null) map[tid] = (map[tid] ?: 0) + 120
                                    e.copy(espionagePoints = max(0, e.espionagePoints - mission.costEp), techProgress = map)
                                }
                                else -> e.copy(espionagePoints = max(0, e.espionagePoints - mission.costEp))
                            }
                        }
                        if (mission == EspionageMission.SABOTAGE_INDUSTRY) {
                            systems = systems.map { sys ->
                                sys.copy(planets = sys.planets.map { p ->
                                    val curBuild = p.currentBuild
                                    if (p.owner == target.id && curBuild != null) {
                                        p.copy(currentBuild = curBuild.copy(progress = max(0, curBuild.progress - 60)))
                                    } else p
                                })
                            }.toMutableList()
                        } else if (mission == EspionageMission.INCITE_UNREST) {
                            systems = systems.map { sys ->
                                sys.copy(planets = sys.planets.map { p ->
                                    if (p.owner == target.id) p.copy(morale = (p.morale - 25).coerceAtLeast(15)) else p
                                })
                            }.toMutableList()
                        }
                        logs.add("Turn $turnNum [ESPIONAGE]: ${spy.name} ran ${mission.title} against ${target.name} undetected.")
                        summary.add("ESPIONAGE: ${spy.name} struck ${target.name} with ${mission.title}!")
                    }
                }
            }
        }

        return AIOutcome(empires, systems, fleets, logs, summary, attack, proposal, gdfLevyTotal)
    }

    /**
     * Battle for a system. Only fleets sitting in orbit take part. The attacker needs at least one warship
     * there, otherwise there is nothing to fight with and null is returned. The defender fields its own
     * orbiting fleet, the starbase and an orbital battery on colonies with a Surface Missile Base — plus
     * the Galactic Defense Force when the council flotilla may intervene (roadmap 2.3); with nothing to
     * defend, the battle ends at once in the attacker's favour.
     */
    fun createCombatState(
        systemId: String,
        attackerId: String,
        defenderId: String,
        gameState: GameState? = null
    ): CombatState? {
        val atkEmp = gameState?.empires?.firstOrNull { it.id == attackerId }
        val defEmp = gameState?.empires?.firstOrNull { it.id == defenderId }
        val atkFleet = gameState?.fleets?.firstOrNull { it.empireId == attackerId && it.originSystemId == systemId && it.targetSystemId == null }
        val defFleet = gameState?.fleets?.firstOrNull { it.empireId == defenderId && it.originSystemId == systemId && it.targetSystemId == null }
        val sys = gameState?.systems?.firstOrNull { it.id == systemId }
        val isNebula = sys?.nebula == true
        val rawAtkShips = atkFleet?.ships?.filter { isWarship(it.designId) }.orEmpty()
        if (rawAtkShips.isEmpty()) return null

        val atkFormation = atkFleet?.formation ?: BattleFormation.STANDARD
        val atkAdmiral = atkEmp?.leaders?.firstOrNull { it.id == atkFleet?.admiralId && it.role == LeaderRole.ADMIRAL }
        val govCombat = if (atkEmp?.government == GovernmentType.AUTOCRACY) 0.20 else 0.0
        // Roadmap 3.9: Admiral's Flagship adds a flat +10% fleet attack.
        val admiralBonus = (atkAdmiral?.bonusVal ?: 0.0) * (1.0 + ((atkAdmiral?.level ?: 1) - 1) * 0.2) + (if (atkAdmiral?.equippedItem == LeaderItem.ADMIRALS_FLAGSHIP) 0.10 else 0.0)
        val atkMod = 1.0 + (atkEmp?.bonuses?.combat ?: 0.0) + govCombat + admiralBonus + (if (atkFormation == BattleFormation.WEDGE) 0.20 else 0.0) + (if (atkEmp?.antaresTech == true) 0.10 else 0.0) +
            (atkEmp?.let { techCount(it, "weap_4", "weap_6", "weap_12", "weap_13", "weap_14", "weap_25", "weap_28", "weap_29", "comp_13", "comp_20") * 0.08 + (if (hasArtifact(it, "art_warcode")) 0.10 else 0.0) } ?: 0.0) +
            (atkAdmiral?.talents?.count { it == LeaderTalent.GUNNERY } ?: 0) * 0.10
        val atkDefMod = 1.0 + (if (atkFormation == BattleFormation.PHALANX) 0.25 else 0.0) + (if (atkEmp?.race == RaceId.VALKYRIA_ORDER) 0.10 else 0.0)
        val atkSpdBonus = (if (atkFormation == BattleFormation.FLANK) 1 else 0) + (if (atkAdmiral != null) 1 else 0) + (atkAdmiral?.talents?.count { it == LeaderTalent.RAIDER } ?: 0)
        val atkShieldMod = 1.0 + (atkEmp?.bonuses?.shieldBonus ?: 0.0) +
            (atkEmp?.let { techCount(it, "field_5", "field_6", "field_10", "field_21") * 0.20 + (if (hasArtifact(it, "art_shieldgen")) 0.15 else 0.0) } ?: 0.0) +
            (atkAdmiral?.talents?.count { it == LeaderTalent.SHIELDGRID } ?: 0) * 0.15 +
            (if (atkEmp?.race == RaceId.AETHERION) 0.10 else 0.0)

        val atkUnits = rawAtkShips.take(4).mapIndexed { idx, fs ->
            val custom = atkEmp?.customDesigns?.firstOrNull { it.id == fs.designId }
            // Roadmap 4.1: Plasma Torpedo ordnance = explosive splash damage.
            val explosive = custom?.components?.contains("weapon_plasma") == true
            val hull = custom?.hull ?: HullSize.entries.firstOrNull { it.name.equals(fs.designId, true) } ?: HullSize.DESTROYER
            val hullDef = GameData.SHIP_HULLS.getValue(hull)
            // Roadmap 5.2: racial hulls inherit their base class behavior.
            val hullClass = GameData.hullClassOf(hull)
            val vetMult = 1.0 + (fs.vetLevel * 0.12)
            // Roadmap 5.2: racial hulls carry built-in combat bonuses (custom designs already price them in).
            val baseHp = ((custom?.hp ?: (hullDef.hp + hullDef.bonusHp)) * vetMult).roundToInt()
            var baseAtk = custom?.attack ?: (hullDef.defaultSlots * 6 + hullDef.bonusAttack)
            // VALHALLA doctrine (roadmap #3): battleship/dreadnought firepower +15%.
            if (atkEmp?.race == RaceId.VALHALLA_ENGINES && (hullClass == HullSize.BATTLESHIP || hullClass == HullSize.DREADNOUGHT)) {
                baseAtk = (baseAtk * 1.15).roundToInt()
            }
            val baseDef = custom?.defense ?: (hullDef.defaultSlots * 4 + hullDef.bonusDefense)
            val maxShd = (30 * atkShieldMod + idx * 10).roundToInt()
            TacticalUnit(
                id = "atk_${idx + 1}",
                designId = fs.designId,
                name = "${custom?.name ?: hullDef.name} (${fs.count}x)" + if (explosive) " [AOE]" else "",
                empireId = attackerId,
                hull = hull,
                x = 1,
                y = (1 + (idx * 2)) % 7,
                hp = baseHp,
                maxHp = baseHp,
                shield = maxShd * 4,
                maxShield = maxShd,
                shieldFacings = formationShieldFacings(maxShd, facing = 1, atkFormation),
                facing = 1,
                empImmune = atkEmp?.race == RaceId.MECHANOID,
                shieldRegen = 10,
                attack = (baseAtk * atkMod * vetMult).roundToInt(),
                defense = (baseDef * atkDefMod).roundToInt(),
                range = if (hullClass == HullSize.DREADNOUGHT || hullClass == HullSize.BATTLESHIP) 5 else 4,
                speed = (if (hullClass == HullSize.SCOUT || hullClass == HullSize.DESTROYER) 3 else 2) + atkSpdBonus + (if (atkEmp?.race == RaceId.SOLARIX) 1 else 0),
                special = custom?.special ?: SpecialModule.NONE,
                damageType = if (explosive) DamageType.EXPLOSIVE else DamageType.STANDARD,
                pointDefense = if (custom?.special == SpecialModule.POINT_DEFENSE) 30 else 0,
                vetLevel = fs.vetLevel
            )
        }

        val defUnits = mutableListOf<TacticalUnit>()
        if (sys?.starbase != null) {
            defUnits.add(
                TacticalUnit(
                    id = "def_sb",
                    designId = "starbase",
                    name = sys.starbase.name,
                    empireId = defenderId,
                    hull = HullSize.BATTLESHIP,
                    x = 8,
                    y = 3,
                    hp = 140 + sys.starbase.level * 50,
                    maxHp = 140 + sys.starbase.level * 50,
                    shield = sys.starbase.shieldStrength * 4,
                    maxShield = sys.starbase.shieldStrength,
                    shieldFacings = spawnShieldFacings(
                        (sys.starbase.shieldStrength * (1.0 + (defEmp?.takeIf { it.race == RaceId.AEGIS_BASTION }?.bonuses?.shieldBonus ?: 0.0) +
                            (if (defEmp?.race == RaceId.AEGIS_BASTION) 0.40 else 0.0))).roundToInt().coerceAtLeast(10),
                        facing = 3
                    ),
                    shieldRegen = 15,
                    attack = sys.starbase.weaponPower,
                    defense = 30 + sys.starbase.level * 8,
                    range = 5,
                    speed = 0,
                    pointDefense = 20,
                    isStarbase = true
                )
            )
        }
        val defFormation = defFleet?.formation ?: BattleFormation.STANDARD
        val defAdmiral = defEmp?.leaders?.firstOrNull { it.id == defFleet?.admiralId && it.role == LeaderRole.ADMIRAL }
        val defMod = 1.0 + (defEmp?.bonuses?.combat ?: 0.0) + (if (defFormation == BattleFormation.WEDGE) 0.20 else 0.0) + (if (defEmp?.antaresTech == true) 0.10 else 0.0) +
            (defEmp?.let { techCount(it, "weap_4", "weap_6", "weap_12", "weap_13", "weap_14", "weap_25", "weap_28", "weap_29", "comp_13", "comp_20") * 0.08 + (if (hasArtifact(it, "art_warcode")) 0.10 else 0.0) } ?: 0.0) +
            (defAdmiral?.talents?.count { it == LeaderTalent.TACTICS } ?: 0) * 0.10
        val defDefMod = 1.0 + (if (defFormation == BattleFormation.PHALANX) 0.25 else 0.0) + (if (defEmp?.race == RaceId.VALKYRIA_ORDER) 0.10 else 0.0)
        val rawDefShips = defFleet?.ships?.filter { isWarship(it.designId) }.orEmpty()
        rawDefShips.take(3).forEachIndexed { idx, fs ->
            val custom = defEmp?.customDesigns?.firstOrNull { it.id == fs.designId }
            // Roadmap 4.1: Plasma Torpedo ordnance = explosive splash damage (defender spawn).
            val explosive = custom?.components?.contains("weapon_plasma") == true
            val hull = custom?.hull ?: HullSize.entries.firstOrNull { it.name.equals(fs.designId, true) } ?: HullSize.DESTROYER
            val hullDef = GameData.SHIP_HULLS.getValue(hull)
            // Roadmap 5.2: racial hulls inherit their base class behavior.
            val hullClass = GameData.hullClassOf(hull)
            // Roadmap 5.2: racial hulls carry built-in combat bonuses (custom designs already price them in).
            var baseAtk = custom?.attack ?: (hullDef.defaultSlots * 6 + hullDef.bonusAttack)
            // VALHALLA doctrine: +15% on capital hulls (defender spawn).
            if (defEmp?.race == RaceId.VALHALLA_ENGINES && (hullClass == HullSize.BATTLESHIP || hullClass == HullSize.DREADNOUGHT)) {
                baseAtk = (baseAtk * 1.15).roundToInt()
            }
            val baseDef = custom?.defense ?: (hullDef.defaultSlots * 4 + hullDef.bonusDefense)
            defUnits.add(
                TacticalUnit(
                    id = "def_${idx + 1}",
                    designId = fs.designId,
                    name = "${custom?.name ?: hullDef.name} (${fs.count}x)" + if (explosive) " [AOE]" else "",
                    empireId = defenderId,
                    hull = hull,
                    x = 7,
                    y = (1 + idx * 2) % 7,
                    hp = custom?.hp ?: (hullDef.hp + hullDef.bonusHp),
                    maxHp = custom?.hp ?: (hullDef.hp + hullDef.bonusHp),
                    shield = 120,
                    maxShield = 30,
                    shieldFacings = formationShieldFacings((30 * (1.0 + (defEmp?.bonuses?.shieldBonus ?: 0.0) + (defEmp?.let { techCount(it, "field_5", "field_6", "field_10", "field_21") * 0.20 + (if (hasArtifact(it, "art_shieldgen")) 0.15 else 0.0) } ?: 0.0) + (if (defEmp?.race == RaceId.AETHERION) 0.10 else 0.0))).roundToInt().coerceAtLeast(10), facing = 3, defFormation),
                    facing = 3,
                    empImmune = defEmp?.race == RaceId.MECHANOID,
                    damageType = if (explosive) DamageType.EXPLOSIVE else DamageType.STANDARD,
                    attack = (baseAtk * defMod).roundToInt(),
                    defense = (baseDef * defDefMod).roundToInt(),
                    range = if (hullClass == HullSize.DREADNOUGHT || hullClass == HullSize.BATTLESHIP) 5 else 4,
                    speed = if (hullClass == HullSize.SCOUT || hullClass == HullSize.DESTROYER) 3 else 2
                )
            )
        }
        val hasMissileBase = sys?.planets?.any { it.owner == defenderId && it.buildings.contains(BuildingType.MISSILE_BASE) } == true
        if (hasMissileBase) {
            defUnits.add(TacticalUnit("def_batt", "missile_base", "Orbital Missile Battery", defenderId, HullSize.CRUISER, 8, 2, 130, 130, 45, 45, 12, 40, 28, 5, 0, shieldFacings = List(4) { 45 }, isStarbase = true))
        }

        // Roadmap 2.3: Galactic Defense Force — a funded council flotilla sorties for a member
        // colony attacked by an outsider (sanctioned aggressors included). Deployment cost is
        // charged from the fund when the battle is committed (see commitGdfIntervention).
        val gdfSquad = if (gameState != null && gdfDefends(gameState.senate, defenderId, attackerId)) {
            val count = min(4, gameState.senate.gdfFund / GDF_UNIT_COST)
            (0 until count).map { idx ->
                TacticalUnit(
                    id = "def_gdf_${idx + 1}",
                    designId = "gdf_peacekeeper",
                    name = "GDF Peacekeeper",
                    empireId = defenderId,
                    hull = HullSize.CRUISER,
                    x = 6,
                    y = (2 + idx * 2) % 7,
                    hp = 120,
                    maxHp = 120,
                    shield = 80,
                    maxShield = 20,
                    shieldFacings = List(4) { 20 },
                    shieldRegen = 8,
                    attack = 25,
                    defense = 20,
                    range = 4,
                    speed = 2,
                    facing = 3
                )
            }
        } else emptyList()
        defUnits.addAll(gdfSquad)

        val gdfNote = if (gdfSquad.isNotEmpty()) " The Galactic Defense Force sorties ${gdfSquad.size} peacekeepers to shield the colony!" else ""
        val nebNote = if (isNebula) " Nebula interference (-15% accuracy) detected!" else ""
        if (defUnits.isEmpty()) {
            return CombatState(
                systemId = systemId,
                attackerEmpireId = attackerId,
                defenderEmpireId = defenderId,
                units = atkUnits,
                log = listOf("Tactical combat initiated (${atkFormation.displayName}).$nebNote", "No defenders in orbit: the system lies open."),
                turn = 1,
                isNebula = isNebula,
                isFinished = true,
                winner = attackerId
            )
        }
        return CombatState(
            systemId = systemId,
            attackerEmpireId = attackerId,
            defenderEmpireId = defenderId,
            units = atkUnits + defUnits,
            log = listOf(
                "Tactical combat initiated (${atkFormation.displayName}).$nebNote$gdfNote",
                "Tap cyan cells to MOVE, or tap enemy hulls to FIRE."
            ),
            turn = 1,
            isNebula = isNebula
        )
    }

    fun retreatFromCombat(combat: CombatState, retreatingEmpireId: String): CombatState {
        if (combat.isFinished) return combat
        val opponent = if (retreatingEmpireId == combat.attackerEmpireId) combat.defenderEmpireId else combat.attackerEmpireId
        return combat.copy(
            isFinished = true,
            winner = opponent,
            retreatedEmpireId = retreatingEmpireId,
            log = combat.log + "T${combat.turn}: [RETREAT] The retreating squadrons break contact — surviving hulls disengage from ${combat.systemId}."
        )
    }

    fun moveTacticalUnit(combat: CombatState, unitId: String, targetX: Int, targetY: Int): CombatState {
        if (combat.isFinished) return combat
        val unit = combat.units.firstOrNull { it.id == unitId } ?: return combat
        if (unit.hasMoved) {
            return combat.copy(log = combat.log + "${unit.name}: Movement already used this turn.")
        }
        if (unit.empStunned) {
            return combat.copy(log = combat.log + "${unit.name}: Cannot move while EMP-stunned.")
        }
        if (unit.speed <= 0) {
            return combat.copy(log = combat.log + "${unit.name}: This hull has no movement speed.")
        }
        if (targetX !in 0..9 || targetY !in 0..6) {
            return combat.copy(log = combat.log + "${unit.name}: Movement target outside the tactical grid.")
        }
        if (combat.units.any { it.x == targetX && it.y == targetY }) {
            return combat.copy(log = combat.log + "${unit.name}: Movement cell ($targetX, $targetY) is occupied.")
        }

        val dist = max(abs(targetX - unit.x), abs(targetY - unit.y))
        if (dist > unit.speed) {
            return combat.copy(log = combat.log + "${unit.name}: Target out of movement range (Dist $dist > SPD ${unit.speed}).")
        }

        val newFacing = facingIndexToward(unit.x, unit.y, targetX, targetY)
        val updated = combat.units.map {
            if (it.id == unitId) it.copy(x = targetX, y = targetY, facing = newFacing, hasMoved = true) else it
        }
        return combat.copy(
            units = updated,
            log = combat.log + "${unit.name} maneuvered to ($targetX, $targetY), facing ${facingName(newFacing)}."
        )
    }

    fun activateOverdrive(combat: CombatState, unitId: String): CombatState {
        if (combat.isFinished) return combat
        val unit = combat.units.firstOrNull { it.id == unitId } ?: return combat
        if (unit.overdriveUsed || unit.empStunned) return combat
        val updated = combat.units.map {
            if (it.id == unitId) it.copy(
                overdriveUsed = true,
                speed = it.speed + 2,
                attack = (it.attack * 1.25).roundToInt(),
                shield = facingsOf(it).sum(),
                shieldFacings = facingsOf(it).map { f -> min(shieldCapFor(it, facingsOf(it).indexOf(f)), f + 15) }
            ) else it
        }
        return combat.copy(
            units = updated,
            log = combat.log + "${unit.name} engaged REACTOR OVERDRIVE (+2 SPD, +25% ATK, +15 SHD)!"
        )
    }

    /** Free rotation once per round: repositions the shield arcs. */
    fun rotateTacticalUnit(combat: CombatState, unitId: String, clockwise: Boolean): CombatState {
        if (combat.isFinished) return combat
        val unit = combat.units.firstOrNull { it.id == unitId } ?: return combat
        if (unit.hasRotated || unit.empStunned) return combat
        val newFacing = if (clockwise) (unit.facing + 1) % 4 else (unit.facing + 3) % 4
        val updated = combat.units.map {
            if (it.id == unitId) it.copy(facing = newFacing, hasRotated = true) else it
        }
        return combat.copy(
            units = updated,
            log = combat.log + "${unit.name} turned ${facingName(newFacing)} — shields realigned."
        )
    }

    fun resolveTacticalAttack(combat: CombatState, attackerUnitId: String, targetUnitId: String): CombatState {
        val attacker = combat.units.firstOrNull { it.id == attackerUnitId } ?: return combat
        val defender = combat.units.firstOrNull { it.id == targetUnitId } ?: return combat
        if (attacker.empireId == defender.empireId || attacker.hasActed || attacker.empStunned) return combat

        val dist = max(abs(attacker.x - defender.x), abs(attacker.y - defender.y))
        if (dist > attacker.range) {
            return combat.copy(log = combat.log + "${attacker.name}: Target out of range (Dist $dist > Rng ${attacker.range}). Move closer!")
        }

        if (defender.special == SpecialModule.CLOAKING && engineRandom.nextFloat() < 0.25f) {
            val unitsAfterMiss = combat.units.map { if (it.id == attackerUnitId) it.copy(hasActed = true) else it }
            return combat.copy(
                units = unitsAfterMiss,
                log = combat.log + "${defender.name}'s Phase Cloak evaded ${attacker.name}'s volley!",
                lastBeamFromX = attacker.x,
                lastBeamFromY = attacker.y,
                lastBeamToX = defender.x,
                lastBeamToY = defender.y
            )
        }

        val bonusMod = if (attacker.special == SpecialModule.PLANETARY_BOMBS) 1.25 else 1.0
        val nebulaMod = if (combat.isNebula) 0.85 else 1.0
        val pdReduction = if (defender.pointDefense > 0) 0.72 else 1.0
        val rawDmg = max(12, (((attacker.attack * bonusMod * nebulaMod) - defender.defense / 3.0) * pdReduction).roundToInt())
        val hitFacing = facingIndexToward(defender.x, defender.y, attacker.x, attacker.y)
        val damaged = absorbFacingDamage(defender, attacker.x, attacker.y, rawDmg)
        val absorbed = min(facingsOf(defender)[hitFacing], rawDmg)
        val hullDmg = rawDmg - absorbed
        val remainingHp = max(0, damaged.hp - hullDmg)
        val stunApplied = attacker.special == SpecialModule.EMP_PULSE && !defender.empImmune

        // Roadmap 4.1: EXPLOSIVE ordnance (Plasma Torpedo designs) splashes onto enemy
        // hulls adjacent to the primary target at 35% of the volley (shields still absorb).
        val splashDmg = if (attacker.damageType == DamageType.EXPLOSIVE) max(4, (rawDmg * 0.35).roundToInt()) else 0
        val splashResults = if (attacker.damageType == DamageType.EXPLOSIVE) combat.units.mapNotNull { u ->
            if (u.id == targetUnitId || u.empireId != defender.empireId ||
                max(abs(u.x - defender.x), abs(u.y - defender.y)) != 1
            ) null
            else {
                val shielded = absorbFacingDamage(u, defender.x, defender.y, splashDmg)
                val vFacing = facingIndexToward(u.x, u.y, defender.x, defender.y)
                val vAbsorbed = min(facingsOf(u)[vFacing], splashDmg)
                val vHp = max(0, u.hp - (splashDmg - vAbsorbed))
                u.id to (if (vHp > 0) shielded.copy(hp = vHp) else null)
            }
        }.toMap() else emptyMap<String, TacticalUnit?>()

        var updatedUnits = combat.units.mapNotNull { u ->
            when {
                u.id == targetUnitId -> if (remainingHp > 0) {
                    damaged.copy(hp = remainingHp, empStunned = stunApplied || u.empStunned)
                } else null
                u.id == attackerUnitId -> u.copy(hasActed = true)
                splashResults.containsKey(u.id) -> splashResults[u.id]
                else -> u
            }
        }
        val pdTag = if (defender.pointDefense > 0) " [PD Flak]" else ""
        val stunTxt = if (stunApplied && remainingHp > 0) " [EMP STUNNED!]" else ""
        val splashTxt = if (splashResults.isNotEmpty()) " [SPLASH $splashDmg → ${splashResults.size} hull(s)]" else ""
        val newLog = combat.log + "T${combat.turn}: ${attacker.name} hits ${defender.name} ($absorbed SHD ${facingName(hitFacing)}, $hullDmg HP)$pdTag$stunTxt$splashTxt."
        val attackersLeft = updatedUnits.any { it.empireId == combat.attackerEmpireId }
        val defendersLeft = updatedUnits.any { it.empireId == combat.defenderEmpireId }

        val winner = when {
            !defendersLeft -> combat.attackerEmpireId
            !attackersLeft -> combat.defenderEmpireId
            else -> null
        }

        return combat.copy(
            units = updatedUnits,
            log = newLog,
            isFinished = winner != null,
            winner = winner,
            lastBeamFromX = attacker.x,
            lastBeamFromY = attacker.y,
            lastBeamToX = defender.x,
            lastBeamToY = defender.y,
            lastActionType = when {
                splashResults.isNotEmpty() -> "SPLASH"
                stunApplied -> "EMP"
                else -> "BEAM"
            }
        )
    }

    /** Ends the player's battle turn: every unit of the opposing side then moves and fires once. */
    fun endTacticalTurn(combat: CombatState, playerEmpireId: String): CombatState {
        if (combat.isFinished) return combat
        // The side the player fights on acts by hand; the other side is run from here, whichever it is.
        val playerIsAttacker = playerEmpireId == combat.attackerEmpireId
        val aiSide = if (playerIsAttacker) combat.defenderEmpireId else combat.attackerEmpireId
        val playerSide = if (playerIsAttacker) combat.attackerEmpireId else combat.defenderEmpireId
        var units = combat.units.map { u ->
            val regenHp = if (u.special == SpecialModule.REPAIR_BOTS) min(u.maxHp, u.hp + 18) else u.hp
            regenFacings(u).copy(hp = regenHp, hasActed = false, hasMoved = false, hasRotated = false, empStunned = false)
        }.toMutableList()
        val newLogs = combat.log.toMutableList()

        val enemies = units.filter { it.empireId == aiSide }
        for (enemy in enemies) {
            val targets = units.filter { it.empireId == playerSide }
            if (targets.isEmpty()) break
            val target = targets.minByOrNull { max(abs(it.x - enemy.x), abs(it.y - enemy.y)) } ?: break
            var currentEnemy = units.firstOrNull { it.id == enemy.id } ?: continue
            var dist = max(abs(target.x - currentEnemy.x), abs(target.y - currentEnemy.y))

            if (dist > currentEnemy.range && currentEnemy.speed > 0) {
                val dx = (target.x - currentEnemy.x).coerceIn(-currentEnemy.speed, currentEnemy.speed)
                val dy = (target.y - currentEnemy.y).coerceIn(-currentEnemy.speed, currentEnemy.speed)
                val nx = (currentEnemy.x + dx).coerceIn(0, 9)
                val ny = (currentEnemy.y + dy).coerceIn(0, 6)
                if (units.none { it.x == nx && it.y == ny }) {
                    currentEnemy = currentEnemy.copy(x = nx, y = ny, facing = facingIndexToward(currentEnemy.x, currentEnemy.y, nx, ny))
                    units = units.map { if (it.id == currentEnemy.id) currentEnemy else it }.toMutableList()
                    dist = max(abs(target.x - currentEnemy.x), abs(target.y - currentEnemy.y))
                }
            }

            if (dist <= currentEnemy.range) {
                val pdMult = if (target.pointDefense > 0) 0.72 else 1.0
                val rawDmg = max(10, ((currentEnemy.attack - target.defense / 3) * pdMult).roundToInt())
                val hitFacing = facingIndexToward(target.x, target.y, currentEnemy.x, currentEnemy.y)
                val damaged = absorbFacingDamage(target, currentEnemy.x, currentEnemy.y, rawDmg)
                val absorbed = min(facingsOf(target)[hitFacing], rawDmg)
                val hullDmg = rawDmg - absorbed
                val nextHp = max(0, damaged.hp - hullDmg)
                // Roadmap 4.1: AI explosive volleys splash onto player units adjacent to the target.
                val splashDmg = if (currentEnemy.damageType == DamageType.EXPLOSIVE) max(4, (rawDmg * 0.35).roundToInt()) else 0
                val splashResults = if (currentEnemy.damageType == DamageType.EXPLOSIVE) units.mapNotNull { u ->
                    if (u.id == target.id || u.empireId != target.empireId ||
                        max(abs(u.x - target.x), abs(u.y - target.y)) != 1
                    ) null
                    else {
                        val shielded = absorbFacingDamage(u, target.x, target.y, splashDmg)
                        val vFacing = facingIndexToward(u.x, u.y, target.x, target.y)
                        val vAbsorbed = min(facingsOf(u)[vFacing], splashDmg)
                        val vHp = max(0, u.hp - (splashDmg - vAbsorbed))
                        u.id to (if (vHp > 0) shielded.copy(hp = vHp) else null)
                    }
                }.toMap() else emptyMap<String, TacticalUnit?>()
                units = units.mapNotNull { u ->
                    when {
                        u.id == target.id -> if (nextHp > 0) damaged.copy(hp = nextHp) else null
                        splashResults.containsKey(u.id) -> splashResults[u.id]
                        else -> u
                    }
                }.toMutableList()
                val splashTxt = if (splashResults.isNotEmpty()) " [SPLASH $splashDmg → ${splashResults.size} hull(s)]" else ""
                newLogs.add("Enemy ${currentEnemy.name} fires on ${target.name} ($absorbed SHD ${facingName(hitFacing)}, $hullDmg HP)$splashTxt!")
            }
        }

        val attackersLeft = units.any { it.empireId == combat.attackerEmpireId }
        val defendersLeft = units.any { it.empireId == combat.defenderEmpireId }
        val winner = when {
            !defendersLeft -> combat.attackerEmpireId
            !attackersLeft -> combat.defenderEmpireId
            else -> null
        }

        return combat.copy(
            units = units,
            log = newLogs,
            turn = combat.turn + 1,
            isFinished = winner != null,
            winner = winner,
            lastBeamFromX = null,
            lastBeamFromY = null,
            lastBeamToX = null,
            lastBeamToY = null
        )
    }

    fun applyOrbitalBombardment(invasion: InvasionState): InvasionState {
        if (invasion.isFinished || !invasion.bombardmentAvailable) return invasion
        val shieldBreak = min(invasion.shieldRemaining, engineRandom.nextInt(30, 50))
        val garrisonKills = engineRandom.nextInt(2, 5)
        val nextDef = max(1, invasion.defenderTroops - garrisonKills)
        return invasion.copy(
            shieldRemaining = invasion.shieldRemaining - shieldBreak,
            defenderTroops = nextDef,
            bombardmentAvailable = false,
            log = invasion.log + "Orbital Bombardment reduced shield by $shieldBreak and eliminated $garrisonKills garrison divisions!"
        )
    }

    fun resolveInvasionRound(invasion: InvasionState): InvasionState {
        if (invasion.isFinished) return invasion
        if (invasion.shieldRemaining > 0) {
            val shieldDmg = when (invasion.tactic) {
                InvasionTactic.BLITZ -> engineRandom.nextInt(25, 42)
                InvasionTactic.SIEGE -> engineRandom.nextInt(18, 28)
                InvasionTactic.STANDARD -> engineRandom.nextInt(20, 35)
            }
            val nextShield = max(0, invasion.shieldRemaining - shieldDmg)
            val loss = if (invasion.tactic == InvasionTactic.SIEGE) 1 else engineRandom.nextInt(1, 3)
            val nextAttacker = max(0, invasion.attackerTroops - loss)
            return invasion.copy(
                shieldRemaining = nextShield,
                attackerTroops = nextAttacker,
                log = invasion.log + "[${invasion.tactic.displayName}] hammered planetary shield ($nextShield left); lost $loss squadrons.",
                isFinished = nextAttacker == 0,
                success = false
            )
        }

        val attackLoss = when (invasion.tactic) {
            InvasionTactic.BLITZ -> engineRandom.nextInt(2, 5)
            InvasionTactic.SIEGE -> engineRandom.nextInt(1, 2)
            InvasionTactic.STANDARD -> engineRandom.nextInt(1, 4)
        } - if (invasion.equipmentBc >= 400) 1 else 0
        val defendLoss = when (invasion.tactic) {
            InvasionTactic.BLITZ -> engineRandom.nextInt(3, 7)
            InvasionTactic.SIEGE -> engineRandom.nextInt(2, 4)
            InvasionTactic.STANDARD -> engineRandom.nextInt(2, 6)
        }

        val newAttacker = max(0, invasion.attackerTroops - attackLoss)
        val newDefender = max(0, invasion.defenderTroops - defendLoss)
        val newLog = invasion.log + "[${invasion.tactic.displayName}] Neutralized $defendLoss garrison troops, lost $attackLoss divisions."

        val finished = newDefender == 0 || newAttacker == 0
        return invasion.copy(
            attackerTroops = newAttacker,
            defenderTroops = newDefender,
            log = newLog,
            isFinished = finished,
            success = newDefender == 0
        )
    }
}
