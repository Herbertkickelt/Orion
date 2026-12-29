package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Roadmap 3.3: pirates raid unescorted trade lanes (3 turns halted income);
 * warships at an endpoint hunt the raiders.
 */
class TradePiracyTest {

    private fun empireWithRoute(raidTurns: Int = 0) = Empire(
        id = "emp_p", name = "Player", race = RaceId.TERRAN,
        leader = "L", colorHex = 0L, isPlayer = true, bc = 100,
        tradeRoutes = listOf(TradeRoute("route_1", "emp_p", "emp_r", 35, raidTurns))
    )

    private fun rivalEmpire() = Empire(
        id = "emp_r", name = "Rival", race = RaceId.PSILON,
        leader = "R", colorHex = 0L, isPlayer = false, bc = 100
    )

    private fun systems() = listOf(
        StarSystem(id = "sys_a", name = "Alpha", x = 0.3f, y = 0.3f, planets = listOf(
            Planet(id = "p_a", systemId = "sys_a", name = "Alpha", type = PlanetType.TERRAN, maxPopulation = 8, mineralRichness = MineralRichness.MODERATE, pops = emptyList(), owner = "emp_p")
        )),
        StarSystem(id = "sys_b", name = "Beta", x = 0.7f, y = 0.7f, planets = listOf(
            Planet(id = "p_b", systemId = "sys_b", name = "Beta", type = PlanetType.TERRAN, maxPopulation = 8, mineralRichness = MineralRichness.MODERATE, pops = emptyList(), owner = "emp_r")
        ))
    )

    @Test
    fun `raid countdown ticks down each turn`() {
        engineRandom = Random(1)
        val empires = listOf(empireWithRoute(raidTurns = 2), rivalEmpire())
        val after = GameEngine.processTradeRaids(empires, systems(), emptyList(), 5, mutableListOf())
        assertEquals(1, after.first { it.id == "emp_p" }.tradeRoutes.first().raidTurns)
    }

    @Test
    fun `escorted lanes are never raided`() {
        engineRandom = Random(7)
        val escorts = listOf(
            Fleet(
                id = "f_esc", empireId = "emp_p", x = 0.3f, y = 0.3f,
                originSystemId = "sys_a", targetSystemId = null, progress = 100, totalTurns = 1, currentTurn = 1,
                ships = listOf(FleetShip("destroyer", 2))
            )
        )
        repeat(50) {
            val after = GameEngine.processTradeRaids(listOf(empireWithRoute(), rivalEmpire()), systems(), escorts, 5, mutableListOf())
            assertEquals(0, after.first { it.id == "emp_p" }.tradeRoutes.first().raidTurns, "escorts must prevent raids")
            engineRandom = Random(it + 100)
        }
    }

    @Test
    fun `unescorted lanes can be raided and log it`() {
        // Find a seed that actually rolls under 8%.
        for (seed in 0 until 200) {
            engineRandom = Random(seed)
            val logs = mutableListOf<String>()
            val after = GameEngine.processTradeRaids(listOf(empireWithRoute(), rivalEmpire()), systems(), emptyList(), 5, logs)
            val route = after.first { it.id == "emp_p" }.tradeRoutes.first()
            if (route.raidTurns == 3) {
                assertTrue(logs.any { it.contains("PIRACY") })
                return
            }
        }
        throw AssertionError("no raid in 200 seeds — chance logic broken")
    }
}
