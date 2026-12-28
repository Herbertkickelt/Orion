package com.stellarorion.strategy.domain.view

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.*
import com.stellarorion.strategy.network.HostFrame
import com.stellarorion.strategy.network.HostLedger
import com.stellarorion.strategy.network.HostPhase
import com.stellarorion.strategy.network.LedgerStartResult
import com.stellarorion.strategy.network.LedgerSubmitResult
import com.stellarorion.strategy.network.TableWire
import com.stellarorion.strategy.network.WireResult
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class SeatDisclosureTest {
    private val base = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(humanPlayerCount = 2, aiCount = 1), EngineRuntime.seeded(73))
    private val host = base.playerEmpireId
    private val guest = base.empires.single { it.isPlayer && it.id != host }.id
    private val ai = base.empires.single { !it.isPlayer }.id
    private val seats = mapOf(Seat.HOST to host, Seat.TWO to guest)
    private val offer = DiplomaticProposal(ai, TreatyKind.TECH_TRADE, 1, targetEmpireId = guest, techId = "comp_1", priceBc = 73491)
    private fun GameState.view(seat: Seat) = SeatProjector.project(this, seat, seats, emptyMap())
    private fun atGuestTurn(state: GameState) = state.copy(playerEmpireId = guest, activeHumanIndex = 1)

    @Test
    fun onlyTheAddressedSeatReceivesOfferTermsAndOnlyDuringItsStrategyDecision() {
        val offered = base.copy(pendingProposal = offer, empires = base.empires.map {
            if (it.id == ai) it.copy(researchedTechs = listOf("comp_1")) else it
        })
        val handoff = atGuestTurn(offered)
        for (seat in seats.keys) {
            assertNull(offered.view(seat).public.pendingProposal)
            assertFalse(TableWire.host(HostFrame.Position(1, offered.view(seat))).body.decodeToString().contains("73491"))
        }
        val hostView = handoff.view(Seat.HOST)
        assertNull(hostView.public.pendingProposal)
        assertTrue(hostView.me.diplomacy.all { it.buyQuotes.isEmpty() && it.sellQuotes.isEmpty() })
        val received = TableWire.decodeHost(TableWire.host(HostFrame.Position(2, handoff.view(Seat.TWO))), HostPhase.ADMITTED, true) as HostFrame.Position
        val proposal = received.view.public.pendingProposal!!
        assertEquals(EmpireId(ai), proposal.from)
        assertEquals(TechQuote(TechId("comp_1"), 73491), proposal.quote)
        assertTrue(received.view.me.diplomacy.single { it.other.value == host }.buyQuotes.isEmpty())
        val board = received.view.toUiGameBoard(2, BoardSource.JOINED_ONLINE, true)
        assertEquals(offer, board.gameState.pendingProposal)
        assertFalse(board.canSave || board.canExport || board.canLoad || board.canImport)
        for (bad in listOf(offer.copy(targetEmpireId = null), offer.copy(fromEmpireId = host),
            offer.copy(techId = "unknown"), offer.copy(techId = null), offer.copy(priceBc = -3))) {
            assertNull(handoff.copy(pendingProposal = bad).view(Seat.TWO).public.pendingProposal)
        }
        val answer = Order.Contact(EmpireId(ai), ForeignOp.Treaty(TreatyIntent.ACCEPT_PROPOSAL))
        assertEquals(RuleResult.Rejected(Reason.UNAVAILABLE), OrderRules.apply(offered, host, answer, EngineRuntime.seeded(73)))
    }

    @Test
    fun theChartFiltersBySeatBeforeTakingItsLastFortyPointsAndDoesNotRebuildStatisticsRows() {
        val history = (1..45).flatMap { turn -> listOf(
            TurnStat(turn, host, 8765432, 3333, 9090, turn * 2),
            TurnStat(turn, guest, 8765433, 4444, 9091, turn * 3),
            TurnStat(turn, ai, 8765434, 5555, 9092, 8765435)
        ) }
        val state = base.copy(turn = 45, statsHistory = history,
            storyArc = StoryArcState(arcId = "secret_story", stageIndex = 3), antares = AntaresState(true, 93291, 48, 1),
            empires = base.empires.map { if (it.id == ai) it.copy(bc = 799999, researchPoints = 888888,
                antaresTech = true, personality = AiPersonality.AGGRESSOR, relations = mapOf(host to 93292)) else it })
        for ((seat, scale) in listOf(Seat.HOST to 2, Seat.TWO to 3)) {
            val view = state.view(seat)
            val packet = TableWire.host(HostFrame.Position(1, view))
            assertEquals((6..45).map { ScorePoint(it, it * scale) }, view.me.scoreHistory)
            assertEquals(view, (TableWire.decodeHost(packet, HostPhase.ADMITTED, true) as HostFrame.Position).view)
            val text = packet.body.decodeToString()
            for (marker in listOf("statsHistory", "storyArc", "secret_story", "antares", "personality", "AGGRESSOR", "researchedTechs", "relations",
                "8765432", "8765433", "8765434", "8765435", "93291", "93292", "799999", "888888")) {
                assertFalse("Private field $marker in $seat's position", marker in text)
            }
            val render = view.toUiGameBoard(1, BoardSource.JOINED_ONLINE, false).gameState
            assertTrue(render.statsHistory.isEmpty())
            assertEquals(StoryArcState(), render.storyArc)
            assertEquals(AntaresState(), render.antares)
            val rival = render.empires.single { it.id == ai }
            assertEquals(0, rival.bc)
            assertTrue(rival.researchedTechs.isEmpty() && rival.relations.isEmpty())
            assertFalse(rival.antaresTech)
        }
    }

    @Test
    fun undisclosedAiHoldingsLeaveTheCommandersPositionAndOrderReplyByteIdentical() = runBlocking {
        val firstFour = listOf("comp_1", "const_1", "field_1", "planet_1")
        val listed = base.copy(empires = base.empires.map {
            if (it.id == ai) it.copy(researchedTechs = firstFour, bc = 0) else it
        })
        val unlisted = listed.copy(empires = listed.empires.map {
            if (it.id == ai) it.copy(researchedTechs = firstFour + "weap_1", personality = AiPersonality.AGGRESSOR,
                bc = 92347, relations = mapOf(host to -95), techProgress = mapOf("comp_3" to 93427)) else it
        }, statsHistory = listOf(TurnStat(1, ai, 93476, 993, 854, 93477)))
        suspend fun packets(state: GameState) = HostLedger().use { ledger ->
            val start = ledger.startFromWorld(state, seats) as LedgerStartResult.Started
            val view = start.views.getValue(Seat.HOST)
            assertEquals(firstFour.map { TechId(it) }, view.me.diplomacy.single { it.other.value == ai }.buyQuotes.map { it.tech })
            val result = ledger.submit(Seat.HOST, start.sessionGeneration, start.bindings.getValue(Seat.HOST), 1, 1,
                Order.Empire(EmpireOp.TrainSpy)) as LedgerSubmitResult.Accepted
            val reply = HostFrame.Reply(1, WireResult.Accepted(result.revision, result.notice), result.revision, result.views.getValue(Seat.HOST))
            start.encodedViews.getValue(Seat.HOST) to TableWire.host(reply).body
        }
        val before = packets(listed)
        val after = packets(unlisted)
        assertArrayEquals(before.first, after.first)
        assertArrayEquals(before.second, after.second)
    }

    @Test
    fun aStaleSurveyCannotDistinguishAChangedClaimFromVacancyAndOnlyTheOwnerGetsColonyFocus() {
        val remote = base.systems.first { s -> s.planets.all { it.owner == null } }
        val hostHome = base.systems.single { s -> s.planets.any { it.owner == host } }
        val state = base.copy(systems = base.systems.map { system ->
            when (system.id) {
                remote.id -> system.copy(x = 0.95f, y = 0.95f, exploredBy = listOf(host), outpostOwnerId = guest)
                hostHome.id -> system.copy(x = 0.05f, y = 0.05f, planets = system.planets.map { it.copy(specialization = PlanetSpecialization.RESEARCH) })
                else -> system.copy(planets = system.planets.map { it.copy(specialization = PlanetSpecialization.FACTORY) })
            }
        })
        fun vacant(world: GameState) = world.copy(systems = world.systems.map { if (it.id == remote.id) it.copy(outpostOwnerId = null) else it })
        val stale = state.view(Seat.HOST)
        assertEquals(stale, vacant(state).view(Seat.HOST))
        assertNull(stale.surveys.single { it.at.value == remote.id }.live)
        val staleBoard = stale.toUiGameBoard(1, BoardSource.JOINED_ONLINE, true)
        assertFalse(BeaconId(remote.id) in staleBoard.observation.liveSystems)
        val visible = state.copy(settings = state.settings.copy(enableFogOfWar = false))
        for (world in listOf(visible, vacant(visible))) {
            val expected = world.systems.single { it.id == remote.id }.outpostOwnerId
            val view = world.view(Seat.HOST)
            SeatViewValidator.validate(view)
            assertEquals(expected, view.surveys.single { it.at.value == remote.id }.live!!.outpostOwner?.value)
            val board = view.toUiGameBoard(2, BoardSource.JOINED_ONLINE, true)
            assertTrue(BeaconId(remote.id) in board.observation.liveSystems)
            assertEquals(expected, board.gameState.systems.single { it.id == remote.id }.outpostOwnerId)
            assertEquals(PlanetSpecialization.RESEARCH, view.ownColonies.single().specialization)
            val planets = board.gameState.systems.flatMap { it.planets }
            assertEquals(PlanetSpecialization.RESEARCH, planets.single { it.owner == host }.specialization)
            assertEquals(PlanetSpecialization.NONE, planets.single { it.owner == guest }.specialization)
        }
    }

    @Test
    fun saveDefaultsStayLenientAndAnUnaddressedImportedOfferIsDroppedRatherThanReassigned() = runBlocking {
        val saves = Json { ignoreUnknownKeys = true }
        val old = """{"fromEmpireId":"$ai","kind":"TRADE","createdTurn":1,"oldLabel":"offer"}"""
        val treaty = saves.decodeFromString<DiplomaticProposal>(old)
        assertNull(treaty.techId)
        assertEquals(0, treaty.priceBc)
        assertNull(treaty.targetEmpireId)
        val serialized = saves.encodeToString(atGuestTurn(base.copy(pendingProposal = offer)))
        for (field in listOf("targetEmpireId", "specialization", "outpostOwnerId", "scoreHistory", "buyQuotes")) {
            assertFalse(field in serialized)
        }
        val imported = saves.decodeFromString<GameState>(serialized)
        assertEquals(offer.copy(targetEmpireId = null), imported.pendingProposal)
        assertTrue(imported.systems.all { s -> s.outpostOwnerId == null && s.planets.all { it.specialization == PlanetSpecialization.NONE } })
        HostLedger().use { ledger ->
            val start = ledger.startFromWorld(imported, seats) as LedgerStartResult.Started
            assertTrue(start.views.values.all { it.public.pendingProposal == null })
            assertNull(ledger.snapshotForLocalSave()!!.pendingProposal)
        }
    }
}
