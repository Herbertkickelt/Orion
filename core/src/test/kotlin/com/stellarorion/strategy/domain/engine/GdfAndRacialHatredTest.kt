package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Roadmap 5.4: racial hatred pairs open the campaign at war (first contact).
 * Roadmap 2.3: Galactic Defense Force — member levies, joint fund and intervention.
 */
class GdfAndRacialHatredTest {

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

    // ---- 5.4 Racial hatred: war at first contact --------------------------------

    @Test
    fun `racial hatred pairs start at war on first contact`() {
        val ids = listOf("draconis", "sylvari", "terran", "psilon")
        val races = mapOf(
            "draconis" to RaceId.DRACONIS,
            "sylvari" to RaceId.SYLVARI,
            "terran" to RaceId.TERRAN,
            "psilon" to RaceId.PSILON
        )
        val empires = ids.map { id ->
            Empire(
                id = id, name = id, race = races.getValue(id), leader = "L", colorHex = 0L,
                isPlayer = false, bc = 100,
                status = (ids - id).associate { it to DiplomaticStatus.PEACE },
                relations = (ids - id).associate { it to 50 }
            )
        }
        val logs = mutableListOf<String>()
        val out = GameEngine.applyRacialHatred(empires, logs, 1)

        // Hatred pair (Draconis <-> Sylvari): WAR both ways, relations floored at 10.
        assertEquals(DiplomaticStatus.WAR, out.first { it.id == "draconis" }.status["sylvari"])
        assertEquals(DiplomaticStatus.WAR, out.first { it.id == "sylvari" }.status["draconis"])
        assertTrue(out.first { it.id == "draconis" }.relations["sylvari"]!! <= 10)
        assertTrue(out.first { it.id == "sylvari" }.relations["draconis"]!! <= 10)
        // Neutral pair (Terran <-> Psilon) untouched.
        assertEquals(DiplomaticStatus.PEACE, out.first { it.id == "terran" }.status["psilon"])
        assertEquals(DiplomaticStatus.PEACE, out.first { it.id == "psilon" }.status["terran"])
        assertEquals(50, out.first { it.id == "terran" }.relations["psilon"])
        assertEquals(50, out.first { it.id == "psilon" }.relations["terran"])
        assertTrue(logs.any { it.contains("racial hatred") && it.contains("draconis") && it.contains("sylvari") })
    }

    @Test
    fun `createNewGame ignites lore enemy wars from turn one`() {
        // 27 of the 28 remaining races join, so at least one complete hatred pair
        // (Draconis<->Sylvari or Tachyon Corsairs<->Aegis Bastion) is guaranteed present.
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(
            RaceId.SYLVARI,
            GameSettings(aiCount = 27, randomEventsEnabled = false, enableCrisis = false, galaxySize = GalaxySize.MASSIVE)
        )
        engineRandom = Random
        val pairs = state.empires.flatMap { a ->
            state.empires.filter { b -> b.id != a.id && (a.race to b.race) in GameData.DIPLOMATIC_HATRED }.map { a to it }
        }
        assertTrue(pairs.isNotEmpty(), "the crowded galaxy must contain a racial hatred pair")
        pairs.forEach { (a, b) ->
            assertEquals(DiplomaticStatus.WAR, a.status[b.id])
            assertEquals(DiplomaticStatus.WAR, b.status[a.id])
            assertTrue(a.relations[b.id]!! <= 10, "${a.name} -> ${b.name} relations must floor at 10")
        }
    }

    // ---- 2.3 Galactic Defense Force ---------------------------------------------

    @Test
    fun `gdf levy accumulates fund each turn`() {
        val base = newGame(RaceId.TERRAN)
        var state = base.copy(senate = base.senate.copy(enactedLaws = base.senate.enactedLaws + "res_defense_force"))
        // Council membership: every empire pays (the crisis intruder stands outside; none
        // exists this early, and the senate never sanctions anyone within three turns).
        // Levy basis: colony counts as the turn opens — every payer contributes 2 + colonies.
        var expected = 0
        repeat(3) {
            val payers = state.empires.filter { it.id != "emp_crisis" && it.id !in state.senate.sanctionedEmpireIds }
            expected += payers.sumOf { 2 + GameEngine.colonyCountOf(state.systems, it.id) }
            state = GameEngine.processNextTurn(state).nextState
            assertEquals(expected, state.senate.gdfFund)
        }
    }

