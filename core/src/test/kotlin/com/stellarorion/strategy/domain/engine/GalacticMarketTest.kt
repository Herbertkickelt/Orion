package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Roadmap 3.4: galactic market prices fluctuate with war/crisis demand.
 * Roadmap 3.5: black market delivers +30% cargo at -10 relations.
 */
class GalacticMarketTest {

    private fun newGame(): GameState {
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(
            RaceId.TERRAN,
            GameSettings(aiCount = 3, randomEventsEnabled = false, enableCrisis = false)
        )
        engineRandom = Random
        return state
    }

    @Test
    fun `buy at par prices moves bc and stock`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val result = GameEngine.tradeMarketResource(state, player.id, "alloys", buy = true)
        assertTrue(result.ok, result.message)
        val after = result.state.empires.first { it.isPlayer }
        assertEquals(player.bc - 80, after.bc, "par cost 80 BC")
        assertEquals(player.alloys + 40, after.alloys, "par quantity 40")
    }

    @Test
    fun `buying one resource does not duplicate the others`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val result = GameEngine.tradeMarketResource(state, player.id, "neutronium", buy = true)
        assertTrue(result.ok, result.message)
        val after = result.state.empires.first { it.isPlayer }
        val qty = GameEngine.MARKET_BASE.getValue("neutronium").third
        assertEquals(player.neutronium + qty, after.neutronium, "the purchased resource arrives")
        assertEquals(player.alloys, after.alloys, "alloys must not be duplicated")
        assertEquals(player.xenon, after.xenon, "xenon must stay untouched")
        assertEquals(player.antimatter, after.antimatter, "antimatter must stay untouched")

        // Same invariant on the black market branch.
        val black = GameEngine.tradeMarketResource(result.state, player.id, "neutronium", buy = true, blackMarket = true)
        assertTrue(black.ok, black.message)
        val blackAfter = black.state.empires.first { it.isPlayer }
        assertEquals(after.alloys, blackAfter.alloys, "black market buys must not duplicate alloys either")
        assertEquals(after.xenon, blackAfter.xenon)
        assertEquals(after.antimatter, blackAfter.antimatter)
    }

    @Test
    fun `insufficient funds are rejected without state change`() {
        val state = newGame()
        val broke = state.copy(empires = state.empires.map { if (it.isPlayer) it.copy(bc = 10) else it })
        val player = broke.empires.first { it.isPlayer }
        val result = GameEngine.tradeMarketResource(broke, player.id, "antimatter", buy = true)
        assertFalse(result.ok)
        assertEquals(broke, result.state)
    }

    @Test
    fun `selling requires stock and pays current revenue`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val result = GameEngine.tradeMarketResource(state, player.id, "xenon", buy = false)
        assertTrue(result.ok, result.message)
        val after = result.state.empires.first { it.isPlayer }
        assertEquals(player.xenon - 10, after.xenon)
        assertEquals(player.bc + 90, after.bc, "par revenue 90 BC")
    }

    @Test
    fun `black market delivers 30 percent more cargo and costs relations`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val rivalBefore = state.empires.first { !it.isPlayer }
        val result = GameEngine.tradeMarketResource(state, player.id, "alloys", buy = true, blackMarket = true)
        assertTrue(result.ok, result.message)
        val after = result.state.empires.first { it.isPlayer }
        assertEquals(player.alloys + 52, after.alloys, "40 * 1.3 = 52")
        assertEquals(player.bc - 80, after.bc, "same market price")
        val rivalAfter = result.state.empires.first { !it.isPlayer }
        assertEquals((rivalBefore.relations[player.id] ?: 50) - 10, rivalAfter.relations[player.id] ?: 50, "opinion -10")
    }

    @Test
    fun `black market rejects sell orders`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val result = GameEngine.tradeMarketResource(state, player.id, "alloys", buy = false, blackMarket = true)
        assertFalse(result.ok)
    }

    @Test
    fun `war demand inflates alloy and antimatter prices`() {
        var state = newGame()
        // Put every AI at war with the player: warPairs > 0.
        state = state.copy(empires = state.empires.map { emp ->
            if (emp.isPlayer) emp.copy(status = state.empires.filter { !it.isPlayer }.associate { it.id to DiplomaticStatus.WAR })
            else emp.copy(status = emp.status + (state.playerEmpireId to DiplomaticStatus.WAR))
        })
        repeat(3) {
            state = GameEngine.processNextTurn(state).nextState
            state = state.copy(
                activeEvent = null,
                pendingProposal = null,
                storyArc = state.storyArc.copy(completed = true)
            )
        }
        assertTrue(state.market.mod("alloys") > 1.01, "war demand should lift alloys: ${state.market.mod("alloys")}")
        assertTrue(state.market.mod("antimatter") > state.market.mod("xenon"), "war goods outpace luxury goods")
    }
}
