package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Roadmap 4.8: retreat saves the surviving sub-fleet from annihilation.
 * Roadmap 4.4: formations steer the shield arc layout at combat spawn.
 */
class RetreatAndFormationTest {

    private fun combat(winner: String? = null, finished: Boolean = false) = CombatState(
        systemId = "sys_1",
        attackerEmpireId = "atk",
        defenderEmpireId = "def",
        units = listOf(
            TacticalUnit("a1", "destroyer", "Atk Ship", "atk", HullSize.DESTROYER, 2, 3, 100, 100, 30, 30, 8, 40, 20, 4),
            TacticalUnit("d1", "destroyer", "Def Ship", "def", HullSize.DESTROYER, 7, 3, 80, 100, 30, 30, 8, 40, 20, 4)
        ),
        log = listOf("init"),
        turn = 2,
        isFinished = finished,
        winner = winner
    )

    @Test
    fun `retreat finishes combat with the opponent as winner`() {
        val after = GameEngine.retreatFromCombat(combat(), "atk")
        assertTrue(after.isFinished)
        assertEquals("def", after.winner)
        assertEquals("atk", after.retreatedEmpireId)
        assertTrue(after.log.last().contains("RETREAT"))
    }

    @Test
    fun `retreat on a finished battle is a no-op`() {
        val finished = combat(winner = "atk", finished = true)
        assertEquals(finished, GameEngine.retreatFromCombat(finished, "def"))
    }

    @Test
    fun `phalanx drops the rear shield penalty`() {
        val facings = GameEngine.formationShieldFacings(30, facing = 1, BattleFormation.PHALANX)
        assertTrue(facings.all { it == 30 }, "shield wall: every arc at full strength: $facings")
    }

    @Test
    fun `wedge boosts the spearhead arc and keeps the weak rear`() {
        val facings = GameEngine.formationShieldFacings(30, facing = 1, BattleFormation.WEDGE)
        assertEquals(38, facings[1], "front arc 30*1.25 rounded")
        assertEquals(15, facings[3], "rear arc stays halved")
        assertEquals(30, facings[0])
    }

    @Test
    fun `flank reinforces the side arcs`() {
        val facings = GameEngine.formationShieldFacings(30, facing = 1, BattleFormation.FLANK)
        assertEquals(35, facings[0], "side arc 30*1.15 rounded")
        assertEquals(35, facings[2])
        assertEquals(15, facings[3], "rear arc stays halved")
    }

    @Test
    fun `standard formation matches the classic layout`() {
        val facings = GameEngine.formationShieldFacings(30, facing = 1, BattleFormation.STANDARD)
        val classic = GameEngine.spawnShieldFacings(30, facing = 1)
        assertEquals(classic, facings)
    }
}
