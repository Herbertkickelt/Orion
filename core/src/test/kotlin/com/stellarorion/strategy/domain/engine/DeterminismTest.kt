package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.network.NetChecksum
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Roadmap #44: determinism contract for multiplayer.
 * Same settings + same scripted turn sequence must produce identical
 * serialized states (same checksums) across two independent runs.
 */
class DeterminismTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun playScriptedCampaign(): List<String> {
        // Roadmap #44: fixed seed + reset id counter => both runs must evolve identically.
        engineRandom = Random(4242)
        engineIdCounter = 0
        var state = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(aiCount = 3, randomEventsEnabled = false, enableCrisis = false))
        val checksums = mutableListOf<String>()
        repeat(30) {
            state = state.copy(
                activeEvent = null,
                pendingProposal = null,
                storyArc = state.storyArc.copy(completed = true)
            )
            state = GameEngine.processNextTurn(state).nextState.let { resolved ->
                // Neutralize player-independent randomness consumers between runs:
                // events and proposals are disabled above, guardian randomness is
                // not touched since fleets stay in orbit.
                resolved
            }
            checksums += NetChecksum.of(json.encodeToString(state))
        }
        engineRandom = Random
        return checksums
    }

    @Test
    fun `same script produces identical state checksums`() {
        val run1 = playScriptedCampaign()
        val run2 = playScriptedCampaign()
        assertEquals(run1.size, run2.size)
        val diverging = run1.zip(run2).withIndex().filter { (idx, pair) -> pair.first != pair.second }
        if (diverging.isNotEmpty()) {
            val detail = diverging.take(3).joinToString("\n") { (idx, pair) ->
                "turn " + (idx + 1) + ": run1=" + pair.first + " run2=" + pair.second
            }
            throw AssertionError("State diverged!\n" + detail)
        }
    }

    @Test
    fun `processNextTurn advances turn and keeps empire count stable`() {
        var state = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(aiCount = 3, randomEventsEnabled = false))
            .copy(activeEvent = null, pendingProposal = null)
        val empireCount = state.empires.size
        val result = GameEngine.processNextTurn(state)
        assertTrue(result.nextState.turn >= 2)
        assertEquals(empireCount, result.nextState.empires.size)
    }
}
