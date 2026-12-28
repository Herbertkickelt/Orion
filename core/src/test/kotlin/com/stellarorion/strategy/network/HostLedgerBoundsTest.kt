package com.stellarorion.strategy.network

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.*
import com.stellarorion.strategy.domain.view.Seat
import com.stellarorion.strategy.domain.view.SeatViewValidator
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HostLedgerBoundsTest {
    @Test
    fun maximumHoldingsAndEveryForeignContactFitInAnUncompressedPositionAndReply() = runBlocking {
        val seats = Seat.entries.associateWith { RaceId.entries[it.ordinal] }
        val mapping = HostLedger.defaultEmpireIds(seats.keys)
        val host = mapping.getValue(Seat.HOST)
        val game = HostLedger.createNetworkGame(
            seats, GameSettings(galaxySize = GalaxySize.MASSIVE, aiCount = 4, enableFogOfWar = false), EngineRuntime.seeded(987)
        )
        val designs = List(32) { index ->
            ShipDesign(
                "design_$index", host, "星".repeat(42) + index.toString().padStart(2, '0'),
                HullSize.DREADNOUGHT, List(14) { "comp_basic" }, 84, 0, 600, 1, 790
            )
        }
        val crisis = game.empires.last().copy(id = "emp_crisis")
        val trader = game.empires.first { !it.isPlayer }.id
        val offered = listOf("comp_2b", "const_2b", "field_2b", "weap_2b")
        val empires = game.empires.map { empire -> when (empire.id) {
            host -> empire.copy(customDesigns = designs, currentTechId = null, researchedTechs = GameData.TECHNOLOGIES.map { it.id } - offered.toSet())
            trader -> empire.copy(researchedTechs = offered, relations = mapOf(host to 80))
            else -> empire
        } } + crisis
        val builds = BuildingType.entries.take(6).map {
            BuildQueueItem(BuildItemType.BUILDING, it.name, 0, GameData.BUILDINGS.getValue(it).cost)
        }
        val systems = game.systems.mapIndexed { i, system ->
            val planets = List(2) { p ->
                system.planets.first().copy(
                    id = "planet_${i}_$p", owner = host, maxPopulation = 30,
                    pops = List(30) { PopUnit("pop_${i}_${p}_$it", RaceId.AURELIA_ARISTOCRACY, PopJob.ADMINISTRATOR, 100) },
                    specialization = PlanetSpecialization.FACTORY,
                    buildings = BuildingType.entries.drop(6), currentBuild = builds.first(), buildQueue = builds.drop(1)
                )
            }
            system.copy(planets = planets, outpostOwnerId = if (i == 0) trader else null)
        }
        val fleets = List(256) { i ->
            game.fleets.first { it.empireId == host }.copy(
                id = "owned_$i", ships = listOf(FleetShip(designs[i % designs.size].id, 1))
            )
        } + empires.filter { it.id != host }.flatMap { empire ->
            systems.map { system ->
                Fleet(
                    id = "${empire.id}_${system.id}", empireId = empire.id, x = system.x, y = system.y,
                    originSystemId = system.id, progress = 100, currentTurn = 1, totalTurns = 1,
                    ships = listOf(FleetShip("destroyer", 1))
                )
            }
        }
        val history = (1..79).map { TurnStat(it, host, 1000, 30, 42, it * 5) }
        val full = game.copy(turn = 79, systems = systems, empires = empires, fleets = fleets,
            statsHistory = history, crisis = CrisisState(isActive = true))
        HostLedger().use { ledger ->
            val start = ledger.startFromWorld(full, mapping) as LedgerStartResult.Started
            val view = start.views.getValue(Seat.HOST)
            assertEquals(68, view.ownColonies.size)
            assertEquals(256, view.ownFleets.size)
            assertEquals(272, view.sightings.size)
            assertEquals(40, view.me.scoreHistory.size)
            val market = view.me.diplomacy.single { it.other.value == trader }
            assertEquals(4, market.buyQuotes.size)
            assertEquals(4, market.sellQuotes.size)
            assertTrue(view.ownColonies.all { it.specialization == PlanetSpecialization.FACTORY })
            assertEquals(trader, view.surveys.mapNotNull { it.live?.outpostOwner }.single().value)
            val position = TableWire.host(HostFrame.Position(1, view))
            assertArrayEquals(position.body, start.encodedViews.getValue(Seat.HOST))
            val order = Order.Empire(EmpireOp.Government(GovernmentType.TECHNOCRACY))
            val result = ledger.submit(Seat.HOST, start.sessionGeneration, 1, Long.MAX_VALUE, 1, order) as LedgerSubmitResult.Accepted
            val next = result.views.getValue(Seat.HOST)
            val reply = TableWire.host(HostFrame.Reply(result.seq, WireResult.Accepted(2, result.notice), 2, next))
            assertEquals(512 * 1024, HostLedger.DEFAULT_MAX_VIEW_BYTES)
            assertTrue(reply.body.size <= HostLedger.DEFAULT_MAX_VIEW_BYTES)
            val received = TableWire.decodeHost(reply, HostPhase.ADMITTED, direct = true) as HostFrame.Reply
            SeatViewValidator.validate(received.view)
            assertEquals(next, received.view)
            println("MAX_HOLDINGS_POSITION_BYTES=${position.body.size} REPLY_BYTES=${reply.body.size}")
        }
    }
}
