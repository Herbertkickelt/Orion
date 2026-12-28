package com.stellarorion.strategy.domain.view

import com.stellarorion.strategy.domain.model.GameState

/**
 * A save cannot carry the transient offer recipient, so a decoded offer is addressless.
 * Nobody can answer it and no export should keep it; drop it when entering local play.
 */
fun GameState.dropUnaddressedProposal(): GameState {
    val offer = pendingProposal
    return if (offer != null && offer.targetEmpireId == null) copy(pendingProposal = null) else this
}
