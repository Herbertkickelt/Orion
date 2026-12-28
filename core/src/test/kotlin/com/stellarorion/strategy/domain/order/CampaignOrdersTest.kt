package com.stellarorion.strategy.domain.order

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.view.Seat
import com.stellarorion.strategy.domain.view.SeatProjector
import org.junit.Assert.*
import org.junit.Test

class CampaignOrdersTest {
    private val runtime = EngineRuntime.seeded(29)
    private val world = GameEngine.createNewGame(RaceId.TERRAN, GameSettings(humanPlayerCount = 2, aiCount = 0), runtime)
    private val me = world.playerEmpireId
    private val other = world.empires.single { it.id != me }.id
    private val home = world.systems.first { s -> s.planets.any { it.owner == me } }.planets.first { it.owner == me }
    private val empty = world.systems.first { s -> s.planets.none { it.owner != null } }.copy(guardian = null)
    private val ark = ShipDesign("custom_ark", me, "Survey Ark", HullSize.COLONY_SHIP, listOf("engine_nuclear"), 0, 0, 50, 2, 60)
    private val carrier = world.fleets.single { it.empireId == me }.copy(
        originSystemId = empty.id, targetSystemId = null, x = empty.x, y = empty.y
    )
    private val outpost = Order.System(BeaconId(empty.id), SystemOp.OUTPOST)
    private val unavailable = RuleResult.Rejected(Reason.UNAVAILABLE)

    private fun GameState.play(order: Order, actor: String = me) = OrderRules.apply(this, actor, order, runtime.fork())
    private fun GameState.accept(order: Order) = (play(order) as RuleResult.Accepted).next
    private fun GameState.actor() = empires.single { it.id == me }
    private fun outpostWorld(system: StarSystem = empty, vararg fleets: Fleet) = world.copy(
        empires = world.empires.map { if (it.id == me) it.copy(customDesigns = listOf(ark)) else it },
        systems = world.systems.map { if (it.id == empty.id) system else it }, fleets = fleets.toList()
    )

    @Test
    fun counterIntelligenceCostsThreeHundredPerAgentAndStopsAtFive() {
        fun ready(bc: Int, agents: Int) = world.copy(empires = world.empires.map {
            if (it.id == me) it.copy(bc = bc, spyAgents = agents) else it
        })
        val train = Order.Empire(EmpireOp.TrainSpy)
        assertEquals(RuleResult.Rejected(Reason.INSUFFICIENT), ready(299, 4).play(train))
        assertEquals(RuleResult.Rejected(Reason.WRONG_PHASE), world.play(train, other))
        val initial = ready(300, 4)
        val next = initial.accept(train)
        assertEquals(initial.actor().copy(bc = 0, spyAgents = 5), next.actor())
        assertEquals(5, SeatProjector.project(next, Seat.HOST, mapOf(Seat.HOST to me), emptyMap()).me.spyAgents)
        assertEquals(RuleResult.Rejected(Reason.LIMIT), ready(999, 5).play(train))
    }

    @Test
    fun specializationChangesOnlyAnOwnedPlanetAndRepeatingItIsFree() {
        val specialize = ColonyOp.Specialize(PlanetSpecialization.RESEARCH)
        val distant = world.systems.flatMap { it.planets }.first { it.owner == other }
        for (planet in listOf(distant, empty.planets.first())) {
            assertEquals(unavailable, world.play(Order.Colony(PlanetId(planet.id), specialize)))
        }
        val order = Order.Colony(PlanetId(home.id), specialize)
        val next = world.accept(order)
        assertEquals(world.empires, next.empires)
        assertEquals(PlanetSpecialization.RESEARCH, next.systems.flatMap { it.planets }.single { it.id == home.id }.specialization)
        assertEquals(next, next.accept(order))
        assertEquals(world, next.accept(Order.Colony(PlanetId(home.id), ColonyOp.Specialize(home.specialization))))
    }

    @Test
    fun anOutpostConsumesOneStationedColonyHullAndPreservesTheOtherStacksAndFleets() {
        for (design in listOf(ark.id, "colony_ship")) {
            val preferred = FleetShip(design, 2, xp = 29, vetLevel = 1)
            val spare = FleetShip(if (design == ark.id) "colony_ship" else ark.id, 3)
            val escort = FleetShip("destroyer", 1)
            val first = carrier.copy(ships = listOf(preferred, spare, escort))
            val second = first.copy(id = "spare_fleet")
            val ready = outpostWorld(empty.copy(culturalInfluence = mapOf(me to 7, other to 11)), first, second)
            val next = ready.accept(outpost)
            assertEquals(listOf(first.copy(ships = listOf(preferred.copy(count = 1), spare, escort)), second), next.fleets)
            val claim = next.systems.single { it.id == empty.id }
            assertEquals(me, claim.outpostOwnerId)
            assertTrue(me in claim.exploredBy)
            assertEquals(mapOf(me to 57, other to 11), claim.culturalInfluence)
            assertTrue(claim.planets.all { it.owner == null })
            assertEquals(unavailable, next.play(outpost))

            val last = preferred.copy(count = 1)
            val split = outpostWorld(empty, first.copy(ships = listOf(last, escort))).accept(outpost)
            assertEquals(listOf(escort), split.fleets.single().ships)
            val consumed = outpostWorld(empty, first.copy(ships = listOf(last)), second).accept(outpost)
            assertEquals(listOf(second), consumed.fleets)
        }
    }

    @Test
    fun staleClaimsGuardiansAndUnusableHullsAllGiveTheSameOutpostRejection() {
        val fleet = carrier.copy(ships = listOf(FleetShip(ark.id, 1)))
        val occupied = empty.copy(planets = empty.planets.map { it.copy(owner = other) })
        val guarded = empty.copy(guardian = PlanetGuardian("Sentinel", 40, 100))
        for (candidate in listOf(
            outpostWorld(empty.copy(outpostOwnerId = me), fleet), outpostWorld(empty.copy(outpostOwnerId = other), fleet),
            outpostWorld(occupied, fleet), outpostWorld(guarded, fleet), outpostWorld(empty),
            outpostWorld(empty, fleet.copy(empireId = other)), outpostWorld(empty, fleet.copy(targetSystemId = home.systemId)),
            outpostWorld(empty, fleet.copy(originSystemId = home.systemId)), outpostWorld(empty, fleet.copy(ships = listOf(FleetShip("transport_ship", 1)))),
            outpostWorld(empty, fleet.copy(ships = listOf(FleetShip(ark.id, 0))))
        )) assertEquals(unavailable, candidate.play(outpost))
        assertEquals(me, outpostWorld(guarded.copy(guardian = guarded.guardian!!.copy(defeated = true)), fleet).accept(outpost)
            .systems.single { it.id == empty.id }.outpostOwnerId)
    }
}
