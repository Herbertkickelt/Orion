package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignDecisionTest {
    private val settings = GameSettings(
        galaxySize = GalaxySize.SMALL, humanPlayerCount = 2, aiCount = 2,
        enableCrisis = false, randomEventsEnabled = false
    )

    private fun world(options: GameSettings = settings): GameState =
        GameEngine.createNewGame(RaceId.TERRAN, options, EngineRuntime.seeded(15))

    private fun nextRound(world: GameState, runtime: EngineRuntime = EngineRuntime.seeded(41)): GameState {
        var next = world
        do {
            next = GameEngine.processNextTurn(next.copy(awaitingHotseatHandoff = false), runtime).nextState
        } while (next.turn == world.turn)
        return next
    }

    private fun assertGuestVictory(prepared: GameState, type: String) {
        val next = nextRound(prepared)
        assertEquals(GameStateStatus.VICTORY, next.status)
        assertEquals(type, next.victoryType)
        assertEquals(prepared.empires.filter { it.isPlayer }[1].id, next.victorEmpireId)
        assertEquals(prepared.playerEmpireId, next.playerEmpireId)
        assertEquals(0, next.activeHumanIndex)
        assertEquals(next.victorEmpireId, Json.decodeFromString<GameState>(Json.encodeToString(next)).victorEmpireId)
    }

    @Test
    fun `the second human wins with a Science Nexus and its technology in their own empire`() {
        val base = world()
        val (host, guest) = base.empires.filter { it.isPlayer }
        val nexus = MegastructureType.SCIENCE_NEXUS
        fun prepared(researcher: String) = base.copy(
            empires = base.empires.map { if (it.id == researcher) it.copy(researchedTechs = listOf("mega_2")) else it },
            systems = base.systems.map { system ->
                if (system.planets.none { it.owner == guest.id }) system else system.copy(
                    megastructure = Megastructure(nexus, nexus.displayName, system.id, nexus.cost, nexus.cost, true, nexus.bonusDesc)
                )
            }
        )
        val split = nextRound(prepared(host.id))
        assertEquals(GameStateStatus.PLAYING, split.status)
        assertNull(split.victorEmpireId)
        assertGuestVictory(prepared(guest.id), "Scientific Ascension")
    }

    @Test
    fun `the second human can win by conquest`() {
        val base = world()
        val guest = base.empires.filter { it.isPlayer }[1]
        val prepared = base.copy(systems = base.systems.map { system ->
            system.copy(planets = system.planets.map { if (it.owner == null) it.copy(owner = guest.id) else it })
        })
        assertGuestVictory(prepared, "Galactic Conquest")
    }

    @Test
    fun `the second human can win by economy`() {
        val base = world()
        val guest = base.empires.filter { it.isPlayer }[1]
        val routes = base.empires.filterNot { it.isPlayer }.map { TradeRoute("route_${it.id}", guest.id, it.id, 15) }
        val prepared = base.copy(empires = base.empires.map { if (it == guest) it.copy(bc = 15_100, tradeRoutes = routes) else it })
        assertGuestVictory(prepared, "Economic Hegemony")
    }

    @Test
    fun `the second human can win by diplomacy`() {
        val base = world()
        val guest = base.empires.filter { it.isPlayer }[1]
        val allies = base.empires.filterNot { it.isPlayer }.associate { it.id to DiplomaticStatus.ALLIANCE }
        val prepared = base.copy(empires = base.empires.map {
            when {
                it == guest -> it.copy(status = it.status + allies)
                !it.isPlayer -> it.copy(status = it.status + (guest.id to DiplomaticStatus.ALLIANCE))
                else -> it
            }
        })
        assertGuestVictory(prepared, "Diplomatic Federation")
    }

    @Test
    fun `score supremacy still compares every empire and records who led`() {
        val base = world(settings.copy(maxTurnsScoreLimit = 2))
        val guest = base.empires.filter { it.isPlayer }[1]
        val ai = base.empires.first { !it.isPlayer }
        for (leader in listOf(guest, ai)) {
            val next = nextRound(base.copy(empires = base.empires.map { if (it == leader) it.copy(bc = 12_000) else it }))
            assertEquals(leader.id, next.victorEmpireId)
            if (leader.isPlayer) {
                val score = next.empires.single { it.id == leader.id }.empireScore
                assertEquals(GameStateStatus.VICTORY, next.status)
                assertEquals("Score Supremacy ($score pts)", next.victoryType)
            } else {
                assertEquals(GameStateStatus.DEFEAT, next.status)
                assertNull(next.victoryType)
            }
        }
    }

    @Test
    fun `consecutive dilemmas rotate between humans without giving away the next strategic turn`() {
        var state = world(settings.copy(humanPlayerCount = 3, aiCount = 0, randomEventsEnabled = true, maxTurnsScoreLimit = 200))
        val humans = state.empires.map { it.id }
        val runtime = EngineRuntime.seeded(71)
        val owners = mutableListOf<String>()
        repeat(180) {
            val next = nextRound(state, runtime)
            val event = next.activeEvent
            if (event == null || event.choices.isEmpty()) {
                if (event != null) assertEquals(humans.first(), next.eventDecisionEmpireId)
                state = next.copy(activeEvent = null)
                return@repeat
            }
            val pending = Json.decodeFromString<GameState>(Json.encodeToString(next))
            val owner = pending.eventDecisionEmpireId
            owners += owner
            assertEquals(humans[(owners.size - 1) % humans.size], owner)
            val choice = event.choices.first { it.moraleDelta != 0 && (it.bcDelta != 0 || it.epDelta != 0) }
            state = GameEngine.applyEventChoice(pending, choice.id)
            assertNull(state.activeEvent)
            assertEquals(humans.first(), state.playerEmpireId)
            assertEquals(0, state.activeHumanIndex)
            val updated = state.empires.single { it.id == owner }
            val before = pending.empires.single { it.id == owner }
            assertEquals((before.bc + choice.bcDelta).coerceAtLeast(0), updated.bc)
            assertEquals(before.espionagePoints + choice.epDelta, updated.espionagePoints)
            assertEquals(pending.empires.filterNot { it.id == owner }, state.empires.filterNot { it.id == owner })
            val planets = state.systems.flatMap { it.planets }.associateBy { it.id }
            for (planet in pending.systems.flatMap { it.planets }) {
                val morale = if (planet.owner == owner) (planet.morale + choice.moraleDelta).coerceIn(15, 100) else planet.morale
                assertEquals(morale, planets.getValue(planet.id).morale)
            }
            if (owners.size == humans.size + 1) return
        }
        throw AssertionError("Only ${owners.size} choice events in the seeded campaign")
    }

    @Test
    fun `only the dilemma owner can choose the reward before the first commander resumes strategy`() {
        val base = world()
        val (host, guest) = base.empires.filter { it.isPlayer }
        val dilemma = GameData.RANDOM_EVENTS.single { it.id == "choice_precursor_ai" }
        val order = Order.Event(EventId(dilemma.id), EventOp.Choose(ChoiceId("c_ai_scrap")))
        val pending = base.copy(activeEvent = dilemma, lastChoiceEmpireId = guest.id)
        val runtime = EngineRuntime.seeded(19)
        assertEquals(ActivePhase.EVENT to guest.id, OrderRules.activeDecision(pending))
        assertEquals(RuleResult.Rejected(Reason.WRONG_PHASE), OrderRules.apply(pending, host.id, order, runtime))
        val next = (OrderRules.apply(pending, guest.id, order, runtime) as RuleResult.Accepted).next
        assertEquals(guest.bc + 150, next.empires.single { it.id == guest.id }.bc)
        assertEquals(guest.alloys + 140, next.empires.single { it.id == guest.id }.alloys)
        assertEquals(host, next.empires.single { it.id == host.id })
        assertEquals(ActivePhase.STRATEGY to host.id, OrderRules.activeDecision(next))
        assertEquals(0, next.activeHumanIndex)
    }

    @Test
    fun `a senate deadline keeps cast votes and clears ballots for the next session`() {
        val base = world(settings.copy(aiCount = 0))
        val resolution = SenateResolution("res_colonial_fund", "Fund", "", "res_colonial_fund", votesFor = 1, sessionTurn = base.turn)
        val senate = SenateState(nextSessionTurn = 3, activeResolution = resolution, humanVotes = mapOf(base.playerEmpireId to true))
        val expired = nextRound(base.copy(senate = senate))
        assertEquals(listOf(resolution.effectCode), expired.senate.enactedLaws)
        assertNull(expired.senate.activeResolution)
        assertTrue(expired.senate.humanVotes.isEmpty())
        val reopened = nextRound(expired)
        assertEquals(reopened.turn, reopened.senate.activeResolution?.sessionTurn)
        assertTrue(reopened.senate.humanVotes.isEmpty())
    }

    @Test
    fun `a passed Peace Summit has the same effects at the final ballot and the deadline`() {
        val base = world(settings.copy(aiCount = 0))
        val (host, guest) = base.empires
        val resolution = SenateResolution("res_peace_summit", "Peace Summit", "", "res_peace_summit", sessionTurn = base.turn)
        val firstBallot = Order.Ballot(ResolutionId(resolution.id), aye = true)
        val atWar = base.copy(
            empires = listOf(
                host.copy(status = mapOf(guest.id to DiplomaticStatus.WAR), relations = mapOf(guest.id to 20)),
                guest.copy(status = mapOf(host.id to DiplomaticStatus.WAR), relations = mapOf(host.id to 90))
            ),
            senate = base.senate.copy(activeResolution = resolution)
        )
        val runtime = EngineRuntime.seeded(41)
        val voting = (OrderRules.apply(atWar, host.id, firstBallot, runtime) as RuleResult.Accepted).next
        val guestTurn = GameEngine.processNextTurn(voting, runtime).nextState.copy(awaitingHotseatHandoff = false)
        val finalBallot = (OrderRules.apply(guestTurn, guest.id, firstBallot, runtime) as RuleResult.Accepted).next
        val deadline = GameEngine.processNextTurn(guestTurn, runtime).nextState

        for (closed in listOf(finalBallot, deadline)) {
            assertEquals(listOf(resolution.effectCode), closed.senate.enactedLaws)
            assertNull(closed.senate.activeResolution)
            assertTrue(closed.senate.humanVotes.isEmpty())
            val (afterHost, afterGuest) = closed.empires
            assertEquals(DiplomaticStatus.PEACE, afterHost.status[guest.id])
            assertEquals(DiplomaticStatus.PEACE, afterGuest.status[host.id])
            assertEquals(35, afterHost.relations[guest.id])
            assertEquals(100, afterGuest.relations[host.id])
        }
    }

    @Test
    fun `an old save does not invent a winner ballot or event recipient`() {
        val state = Json.decodeFromString<GameState>("""{"playerEmpireId":"guest","activeEvent":{"id":"old","title":"Old","description":"","effectType":"CHOICE_DILEMMA","effectValue":0}}""")
        assertNull(state.victorEmpireId)
        assertTrue(state.senate.humanVotes.isEmpty())
        assertEquals("guest", state.eventDecisionEmpireId)
    }
}