    @Test
    fun `gdf intervention spawns defenders and drains fund`() {
        val base = newGame(RaceId.TERRAN)
        val home = base.systems.first { s -> s.planets.any { it.owner == base.playerEmpireId } }
        val crisisFleet = Fleet(
            id = "fleet_crisis_1", empireId = "emp_crisis", x = home.x, y = home.y,
            originSystemId = home.id, targetSystemId = null, progress = 100, totalTurns = 1, currentTurn = 1,
            ships = listOf(FleetShip("dreadnought", 2))
        )
        val state = base.copy(
            empires = base.empires + Empire(
                id = "emp_crisis", name = "Void Purge Vanguard", race = RaceId.VALHALLA_ENGINES,
                leader = "Harbinger", colorHex = 0xFFFF0055, isPlayer = false, bc = 9999
            ),
            fleets = base.fleets + crisisFleet,
            senate = base.senate.copy(enactedLaws = listOf("res_defense_force"), gdfFund = 400)
        )
        val combat = GameEngine.createCombatState(home.id, "emp_crisis", base.playerEmpireId, state)
        assertNotNull(combat)
        val gdf = combat!!.units.filter { it.designId == "gdf_peacekeeper" }
        // 400 BC funds min(4, 400/50) peacekeepers, all fighting on the defender's side.
        assertEquals(4, gdf.size)
        assertTrue(gdf.all { it.empireId == base.playerEmpireId })
        assertTrue(combat!!.log.any { it.contains("Galactic Defense Force") })
        // Committing the battle pays units x 50 from the fund exactly once.
        val after = GameEngine.commitGdfIntervention(state, combat!!)
        assertEquals(400 - 4 * 50, after.senate.gdfFund)
        assertTrue(after.activeCombat?.gdfCharged == true)
        // Idempotent: re-committing the charged combat must not double-charge the fund.
        assertEquals(400 - 4 * 50, GameEngine.commitGdfIntervention(after, after.activeCombat!!).senate.gdfFund)
    }

    @Test
    fun `gdf stays neutral when both belligerents are members`() {
        val base = newGame(RaceId.TERRAN)
        val home = base.systems.first { s -> s.planets.any { it.owner == base.playerEmpireId } }
        val aiId = base.empires.first { !it.isPlayer }.id
        val raider = Fleet(
            id = "fleet_raider_1", empireId = aiId, x = home.x, y = home.y,
            originSystemId = home.id, targetSystemId = null, progress = 100, totalTurns = 1, currentTurn = 1,
            ships = listOf(FleetShip("cruiser", 3))
        )
        val state = base.copy(
            fleets = base.fleets + raider,
            senate = base.senate.copy(enactedLaws = listOf("res_defense_force"), gdfFund = 200)
        )
        val combat = GameEngine.createCombatState(home.id, aiId, base.playerEmpireId, state)
        assertNotNull(combat)
        // The flotilla never fires on its own financiers.
        assertEquals(0, combat!!.units.count { it.designId == "gdf_peacekeeper" })
        assertEquals(200, GameEngine.commitGdfIntervention(state, combat!!).senate.gdfFund)
    }

    @Test
    fun `gdf intervention requires law funds and a paying defender`() {
        fun senateWith(fund: Int, laws: List<String> = listOf("res_defense_force"), sanctioned: List<String> = emptyList()) =
            SenateState(gdfFund = fund, enactedLaws = laws, sanctionedEmpireIds = sanctioned)
        // Fund too small.
        assertFalse(GameEngine.gdfDefends(senateWith(49), "emp_player_1", "emp_crisis"))
        // Law not enacted.
        assertFalse(GameEngine.gdfDefends(senateWith(500, laws = emptyList()), "emp_player_1", "emp_crisis"))
        // Sanctioned defenders pay no levy and enjoy no protection.
        assertFalse(GameEngine.gdfDefends(senateWith(500, sanctioned = listOf("emp_player_1")), "emp_player_1", "emp_crisis"))
        // Outsider aggressor (crisis intruder): the flotilla sorties.
        assertTrue(GameEngine.gdfDefends(senateWith(500), "emp_player_1", "emp_crisis"))
        // Council member aggressor: the flotilla stays neutral.
        assertFalse(GameEngine.gdfDefends(senateWith(500), "emp_player_1", "emp_ai_1"))
        // Sanctioned aggressors lose that neutrality.
        assertTrue(GameEngine.gdfDefends(senateWith(500, sanctioned = listOf("emp_ai_1")), "emp_player_1", "emp_ai_1"))
    }
}
