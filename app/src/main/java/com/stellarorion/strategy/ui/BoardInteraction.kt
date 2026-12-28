package com.stellarorion.strategy.ui

import androidx.compose.runtime.compositionLocalOf
import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.EmpireId
import com.stellarorion.strategy.domain.order.ForeignOp
import com.stellarorion.strategy.domain.order.MarketSide
import com.stellarorion.strategy.domain.order.Order
import com.stellarorion.strategy.domain.order.OrderRules
import com.stellarorion.strategy.domain.order.TechQuote
import com.stellarorion.strategy.domain.view.*

data class BoardInteraction(
    val board: UiGameBoard,
    val orderPending: Boolean,
    val seatView: SeatView? = null
) {
    val online: Boolean get() = board.source != BoardSource.LOCAL
    val canOrder: Boolean get() = board.canMove && !orderPending && board.gameState.run {
        status == GameStateStatus.PLAYING && activeEvent == null && activeCombat == null && activeInvasion == null && !awaitingHotseatHandoff
    }
}

internal fun BoardInteraction?.playerFleets(state: GameState): List<MyFleet> =
    this?.board?.observation?.ownFleets ?: state.localPlayerFleets()

internal fun List<MyFleet>.commandPoints(): Int = sumOf { fleet ->
    fleet.ships.sumOf { stack -> if (stack.hull?.let(GameData.SHIP_HULLS::get)?.isCivilian == false) stack.count else 0 }
}

internal fun BoardInteraction?.scoreChart(state: GameState): List<ScorePoint> = if (this?.online == true) {
    seatView?.me?.scoreHistory.orEmpty()
} else {
    state.statsHistory.asReversed().asSequence().filter { it.empireId == state.playerEmpireId }.take(40)
        .map { ScorePoint(it.turn, it.score) }.toList().asReversed()
}

internal fun BoardInteraction?.techQuotes(state: GameState, rival: Empire, side: MarketSide): List<TechQuote> {
    if (this?.online == true) {
        val view = seatView ?: return emptyList()
        if (view.decision != MyDecision.Strategy) return emptyList()
        val relationship = view.me.diplomacy.firstOrNull { it.other.value == rival.id } ?: return emptyList()
        return if (side == MarketSide.BUY) relationship.buyQuotes else relationship.sellQuotes
    }
    if (rival.isPlayer) return emptyList()
    val me = state.empires.firstOrNull { it.id == state.playerEmpireId } ?: return emptyList()
    return if (side == MarketSide.BUY) OrderRules.buyWindow(state, me, rival) else OrderRules.sellWindow(state, me, rival)
}

internal fun BoardInteraction.quotedOrder(rivalId: String, shown: TechQuote, side: MarketSide): Order.Contact? {
    if (!canOrder) return null
    val state = board.gameState
    val rival = state.empires.firstOrNull { it.id == rivalId } ?: return null
    if (shown !in techQuotes(state, rival, side)) return null
    val intent = if (side == MarketSide.BUY) ForeignOp.BuyTech(shown.tech) else ForeignOp.SellTech(shown.tech)
    return Order.Contact(EmpireId(rivalId), intent)
}

internal fun BoardInteraction?.aiDoctrine(rival: Empire): AiPersonality? =
    if (this?.online == true || rival.isPlayer) null else rival.personality

val LocalBoardInteraction = compositionLocalOf<BoardInteraction?> { null }
