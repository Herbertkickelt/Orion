package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Roadmap 3.2: luxury resources on planets grant empire-wide passives.
 */
class LuxuryResourcesTest {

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
    fun `galaxy scatters luxury yields deterministically`() {
        val a = newGame()
        val b = newGame()
        assertEquals(
            a.systems.flatMap { it.planets }.map { it.luxuryYield },
            b.systems.flatMap { it.planets }.map { it.luxuryYield }
        )
        val yields = a.systems.flatMap { it.planets }.mapNotNull { it.luxuryYield }
        assertTrue(yields.isNotEmpty(), "expected some luxury yields in the galaxy")
        // Homeworlds never yield luxuries.
        assertTrue(a.systems.take(4).flatMap { it.planets }.none { it.luxuryYield != null })
    }

    @Test
    fun `every luxury yield id resolves to a catalog entry`() {
        val state = newGame()
        state.systems.flatMap { it.planets }.mapNotNull { it.luxuryYield }.forEach { id ->
            assertTrue(GameData.LUXURY_RESOURCES.any { it.id == id }, "unknown luxury id: $id")
        }
    }

    @Test
    fun `owning a yielding colony grants the passive`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        // Hand the player a yielding planet in the first system.
        val unowned = state.systems.firstOrNull { sys -> sys.planets.any { it.owner == null && it.luxuryYield != null } }
            ?: return
        val target = unowned.planets.first { it.owner == null && it.luxuryYield != null }
        val granted = state.copy(systems = state.systems.map { sys ->
            if (sys.id != unowned.id) sys
            else sys.copy(planets = sys.planets.map { p -> if (p.id == target.id) p.copy(owner = player.id) else p })
        })
        val lux = GameEngine.luxuryBonuses(granted, player.id)
        assertTrue(lux.isNotEmpty())
        assertEquals(target.luxuryYield, lux.first().id)
    }

    @Test
    fun `unowned or foreign yields do not count`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        assertTrue(GameEngine.luxuryBonuses(state, player.id).isEmpty() || run {
            // Only if the player owns non-homeworld colonies already (they start with just Sol).
            GameEngine.luxuryBonuses(state, player.id).all { l ->
                state.systems.flatMap { it.planets }.any { it.owner == player.id && it.luxuryYield == l.id }
            }
        })
    }
}
