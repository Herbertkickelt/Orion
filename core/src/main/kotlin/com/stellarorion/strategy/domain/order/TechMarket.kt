package com.stellarorion.strategy.domain.order

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*

private val catalog = GameData.TECHNOLOGIES.associateBy { it.id }

internal fun DiplomaticProposal.techQuote(): TechQuote? {
    if (kind != TreatyKind.TECH_TRADE || priceBc !in 1..OrderRules.MAX_TECH_PRICE_BC) return null
    val tech = techId?.let(catalog::get) ?: return null
    return TechQuote(TechId(tech.id), priceBc)
}

internal class TechMarket(
    private val world: GameState,
    private val human: Empire,
    private val ai: Empire,
    private val side: MarketSide
) {
    private val buyer = if (side == MarketSide.BUY) human else ai
    private val seller = if (side == MarketSide.BUY) ai else human
    private val unavailable = RuleResult.Rejected(Reason.UNAVAILABLE)
    private val exclusive = world.settings.researchMode == ResearchMode.MOO2_EXCLUSIVE && !buyer.bonuses.creativeResearch

    private fun open(): Boolean {
        if (!human.isPlayer || ai.isPlayer || human.id == ai.id || GameEngine.isAtWar(buyer, seller)) return false
        if (OrderRules.activeDecision(world) != (ActivePhase.STRATEGY to human.id)) return false
        val minRelation = if (ai.personality == AiPersonality.AGGRESSOR) 50 else 20
        return side == MarketSide.BUY || (ai.relations[human.id] ?: 50) >= minRelation
    }

    private fun canTransfer(tech: TechItem): Boolean {
        if (tech.id !in seller.researchedTechs || tech.id in buyer.researchedTechs || tech.id in buyer.lockedTechIds) return false
        if (!buyer.researchedTechs.containsAll(tech.prereqs)) return false
        return !exclusive || tech.exclusiveGroup == null || buyer.researchedTechs.none { catalog[it]?.exclusiveGroup == tech.exclusiveGroup }
    }

    private fun canCredit(price: Int) = price in 1..OrderRules.MAX_TECH_PRICE_BC && seller.bc <= Int.MAX_VALUE - price

    fun window(): List<TechQuote> {
        if (!open()) return emptyList()
        val relation = buyer.relations[seller.id] ?: 50
        return GameData.TECHNOLOGIES.asSequence().filter(::canTransfer).map { tech ->
            TechQuote(TechId(tech.id), GameEngine.techTradePrice(tech.cost, relation, seller))
        }.filter { canCredit(it.priceBc) && buyer.bc >= it.priceBc }.take(OrderRules.MAX_TECH_QUOTES).toList()
    }

    fun tradeListed(id: TechId): RuleResult {
        val quote = window().firstOrNull { it.tech == id } ?: return unavailable
        return settle(quote, answeredOffer = false)
    }

    fun acceptOffer(offer: DiplomaticProposal): RuleResult {
        if (side != MarketSide.BUY || offer != world.pendingProposal || offer.fromEmpireId != seller.id ||
            offer.targetEmpireId != buyer.id) return unavailable
        val quote = offer.techQuote() ?: return unavailable
        return settle(quote, answeredOffer = true)
    }

    private fun settle(quote: TechQuote, answeredOffer: Boolean): RuleResult {
        val tech = catalog.getValue(quote.tech.value)
        val price = quote.priceBc
        if (!open() || !canTransfer(tech) || !canCredit(price)) return unavailable
        if (buyer.bc < price) return RuleResult.Rejected(Reason.INSUFFICIENT)

        val newLocks = if (exclusive && tech.exclusiveGroup != null) {
            GameData.TECHNOLOGIES.filter { it.exclusiveGroup == tech.exclusiveGroup && it.id != tech.id }.map { it.id }
        } else emptyList()
        val goodwill = if (side == MarketSide.BUY) 6 else 4
        fun Empire.goodwillWith(other: Empire): Map<String, Int> {
            val score = ((relations[other.id] ?: 50).toLong() + goodwill).coerceIn(0L, 100L).toInt()
            return relations + (other.id to score)
        }
        val next = world.copy(
            empires = world.empires.map { empire ->
                when (empire.id) {
                    seller.id -> seller.copy(bc = seller.bc + price, relations = seller.goodwillWith(buyer))
                    buyer.id -> buyer.copy(
                        bc = buyer.bc - price,
                        researchedTechs = buyer.researchedTechs + tech.id,
                        lockedTechIds = (buyer.lockedTechIds + newLocks).distinct(),
                        currentTechId = buyer.currentTechId?.takeUnless { it == tech.id || it in newLocks },
                        techProgress = buyer.techProgress - tech.id,
                        relations = buyer.goodwillWith(seller)
                    )
                    else -> empire
                }
            },
            pendingProposal = if (answeredOffer) null else world.pendingProposal
        )
        val notice = if (side == MarketSide.BUY) "Bought ${tech.name} from ${seller.name} for $price BC."
            else "Sold ${tech.name} to ${buyer.name} for $price BC."
        return RuleResult.Accepted(next, OwnNotice(notice))
    }
}
