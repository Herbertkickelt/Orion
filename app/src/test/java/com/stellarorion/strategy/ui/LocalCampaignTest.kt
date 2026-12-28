package com.stellarorion.strategy.ui

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.*
import com.stellarorion.strategy.domain.view.BoardSource
import com.stellarorion.strategy.network.MultiplayerLifecycle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class LocalCampaignTest {
    private fun start(seed: Int = 11, humans: Int = 1) = LocalCampaign.start(
        RaceId.TERRAN, GameSettings(aiCount = 1, humanPlayerCount = humans, randomEventsEnabled = false), EngineRuntime.seeded(seed)
    )

    @Test
    fun acceptedOrdersPublishTheNewWorldWhileRejectedOrdersPublishNothing() {
        var campaign = start()
        val actor = campaign.world.playerEmpireId
        val before = campaign.world.empires.single { it.id == actor }
        val home = campaign.world.systems.flatMap { it.planets }.first { it.owner == actor }
        val focus = Order.Colony(PlanetId(home.id), ColonyOp.Specialize(PlanetSpecialization.RESEARCH))
        assertTrue(campaign.play(focus) { campaign = it } is RuleResult.Accepted)
        assertEquals(PlanetSpecialization.RESEARCH, campaign.world.systems.flatMap { it.planets }.single { it.id == home.id }.specialization)
        assertTrue(campaign.play(Order.Empire(EmpireOp.TrainSpy)) { campaign = it } is RuleResult.Accepted)
        val trained = campaign.world.empires.single { it.id == actor }
        assertEquals(before.bc - 300, trained.bc)
        assertEquals(before.spyAgents + 1, trained.spyAgents)

        val rivalHome = campaign.world.systems.flatMap { it.planets }.first { it.owner != null && it.owner != actor }
        assertTrue(campaign.play(focus.copy(id = PlanetId(rivalHome.id))) { fail("Rejected order published a campaign") } is RuleResult.Rejected)
    }

    @Test
    fun interleavingAnotherCampaignAndARejectedOrderDoesNotChangeTheSeededTurn() {
        var first = start()
        var control = start()
        var unrelated = start(692)
        repeat(3) {
            unrelated.play(Order.EndStrategyTurn) { unrelated = it }
            first.play(Order.AtPlanet(PlanetId("missing"), OrbitOp.SETTLE)) { fail("Unknown planet accepted") }
            assertTrue(first.play(Order.EndStrategyTurn) { first = it } is RuleResult.Accepted)
            assertTrue(control.play(Order.EndStrategyTurn) { control = it } is RuleResult.Accepted)
            assertEquals(control.world, first.world)
        }
    }

    @Test
    fun hotseatPassesTheCurtainBeforeTheNextCommanderCanSpend() {
        var campaign = start(humans = 2)
        val first = campaign.world.playerEmpireId
        assertTrue(campaign.play(Order.EndStrategyTurn) { campaign = it } is RuleResult.Accepted)
        assertTrue(campaign.world.awaitingHotseatHandoff)
        assertNotEquals(first, campaign.world.playerEmpireId)
        assertFalse(localBoard(campaign.world).canMove)
        assertTrue(campaign.play(Order.Empire(EmpireOp.TrainSpy)) { fail("The curtain allowed an order") } is RuleResult.Rejected)
        campaign = campaign.confirmHandoff()
        assertTrue(campaign.play(Order.Empire(EmpireOp.TrainSpy)) { campaign = it } is RuleResult.Accepted)
    }

    @Test
    fun hotseatDefenderCanFinishTheirBattleAndReturnsControlBehindTheCurtain() {
        var campaign = start(humans = 2)
        val world = campaign.world
        val defender = world.empires.single { it.isPlayer && it.id != world.playerEmpireId }
        val attacker = world.empires.single { !it.isPlayer }
        val home = world.systems.first { s -> s.planets.any { it.owner == defender.id } }
        val battle = CombatState(home.id, attacker.id, defender.id, emptyList(), emptyList(), 1, isFinished = true, winner = defender.id)
        campaign = LocalCampaign.restore(world.copy(activeCombat = battle))
        assertEquals(defender.id, localBoard(campaign.world).gameState.playerEmpireId)
        assertTrue(campaign.play(Order.Battle(BattleOp.Close)) { campaign = it } is RuleResult.Accepted)
        assertNull(campaign.world.activeCombat)
        assertEquals(world.playerEmpireId, localBoard(campaign.world).gameState.playerEmpireId)
        assertTrue(campaign.world.awaitingHotseatHandoff)
    }

    @Test
    fun openingAttachedAndNotYetClearedTableBoardsNeverFallBackToLocalOrders() {
        for (source in BoardSource.entries) {
            assertFalse(mayDispatchOffline(MultiplayerLifecycle.Opening(1), source))
            assertFalse(mayDispatchOffline(MultiplayerLifecycle.Attached(1), source))
        }
        assertFalse(mayDispatchOffline(MultiplayerLifecycle.Closed(2), BoardSource.HOSTED_ONLINE))
        assertFalse(mayDispatchOffline(MultiplayerLifecycle.Closed(2), BoardSource.JOINED_ONLINE))
        assertTrue(mayDispatchOffline(MultiplayerLifecycle.Closed(2), BoardSource.LOCAL))
    }

    @Test
    fun restoredOffersWithoutARecipientAreDroppedInsteadOfReassigned() {
        val campaign = start(humans = 2)
        val world = campaign.world
        val proposal = DiplomaticProposal(world.empires.single { !it.isPlayer }.id, TreatyKind.TECH_TRADE, world.turn,
            targetEmpireId = world.playerEmpireId, techId = "comp_1", priceBc = 73)
        val offered = world.copy(pendingProposal = proposal)
        assertEquals(proposal, offered.proposalForCommander())
        assertNull(offered.copy(playerEmpireId = world.empires.last { it.isPlayer }.id).proposalForCommander())
        assertNull(offered.copy(awaitingHotseatHandoff = true).proposalForCommander())
        val imported = Json.decodeFromString<GameState>(Json.encodeToString(offered))
        assertNull(LocalCampaign.restore(imported).world.pendingProposal)
    }

    @Test
    fun olderPreferencesAndEmptySaveJsonUseNewFeatureDefaults() {
        val prefs = Json.decodeFromString<AppPreferences>("""{"language":"GERMAN","soundEnabled":false}""")
        assertFalse(prefs.soundEnabled)
        assertFalse(prefs.colorblindMode)
        assertEquals("Sicherheit", stringsFor(prefs.language).overlayLabel(MapOverlayMode.SECURITY))
        val settings = Json.decodeFromString<GameState>("{}").settings
        assertTrue(settings.wormholesEnabled)
        assertTrue(settings.guardiansEnabled)
        assertEquals(1, settings.anomalyDensity)
    }
}
