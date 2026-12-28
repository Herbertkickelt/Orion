package com.stellarorion.strategy.domain.order

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class EspionageOrdersTest {
    private val base = GameEngine.createNewGame(
        RaceId.TERRAN,
        GameSettings(galaxySize = GalaxySize.SMALL, humanPlayerCount = 1, aiCount = 1,
            randomEventsEnabled = false, enableCrisis = false),
        EngineRuntime.seeded(5)
    )
    private val me = base.playerEmpireId
    private val ai = base.empires.single { !it.isPlayer }.id
    private val fill = 500

    private fun world(agents: Int, defenderAgents: Int = 0, bonus: Double = 0.0, relations: Int = 50): GameState =
        base.copy(
            empires = base.empires.map { empire ->
                when (empire.id) {
                    me -> empire.copy(
                        espionagePoints = fill,
                        spyAgents = agents,
                        currentTechId = "comp_1",
                        techProgress = emptyMap(),
                        bonuses = empire.bonuses.copy(espionageBonus = bonus),
                        relations = empire.relations + (ai to relations)
                    )
                    ai -> empire.copy(
                        spyAgents = defenderAgents,
                        relations = empire.relations + (me to relations)
                    )
                    else -> empire
                }
            }
        )

    private fun mission(world: GameState, seed: Int): GameState {
        val order = Order.Contact(EmpireId(ai), ForeignOp.Spy(EspionageMission.STEAL_TECH))
        val result = OrderRules.apply(world, me, order, EngineRuntime.seeded(seed))
        return (result as RuleResult.Accepted).next
    }

    private fun seedFor(first: (Double) -> Boolean, second: (Double) -> Boolean = { true }): Int =
        (0..4096).first { seed ->
            val dice = EngineRuntime.seeded(seed).random
            first(dice.nextDouble()) && second(dice.nextDouble())
        }

    @Test
    fun trainedAgentsCanTurnTheSameRollIntoASuccess() {
        val seed = seedFor({ it in 0.56..0.94 })
        val fresh = mission(world(agents = 0), seed)
        val trained = mission(world(agents = 4), seed)

        assertEquals(emptyMap<String, Int>(), fresh.empires.single { it.id == me }.techProgress)
        assertEquals(mapOf("comp_1" to 120), trained.empires.single { it.id == me }.techProgress)
        assertEquals(fill - EspionageMission.STEAL_TECH.costEp,
            trained.empires.single { it.id == me }.espionagePoints)
    }

    @Test
    fun exposureSubtractsTenFromTheAttackerAndRecoversFiveOfTheDefendersFailurePenalty() {
        val seed = seedFor({ it >= 0.95 }, { it in 0.10..0.69 })
        val weak = mission(world(agents = 5, defenderAgents = 0), seed)
        val strong = mission(world(agents = 5, defenderAgents = 5), seed)

        assertEquals(35, weak.empires.single { it.id == ai }.relations[me])
        assertEquals(50, weak.empires.single { it.id == me }.relations[ai])
        assertEquals(40, strong.empires.single { it.id == ai }.relations[me])
        assertEquals(40, strong.empires.single { it.id == me }.relations[ai])
    }
}
