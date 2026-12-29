package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Roadmap 4.1: EXPLOSIVE ordnance (Plasma Torpedo designs) splashes onto
 * enemy hulls adjacent to the primary target at 35% of the volley.
 */
class CombatSplashTest {

    private fun unit(
        id: String,
        empireId: String,
        x: Int,
        y: Int,
        explosive: Boolean = false,
        hp: Int = 200,
        shield: Int = 0
    ) = TacticalUnit(
        id = id,
        designId = "test_design",
        name = id,
        empireId = empireId,
        hull = HullSize.DESTROYER,
        x = x,
        y = y,
        hp = hp,
        maxHp = hp,
        shield = shield,
        shieldFacings = List(4) { shield },
        attack = 60,
        defense = 30,
        range = 5,
        damageType = if (explosive) DamageType.EXPLOSIVE else DamageType.STANDARD
    )

    private fun combat(units: List<TacticalUnit>) = CombatState(
        systemId = "sys_1",
        attackerEmpireId = "atk",
        defenderEmpireId = "def",
        units = units,
        log = emptyList(),
        turn = 1
    )

    @Test
    fun `explosive volley splashes onto adjacent enemy unit`() {
        val state = combat(
            listOf(
                unit("atk_1", "atk", 1, 3, explosive = true),
                unit("def_1", "def", 5, 3, hp = 300),
                unit("def_2", "def", 5, 4, hp = 40)
            )
        )
        val after = GameEngine.resolveTacticalAttack(state, "atk_1", "def_1")
        // rawDmg = 60 - 30/3 = 50; splash = max(4, round(35% of 50)) = 18 hull damage (no shields).
        assertEquals(22, after.units.first { it.id == "def_2" }.hp)
        assertTrue(after.log.last().contains("SPLASH"))
        assertEquals("SPLASH", after.lastActionType)
    }

    @Test
    fun `standard volley does not splash`() {
        val state = combat(
            listOf(
                unit("atk_1", "atk", 1, 3),
                unit("def_1", "def", 5, 3, hp = 300),
                unit("def_2", "def", 5, 4, hp = 40)
            )
        )
        val after = GameEngine.resolveTacticalAttack(state, "atk_1", "def_1")
        assertEquals(40, after.units.first { it.id == "def_2" }.hp)
        assertEquals("BEAM", after.lastActionType)
    }

    @Test
    fun `splash is absorbed by facing shields`() {
        val state = combat(
            listOf(
                unit("atk_1", "atk", 1, 3, explosive = true),
                unit("def_1", "def", 5, 3, hp = 300),
                unit("def_2", "def", 5, 4, hp = 40, shield = 30)
            )
        )
        val after = GameEngine.resolveTacticalAttack(state, "atk_1", "def_1")
        val victim = after.units.first { it.id == "def_2" }
        // 18 splash fully absorbed by the NORTH facing toward the blast: 4*30 - 18 = 102.
        assertEquals(40, victim.hp)
        assertEquals(102, victim.shield)
    }

    @Test
    fun `splash ignores friendly and non-adjacent units`() {
        val state = combat(
            listOf(
                unit("atk_1", "atk", 1, 3, explosive = true),
                unit("atk_2", "atk", 5, 2, hp = 40),
                unit("def_1", "def", 5, 3, hp = 300),
                unit("def_far", "def", 8, 3, hp = 40)
            )
        )
        val after = GameEngine.resolveTacticalAttack(state, "atk_1", "def_1")
        assertEquals(40, after.units.first { it.id == "atk_2" }.hp)
        assertEquals(40, after.units.first { it.id == "def_far" }.hp)
    }

    @Test
    fun `lethal splash removes the adjacent unit`() {
        val state = combat(
            listOf(
                unit("atk_1", "atk", 1, 3, explosive = true),
                unit("def_1", "def", 5, 3, hp = 300),
                unit("def_2", "def", 5, 4, hp = 10)
            )
        )
        val after = GameEngine.resolveTacticalAttack(state, "atk_1", "def_1")
        assertNull(after.units.firstOrNull { it.id == "def_2" })
    }
}
