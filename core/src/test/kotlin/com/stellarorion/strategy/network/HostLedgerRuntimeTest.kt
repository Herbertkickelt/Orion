package com.stellarorion.strategy.network

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.*
import com.stellarorion.strategy.domain.view.Seat
import com.stellarorion.strategy.domain.view.SeatProjector
import com.stellarorion.strategy.domain.view.SeatView
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HostLedgerRuntimeTest {
    private val raw = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(aiCount = 1, randomEventsEnabled = false, enableCrisis = false),
        EngineRuntime.seeded(31))
    private val host = raw.playerEmpireId
    private val ai = raw.empires.single { !it.isPlayer }.id
    private val seats = mapOf(Seat.HOST to host)
    private val world = raw.copy(
        empires = raw.empires.map { if (it.id != host) it else it.copy(espionagePoints = 500, currentTechId = "comp_1",
            techProgress = emptyMap(), bonuses = it.bonuses.copy(espionageBonus = 0.0)) },
        systems = raw.systems.mapIndexed { i, sys ->
            if (sys.planets.any { it.owner == host }) sys.copy(x = 0.05f, y = 0.05f, exploredBy = listOf(host))
            else sys.copy(x = 0.75f + i * 0.005f, y = 0.85f, exploredBy = listOf(ai))
        }
    )
    private fun spy(mission: EspionageMission) = Order.Contact(EmpireId(ai), ForeignOp.Spy(mission))
    private fun blueprint(name: String) = Order.Empire(EmpireOp.Blueprint(BlueprintSpec.from(
        DisplayName.parse(name), HullSize.SCOUT, listOf(ComponentId("engine_nuclear")))))

    private fun ledger(seed: Int, bytes: Int = HostLedger.DEFAULT_MAX_VIEW_BYTES) = HostLedger(bytes) { EngineRuntime.seeded(seed) }
    private suspend fun HostLedger.start() = startFromWorld(world, seats) as LedgerStartResult.Started
    private suspend fun HostLedger.play(seq: Long, revision: Long, order: Order) = submit(Seat.HOST, 1, 1, seq, revision, order)
    private suspend fun HostLedger.accept(seq: Long, revision: Long, order: Order) = play(seq, revision, order) as LedgerSubmitResult.Accepted
    private fun rejectionBytes(revision: Long, view: SeatView) = TableWire.host(
        HostFrame.Reply(Long.MAX_VALUE, WireResult.Rejected(revision, Reason.INSUFFICIENT), revision, view)).body.size
    private fun LedgerSubmitResult.Accepted.requiredBytes(): Int {
        val view = views.getValue(Seat.HOST)
        val reply = HostFrame.Reply(seq, WireResult.Accepted(revision, notice), revision, view)
        return maxOf(rejectionBytes(revision, view), encodedViews.getValue(Seat.HOST).size, TableWire.host(reply).body.size)
    }

    @Test
    fun failedPreflightsDiscardBothAUsedDieAndAMintedIdAndLeaveTheSequenceAvailable() = runBlocking {
        val seed = (0..100).first { seed ->
            val dice = EngineRuntime.seeded(seed).random
            dice.nextDouble() < 0.70 && dice.nextDouble() >= 0.70
        }
        val uncover = spy(EspionageMission.STEAL_MAPS)
        val steal = spy(EspionageMission.STEAL_TECH)
        val large = blueprint("星".repeat(42))
        val small = blueprint("Ark")
        val mapAttempt = OrderRules.apply(world, host, uncover, EngineRuntime.seeded(seed)) as RuleResult.Accepted
        assertTrue(SeatProjector.project(mapAttempt.next, Seat.HOST, seats, emptyMap()).surveys.size > 1)
        val designAttempt = OrderRules.apply(world, host, large, EngineRuntime.seeded(seed)) as RuleResult.Accepted
        assertEquals(1, designAttempt.next.empires.single { it.id == host }.customDesigns.size)

        ledger(seed).use { control ->
            val start = control.start()
            val expectedSpy = control.accept(2, 1, steal)
            assertEquals(120, expectedSpy.views.getValue(Seat.HOST).me.research.progress[TechId("comp_1")])
            val expectedDesign = control.accept(3, 2, small)
            val budget = maxOf(rejectionBytes(1, start.views.getValue(Seat.HOST)), expectedSpy.requiredBytes(), expectedDesign.requiredBytes())
            ledger(seed, budget).use { game ->
                assertEquals(start.views, game.start().views)
                val invalid = Order.Contact(EmpireId(host), ForeignOp.BuyTech(TechId("missing")))
                assertEquals(LedgerSubmitResult.Rejected(Reason.UNAVAILABLE, 1, 1), game.play(1, 1, invalid))
                for (oversized in listOf(uncover, large)) {
                    assertEquals(LedgerSubmitResult.Rejected(Reason.LIMIT, 1, 2), game.play(2, 1, oversized))
                    assertEquals(world, game.snapshotForLocalSave())
                    assertEquals(start.views, game.currentViews())
                    assertEquals(1L, game.currentRevision())
                }
                val actualSpy = game.accept(2, 1, steal)
                assertEquals(expectedSpy.notice, actualSpy.notice)
                assertEquals(expectedSpy.views, actualSpy.views)
                val actualDesign = game.accept(3, 2, small)
                assertEquals(expectedDesign.views.getValue(Seat.HOST).me.designs.single().id,
                    actualDesign.views.getValue(Seat.HOST).me.designs.single().id)
                assertArrayEquals(expectedDesign.encodedViews.getValue(Seat.HOST), actualDesign.encodedViews.getValue(Seat.HOST))
                assertEquals(control.snapshotForLocalSave(), game.snapshotForLocalSave())
            }
        }
    }

    private data class Step(val result: OwnNotice?, val view: SeatView, val snapshot: GameState)

    @Test
    fun twoInterleavedLedgersMatchTheirOwnIsolatedCampaignsAfterEveryOrderAndTurn() = runBlocking {
        val script = listOf(spy(EspionageMission.STEAL_TECH), blueprint("Ark"), spy(EspionageMission.STEAL_TECH),
            blueprint("Survey"), Order.EndStrategyTurn)
        suspend fun step(ledger: HostLedger, index: Int): Step {
            val revision = index + 1L
            val accepted = ledger.accept(revision, revision, script[index])
            assertEquals(revision + 1, accepted.revision)
            return Step(accepted.notice, accepted.views.getValue(Seat.HOST), ledger.snapshotForLocalSave()!!)
        }
        suspend fun isolated(seed: Int) = ledger(seed).use { ledger ->
            ledger.start()
            script.indices.map { step(ledger, it) }
        }
        val first = isolated(11)
        val second = isolated(22)
        assertNotEquals(first.last().view.me.designs, second.last().view.me.designs)
        ledger(11).use { a -> ledger(22).use { b ->
            a.start()
            b.start()
            for (i in script.indices) {
                assertEquals(first[i], step(a, i))
                a.currentViews()
                assertEquals(second[i], step(b, i))
            }
        } }
    }
}
