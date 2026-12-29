package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Roadmap 5.5: racial espionage special — pheromone tracking vs biological empires.
 * Roadmap 5.6: racial colony buildings — one exclusive structure per race.
 * Roadmap 3.9: leader items — equippable role items with passive bonuses.
 */
class RacialContentTest {

    private fun newGame(race: RaceId): GameState {
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(
            race,
            GameSettings(aiCount = 3, randomEventsEnabled = false, enableCrisis = false)
        )
        engineRandom = Random
        return state
    }

    private fun empire(id: String, race: RaceId, category: RaceCategory): Empire = Empire(
        id = id, name = id, race = race, category = category, leader = "L", colorHex = 0L,
        isPlayer = false, bc = 100
    )

    // ---- 5.5 Racial espionage special --------------------------------------------

    @Test
    fun `espionage special applies only against biological targets`() {
        val bioTarget = empire("bio", RaceId.TERRAN, RaceCategory.BIOLOGICAL)
        val mechTarget = empire("mech", RaceId.MECHANOID, RaceCategory.MECHANICAL)
        val semiTarget = empire("semi", RaceId.SYNAPSE_HIVE, RaceCategory.SEMI_MECHANICAL)

        // Swarm spies gain the full bonus against BIOLOGICAL empires.
        assertEquals(0.15, GameEngine.espionageSpecialBonus(RaceId.KLACKON, bioTarget))
        assertEquals(0.15, GameEngine.espionageSpecialBonus(RaceId.MYKORRHIZA, bioTarget))
        assertEquals(0.15, GameEngine.espionageSpecialBonus(RaceId.SYNAPSE_HIVE, bioTarget))
        assertEquals(0.15, GameEngine.espionageSpecialBonus(RaceId.VESPERA, bioTarget))
        // No bonus against MECHANICAL or SEMI_MECHANICAL counter-intel.
        assertEquals(0.0, GameEngine.espionageSpecialBonus(RaceId.KLACKON, mechTarget))
        assertEquals(0.0, GameEngine.espionageSpecialBonus(RaceId.VESPERA, semiTarget))
        // Races without the special get nothing even vs biological targets.
        assertEquals(0.0, GameEngine.espionageSpecialBonus(RaceId.TERRAN, bioTarget))
        assertEquals(0.0, GameEngine.espionageSpecialBonus(RaceId.ZEEDIAN, bioTarget))
        // Vanished target empire: no bonus.
        assertEquals(0.0, GameEngine.espionageSpecialBonus(RaceId.KLACKON, null))
    }

    // ---- 5.6 Racial colony buildings ---------------------------------------------

    @Test
    fun `every race has its exclusive colony building`() {
        val nonCustomRaces = RaceId.entries.filter { it != RaceId.CUSTOM }
        for (race in nonCustomRaces) {
            assertTrue(
                GameData.BUILDINGS.values.any { it.requiredRace == race },
                "missing exclusive colony building for $race"
            )
        }
        // Exactly one racial building per race, none wasted on duplicates.
        val locked = GameData.BUILDINGS.values.mapNotNull { it.requiredRace }
        assertEquals(nonCustomRaces.size, locked.size, "one racial building per non-custom race")
        assertEquals(locked.distinct().size, locked.size, "racial buildings must not share a race")
        // Racial locks never point at CUSTOM.
        assertTrue(locked.none { it == RaceId.CUSTOM })
    }

