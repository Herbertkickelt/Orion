package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Roadmap 2.8: military access partners share star charts each turn.
 * Roadmap 3.8: one-shot consumable field supplies.
 */
class MilitaryAccessAndConsumablesTest {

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
    fun `access partners see what their partner explored`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val rival = state.empires.first { !it.isPlayer }
        // Rival has explored the last system; the player has not.
        val targetSys = state.systems.last()
        val prepared = state.copy(
            systems = state.systems.map {
                if (it.id == targetSys.id) it.copy(exploredBy = listOf(rival.id)) else it
            },
            empires = state.empires.map {
                when (it.id) {
                    player.id -> it.copy(militaryAccessPartners = listOf(rival.id))
                    rival.id -> it.copy(militaryAccessPartners = listOf(player.id))
                    else -> it
                }
            }
        )
        val after = GameEngine.shareAccessCharts(prepared.systems, prepared.empires)
        val seen = after.first { it.id == targetSys.id }.exploredBy
        assertTrue(player.id in seen, "player should see the rival's charts: $seen")
    }

    @Test
    fun `no access means no chart sharing`() {
        val state = newGame()
        val rival = state.empires.first { !it.isPlayer }
        val targetSys = state.systems.last()
        val prepared = state.copy(
            systems = state.systems.map {
                if (it.id == targetSys.id) it.copy(exploredBy = listOf(rival.id)) else it
            }
        )
        val after = GameEngine.shareAccessCharts(prepared.systems, prepared.empires)
        val seen = after.first { it.id == targetSys.id }.exploredBy
        assertEquals(listOf(rival.id), seen)
    }

    @Test
    fun `buy and use a research data cube`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        // Focus research on a tech first.
        val tech = GameData.TECHNOLOGIES.first { it.id == "comp_1" }
        val focused = state.copy(empires = state.empires.map {
            if (it.id == player.id) it.copy(currentTechId = tech.id) else it
        })
        val bought = GameEngine.buyConsumable(focused, player.id, ConsumableItem.RESEARCH_DATA_CUBE)
        assertTrue(bought.ok, bought.message)
        val withCube = bought.state.empires.first { it.id == player.id }
        assertEquals(1, withCube.consumables[ConsumableItem.RESEARCH_DATA_CUBE.name])
        val used = GameEngine.useConsumable(bought.state, player.id, ConsumableItem.RESEARCH_DATA_CUBE)
        assertTrue(used.ok, used.message)
        val after = used.state.empires.first { it.id == player.id }
        assertEquals(0, after.consumables[ConsumableItem.RESEARCH_DATA_CUBE.name])
        assertEquals(300, after.techProgress[tech.id])
    }

    @Test
    fun `data cube needs an active project`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        // Clear the default starting project: the cube needs an active target.
        val cleared = state.copy(empires = state.empires.map { if (it.id == player.id) it.copy(currentTechId = null) else it })
        val bought = GameEngine.buyConsumable(cleared, player.id, ConsumableItem.RESEARCH_DATA_CUBE)
        val used = GameEngine.useConsumable(bought.state, player.id, ConsumableItem.RESEARCH_DATA_CUBE)
        assertFalse(used.ok, "cube without active research must fail")
    }

    @Test
    fun `using without stock fails without state change`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val result = GameEngine.useConsumable(state, player.id, ConsumableItem.REINFORCEMENT_KIT)
        assertFalse(result.ok)
        assertEquals(state, result.state)
    }

    @Test
    fun `reinforcement kit delivers war supplies`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val bought = GameEngine.buyConsumable(state, player.id, ConsumableItem.REINFORCEMENT_KIT)
        assertTrue(bought.ok, bought.message)
        val used = GameEngine.useConsumable(bought.state, player.id, ConsumableItem.REINFORCEMENT_KIT)
        assertTrue(used.ok, used.message)
        val after = used.state.empires.first { it.id == player.id }
        assertEquals(player.alloys + 50, after.alloys)
        assertEquals(player.neutronium + 5, after.neutronium)
        assertEquals(player.antimatter + 3, after.antimatter)
    }

    @Test
    fun `diplomatic gift warms every empire`() {
        val state = newGame()
        val player = state.empires.first { it.isPlayer }
        val rivalBefore = state.empires.first { !it.isPlayer }
        val bought = GameEngine.buyConsumable(state, player.id, ConsumableItem.DIPLOMATIC_GIFT)
        assertTrue(bought.ok, bought.message)
        val used = GameEngine.useConsumable(bought.state, player.id, ConsumableItem.DIPLOMATIC_GIFT)
        assertTrue(used.ok, used.message)
        val rivalAfter = used.state.empires.first { it.id == rivalBefore.id }
        assertEquals(
            ((rivalBefore.relations[player.id] ?: 50) + 15).coerceAtMost(100),
            rivalAfter.relations[player.id] ?: 50
        )
    }
}
