package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import com.stellarorion.strategy.domain.order.OrderRules
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class GameEngineReconciliationTest {

    private val quiet = GameSettings(
        galaxySize = GalaxySize.SMALL,
        aiCount = 0,
        humanPlayerCount = 1,
        randomEventsEnabled = false,
        enableCrisis = false
    )

    private fun newWorld(
        settings: GameSettings = quiet,
        seed: Int = 7,
        runtime: EngineRuntime = EngineRuntime.seeded(seed)
    ): GameState = GameEngine.createNewGame(RaceId.TERRAN, settings, runtime)

    private fun home(world: GameState, empireId: String): StarSystem =
        world.systems.first { system -> system.planets.any { it.owner == empireId } }

    @Test
    fun `wormholes disabled leaves no dangling or inverted links`() {
        val settings = quiet.copy(galaxySize = GalaxySize.MEDIUM, enableFogOfWar = false)
        val off = newWorld(settings.copy(wormholesEnabled = false))
        val on = newWorld(settings.copy(wormholesEnabled = true))

        assertTrue(off.systems.none { it.wormholeTargetId != null })
        assertTrue(on.systems.any { it.wormholeTargetId != null })
        assertTrue(off.systems.none { it.wormholeTargetId?.startsWith("sys_-") == true })
        on.systems.filter { it.wormholeTargetId != null }.forEach { system ->
            val target = on.systems.firstOrNull { it.id == system.wormholeTargetId }
            assertNotNull(target)
            assertEquals(system.id, target.wormholeTargetId)
        }
    }

    @Test
    fun `anomaly density switches generation off and scales it up`() {
        val none = newWorld(quiet.copy(anomalyDensity = 0))
        val normal = newWorld(quiet.copy(anomalyDensity = 1))
        val dense = newWorld(quiet.copy(anomalyDensity = 2))
        val clamped = newWorld(quiet.copy(anomalyDensity = 9))

        assertTrue(none.systems.none { it.anomaly != null })
        assertTrue(normal.systems.any { it.anomaly != null })
        assertTrue(dense.systems.count { it.anomaly != null } > normal.systems.count { it.anomaly != null })
        assertEquals(dense.systems.map { it.anomaly }, clamped.systems.map { it.anomaly })
    }

    @Test
    fun `sensor technology extends visibility for the shared range calculation`() {
        val world = newWorld(quiet.copy(enableFogOfWar = true))
        val player = world.empires.first { it.id == world.playerEmpireId }
        val homeSystem = home(world, player.id)
        val target = world.systems.first {
            val distance = hypot(it.x - homeSystem.x, it.y - homeSystem.y)
            it.id != homeSystem.id && it.exploredBy.isEmpty() && it.planets.none { planet -> planet.owner != null } &&
                distance > GameData.SENSOR_RANGE_COLONY + 0.01 &&
                distance < GameData.SENSOR_RANGE_COLONY + 0.055
        }

        assertFalse(world.observes(player.id, target))

        val researched = world.copy(
            empires = world.empires.map {
                if (it.id == player.id) it.copy(researchedTechs = it.researchedTechs + "prop_20") else it
            }
        )
        assertTrue(researched.observes(player.id, researched.systems.first { it.id == target.id }))
        assertEquals(
            GameData.SENSOR_RANGE_COLONY + 0.06,
            GameEngine.sensorRangeFor(homeSystem, player.id, researched.empires),
            0.000001
        )
        assertTrue(GameEngine.revealAroundColonies(researched.systems, researched.empires)
            .first { it.id == target.id }.exploredBy.contains(player.id))
    }

    @Test
    fun `a racial sensor point reveals a nearby system but not the whole map`() {
        val base = newWorld(quiet.copy(enableFogOfWar = true))
        val player = base.empires.single()
        val colony = home(base, player.id).copy(x = 0.1f, y = 0.4f)
        val neutral = base.systems.first { it.planets.none { p -> p.owner != null } }
        val near = neutral.copy(id = "near", x = 0.31f, y = colony.y)
        val beyond = neutral.copy(id = "beyond", x = 0.36f, y = colony.y)
        val distant = neutral.copy(id = "distant", x = 0.88f, y = colony.y)
        val map = base.copy(systems = listOf(colony, near, beyond, distant), fleets = emptyList())
        val trait = GameData.CUSTOM_TRAITS.single { it.id == "trait_shadow" }
        val scouts = map.copy(empires = listOf(player.copy(bonuses = trait.bonuses)))

        assertFalse(map.observes(player.id, near))
        assertTrue(scouts.observes(player.id, near))
        assertFalse(scouts.observes(player.id, beyond))
        val vespera = GameData.RACES.getValue(RaceId.VESPERA)
        val eclipse = GameData.combineBonuses(vespera.bonuses, vespera.subspecies.single { it.id == "vesp_eclipse" })
        assertTrue(map.copy(empires = listOf(player.copy(bonuses = eclipse))).observes(player.id, beyond))
        val imported = scouts.copy(empires = listOf(player.copy(bonuses = RaceBonuses(sensorBonus = Int.MAX_VALUE))))
        assertFalse(imported.observes(player.id, distant))
    }

    @Test
    fun `catalog racial sensor bonuses fit within the supported range`() {
        val supported = 0..GameEngine.MAX_RACIAL_SENSOR_POINTS
        for (race in GameData.RACES.values) {
            assertTrue(race.bonuses.sensorBonus in supported, race.name)
            for (subspecies in race.subspecies) {
                val combined = GameData.combineBonuses(race.bonuses, subspecies)
                assertTrue(combined.sensorBonus in supported, "${race.name}: ${subspecies.name}")
            }
        }
        val customPoints = GameData.CUSTOM_TRAITS.map { it.bonuses.sensorBonus }
        assertTrue(customPoints.filter { it < 0 }.sum() in supported, "Minimum custom sensor points")
        assertTrue(customPoints.filter { it > 0 }.sum() in supported, "Maximum custom sensor points")
    }

    @Test
    fun `story arc does not advance in a two-human campaign`() {
        val single = storyReadyWorld(humanCount = 1)
        val multi = storyReadyWorld(humanCount = 2)

        val singleNext = GameEngine.processNextTurn(single, EngineRuntime.seeded(31)).nextState
        val multiNext = GameEngine.processNextTurn(multi, EngineRuntime.seeded(31)).nextState

        assertEquals(1, singleNext.storyArc.stageIndex)
        assertEquals(0, multiNext.storyArc.stageIndex)
        assertFalse(multiNext.storyArc.completed)
    }

    @Test
    fun `antares raids stay inert in a two-human campaign`() {
        val single = antareReadyWorld(humanCount = 1)
        val multi = antareReadyWorld(humanCount = 2)

        val singleNext = GameEngine.processNextTurn(single, EngineRuntime.seeded(31)).nextState
        val multiNext = GameEngine.processNextTurn(multi, EngineRuntime.seeded(31)).nextState

        assertEquals(1, singleNext.antares.wavesDefeated)
        assertEquals(0, multiNext.antares.wavesDefeated)
        assertEquals(1, multiNext.antares.wave)
    }

    @Test
    fun `repelled antares waves credit the advertised salvage and tech`() {
        val setup = antareReadyWorld(humanCount = 1)
        val control = setup.copy(antares = AntaresState())
        val runtimeSeed = 61

        val controlNext = GameEngine.processNextTurn(control, EngineRuntime.seeded(runtimeSeed)).nextState
        val firstWave = GameEngine.processNextTurn(setup, EngineRuntime.seeded(runtimeSeed)).nextState
        assertEquals(controlNext.empires.first().bc + 70, firstWave.empires.first().bc)
        assertEquals(1, firstWave.antares.wavesDefeated)
        assertFalse(firstWave.empires.first().antaresTech)

        val secondSetup = firstWave.copy(antares = firstWave.antares.copy(nextWaveTurn = firstWave.turn + 1))
        val secondControl = controlNext.copy(antares = AntaresState())
        val secondWave = GameEngine.processNextTurn(secondSetup, EngineRuntime.seeded(runtimeSeed)).nextState
        val secondControlNext = GameEngine.processNextTurn(secondControl, EngineRuntime.seeded(runtimeSeed)).nextState
        assertEquals(secondControlNext.empires.first().bc + 160, secondWave.empires.first().bc)
        assertEquals(2, secondWave.antares.wavesDefeated)
        assertTrue(secondWave.empires.first().antaresTech)
    }

    @Test
    fun `Antares names the incoming wave after both a loss and a later win`() {
        val base = antareReadyWorld(humanCount = 1)
        val bastion = home(base, base.playerEmpireId).starbase!!
        val undefended = base.copy(fleets = emptyList(), systems = base.systems.map { it.copy(starbase = null) })
        val loss = GameEngine.processNextTurn(undefended, EngineRuntime.seeded(61))
        assertTrue(loss.generatedLogs.any { "[ANTARES]: Wave 1 broke through" in it })
        assertEquals(0, loss.nextState.antares.wavesDefeated)
        var state = loss.nextState.copy(systems = loss.nextState.systems.map {
            if (it.id == bastion.systemId) it.copy(starbase = bastion) else it
        })
        for (incoming in 2..3) {
            val due = state.copy(antares = state.antares.copy(nextWaveTurn = state.turn + 1))
            val win = GameEngine.processNextTurn(due, EngineRuntime.seeded(61))
            assertTrue(win.generatedLogs.any { "[ANTARES]: Wave $incoming repelled" in it })
            state = win.nextState
            assertEquals(incoming - 1, state.antares.wavesDefeated)
            assertEquals(incoming == 3, state.empires.single().antaresTech)
        }
    }

    @Test
    fun `growth and migration share the last colony slot without losing any resident`() = checkMigration(1)

    @Test
    fun `competing migrants can land at another colony when the first is full`() = checkMigration(2)

    @Test
    fun `AI operations can spend points earned since campaign creation`() {
        val base = newWorld(quiet.copy(aiCount = 1))
        val human = base.empires.single { it.isPlayer }
        val ai = base.empires.single { !it.isPlayer }
        var state = base.copy(fleets = emptyList(), empires = base.empires.map {
            if (it.isPlayer) it else it.copy(bonuses = RaceBonuses(), relations = it.relations + (human.id to 20))
        })
        val runtime = EngineRuntime.seeded(11)
        repeat(18) { round ->
            val result = GameEngine.processNextTurn(state, runtime)
            val before = state.empires.single { it.id == ai.id }.espionagePoints
            state = result.nextState
            val after = state.empires.single { it.id == ai.id }.espionagePoints
            if (result.generatedLogs.any { "[ESPIONAGE]" in it || "[SPY CAUGHT]" in it }) {
                assertTrue(before + 4 >= 40)
                assertTrue(after < before)
                return
            }
            assertEquals(20 + (round + 1) * 4, after)
        }
        throw AssertionError("The seeded AI never used its espionage points")
    }

    @Test
    fun `human espionage income still includes the academy race decree and research`() {
        val base = newWorld()
        val human = base.empires.single().copy(
            bonuses = RaceBonuses(espionageBonus = 0.25), activePolicies = listOf(PolicyEdict.SHADOW_DECREE),
            researchedTechs = listOf("comp_16")
        )
        val state = base.copy(empires = listOf(human), systems = base.systems.map { system ->
            system.copy(planets = system.planets.map { planet ->
                if (planet.owner == human.id) planet.copy(buildings = planet.buildings + BuildingType.SPY_ACADEMY) else planet
            })
        })
        val next = GameEngine.processNextTurn(state, EngineRuntime.seeded(16)).nextState
        assertEquals(human.espionagePoints + 28, next.empires.single().espionagePoints)
    }

    @Test
    fun `AI technology offers stay addressed to the intended human`() {
        val humanSettings = quiet.copy(aiCount = 1, difficulty = Difficulty.EASY)
        val base = newWorld(humanSettings)
        val human = base.empires.first { it.isPlayer }
        val ai = base.empires.first { !it.isPlayer }
        val starters = GameData.TECHNOLOGIES.filter { it.prereqs.isEmpty() }.map { it.id }
        val prepared = base.copy(
            turn = 1,
            empires = base.empires.map {
                when (it.id) {
                    human.id -> it.copy(
                        researchedTechs = emptyList(),
                        lockedTechIds = listOf(starters.first()),
                        relations = it.relations + (ai.id to 60)
                    )
                    ai.id -> it.copy(
                        researchedTechs = starters,
                        currentTechId = null,
                        personality = AiPersonality.TRADER,
                        relations = it.relations + (human.id to 60)
                    )
                    else -> it
                }
            }
        )

        for (seed in 1..40) {
            var state = prepared
            val runtime = EngineRuntime.seeded(seed)
            repeat(40) {
                state = GameEngine.processNextTurn(state.copy(pendingProposal = null), runtime).nextState
                val offer = state.pendingProposal
                if (offer != null && offer.kind == TreatyKind.TECH_TRADE) {
                    assertEquals(human.id, offer.targetEmpireId)
                    assertNotNull(offer.techId)
                    assertFalse(offer.techId in state.empires.first { it.id == human.id }.lockedTechIds)
                    assertTrue(offer.priceBc > 0)
                    return
                }
            }
        }
        throw AssertionError("Seeded campaigns never produced an AI technology offer")
    }

    @Test
    fun `command points count custom warships and exclude custom civilians`() {
        val world = newWorld()
        val player = world.empires.first()
        val cruiser = design("design_cruiser", player.id, HullSize.CRUISER)
        val tender = design("design_tender", player.id, HullSize.TRANSPORT_SHIP)
        val empire = player.copy(customDesigns = listOf(cruiser, tender))
        val fleet = Fleet(
            id = "fleet_test",
            empireId = player.id,
            x = 0.5f,
            y = 0.5f,
            originSystemId = home(world, player.id).id,
            progress = 100,
            totalTurns = 1,
            currentTurn = 0,
            ships = listOf(FleetShip(cruiser.id, 2), FleetShip(tender.id, 3), FleetShip("destroyer", 1))
        )

        assertEquals(3, GameEngine.commandPointsUsed(listOf(fleet), empire))
        assertTrue(GameEngine.isWarship(cruiser.id, empire))
        assertFalse(GameEngine.isWarship(tender.id, empire))
    }

    @Test
    fun `garrison technology applies to the defending empire`() {
        val world = newWorld()
        val player = world.empires.first()
        val planet = Planet(
            id = "planet_garrison",
            systemId = "sys_garrison",
            name = "Garrison",
            type = PlanetType.TERRAN,
            maxPopulation = 10,
            mineralRichness = MineralRichness.MODERATE,
            pops = listOf(
                PopUnit("pop_1", player.race, PopJob.WORKER, 80),
                PopUnit("pop_2", player.race, PopJob.SOLDIER, 80)
            )
        )
        val fortified = player.copy(researchedTechs = listOf("const_14"))

        assertEquals(10, GameEngine.garrisonTroops(planet))
        assertTrue(GameEngine.garrisonTroops(planet, fortified) > GameEngine.garrisonTroops(planet))
        assertEquals(GameEngine.garrisonTroops(planet), GameEngine.garrisonTroops(planet, player))
    }

    private fun design(id: String, empireId: String, hull: HullSize) = ShipDesign(
        id = id,
        empireId = empireId,
        name = id,
        hull = hull,
        components = listOf("engine_nuclear"),
        attack = 20,
        defense = 20,
        hp = 40,
        speed = 3,
        cost = 100
    )

    private fun storyReadyWorld(humanCount: Int): GameState {
        val base = newWorld(quiet.copy(humanPlayerCount = humanCount, enableFogOfWar = false))
        val firstHuman = base.empires.first { it.isPlayer }
        return base.copy(
            playerEmpireId = base.empires.last().id,
            activeHumanIndex = humanCount - 1,
            awaitingHotseatHandoff = false,
            systems = base.systems.mapIndexed { index, system ->
                if (index < 3) system.copy(anomalyScannedBy = listOf(firstHuman.id)) else system
            },
            storyArc = StoryArcState(completed = false),
            antares = AntaresState()
        )
    }

    @Test
    fun `Sylvari growth cannot cross the network population bound`() {
        val runtime = EngineRuntime.seeded(91)
        val base = GameEngine.createNewGame(RaceId.SYLVARI, quiet, runtime)
        val player = base.empires.single { it.isPlayer }
        val colony = home(base, player.id)
        val state = base.copy(systems = base.systems.map { system ->
            if (system.id != colony.id) system else system.copy(planets = system.planets.map { planet ->
                if (planet.owner == player.id) planet.copy(
                    type = PlanetType.TERRAN,
                    maxPopulation = GameEngine.MAX_PLANET_POPULATION - 1
                ) else planet
            })
        })

        val next = GameEngine.processNextTurn(state, runtime).nextState
        val updated = next.systems.flatMap { it.planets }.single { it.owner == player.id }
        assertEquals(GameEngine.MAX_PLANET_POPULATION, updated.maxPopulation)
    }

    @Test
    fun `auto governor cannot queue a hull beyond the network fleet bound`() {
        val runtime = EngineRuntime.seeded(92)
        val base = newWorld(runtime = runtime)
        val player = base.empires.single()
        val colony = home(base, player.id)
        val state = base.copy(
            empires = listOf(player.copy(buildFocus = BuildFocus.MILITARY)),
            fleets = base.fleets.map { fleet ->
                if (fleet.empireId == player.id) fleet.copy(
                    ships = listOf(FleetShip("scout", OrderRules.MAX_HULLS))
                ) else fleet
            },
            systems = base.systems.map { system ->
                if (system.id != colony.id) system else system.copy(planets = system.planets.map { planet ->
                    if (planet.owner == player.id) planet.copy(
                        autoGovernor = true,
                        currentBuild = null,
                        buildQueue = emptyList()
                    ) else planet
                })
            }
        )

        val next = GameEngine.processNextTurn(state, runtime).nextState
        val updated = next.systems.flatMap { it.planets }.single { it.owner == player.id }
        assertTrue(updated.currentBuild?.type != BuildItemType.SHIP)
        assertEquals(
            OrderRules.MAX_HULLS,
            next.fleets.filter { it.empireId == player.id }.sumOf { fleet -> fleet.ships.sumOf { it.count } }
        )
    }

    private fun antareReadyWorld(humanCount: Int): GameState {
        val base = newWorld(quiet.copy(humanPlayerCount = humanCount, enableFogOfWar = false))
        val firstHuman = base.empires.first { it.isPlayer }
        val colony = home(base, firstHuman.id)
        return base.copy(
            turn = 1,
            playerEmpireId = base.empires.last().id,
            activeHumanIndex = humanCount - 1,
            awaitingHotseatHandoff = false,
            systems = base.systems.map { system ->
                if (system.id == colony.id) system.copy(
                    starbase = Starbase("sb_test", system.id, "Test Bastion", 10, 200, 60)
                ) else system
            },
            storyArc = StoryArcState(completed = true),
            antares = AntaresState(active = true, wave = 1, nextWaveTurn = 1, wavesDefeated = 0)
        )
    }

    private fun checkMigration(destinations: Int) {
        val base = newWorld(quiet)
        val empire = base.empires.single().copy(taxRate = 60, government = GovernmentType.TECHNOCRACY)
        val crowded = base.copy(empires = listOf(empire), fleets = emptyList(), systems = base.systems.mapIndexed { i, system ->
            if (i >= destinations + 3) return@mapIndexed system
            val receiving = i < destinations
            val planet = system.planets.first().copy(
                owner = empire.id, maxPopulation = 10, morale = if (receiving) 90 else 35,
                pollution = if (receiving) 0 else 100,
                pops = List(if (receiving) 9 else 10) { j -> PopUnit("resident_${i}_$j", RaceId.SILICOID, PopJob.SCIENTIST, 72) }
            )
            system.copy(planets = listOf(planet))
        })
        // Destination growth rolls come first in both worlds. The control keeps every source resident home.
        val control = crowded.copy(systems = crowded.systems.map { sys -> sys.copy(planets = sys.planets.map { it.copy(morale = 90) }) })
        fun residents(state: GameState) = state.systems.flatMap { it.planets }.flatMap { it.pops }.sortedBy { it.id }
        val sourceResidents = crowded.systems.drop(destinations).flatMap { it.planets }.flatMap { it.pops }.toSet()
        var grewIntoLastSlots = false
        var sawLanding = false
        var sawSecondLanding = false
        for (seed in 0 until 96) {
            val localGrowth = GameEngine.processNextTurn(control, EngineRuntime.seeded(seed)).nextState
            val result = GameEngine.processNextTurn(crowded, EngineRuntime.seeded(seed))
            val colonies = result.nextState.systems.flatMap { it.planets }
            assertTrue(colonies.all { it.pops.size <= it.maxPopulation }, "over capacity with seed $seed")
            assertEquals(residents(localGrowth), residents(result.nextState), "resident lost, replaced or duplicated with seed $seed")
            val receivers = result.nextState.systems.take(destinations).map { it.planets.single() }
            val arrivals = receivers.map { planet -> planet.pops.count { it in sourceResidents } }
            assertEquals(arrivals.sum(), result.generatedLogs.count { "Migrants left" in it })
            val natural = localGrowth.systems.take(destinations).map { it.planets.single() }
            if (natural.all { it.pops.size == it.maxPopulation }) {
                assertEquals(0, arrivals.sum())
                grewIntoLastSlots = true
            }
            if (arrivals.sum() > 0) sawLanding = true
            if (destinations > 1 && arrivals.all { it == 1 }) sawSecondLanding = true
        }
        assertTrue(grewIntoLastSlots && sawLanding)
        if (destinations > 1) assertTrue(sawSecondLanding)
    }
}
