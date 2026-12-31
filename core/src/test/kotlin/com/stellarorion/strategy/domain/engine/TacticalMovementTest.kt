package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TacticalMovementTest {
    private fun combat(unit: TacticalUnit) = CombatState(
        systemId = "sys_1",
        attackerEmpireId = "atk",
        defenderEmpireId = "def",
        units = listOf(unit),
        log = emptyList(),
        turn = 1
    )

    private fun unit(
        id: String = "atk_1",
        x: Int = 2,
        y: Int = 2,
        speed: Int = 3
    ) = TacticalUnit(
        id = id,
        designId = "test_design",
        name = id,
        empireId = "atk",
        hull = HullSize.DESTROYER,
        x = x,
        y = y,
        hp = 100,
        maxHp = 100,
        shield = 30,
        maxShield = 30,
        shieldFacings = List(4) { 30 },
        attack = 40,
        defense = 20,
        range = 4,
        speed = speed
    )

    @Test
    fun `unit moves to an empty in-range cell and consumes movement`() {
        val after = GameEngine.moveTacticalUnit(combat(unit()), "atk_1", 4, 4)

        assertEquals(4, after.units.single().x)
        assertEquals(4, after.units.single().y)
        assertTrue(after.units.single().hasMoved)
    }

    @Test
    fun `occupied movement cell reports the block`() {
        val mover = unit()
        val occupied = unit(id = "atk_2", x = 3, y = 3)
        val state = combat(mover).copy(units = listOf(mover, occupied))

        val after = GameEngine.moveTacticalUnit(state, "atk_1", 3, 3)

        assertEquals(2, after.units.first { it.id == "atk_1" }.x)
        assertEquals(2, after.units.first { it.id == "atk_1" }.y)
        assertTrue(after.log.last().contains("occupied"))
    }

    @Test
    fun `out-of-range movement reports the block`() {
        val after = GameEngine.moveTacticalUnit(combat(unit()), "atk_1", 9, 6)

        assertEquals(2, after.units.single().x)
        assertEquals(2, after.units.single().y)
        assertTrue(after.log.last().contains("movement range"))
    }
}
