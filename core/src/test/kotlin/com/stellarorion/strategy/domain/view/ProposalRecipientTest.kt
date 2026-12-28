package com.stellarorion.strategy.domain.view

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ProposalRecipientTest {
    private val runtime = EngineRuntime.seeded(37)

    @Test
    fun anAddressedOfferNeedsCurrentTreatyEligibilityButNotPermissionToMakeANewOffer() {
        val base = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(aiCount = 1), runtime)
        val human = base.playerEmpireId
        val ai = base.empires.single { !it.isPlayer }.id
        val ready = base.copy(empires = base.empires.map {
            if (it.id == ai) it.copy(relations = mapOf(human to 95)) else it.copy(relations = mapOf(ai to 0))
        })
        val unavailable = RuleResult.Rejected(Reason.UNAVAILABLE)
        fun order(intent: TreatyIntent) = Order.Contact(EmpireId(ai), ForeignOp.Treaty(intent))
        val accept = order(TreatyIntent.ACCEPT_PROPOSAL)
        for ((kind, intent) in listOf(
            TreatyKind.ALLIANCE to TreatyIntent.ALLY,
            TreatyKind.NON_AGGRESSION to TreatyIntent.NON_AGGRESSION,
            TreatyKind.TRADE to TreatyIntent.TRADE,
            TreatyKind.RESEARCH to TreatyIntent.RESEARCH_PACT
        )) {
            assertEquals(unavailable, OrderRules.apply(ready, human, order(intent), runtime))
            val offer = DiplomaticProposal(ai, kind, ready.turn, targetEmpireId = human)
            val offered = ready.copy(pendingProposal = offer)
            val war = (OrderRules.apply(offered, human, order(TreatyIntent.DECLARE_WAR), runtime) as RuleResult.Accepted).next
            assertEquals(unavailable, OrderRules.apply(war, human, accept, runtime))

            val signed = (OrderRules.apply(offered, human, accept, runtime) as RuleResult.Accepted).next
            assertNull(signed.pendingProposal)
            for (empire in signed.empires) {
                val partner = if (empire.id == human) ai else human
                when (kind) {
                    TreatyKind.ALLIANCE -> assertEquals(DiplomaticStatus.ALLIANCE, empire.status[partner])
                    TreatyKind.NON_AGGRESSION -> assertEquals(DiplomaticStatus.NON_AGGRESSION, empire.status[partner])
                    TreatyKind.TRADE -> assertEquals(partner, empire.tradeRoutes.single().partnerEmpireId)
                    TreatyKind.RESEARCH -> assertEquals(listOf(partner), empire.researchPactPartners)
                    TreatyKind.TECH_TRADE -> error("Technology sales are not standing treaties")
                }
            }
            assertEquals(unavailable, OrderRules.apply(signed.copy(pendingProposal = offer), human, accept, runtime))
        }
    }

    @Test
    fun onlyTheAddressedHumanCanSeeAndAnswerAnOfferAndSavesKeepTheOldShape() {
        val base = GameEngine.createNewGame(
            RaceId.TERRAN,
            GameSettings(humanPlayerCount = 2, aiCount = 4, randomEventsEnabled = false), runtime
        )
        val host = base.playerEmpireId
        val recipient = base.empires.single { it.isPlayer && it.id != host }.id
        val mapping = mapOf(Seat.HOST to host, Seat.TWO to recipient)
        val ready = base.copy(
            playerEmpireId = recipient,
            activeHumanIndex = 1,
            empires = base.empires.map {
                if (it.isPlayer) it.copy(relations = it.relations.mapValues { 0 })
                else it.copy(relations = mapOf(host to 0, recipient to 100))
            }
        )
        val offered = generateSequence { GameEngine.processNextTurn(ready, runtime).nextState }
            .take(64).first { it.pendingProposal != null }
        val proposal = offered.pendingProposal!!
        assertEquals(recipient, proposal.targetEmpireId)
        val json = Json { encodeDefaults = true }
        val save = json.encodeToString(offered)
        val legacy = offered.copy(pendingProposal = proposal.copy(targetEmpireId = null))
        assertFalse(save.contains("targetEmpireId"))
        assertEquals(json.encodeToString(legacy), save)
        assertEquals(legacy, json.decodeFromString<GameState>(save))

        fun view(world: GameState, seat: Seat) = SeatProjector.project(world, seat, mapping, emptyMap())
        assertNull(view(offered, Seat.HOST).public.pendingProposal)
        assertNull(view(offered, Seat.TWO).public.pendingProposal)
        val next = (OrderRules.apply(offered, host, Order.EndStrategyTurn, runtime) as RuleResult.Accepted).next
        val addressed = view(next, Seat.TWO)
        assertEquals(proposal.fromEmpireId, addressed.public.pendingProposal?.from?.value)
        assertEquals(recipient, addressed.toUiGameBoard(2, BoardSource.JOINED_ONLINE, true).gameState.pendingProposal?.targetEmpireId)
        SeatViewValidator.validate(addressed)
        for (intent in listOf(TreatyIntent.ACCEPT_PROPOSAL, TreatyIntent.DECLINE_PROPOSAL)) {
            val answer = Order.Contact(EmpireId(proposal.fromEmpireId), ForeignOp.Treaty(intent))
            assertEquals(RuleResult.Rejected(Reason.UNAVAILABLE), OrderRules.apply(offered, host, answer, runtime))
            val answered = OrderRules.apply(next, recipient, answer, runtime) as RuleResult.Accepted
            assertNull(answered.next.pendingProposal)
        }
    }
}
