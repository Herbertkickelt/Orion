package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * A campaign's draws come from its own runtime. Two campaigns can interleave
 * without sharing dice, and the same seed replays the same serialized states.
 */
class DeterminismTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val settings = GameSettings(
        galaxySize = GalaxySize.SMALL,
        aiCount = 2,
        humanPlayerCount = 1,
        randomEventsEnabled = false,
        enableCrisis = false
    )

    private fun quiet(state: GameState): GameState = state.copy(
        activeEvent = null,
        pendingProposal = null,
        storyArc = state.storyArc.copy(completed = true),
        antares = state.antares.copy(active = false)
    )

    private fun playCampaign(runtime: EngineRuntime, turns: Int = 16): List<String> {
        var state = GameEngine.createNewGame(RaceId.TERRAN, settings, runtime)
        val states = mutableListOf<String>()
        repeat(turns) {
            state = GameEngine.processNextTurn(quiet(state), runtime).nextState
            states += json.encodeToString(state)
        }
        return states
    }

    @Test
    fun `same seed replays identical serialized states`() {
        val first = playCampaign(EngineRuntime.seeded(4242))
        val second = playCampaign(EngineRuntime.seeded(4242))
        assertEquals(first, second)
    }

    @Test
    fun `interleaved campaigns keep independent draw streams`() {
        val first = EngineRuntime.seeded(11)
        val second = EngineRuntime.seeded(12)
        val firstSolo = playCampaign(EngineRuntime.seeded(11))
        val secondSolo = playCampaign(EngineRuntime.seeded(12))

        var firstState = GameEngine.createNewGame(RaceId.TERRAN, settings, first)
        var secondState = GameEngine.createNewGame(RaceId.TERRAN, settings, second)
        val firstObserved = mutableListOf<String>()
        val secondObserved = mutableListOf<String>()
        repeat(16) {
            firstState = GameEngine.processNextTurn(quiet(firstState), first).nextState
            secondState = GameEngine.processNextTurn(quiet(secondState), second).nextState
            firstObserved += json.encodeToString(firstState)
            secondObserved += json.encodeToString(secondState)
        }

        assertEquals(firstSolo, firstObserved)
        assertEquals(secondSolo, secondObserved)
        assertNotEquals(firstObserved.last(), secondObserved.last())
    }

    @Test
    fun `rejected fork does not consume the parent stream`() {
        val parent = EngineRuntime.seeded(2024)
        val expected = EngineRuntime.seeded(2024)
        val rejected = parent.fork()
        repeat(8) {
            rejected.random.nextInt()
            rejected.entityId("pop")
        }

        repeat(16) { assertEquals(expected.random.nextInt(), parent.random.nextInt()) }
        assertEquals(expected.entityId("pop"), parent.entityId("pop"))
    }

    @Test
    fun `forWorld reserves identifiers already carried by the world`() {
        val world = GameEngine.createNewGame(RaceId.TERRAN, settings.copy(aiCount = 3), EngineRuntime.seeded(77))
        val occupied = worldEntityIds(world)
        val runtime = EngineRuntime.forWorld(world)
        val minted = buildSet {
            repeat(40) {
                add(runtime.entityId("pop"))
                add(runtime.entityId("fleet"))
                add(runtime.entityId("sb"))
            }
        }

        assertEquals(120, minted.size)
        assertTrue(occupied.none { it in minted })
        assertTrue(minted.all { it.matches(Regex("^(pop|fleet|sb)_[0-9a-f]{32}$")) })
    }

    @Test
    fun `live runtime mints opaque identifiers without a visible counter`() {
        val first = EngineRuntime.fresh()
        val second = EngineRuntime.fresh()
        val id = first.entityId("fleet")
        assertTrue(id.matches(Regex("^fleet_[0-9a-f]{32}$")))
        assertTrue(id != second.entityId("fleet"))
    }
}
