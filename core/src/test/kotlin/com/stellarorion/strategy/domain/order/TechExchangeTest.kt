package com.stellarorion.strategy.domain.order

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.view.Seat
import com.stellarorion.strategy.domain.view.SeatProjector
import org.junit.Assert.*
import org.junit.Test

class TechExchangeTest {
    private val runtime = EngineRuntime.seeded(73)
    private val base = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(humanPlayerCount = 2, aiCount = 1), runtime)
    private val human = base.empires.single { it.id == base.playerEmpireId }.copy(bc = 500)
    private val guest = base.empires.single { it.isPlayer && it.id != human.id }
    private val ai = base.empires.single { !it.isPlayer }.copy(bc = 300, relations = mapOf(human.id to 50))
    private val firstTier = listOf("comp_1", "const_1", "field_1", "planet_1", "prop_1", "weap_1")
    private val unavailable = RuleResult.Rejected(Reason.UNAVAILABLE)
    private val acceptOffer = ForeignOp.Treaty(TreatyIntent.ACCEPT_PROPOSAL)

    private fun world(player: Empire = human, rival: Empire = ai, other: Empire = guest) = base.copy(empires = listOf(player, other, rival))
    private fun GameState.empire(id: String) = empires.single { it.id == id }
    private fun GameState.play(op: ForeignOp, other: String = ai.id) =
        OrderRules.apply(this, playerEmpireId, Order.Contact(EmpireId(other), op), runtime.fork())
    private fun GameState.relationship(other: String = ai.id) = SeatProjector.project(this, Seat.HOST,
        mapOf(Seat.HOST to human.id, Seat.TWO to guest.id), emptyMap()).me.diplomacy.single { it.other.value == other }

    @Test
    fun buyOrdersHonorOnlyTheFourDisplayedAffordableUnlockedTechsInCatalogOrder() {
        val player = human.copy(bc = 50, currentTechId = "comp_1", lockedTechIds = listOf("field_1"), techProgress = mapOf("comp_1" to 17))
        val ready = world(player, ai.copy(researchedTechs = firstTier.reversed() + "comp_3"))
        val shown = ready.relationship().buyQuotes
        assertEquals(listOf("comp_1", "const_1", "planet_1", "prop_1").map { TechQuote(TechId(it), 50) }, shown)
        for (quote in shown) {
            val next = (ready.play(ForeignOp.BuyTech(quote.tech)) as RuleResult.Accepted).next
            assertEquals(0, next.empire(human.id).bc)
            assertEquals(350, next.empire(ai.id).bc)
            assertEquals(listOf(quote.tech.value), next.empire(human.id).researchedTechs)
            assertEquals(ready.empire(ai.id).researchedTechs, next.empire(ai.id).researchedTechs)
            assertEquals(56, next.empire(ai.id).relations[human.id])
            assertTrue(next.relationship().buyQuotes.isEmpty())
            assertEquals(unavailable, next.play(ForeignOp.BuyTech(quote.tech)))
        }
        for (id in listOf("weap_1", "field_1", "comp_3", "not_in_catalog")) {
            assertEquals(unavailable, ready.play(ForeignOp.BuyTech(TechId(id))))
        }
        val penniless = world(player.copy(bc = 49), ready.empire(ai.id))
        assertTrue(penniless.relationship().buyQuotes.isEmpty())
        assertEquals(unavailable, penniless.play(ForeignOp.BuyTech(TechId("comp_1"))))
    }

    @Test
    fun salesRespectTheAiBuyersFundsLocksAndOwnWillingnessThreshold() {
        val seller = human.copy(researchedTechs = firstTier, relations = mapOf(ai.id to 100))
        val buyId = TechId("const_1")
        for ((personality, threshold) in listOf(AiPersonality.AGGRESSOR to 50, AiPersonality.TRADER to 20)) {
            fun ready(relation: Int, funds: Int) = world(seller, ai.copy(bc = funds, personality = personality,
                relations = mapOf(human.id to relation), lockedTechIds = listOf("comp_1")))
            val willing = ready(threshold, 50)
            assertEquals(listOf("const_1", "field_1", "planet_1", "prop_1").map { TechQuote(TechId(it), 50) }, willing.relationship().sellQuotes)
            for (id in listOf("comp_1", "weap_1", "missing")) assertEquals(unavailable, willing.play(ForeignOp.SellTech(TechId(id))))
            val sold = (willing.play(ForeignOp.SellTech(buyId)) as RuleResult.Accepted).next
            assertEquals(seller.bc + 50, sold.empire(human.id).bc)
            assertEquals(0, sold.empire(ai.id).bc)
            assertEquals(firstTier, sold.empire(human.id).researchedTechs)
            assertEquals(listOf(buyId.value), sold.empire(ai.id).researchedTechs)
            assertEquals(threshold + 4, sold.empire(ai.id).relations[human.id])
            assertEquals(unavailable, sold.play(ForeignOp.SellTech(buyId)))
            for (blocked in listOf(ready(threshold - 1, 2000), ready(threshold, 49))) {
                assertTrue(blocked.relationship().sellQuotes.isEmpty())
                assertEquals(unavailable, blocked.play(ForeignOp.SellTech(buyId)))
            }
        }
    }

    @Test
    fun humanContactsAndEitherDeclarationOfWarCloseBothSidesOfTheMarket() {
        val seller = human.copy(researchedTechs = listOf("comp_1"))
        val rival = ai.copy(researchedTechs = listOf("const_1"))
        val humanContact = world(seller, rival, guest.copy(researchedTechs = listOf("const_1")))
        val blocked = listOf(
            humanContact to guest.id,
            world(seller.copy(status = mapOf(ai.id to DiplomaticStatus.WAR)), rival) to ai.id,
            world(seller, rival.copy(status = mapOf(human.id to DiplomaticStatus.WAR))) to ai.id
        )
        for ((state, other) in blocked) {
            val relation = state.relationship(other)
            assertTrue(relation.buyQuotes.isEmpty() && relation.sellQuotes.isEmpty())
            assertEquals(unavailable, state.play(ForeignOp.BuyTech(TechId("const_1")), other))
            assertEquals(unavailable, state.play(ForeignOp.SellTech(TechId("comp_1")), other))
        }
    }

    @Test
    fun anAddressedSaleSettlesTheStoredPriceOnceEvenWhenTheCurrentMarketDisagrees() {
        val seller = ai.copy(personality = AiPersonality.DIPLOMAT, researchedTechs = listOf("comp_2"))
        val player = human.copy(currentTechId = "comp_2", researchedTechs = listOf("comp_1"), techProgress = mapOf("comp_2" to 30),
            relations = mapOf(ai.id to 50))
        val marketPrice = world(player, seller).relationship().buyQuotes.single().priceBc
        for (price in listOf(17, 73)) {
            assertNotEquals(marketPrice, price)
            val offer = DiplomaticProposal(ai.id, TreatyKind.TECH_TRADE, 1, targetEmpireId = human.id, techId = "comp_2", priceBc = price)
            val ready = world(player.copy(bc = price), seller).copy(pendingProposal = offer)
            val next = (ready.play(acceptOffer) as RuleResult.Accepted).next
            val buyer = next.empire(human.id)
            assertEquals(0, buyer.bc)
            assertEquals(listOf("comp_1", "comp_2"), buyer.researchedTechs)
            assertNull(buyer.currentTechId)
            assertFalse("comp_2" in buyer.techProgress)
            assertEquals(seller.bc + price, next.empire(ai.id).bc)
            assertEquals(seller.researchedTechs, next.empire(ai.id).researchedTechs)
            assertEquals(56, buyer.relations[ai.id])
            assertEquals(56, next.empire(ai.id).relations[human.id])
            assertNull(next.pendingProposal)
            assertEquals(unavailable, next.play(acceptOffer))
            assertEquals(guest, next.empire(guest.id))
        }
    }

    @Test
    fun proposalsRecheckBothPartiesTermsAndEligibilityAndDoNotEvictAnOfferOnFailure() {
        val seller = ai.copy(researchedTechs = listOf("comp_2"))
        val buyer = human.copy(researchedTechs = listOf("comp_1"))
        val offer = DiplomaticProposal(ai.id, TreatyKind.TECH_TRADE, 1, targetEmpireId = human.id, techId = "comp_2", priceBc = 73)
        fun offered(b: Empire = buyer, s: Empire = seller, p: DiplomaticProposal = offer) = world(b, s).copy(pendingProposal = p)
        for (state in listOf(
            offered(p = offer.copy(targetEmpireId = null)), offered(p = offer.copy(targetEmpireId = guest.id)),
            offered(p = offer.copy(fromEmpireId = guest.id)), offered(p = offer.copy(techId = null)),
            offered(p = offer.copy(techId = "not in catalog")), offered(p = offer.copy(priceBc = 0)),
            offered(p = offer.copy(priceBc = OrderRules.MAX_TECH_PRICE_BC + 1)), offered(s = seller.copy(bc = Int.MAX_VALUE)),
            offered(s = seller.copy(researchedTechs = emptyList())), offered(b = buyer.copy(researchedTechs = emptyList())),
            offered(b = buyer.copy(researchedTechs = listOf("comp_1", "comp_2"))), offered(b = buyer.copy(lockedTechIds = listOf("comp_2"))),
            offered(b = buyer.copy(status = mapOf(ai.id to DiplomaticStatus.WAR))), offered(s = seller.copy(status = mapOf(human.id to DiplomaticStatus.WAR)))
        )) assertEquals(unavailable, state.play(acceptOffer))
        assertEquals(unavailable, offered(p = offer.copy(fromEmpireId = guest.id)).play(acceptOffer, guest.id))
        val short = offered(b = buyer.copy(bc = 72))
        assertEquals(RuleResult.Rejected(Reason.INSUFFICIENT), short.play(acceptOffer))
        val declined = (short.play(ForeignOp.Treaty(TreatyIntent.DECLINE_PROPOSAL)) as RuleResult.Accepted).next
        assertNull(declined.pendingProposal)
        assertEquals(72, declined.empire(human.id).bc)
        assertEquals(seller.bc, declined.empire(ai.id).bc)
        assertEquals(buyer.researchedTechs, declined.empire(human.id).researchedTechs)
        val listed = (offered().play(ForeignOp.BuyTech(TechId("comp_2"))) as RuleResult.Accepted).next
        assertEquals(offer, listed.pendingProposal)
        assertEquals(unavailable, listed.play(acceptOffer))
    }

    @Test
    fun aPurchasedTechnologyRespectsExclusiveResearchChoices() {
        val player = human.copy(researchedTechs = listOf("comp_1"), bonuses = human.bonuses.copy(creativeResearch = false))
        val seller = ai.copy(researchedTechs = listOf("comp_2", "comp_2b"))
        val exclusive = world(player, seller).copy(settings = base.settings.copy(researchMode = ResearchMode.MOO2_EXCLUSIVE))
        val learned = (exclusive.play(ForeignOp.BuyTech(TechId("comp_2"))) as RuleResult.Accepted).next
        assertTrue("comp_2b" in learned.empire(human.id).lockedTechIds)
        assertTrue(learned.relationship().buyQuotes.isEmpty())
        assertEquals(unavailable, learned.play(ForeignOp.BuyTech(TechId("comp_2b"))))
    }
}
