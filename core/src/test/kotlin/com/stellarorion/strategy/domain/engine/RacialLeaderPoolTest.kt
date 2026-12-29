package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Roadmap 5.10: racial leader pools — every race sees its own archetypes
 * (Terrans: diplomats, Klackons: workers...) guaranteed in the recruit draw.
 */
class RacialLeaderPoolTest {

    @Test
    fun `pool always has the requested size`() {
        val rng = Random(4242)
        for (race in listOf(RaceId.TERRAN, RaceId.KLACKON, RaceId.PSILON, RaceId.MYKORRHIZA, RaceId.CUSTOM)) {
            assertEquals(4, GameData.racialLeaderPool(race, rng).size, "pool size for $race")
        }
    }

    @Test
    fun `terran pool contains both racial archetypes`() {
        val pool = GameData.racialLeaderPool(RaceId.TERRAN, Random(7))
        val ids = pool.map { it.id }
        // Terran has 4 favored candidates (diplomats & admiralty); exactly 2 slots are guaranteed.
        assertTrue(pool.count { RaceId.TERRAN in it.favoredRaces } == 2, "expected exactly 2 Terran-favored recruits: $ids")
        assertTrue(ids.size == 4)
    }

    @Test
    fun `klackon pool is worker-flavored`() {
        val pool = GameData.racialLeaderPool(RaceId.KLACKON, Random(11))
        val favored = pool.filter { RaceId.KLACKON in it.favoredRaces }
        // Klackon has one favored archetype (industrial governor) — always present.
        assertTrue(favored.isNotEmpty() && favored.all { it.role == LeaderRole.GOVERNOR }, "expected worker-flavored governor: ${pool.map { it.id }}")
    }

    @Test
    fun `same seed produces identical pool`() {
        val a = GameData.racialLeaderPool(RaceId.DRACONIS, Random(99))
        val b = GameData.racialLeaderPool(RaceId.DRACONIS, Random(99))
        assertEquals(a.map { it.id }, b.map { it.id })
    }

    @Test
    fun `new game hands each human a racial recruit pool`() {
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(aiCount = 3, randomEventsEnabled = false, enableCrisis = false))
        engineRandom = Random
        val player = state.empires.first { it.isPlayer }
        assertEquals(4, player.availableLeaders.size)
        assertTrue(player.availableLeaders.any { RaceId.TERRAN in it.favoredRaces })
    }
}
