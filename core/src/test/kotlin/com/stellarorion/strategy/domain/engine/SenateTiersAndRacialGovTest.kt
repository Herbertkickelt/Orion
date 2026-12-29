package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Roadmap 2.2: senate motion tiers (exact integer fractions) and
 * roadmap 5.3: race-locked starting governments.
 */
class SenateTiersAndRacialGovTest {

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

    // ---- 2.2 Resolution tiers -------------------------------------------------

    @Test
    fun `tier thresholds use exact fractions`() {
        assertEquals(50, SenateTier.RESOLUTION.thresholdPct)
        assertEquals(67, SenateTier.DIRECTIVE.thresholdPct)
        assertEquals(80, SenateTier.LAW.thresholdPct)
    }

    @Test
    fun `resolution passes with simple majority`() {
        assertTrue(GameEngine.senatePassesTier(6, 5, SenateTier.RESOLUTION))
        // 5-5 tie fails: aye must outnumber nay.
        assertFalse(GameEngine.senatePassesTier(5, 5, SenateTier.RESOLUTION))
        assertFalse(GameEngine.senatePassesTier(4, 6, SenateTier.RESOLUTION))
    }

    @Test
    fun `directive needs two thirds`() {
        // 10:5 = 2/3 exactly — passes.
        assertTrue(GameEngine.senatePassesTier(10, 5, SenateTier.DIRECTIVE))
        // 9:5 is below 2/3 (9/14 = 64%) — fails.
        assertFalse(GameEngine.senatePassesTier(9, 5, SenateTier.DIRECTIVE))
    }

    @Test
    fun `law needs four fifths`() {
        assertTrue(GameEngine.senatePassesTier(10, 2, SenateTier.LAW))
        assertFalse(GameEngine.senatePassesTier(10, 5, SenateTier.LAW))
        assertFalse(GameEngine.senatePassesTier(0, 0, SenateTier.LAW))
    }

    @Test
    fun `senate sessions survive long games with tiers`() {
        // 90 turns: sessions open every 6 turns, verdicts resolve with tier checks.
        val state = newGame(RaceId.TERRAN)
        var current = state
        repeat(90) {
            current = GameEngine.processNextTurn(current).nextState
            current = current.copy(
                activeEvent = null,
                pendingProposal = null,
                storyArc = current.storyArc.copy(completed = true)
            )
        }
        assertEquals(91, current.turn)
        current.senate.activeResolution?.let { res ->
            assertTrue(res.tier in SenateTier.entries, "active motion must carry a tier")
        }
        assertTrue(current.senate.enactedLaws.size <= 14, "at most every motion once")
    }

    // ---- 5.3 Racial governments ------------------------------------------------

    @Test
    fun `races bring their lore government`() {
        assertEquals(GovernmentType.HIVE_MIND, newGame(RaceId.KLACKON).empires.first { it.isPlayer }.government)
        assertEquals(GovernmentType.HIVE_MIND, newGame(RaceId.SYNAPSE_HIVE).empires.first { it.isPlayer }.government)
        assertEquals(GovernmentType.OLIGARCHY, newGame(RaceId.AURELIA_ARISTOCRACY).empires.first { it.isPlayer }.government)
        assertEquals(GovernmentType.AUTOCRACY, newGame(RaceId.VALKYRIA_ORDER).empires.first { it.isPlayer }.government)
        assertEquals(GovernmentType.TECHNOCRACY, newGame(RaceId.MECHANOID).empires.first { it.isPlayer }.government)
    }

    @Test
    fun `unlisted races fall back to category government`() {
        assertEquals(GovernmentType.DEMOCRACY, newGame(RaceId.TERRAN).empires.first { it.isPlayer }.government)
    }

    @Test
    fun `racial government map only covers locked races`() {
        // CUSTOM must never be locked (point-buy races pick freely).
        assertTrue(GameData.RACIAL_GOVERNMENTS.none { it.key == RaceId.CUSTOM })
    }
}
