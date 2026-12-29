package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Roadmap 2.6: a passed Coalition War decree unites the council against
 * the most aggressive empire.
 */
class CoalitionWarTest {

    private fun empire(id: String, wars: Int = 0, relations: Map<String, Int> = emptyMap()) = Empire(
        id = id, name = id, race = RaceId.TERRAN,
        leader = "L", colorHex = 0L, isPlayer = false, bc = 100,
        status = if (wars > 0) mapOf("victim" to DiplomaticStatus.WAR) else emptyMap(),
        relations = relations
    )

    @Test
    fun `council unites against the warmonger`() {
        val warmonger = empire("warmonger", wars = 3)
        val others = (1..3).map { empire("emp_$it") }
        val empires = (others + warmonger).toMutableList()
        val logs = mutableListOf<String>()
        val summary = mutableListOf<String>()
        GameEngine.enactCoalitionWar(empires, logs, summary, 10)
        others.forEach { e ->
            assertEquals(DiplomaticStatus.WAR, empires.first { it.id == e.id }.status["warmonger"], "${e.id} should join the coalition")
        }
        assertTrue(logs.any { it.contains("COALITION") })
        assertTrue(summary.any { it.contains("coalition".uppercase()) || it.contains("COALITION") })
    }

    @Test
    fun `peaceful galaxy keeps the decree symbolic`() {
        val empires = (1..4).map { empire("emp_$it") }.toMutableList()
        val logs = mutableListOf<String>()
        GameEngine.enactCoalitionWar(empires, logs, mutableListOf(), 10)
        assertTrue(empires.none { e -> e.status.values.contains(DiplomaticStatus.WAR) })
        assertTrue(logs.any { it.contains("symbolic") })
    }

    @Test
    fun `tie breaks toward the least liked empire`() {
        val hated = empire("hated", relations = mapOf("emp_1" to 10, "emp_2" to 10, "emp_3" to 10))
        val liked = empire("liked", relations = mapOf("emp_1" to 80, "emp_2" to 80, "emp_3" to 80))
        val others = (1..3).map {
            empire("emp_$it", relations = mapOf("hated" to 10, "liked" to 50, "emp_next" to 60))
        }
        val empires = (others + hated + liked).toMutableList()
        GameEngine.enactCoalitionWar(empires, mutableListOf(), mutableListOf(), 10)
        // War-free candidates: the council picks the pariah (lowest relations sum).
        assertEquals(DiplomaticStatus.WAR, empires.first { it.id == "emp_1" }.status["hated"])
        assertEquals(null, empires.first { it.id == "emp_1" }.status["liked"])
    }
}
