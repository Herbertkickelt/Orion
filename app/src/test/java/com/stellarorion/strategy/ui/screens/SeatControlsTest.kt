package com.stellarorion.strategy.ui.screens

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.*
import com.stellarorion.strategy.domain.view.*
import com.stellarorion.strategy.ui.*
import org.junit.Assert.*
import org.junit.Test

class SeatControlsTest {
    private fun world() = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(aiCount = 1, humanPlayerCount = 2), EngineRuntime.seeded(73))

    @Test
    fun commandCountIncludesUnknownTransitAndRecognizesCustomCivilianHulls() {
        val state = world()
        val me = state.playerEmpireId
        val fleet = state.localPlayerFleets().first()
        val stacks = listOf(
            ShipStack("custom_battleship", "New class", HullSize.BATTLESHIP, 7, 0),
            ShipStack("custom_ark", "New ark", HullSize.COLONY_SHIP, 3, 0),
            ShipStack("custom_transport", "Carrier", HullSize.TRANSPORT_SHIP, 2, 0),
            ShipStack("unknown", "Old design", null, 9, 0)
        )
        val view = SeatProjector.project(state, Seat.HOST, mapOf(Seat.HOST to me), emptyMap()).copy(
            ownFleets = listOf(fleet.copy(journey = FleetJourney.UnknownTransit, ships = stacks))
        )
        val board = view.toUiGameBoard(4, BoardSource.JOINED_ONLINE, false)
        assertTrue(board.gameState.fleets.isEmpty())
        assertEquals(7, BoardInteraction(board, false, view).playerFleets(board.gameState).commandPoints())
    }

    @Test
    fun staleOwnershipAndAnAbsentVisibleBaseDoNotCertifyVacancyOrWeakDefenses() {
        val state = world()
        val me = state.playerEmpireId
        val ai = state.empires.single { !it.isPlayer }
        val home = state.systems.first { it.planets.any { p -> p.owner == me } }
        val fleet = state.localPlayerFleets().first { it.stationedAt == home.id }
        val vacant = home.copy(outpostOwnerId = null, guardian = null, starbase = null,
            planets = home.planets.map { it.copy(owner = null, buildings = emptyList()) })
        val local = localBoard(state)
        val blank = local.copy(source = BoardSource.JOINED_ONLINE, observation = local.observation.copy(
            surveyedSystems = setOf(BeaconId(home.id)), ownFleets = listOf(fleet.copy(colonyShips = 1))
        ))
        val stale = BoardInteraction(blank, false)
        assertFalse(mayFoundOutpost(state, vacant, stale))
        assertNull(knownSystemSecurity(state, vacant, stale))
        fun live(owner: EmpireId?) = BoardInteraction(blank.copy(observation = blank.observation.copy(
            liveSystems = setOf(BeaconId(home.id)), knownOwnership = vacant.planets.associate { PlanetId(it.id) to Knowledge.Known(owner) }
        )), false)
        assertTrue(mayFoundOutpost(state, vacant, live(null)))
        assertFalse(mayFoundOutpost(state, vacant.copy(outpostOwnerId = ai.id), live(null)))
        assertFalse(mayFoundOutpost(state, vacant, live(EmpireId(ai.id))))
        assertNull(knownSystemSecurity(state, vacant, live(EmpireId(ai.id))))
        assertEquals(false, knownSystemSecurity(state, vacant, live(EmpireId(me))))
    }

    @Test
    fun marketDisplaysOnlyTheFourPurchasesThatTheAuthorityWillHonor() {
        val initial = world()
        val me = initial.playerEmpireId
        val ai = initial.empires.single { !it.isPlayer }
        val stock = listOf("comp_1", "const_1", "field_1", "planet_1", "prop_1", "weap_1")
        val state = initial.copy(empires = initial.empires.map {
            when (it.id) {
                me -> it.copy(bc = 2000, researchedTechs = emptyList(), lockedTechIds = emptyList())
                ai.id -> it.copy(researchedTechs = stock)
                else -> it
            }
        })
        val local = BoardInteraction(localBoard(state), false)
        val view = SeatProjector.project(state, Seat.HOST, mapOf(Seat.HOST to me), emptyMap())
        val online = BoardInteraction(view.toUiGameBoard(9, BoardSource.JOINED_ONLINE, true), false, view)
        val stub = online.board.gameState.empires.single { it.id == ai.id }
        assertTrue(stub.researchedTechs.isEmpty())
        val shown = online.techQuotes(online.board.gameState, stub, MarketSide.BUY)
        assertEquals(4, shown.size)
        val updatedAi = state.empires.single { it.id == ai.id }
        assertEquals(local.techQuotes(state, updatedAi, MarketSide.BUY), shown)
        for (quote in shown) {
            var campaign = LocalCampaign.restore(state)
            val order = requireNotNull(online.quotedOrder(ai.id, quote, MarketSide.BUY))
            assertEquals(Order.Contact(EmpireId(ai.id), ForeignOp.BuyTech(quote.tech)), order)
            assertNull(online.quotedOrder(ai.id, quote.copy(priceBc = quote.priceBc + 1), MarketSide.BUY))
            assertTrue(campaign.play(order) { campaign = it } is RuleResult.Accepted)
            val buyer = campaign.world.empires.single { it.id == me }
            assertEquals(2000 - quote.priceBc, buyer.bc)
            assertTrue(quote.tech.value in buyer.researchedTechs)
        }
        val notShown = stock.first { id -> shown.none { it.tech.value == id } }
        val unlisted = Order.Contact(EmpireId(ai.id), ForeignOp.BuyTech(TechId(notShown)))
        assertTrue(LocalCampaign.restore(state).play(unlisted) { fail("Unlisted purchase settled") } is RuleResult.Rejected)
    }

    @Test
    fun chartsAndMarketsOnlyUseTheCommandersRowsAndProjectedOffers() {
        val initial = world()
        val me = initial.playerEmpireId
        val human = initial.empires.single { it.isPlayer && it.id != me }
        val ai = initial.empires.single { !it.isPlayer }
        val state = initial.copy(turn = 8, statsHistory = listOf(
            TurnStat(7, ai.id, 99123, 55, 22, 400), TurnStat(8, me, 100, 8, 2, 73)
        ))
        val view = SeatProjector.project(state, Seat.HOST, mapOf(Seat.HOST to me, Seat.TWO to human.id), emptyMap())
        val online = BoardInteraction(view.toUiGameBoard(5, BoardSource.HOSTED_ONLINE, true), false, view)
        assertEquals(listOf(ScorePoint(8, 73)), online.scoreChart(online.board.gameState))
        assertEquals(listOf(ScorePoint(8, 73)), BoardInteraction(localBoard(state), false).scoreChart(state))
        val humanStub = online.board.gameState.empires.single { it.id == human.id }
        assertNull(online.aiDoctrine(humanStub))
        assertNull(BoardInteraction(localBoard(state), false).aiDoctrine(human))
        for (side in MarketSide.entries) {
            assertTrue(online.techQuotes(online.board.gameState, humanStub, side).isEmpty())
            assertTrue(BoardInteraction(localBoard(state), false).techQuotes(state, human, side).isEmpty())
        }
        val detached = online.copy(seatView = null)
        // Even when handed the full fixture, a table without a matching position has no fallback.
        assertTrue(detached.scoreChart(state).isEmpty())
        assertTrue(detached.techQuotes(state, ai, MarketSide.SELL).isEmpty())
    }
}
