package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Roadmap 1.8: hull upgrade tiers (Heavy/Nova variants) for custom designs.
 * Roadmap 1.4: strategic resource gates on ship components.
 */
class HullTiersAndComponentGatesTest {

    @AfterTest
    fun resetRandom() {
        engineRandom = Random
    }

    private fun newGame(): GameState {
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(
            RaceId.TERRAN,
            GameSettings(aiCount = 3, randomEventsEnabled = false, enableCrisis = false)
        )
        return state
    }

    private fun gatedDesign(empireId: String): ShipDesign = ShipDesign(
        id = "design_gate",
        empireId = empireId,
        name = "Bulwark",
        hull = HullSize.DESTROYER,
        components = listOf("armor_neutronium", "armor_neutronium", "engine_nuclear"),
        attack = 0,
        defense = 150,
        hp = 230,
        speed = 2,
        cost = 70
    )

    private fun queueDesign(state: GameState, design: ShipDesign): GameState {
        val player = state.empires.first { it.isPlayer }
        val home = state.systems.flatMap { it.planets }.first { it.owner == player.id }
        return state.copy(
            empires = state.empires.map { emp ->
                if (emp.id == player.id) emp.copy(customDesigns = emp.customDesigns + design) else emp
            },
            systems = state.systems.map { sys ->
                sys.copy(
                    planets = sys.planets.map { p ->
                        if (p.id != home.id) p
                        else p.copy(currentBuild = BuildQueueItem(BuildItemType.SHIP, design.name, 0, 1, designId = design.id))
                    }
                )
            }
        )
    }

    /** Neutronium income for one turn: 2 per owned yielding colony (+1 if ultra rich). */
    private fun expectedNeutroniumGain(state: GameState, empireId: String): Int =
        state.systems.flatMap { it.planets }
            .filter { it.owner == empireId && it.rarityYield == "Neutronium" }
            .sumOf { 2 + (if (it.mineralRichness == MineralRichness.ULTRA_RICH) 1 else 0) }

    @Test
    fun `effectiveHull applies mk2 stats only with tech researched`() {
        val base = GameData.SHIP_HULLS.getValue(HullSize.DESTROYER)
        // Without hull_adv the tier is ignored and the base hull applies.
        assertEquals(base, GameData.effectiveHull(HullSize.DESTROYER, 2, emptySet()))
        assertEquals(listOf(1), GameData.availableHullTiers(HullSize.DESTROYER, emptySet()))

        val researched = setOf("hull_adv", "hull_nova")
        val mk2 = GameData.effectiveHull(HullSize.DESTROYER, 2, researched)
        assertEquals("Heavy Destroyer", mk2.name)
        assertEquals(125, mk2.hp)
        assertEquals(9, mk2.space)
        assertEquals(60, mk2.alloyCost)
        assertEquals(150, mk2.cost)
        val mk3 = GameData.effectiveHull(HullSize.DESTROYER, 3, researched)
        assertEquals("Nova Destroyer", mk3.name)
        assertEquals(180, mk3.hp)
        assertEquals(13, mk3.space)
        // mk3 locked away until hull_nova is researched.
        val advOnly = setOf("hull_adv")
        assertEquals(base, GameData.effectiveHull(HullSize.DESTROYER, 3, advOnly))
        assertEquals(listOf(1, 2), GameData.availableHullTiers(HullSize.DESTROYER, advOnly))
        assertEquals(listOf(1, 2, 3), GameData.availableHullTiers(HullSize.DESTROYER, researched))
        // Civilian hulls have no upgrade tiers.
        assertEquals(listOf(1), GameData.availableHullTiers(HullSize.COLONY_SHIP, researched))
    }

    @Test
    fun `hull tier raises alloy cost of custom design commissioning`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val design = ShipDesign(
            id = "design_t2", empireId = player.id, name = "Heavy Alpha", hull = HullSize.DESTROYER,
            components = listOf("armor_titanium"), attack = 0, defense = 30, hp = 110, speed = 2, cost = 105,
            hullTier = 2
        )
        val empire = player.copy(customDesigns = listOf(design))
        val item = BuildQueueItem(BuildItemType.SHIP, design.name, 0, design.cost, designId = design.id)

