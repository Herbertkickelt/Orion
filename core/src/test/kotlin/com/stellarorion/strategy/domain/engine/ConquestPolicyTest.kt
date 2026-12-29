package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Roadmap 1.6: conquest doctrine — LIBERATION vs TERROR occupation of
 * freshly conquered colonies and the galactic opinion shift.
 */
class ConquestPolicyTest {

    private fun empire(id: String, policy: ConquestPolicy, relations: Map<String, Int> = emptyMap()) = Empire(
        id = id,
        name = id,
        race = RaceId.TERRAN,
        leader = "Gov $id",
        colorHex = 0L,
        isPlayer = false,
        bc = 100,
        conquestPolicy = policy,
        relations = relations
    )

    @Test
    fun `liberation conquest improves galactic opinion`() {
        val state = GameState(empires = listOf(
            empire("conq", ConquestPolicy.LIBERATION),
            empire("other", ConquestPolicy.LIBERATION, mapOf("conq" to 50))
        ))
        val after = GameEngine.applyConquestDiplomacy(state, "conq")
        assertEquals(55, after.empires.first { it.id == "other" }.relations["conq"])
    }

    @Test
    fun `terror conquest damages galactic opinion`() {
        val state = GameState(empires = listOf(
            empire("conq", ConquestPolicy.TERROR),
            empire("other", ConquestPolicy.LIBERATION, mapOf("conq" to 50))
        ))
        val after = GameEngine.applyConquestDiplomacy(state, "conq")
        assertEquals(45, after.empires.first { it.id == "other" }.relations["conq"])
    }

    @Test
    fun `terror opinion shift clamps at zero`() {
        val state = GameState(empires = listOf(
            empire("conq", ConquestPolicy.TERROR),
            empire("other", ConquestPolicy.LIBERATION, mapOf("conq" to 3))
        ))
        val after = GameEngine.applyConquestDiplomacy(state, "conq")
        assertEquals(0, after.empires.first { it.id == "other" }.relations["conq"])
    }

    @Test
    fun `unknown empire id leaves state untouched`() {
        val state = GameState(empires = listOf(empire("a", ConquestPolicy.LIBERATION)))
        val after = GameEngine.applyConquestDiplomacy(state, "missing")
        assertEquals(state, after)
    }

    @Test
    fun `warmonger AI empires start under terror doctrine`() {
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(aiCount = 4, randomEventsEnabled = false, enableCrisis = false))
        engineRandom = Random
        val ai = state.empires.filter { !it.isPlayer }
        assertTrue(ai.any { it.conquestPolicy == ConquestPolicy.TERROR }, "expected at least one TERROR regime")
        assertTrue(ai.any { it.conquestPolicy == ConquestPolicy.LIBERATION }, "expected at least one LIBERATION regime")
    }
}
