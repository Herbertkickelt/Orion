package com.stellarorion.strategy.ui

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.GameSettings
import com.stellarorion.strategy.domain.model.GameState
import com.stellarorion.strategy.domain.model.GameStateStatus
import com.stellarorion.strategy.domain.model.RaceId
import com.stellarorion.strategy.domain.order.ActivePhase
import com.stellarorion.strategy.domain.order.Order
import com.stellarorion.strategy.domain.order.OrderRules
import com.stellarorion.strategy.domain.order.Reason
import com.stellarorion.strategy.domain.order.RuleResult
import com.stellarorion.strategy.domain.view.dropUnaddressedProposal

/** An offline campaign, never constructed from a table's render-only board. */
internal class LocalCampaign private constructor(val world: GameState, private val runtime: EngineRuntime) {
    fun confirmHandoff() = LocalCampaign(world.copy(awaitingHotseatHandoff = false), runtime)
    fun atTitle() = LocalCampaign(world.copy(status = GameStateStatus.TITLE), runtime)

    fun play(order: Order, publish: (LocalCampaign) -> Unit): RuleResult {
        if (world.awaitingHotseatHandoff) return RuleResult.Rejected(Reason.WRONG_PHASE)
        val actor = world.commanderForDecision()
        val candidate = runtime.fork()
        val result = if (order == Order.EndStrategyTurn) {
            // Online turns skip the handoff curtain. An offline turn must keep it.
            if (OrderRules.activeDecision(world).first != ActivePhase.STRATEGY) return RuleResult.Rejected(Reason.WRONG_PHASE)
            val turn = GameEngine.processNextTurn(world, candidate)
            RuleResult.Accepted(turn.nextState, localOnlyLogs = turn.generatedLogs)
        } else OrderRules.apply(world, actor, order, candidate)
        if (result !is RuleResult.Accepted) return result
        val next = result.next
        val accepted = if (!next.awaitingHotseatHandoff && next.commanderForDecision() != actor && next.empires.count { it.isPlayer } > 1) {
            result.copy(next = next.copy(awaitingHotseatHandoff = true))
        } else result
        publish(LocalCampaign(accepted.next, candidate))
        return accepted
    }

    companion object {
        fun start(race: RaceId, settings: GameSettings, runtime: EngineRuntime = EngineRuntime.fresh()) =
            LocalCampaign(GameEngine.createNewGame(race, settings, runtime), runtime)

        fun restore(saved: GameState): LocalCampaign {
            val world = saved.dropUnaddressedProposal()
            return LocalCampaign(world, EngineRuntime.forWorld(world))
        }
    }
}

/** A defender can own a tactical decision without owning the next strategic turn. */
internal fun GameState.commanderForDecision(): String = OrderRules.activeDecision(this).second
    ?.takeIf { id -> empires.any { it.id == id && it.isPlayer } } ?: playerEmpireId