    @Test
    fun `canEmpireBuild truth table for racial and generic buildings`() {
        val sylvari = empire("syl", RaceId.SYLVARI, RaceCategory.BIOLOGICAL)
        val klackon = empire("kla", RaceId.KLACKON, RaceCategory.BIOLOGICAL)
        val garden = GameData.BUILDINGS.values.first { it.requiredRace == RaceId.SYLVARI }
        val factory = GameData.BUILDINGS.getValue(BuildingType.FACTORY)

        // Own race: allowed. Foreign race: forbidden. Generic: always allowed.
        assertTrue(GameData.canEmpireBuild(sylvari, garden))
        assertFalse(GameData.canEmpireBuild(klackon, garden))
        assertNull(factory.requiredRace)
        assertTrue(GameData.canEmpireBuild(sylvari, factory))
        assertTrue(GameData.canEmpireBuild(klackon, factory))
        // No generic building is accidentally race-locked.
        for (building in GameData.BUILDINGS.values) {
            if (building.requiredRace == null) {
                assertTrue(GameData.canEmpireBuild(sylvari, building), "${building.id} must stay universal")
            }
        }
    }

    // ---- 3.9 Leader items ---------------------------------------------------------

    @Test
    fun `leader item boosts governor production`() {
        fun buildProgressAfterTurn(item: LeaderItem?): Int {
            val state = newGame(RaceId.TERRAN)
                .copy(activeEvent = null, pendingProposal = null)
            val player = state.empires.first { it.isPlayer }
            val home = state.systems.flatMap { it.planets }.first { it.owner == player.id }
            val governor = Leader(
                id = "gov_item_test", name = "Test Governor", role = LeaderRole.GOVERNOR,
                level = 1, xp = 0, bonusDesc = "+25% Colony Production", bonusVal = 0.25,
                hireCostBc = 155, assignedTargetId = home.id, equippedItem = item
            )
            val pinned = state.copy(
                empires = state.empires.map { if (it.id == player.id) it.copy(leaders = listOf(governor)) else it },
                systems = state.systems.map { sys ->
                    sys.copy(planets = sys.planets.map { p ->
                        // Huge cost: the factory cannot finish, so progress measures raw production.
                        if (p.id == home.id) p.copy(currentBuild = BuildQueueItem(BuildItemType.BUILDING, BuildingType.FACTORY.name, 0, 1_000_000))
                        else p
                    })
                }
            )
            engineRandom = Random(1234)
            val after = GameEngine.processNextTurn(pinned).nextState
            engineRandom = Random
            val homeAfter = after.systems.flatMap { it.planets }.first { it.id == home.id }
            return homeAfter.currentBuild?.progress ?: -1
        }

        val withoutItem = buildProgressAfterTurn(null)
        val withSeal = buildProgressAfterTurn(LeaderItem.GOVERNORS_SEAL)
        assertTrue(withoutItem > 0, "governor production must accrue: $withoutItem")
        assertTrue(
            withSeal > withoutItem,
            "Governor's Seal must raise build progress: $withSeal vs $withoutItem"
        )
    }

    @Test
    fun `leader item boosts scientist research`() {
        fun researchProgressAfterTurn(item: LeaderItem?): Int {
            val state = newGame(RaceId.TERRAN)
                .copy(activeEvent = null, pendingProposal = null)
            val player = state.empires.first { it.isPlayer }
            val scientist = Leader(
                id = "sci_item_test", name = "Test Scientist", role = LeaderRole.SCIENTIST,
                level = 1, xp = 0, bonusDesc = "+25% Global Research Speed", bonusVal = 0.25,
                hireCostBc = 180, assignedTargetId = "empire_science", equippedItem = item
            )
            val withSci = state.copy(
                empires = state.empires.map { if (it.id == player.id) it.copy(leaders = listOf(scientist), currentTechId = "comp_1") else it }
            )
            engineRandom = Random(1234)
            val after = GameEngine.processNextTurn(withSci).nextState
            engineRandom = Random
            val empireAfter = after.empires.first { it.id == player.id }
            return empireAfter.techProgress["comp_1"] ?: 0
        }

        val withoutItem = researchProgressAfterTurn(null)
        val withCoat = researchProgressAfterTurn(LeaderItem.LAB_COAT)
        assertTrue(withoutItem > 0, "research must accrue: $withoutItem")
        assertTrue(
            withCoat > withoutItem,
            "Prototype Lab Coat must raise research progress: $withCoat vs $withoutItem"
        )
    }
}