        // Without hull_adv researched the base hull price applies.
        assertEquals(35, GameEngine.alloyCostOf(item, empire))
        // With hull_adv researched the Heavy Destroyer frame costs its tier price.
        val withTech = empire.copy(researchedTechs = empire.researchedTechs + "hull_adv")
        assertEquals(60, GameEngine.alloyCostOf(item, withTech))
        // Tier 3 needs hull_nova on top of hull_adv.
        val novaDesign = design.copy(hullTier = 3)
        val novaItem = BuildQueueItem(BuildItemType.SHIP, novaDesign.name, 0, novaDesign.cost, designId = novaDesign.id)
        val novaEmpire = withTech.copy(customDesigns = listOf(novaDesign))
        assertEquals(35, GameEngine.alloyCostOf(novaItem, novaEmpire), "tier 3 without hull_nova falls back to the base frame")
        assertEquals(95, GameEngine.alloyCostOf(novaItem, novaEmpire.copy(researchedTechs = novaEmpire.researchedTechs + "hull_nova")))
    }

    @Test
    fun `ship with gated components consumes strategic resources on completion`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val prepared = queueDesign(state, gatedDesign(player.id))
        val gain = expectedNeutroniumGain(prepared, player.id)

        val after = GameEngine.processNextTurn(prepared).nextState
        val afterPlayer = after.empires.first { it.isPlayer }
        // 2x Neutronium Armor (resourceCost 2 each) are deducted on commissioning.
        assertEquals(player.neutronium + gain - 4, afterPlayer.neutronium, "neutronium spent on gated components")
        assertTrue(
            after.fleets.any { f -> f.empireId == player.id && f.ships.any { it.designId == "design_gate" } },
            "ship should be commissioned"
        )
    }

    @Test
    fun `insufficient strategic resources stall the ship`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val prepared = queueDesign(state, gatedDesign(player.id)).let {
            it.copy(empires = it.empires.map { emp -> if (emp.id == player.id) emp.copy(neutronium = 0) else emp })
        }
        val gain = expectedNeutroniumGain(prepared, player.id)

        val after = GameEngine.processNextTurn(prepared).nextState
        val afterPlayer = after.empires.first { it.isPlayer }
        // The ship stays in the yard; no neutronium is consumed (gain still flows in).
        assertEquals(gain, afterPlayer.neutronium, "nothing spent while stalled")
        assertFalse(
            after.fleets.any { f -> f.empireId == player.id && f.ships.any { it.designId == "design_gate" } },
            "ship must not be commissioned without resources"
        )
        assertTrue(
            after.lastTurnSummary.any { it.contains("waits for") && it.contains("Neutronium") },
            "stall message should mention Neutronium: ${after.lastTurnSummary}"
        )
        // The build item remains queued on the colony, fully assembled.
        val home = after.systems.flatMap { it.planets }.first { it.owner == player.id }
        assertEquals("design_gate", home.currentBuild?.designId)
        assertEquals(1, home.currentBuild?.cost)
    }

    @Test
    fun `empireHasResourceDeposit matches owned planets only`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val rival = state.empires.first { !it.isPlayer }
        val planets = listOf(
            Planet("p_own", "s1", "Ownhold", PlanetType.TERRAN, 10, MineralRichness.MODERATE, emptyList(), owner = player.id, rarityYield = "Neutronium"),
            Planet("p_rival", "s1", "Rivalhold", PlanetType.BARREN, 8, MineralRichness.POOR, emptyList(), owner = rival.id, rarityYield = "Xenon"),
            Planet("p_free", "s2", "Freeworld", PlanetType.TUNDRA, 6, MineralRichness.MODERATE, emptyList(), rarityYield = "Antimatter")
        )
        assertTrue(GameData.empireHasResourceDeposit(player.id, planets, "neutronium"))
        assertTrue(GameData.empireHasResourceDeposit(player.id, planets, "Neutronium"), "matching is case-insensitive")
        assertFalse(GameData.empireHasResourceDeposit(player.id, planets, "xenon"), "rival deposits do not count")
        assertFalse(GameData.empireHasResourceDeposit(player.id, planets, "antimatter"), "unclaimed deposits do not count")
        assertFalse(GameData.empireHasResourceDeposit(rival.id, planets, "neutronium"))
        assertTrue(GameData.empireHasResourceDeposit(rival.id, planets, "xenon"))
    }

    @Test
    fun `new hull tier techs exist in the construction tree`() {
        val hullAdv = GameData.TECHNOLOGIES.firstOrNull { it.id == "hull_adv" }
        val hullNova = GameData.TECHNOLOGIES.firstOrNull { it.id == "hull_nova" }
        assertTrue(hullAdv != null, "hull_adv tech must exist")
        assertTrue(hullNova != null, "hull_nova tech must exist")
        assertEquals(TechCategory.CONSTRUCTION, hullAdv!!.category)
        assertEquals(TechCategory.CONSTRUCTION, hullNova!!.category)
        assertEquals(listOf("const_3"), hullAdv.prereqs)
        assertEquals(listOf("hull_adv"), hullNova.prereqs)
        assertTrue(hullAdv.nameDe != null && hullAdv.descriptionDe != null, "German localization required")
        assertTrue(hullNova.nameDe != null && hullNova.descriptionDe != null, "German localization required")
    }
}
