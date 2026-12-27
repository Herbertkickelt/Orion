package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class TurnResult(
    val nextState: GameState,
    val generatedLogs: List<String>
)

object GameEngine {

    private val systemNames = listOf(
        "Sol", "Vega", "Altair", "Sirius", "Rigel", "Orion", "Centauri", "Deneb", "Antares", "Capella",
        "Polaris", "Canopus", "Arcturus", "Spica", "Betelgeuse", "Aldebaran", "Procyon", "Fomalhaut",
        "Regulus", "Castor", "Pollux", "Bellatrix", "Alnitak", "Saiph", "Mirfak", "Achernar",
        "Diphda", "Hamal", "Rastaban", "Eltanin", "Sadr", "Alpheratz", "Nunki", "Shaula", "Girtab", "Enif"
    )

    private val senatePool = listOf(
        Triple("res_free_trade", "Galactic Free Trade Charter", "All empires gain +15% Trade BC & lower tariffs."),
        Triple("res_eco_accord", "Biosphere Preservation Accord", "Reduces colony pollution generation by 35%."),
        Triple("res_open_science", "Interstellar Science Exchange", "All active research gains +15% RP speed."),
        Triple("res_fleet_limit", "Orbital Arms Limitation", "Increases warship upkeep by 15% to curb warmongers.")
    )

    fun createNewGame(raceId: RaceId, settings: GameSettings): GameState {
        val humanCount = settings.humanPlayerCount.coerceIn(1, 4)
        val availableBuiltIn = GameData.RACES.keys.filter { it != RaceId.CUSTOM }

        val usedRaces = mutableSetOf<RaceId>()
        val humanEmpires = (0 until humanCount).map { hIdx ->
            val rId = if (hIdx == 0) raceId else {
                availableBuiltIn.firstOrNull { !usedRaces.contains(it) } ?: RaceId.TERRAN
            }
            if (rId != RaceId.CUSTOM) usedRaces.add(rId)

            val trait = GameData.resolveEffectiveRaceTrait(rId, if (hIdx == 0) settings.customRace else null)
            val sub = if (hIdx == 0 && rId != RaceId.CUSTOM) {
                trait.subspecies.firstOrNull { it.id == settings.subspeciesId } ?: trait.subspecies.firstOrNull()
            } else {
                trait.subspecies.firstOrNull()
            }
            val effectiveBonuses = GameData.combineBonuses(trait.bonuses, sub)
            val startBc = when (settings.difficulty) {
                Difficulty.EASY -> 1400
                Difficulty.HARD -> 750
                Difficulty.NORMAL -> 1050
            }
            val defaultGov = when (trait.category) {
                RaceCategory.MECHANICAL -> GovernmentType.TECHNOCRACY
                RaceCategory.SEMI_MECHANICAL -> GovernmentType.OLIGARCHY
                RaceCategory.BIOLOGICAL -> GovernmentType.DEMOCRACY
            }

            Empire(
                id = if (hIdx == 0) "emp_player_1" else "emp_player_${hIdx + 1}",
                name = if (humanCount > 1 && rId != RaceId.CUSTOM) "P${hIdx + 1} ${trait.name}" else trait.name,
                race = rId,
                category = trait.category,
                subspeciesId = sub?.id,
                leader = trait.leader,
                colorHex = trait.colorHex,
                isPlayer = true,
                bc = startBc,
                alloys = 150,
                neutronium = 15,
                xenon = 15,
                antimatter = 5,
                government = defaultGov,
                availableLeaders = GameData.LEADERS_CATALOG.shuffled().take(4),
                currentTechId = "comp_1",
                bonuses = effectiveBonuses
            )
        }

        val aiCandidateRaces = availableBuiltIn.filter { !usedRaces.contains(it) }.shuffled()
        val aiEmpires = (0 until min(settings.aiCount, aiCandidateRaces.size)).map { idx ->
            val rId = aiCandidateRaces[idx]
            val trait = GameData.RACES.getValue(rId)
            val sub = trait.subspecies.firstOrNull()
            Empire(
                id = "emp_ai_${idx + 1}",
                name = trait.name,
                race = rId,
                category = trait.category,
                subspeciesId = sub?.id,
                leader = trait.leader,
                colorHex = trait.colorHex,
                isPlayer = false,
                bc = if (settings.difficulty == Difficulty.HARD) 1300 else 950,
                alloys = 140,
                bonuses = GameData.combineBonuses(trait.bonuses, sub)
            )
        }

        val allEmpiresRaw = humanEmpires + aiEmpires
        val allEmpires = allEmpiresRaw.mapIndexed { idx, emp ->
            val others = allEmpiresRaw.filter { it.id != emp.id }
            emp.copy(
                relations = others.associate { it.id to (50 - (idx * 8) + Random.nextInt(-10, 11)) },
                status = others.associate { it.id to DiplomaticStatus.PEACE }
            )
        }

        val systemCount = when (settings.galaxySize) {
            GalaxySize.SMALL -> 14
            GalaxySize.MEDIUM -> 24
            GalaxySize.MASSIVE -> 34
        }

        val coords = generateGalaxyCoordinates(systemCount, settings.galaxyShape)
        val wormholePairA = if (systemCount >= 18) 3 else -1
        val wormholePairB = if (systemCount >= 18) systemCount - 3 else -1

        val spectralPool = StarSpectralClass.entries
        val rarities = listOf("Neutronium", "Xenon", "Antimatter", null, null, null)

        val systems = (0 until systemCount).map { i ->
            val sysName = systemNames.getOrNull(i) ?: "Sector ${i + 1}"
            val ownerEmpire = allEmpires.getOrNull(i)
            val isHomeworld = ownerEmpire != null

            val homeBiome = if (isHomeworld) {
                val trait = GameData.resolveEffectiveRaceTrait(ownerEmpire!!.race, if (i == 0) settings.customRace else null)
                val sub = trait.subspecies.firstOrNull { it.id == ownerEmpire.subspeciesId }
                sub?.preferredBiome ?: settings.customRace?.preferredBiome ?: PlanetType.TERRAN
            } else null

            val planetsInSystem = if (isHomeworld) 1 else if (i % 3 == 0) 2 else 1
            val planets = (0 until planetsInSystem).map { pIdx ->
                val pTypes = PlanetType.entries
                val pType = if (isHomeworld && homeBiome != null) homeBiome else pTypes[(i * 3 + pIdx) % pTypes.size]
                val pops = if (isHomeworld && pIdx == 0) {
                    listOf(
                        PopUnit("pop_${i}_1", ownerEmpire!!.race, PopJob.WORKER, 88),
                        PopUnit("pop_${i}_2", ownerEmpire.race, PopJob.SCIENTIST, 90),
                        PopUnit("pop_${i}_3", ownerEmpire.race, PopJob.ADMINISTRATOR, 86)
                    )
                } else emptyList()

                val landmark = if (!isHomeworld && (i + pIdx) % 3 == 0) {
                    GameData.PLANETARY_LANDMARKS[(i + pIdx) % GameData.PLANETARY_LANDMARKS.size]
                } else null

                Planet(
                    id = "planet_${i}_${pIdx + 1}",
                    systemId = "sys_$i",
                    name = if (planetsInSystem == 1) "$sysName Prime" else "$sysName ${roman(pIdx + 1)}",
                    type = pType,
                    maxPopulation = if (isHomeworld) 16 else Random.nextInt(10, 18),
                    mineralRichness = when {
                        isHomeworld || sysName == "Orion" -> MineralRichness.RICH
                        (i + pIdx) % 5 == 0 -> MineralRichness.ULTRA_RICH
                        (i + pIdx) % 4 == 0 -> MineralRichness.POOR
                        else -> MineralRichness.MODERATE
                    },
                    pops = pops,
                    owner = if (pIdx == 0) ownerEmpire?.id else null,
                    cultureScore = if (isHomeworld) 60 else 10,
                    buildings = if (isHomeworld) listOf(BuildingType.FACTORY, BuildingType.RESEARCH_LAB) else emptyList(),
                    rarityYield = if (!isHomeworld) rarities[(i + pIdx) % rarities.size] else null,
                    landmark = landmark
                )
            }

            val wormholeTarget = when (i) {
                wormholePairA -> "sys_$wormholePairB"
                wormholePairB -> "sys_$wormholePairA"
                else -> null
            }

            val anomaly = if (!isHomeworld && i % 3 == 1) {
                AnomalyType.entries[i % AnomalyType.entries.size]
            } else null

            StarSystem(
                id = "sys_$i",
                name = sysName,
                x = coords[i].first,
                y = coords[i].second,
                planets = planets,
                isOrion = sysName == "Orion",
                nebula = i % 5 == 0,
                spectralClass = if (wormholeTarget != null) StarSpectralClass.PULSAR else spectralPool[i % spectralPool.size],
                anomaly = anomaly,
                exploredBy = if (isHomeworld) listOf(ownerEmpire!!.id) else emptyList(),
                wormholeTargetId = wormholeTarget,
                hasAsteroidBelt = !isHomeworld && i % 4 == 2,
                culturalInfluence = if (isHomeworld) mapOf(ownerEmpire!!.id to 100) else emptyMap()
            )
        }

        val initialFleets = allEmpires.mapIndexed { idx, emp ->
            val homeSys = systems[idx]
            Fleet(
                id = "fleet_${emp.id}_1",
                empireId = emp.id,
                x = homeSys.x,
                y = homeSys.y,
                originSystemId = homeSys.id,
                targetSystemId = null,
                progress = 100,
                totalTurns = 1,
                currentTurn = 1,
                ships = listOf(
                    FleetShip("destroyer", 3),
                    FleetShip("science_vessel", 1),
                    FleetShip("colony_ship", 1)
                )
            )
        }

        val firstHuman = allEmpires.first { it.isPlayer }
        return GameState(
            status = GameStateStatus.PLAYING,
            turn = 1,
            playerEmpireId = firstHuman.id,
            activeHumanIndex = 0,
            awaitingHotseatHandoff = false,
            empires = allEmpires,
            systems = systems,
            fleets = initialFleets,
            settings = settings,
            lastTurnSummary = listOf("Campaign initialized across ${systems.size} charted star systems (${settings.researchMode.displayName}).")
        )
    }

    private fun generateGalaxyCoordinates(count: Int, shape: GalaxyShape): List<Pair<Float, Float>> {
        val placed = mutableListOf<Pair<Float, Float>>()
        for (i in 0 until count) {
            var bestX = 0.5f
            var bestY = 0.5f
            for (attempt in 0 until 70) {
                val (cx, cy) = when (shape) {
                    GalaxyShape.SPIRAL -> {
                        val arm = i % 3
                        val t = (i.toFloat() / count.coerceAtLeast(1)) * 2.5f + Random.nextFloat() * 0.4f
                        val angle = arm * (2f * PI.toFloat() / 3f) + t * 1.4f
                        val radius = 0.08f + (t / 3.1f) * 0.36f
                        val x = (0.5f + cos(angle) * radius + (Random.nextFloat() - 0.5f) * 0.06f).coerceIn(0.08f, 0.92f)
                        val y = (0.5f + sin(angle) * radius + (Random.nextFloat() - 0.5f) * 0.06f).coerceIn(0.08f, 0.92f)
                        x to y
                    }
                    GalaxyShape.RING -> {
                        val angle = (i.toFloat() / count.coerceAtLeast(1)) * 2f * PI.toFloat() + Random.nextFloat() * 0.25f
                        val radius = 0.27f + Random.nextFloat() * 0.14f
                        val x = (0.5f + cos(angle) * radius).coerceIn(0.08f, 0.92f)
                        val y = (0.5f + sin(angle) * radius).coerceIn(0.08f, 0.92f)
                        x to y
                    }
                    GalaxyShape.CLUSTER -> {
                        val clusters = listOf(0.24f to 0.28f, 0.76f to 0.26f, 0.25f to 0.74f, 0.75f to 0.74f, 0.5f to 0.5f)
                        val center = clusters[i % clusters.size]
                        val x = (center.first + (Random.nextFloat() - 0.5f) * 0.24f).coerceIn(0.08f, 0.92f)
                        val y = (center.second + (Random.nextFloat() - 0.5f) * 0.24f).coerceIn(0.08f, 0.92f)
                        x to y
                    }
                    GalaxyShape.ELLIPTICAL -> {
                        val angle = Random.nextFloat() * 2f * PI.toFloat()
                        val rx = 0.08f + Random.nextFloat() * 0.34f
                        val ry = 0.06f + Random.nextFloat() * 0.26f
                        val x = (0.5f + cos(angle) * rx).coerceIn(0.08f, 0.92f)
                        val y = (0.5f + sin(angle) * ry).coerceIn(0.08f, 0.92f)
                        x to y
                    }
                }
                if (placed.all { (px, py) -> hypot(cx - px, cy - py) >= 0.095f }) {
                    bestX = cx
                    bestY = cy
                    break
                }
                if (attempt == 69) {
                    bestX = cx
                    bestY = cy
                }
            }
            placed.add(bestX to bestY)
        }
        return placed
    }

    private fun roman(n: Int): String = when (n) {
        1 -> "I"
        2 -> "II"
        3 -> "III"
        else -> "$n"
    }

    fun processNextTurn(state: GameState): TurnResult {
        val humanEmpires = state.empires.filter { it.isPlayer }
        val nextHumanIdx = state.activeHumanIndex + 1

        if (humanEmpires.size > 1 && nextHumanIdx < humanEmpires.size) {
            val nextHuman = humanEmpires[nextHumanIdx]
            val handoffState = state.copy(
                activeHumanIndex = nextHumanIdx,
                playerEmpireId = nextHuman.id,
                awaitingHotseatHandoff = true
            )
            return TurnResult(handoffState, listOf("Hotseat handoff to ${nextHuman.name}."))
        }

        val summary = mutableListOf<String>()
        val logs = mutableListOf<String>()
        val nextTurn = state.turn + 1

        val empires = state.empires.toMutableList()
        var systems = state.systems.toMutableList()
        var fleets = state.fleets.toMutableList()
        var senate = state.senate
        var crisis = state.crisis

        val freeTradeActive = senate.enactedLaws.contains("res_free_trade")
        val ecoAccordActive = senate.enactedLaws.contains("res_eco_accord")
        val openScienceActive = senate.enactedLaws.contains("res_open_science")
        val armsLimitActive = senate.enactedLaws.contains("res_fleet_limit")

        for (hEmp in humanEmpires) {
            var emp = empires.first { it.id == hEmp.id }
            var totalBcDelta = 0
            var totalAlloysGain = 0
            var totalNeutroniumGain = 0
            var totalXenonGain = 0
            var totalAntimatterGain = 0
            var totalEpGain = 4
            var totalRpGain = 20

            // Government & Policy modifiers
            val govRes = when (emp.government) {
                GovernmentType.DEMOCRACY -> 0.20
                GovernmentType.TECHNOCRACY -> 0.25
                else -> 0.0
            }
            val govProd = if (emp.government == GovernmentType.OLIGARCHY) 0.10 else 0.0
            val govTrade = when (emp.government) {
                GovernmentType.DEMOCRACY -> 0.15
                GovernmentType.OLIGARCHY -> 0.20
                else -> 0.0
            }
            val govUpkeep = if (emp.government == GovernmentType.AUTOCRACY) -0.15 else 0.0
            val govMorale = if (emp.government == GovernmentType.DEMOCRACY || emp.government == GovernmentType.HIVE_MIND) 10 else 0

            val polTrade = if (emp.activePolicies.contains(PolicyEdict.FREE_MARKET)) 0.25 else 0.0
            val polProd = if (emp.activePolicies.contains(PolicyEdict.WAR_ECONOMY)) 0.25 else 0.0
            val polRes = if (emp.activePolicies.contains(PolicyEdict.SCIENCE_GRANTS)) 0.25 else 0.0
            val polEco = if (emp.activePolicies.contains(PolicyEdict.ECO_SUBSIDIES)) 0.40 else 0.0
            val polShadow = if (emp.activePolicies.contains(PolicyEdict.SHADOW_DECREE)) 0.35 else 0.0
            val polMorale = if (emp.activePolicies.contains(PolicyEdict.WAR_ECONOMY)) -10 else 0
            val policyUpkeep = emp.activePolicies.sumOf { it.upkeepBc }
            totalBcDelta -= policyUpkeep

            // Lead Scientists bonus
            val leadSciBonus = emp.leaders.filter { it.role == LeaderRole.SCIENTIST }.sumOf { it.bonusVal * (1.0 + (it.level - 1) * 0.25) }

            // Mining Stations & Completed Megastructures bonus
            systems.forEach { sys ->
                if (sys.miningStationOwner == emp.id) {
                    totalAlloysGain += 10
                    totalBcDelta += 12
                }
                val ms = sys.megastructure
                if (ms != null && ms.isComplete && sys.planets.any { it.owner == emp.id }) {
                    when (ms.id) {
                        MegastructureType.DYSON_SPHERE -> {
                            totalBcDelta += 150
                            totalAlloysGain += 30
                        }
                        MegastructureType.SCIENCE_NEXUS -> totalRpGain += 90
                        MegastructureType.TITAN_SHIPYARD -> totalAlloysGain += 45
                        MegastructureType.RING_WORLD -> totalBcDelta += 40
                    }
                }
            }

            // Colonies
            var colonyCount = 0
            systems = systems.map { sys ->
                var changed = false
                var nextMega = sys.megastructure
                val hostileBlockader = fleets.firstOrNull { f ->
                    f.originSystemId == sys.id && f.targetSystemId == null && f.empireId != emp.id &&
                        emp.status[f.empireId] == DiplomaticStatus.WAR
                }?.empireId

                val updatedPlanets = sys.planets.map { planet ->
                    if (planet.owner != emp.id) return@map planet
                    changed = true
                    colonyCount++

                    val governor = emp.leaders.firstOrNull { it.role == LeaderRole.GOVERNOR && it.assignedTargetId == planet.id }
                    val govBonus = (governor?.bonusVal ?: 0.0) * (1.0 + ((governor?.level ?: 1) - 1) * 0.2)
                    val landmarkBonus = if (planet.landmark != null) 0.15 else 0.0
                    val blockadeMult = if (hostileBlockader != null) 0.55 else 1.0

                    val popCount = planet.pops.size
                    val buildingProd = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.production ?: 0 }
                    val buildingRes = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.research ?: 0 }
                    val buildingFood = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.food ?: 0 }
                    val buildingTrade = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.trade ?: 0 }
                    val buildingAlloys = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.alloys ?: 0 }
                    val buildingCleanup = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.cleanup ?: 0 }
                    val buildingEp = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.espionage ?: 0 }
                    val buildingCulture = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.culture ?: 0 }
                    val buildingUpkeep = planet.buildings.sumOf { GameData.BUILDINGS[it]?.maintenance ?: 0 }

                    val richnessMult = when (planet.mineralRichness) {
                        MineralRichness.POOR -> 0.75
                        MineralRichness.MODERATE -> 1.0
                        MineralRichness.RICH -> 1.3
                        MineralRichness.ULTRA_RICH -> 1.65
                    }

                    val tradeMult = (1.0 + emp.bonuses.trade + govTrade + polTrade + (if (freeTradeActive) 0.15 else 0.0)) * blockadeMult
                    val taxGain = ((popCount * (emp.taxRate / 4.0)) + buildingTrade * tradeMult).roundToInt()
                    val upkeepCost = (buildingUpkeep * (1.0 + emp.bonuses.upkeepMod + govUpkeep)).roundToInt().coerceAtLeast(0)
                    totalBcDelta += (taxGain - upkeepCost)

                    totalAlloysGain += buildingAlloys + (if (planet.mineralRichness == MineralRichness.ULTRA_RICH) 6 else 3)
                    when (planet.rarityYield) {
                        "Neutronium" -> totalNeutroniumGain += 2
                        "Xenon" -> totalXenonGain += 2
                        "Antimatter" -> totalAntimatterGain += 1
                    }
                    totalEpGain += buildingEp
                    totalRpGain += ((buildingRes + (planet.pops.count { it.job == PopJob.SCIENTIST } * 10) + (planet.researchAlloc / 2)) * (1.0 + landmarkBonus)).roundToInt()

                    val rawPollution = ((popCount * 2 + buildingProd / 2) * (if (ecoAccordActive) 0.65 else 1.0) * (1.0 - polEco)).roundToInt()
                    val nextPollution = if (emp.category == RaceCategory.MECHANICAL || emp.race == RaceId.SILICOID) {
                        0
                    } else {
                        (planet.pollution + max(0, rawPollution - 8 - buildingCleanup)).coerceIn(0, 100)
                    }
                    val bioAscend = if (emp.researchedTechs.contains("planet_4")) 15 else 0
                    val targetMorale = (100 - emp.taxRate / 2 - nextPollution / 3 + buildingCulture / 3 + govMorale + polMorale + bioAscend).coerceIn(25, 100)

                    val growthChance = when (emp.category) {
                        RaceCategory.BIOLOGICAL -> (0.14f + (planet.foodAlloc + buildingFood) / 220f + emp.bonuses.growth.toFloat() + (if (polEco > 0) 0.12f else 0f) - nextPollution / 300f)
                        RaceCategory.MECHANICAL -> (0.16f + (planet.prodAlloc + buildingProd) / 240f + emp.bonuses.growth.toFloat())
                        RaceCategory.SEMI_MECHANICAL -> (0.15f + (planet.foodAlloc + planet.prodAlloc) / 420f + emp.bonuses.growth.toFloat() - nextPollution / 400f)
                    }.coerceIn(0.05f, 0.78f)

                    val newPops = if (popCount < planet.maxPopulation && Random.nextFloat() < growthChance) {
                        planet.pops + PopUnit(
                            id = "pop_${UUID.randomUUID().toString().take(6)}",
                            species = emp.race,
                            job = PopJob.entries[popCount % PopJob.entries.size],
                            happiness = targetMorale
                        )
                    } else planet.pops

                    var curBuild = planet.currentBuild
                    var nextQueue = planet.buildQueue
                    var updatedBuildings = planet.buildings
                    var updatedType = planet.type
                    var updatedMaxPop = planet.maxPopulation

                    if (curBuild != null) {
                        val prodRaw = max(6, ((popCount * 6 + buildingProd + (planet.prodAlloc / 3)) * richnessMult * (1.0 + emp.bonuses.production + govProd + polProd + govBonus + landmarkBonus) * blockadeMult).roundToInt())
                        val nextProg = curBuild.progress + prodRaw
                        if (nextProg >= curBuild.cost) {
                            when (curBuild.type) {
                                BuildItemType.BUILDING -> {
                                    val bType = BuildingType.valueOf(curBuild.itemId)
                                    updatedBuildings = (updatedBuildings + bType).distinct()
                                    val bName = GameData.BUILDINGS[bType]?.name ?: bType.name
                                    logs.add("Turn $nextTurn: Completed $bName on ${planet.name}.")
                                    summary.add("${planet.name}: Built $bName")
                                }
                                BuildItemType.SHIP -> {
                                    val shipKey = curBuild.designId ?: curBuild.itemId
                                    fleets = addShipToSystemFleet(fleets, emp.id, sys, shipKey)
                                    logs.add("Turn $nextTurn: Commissioned ${curBuild.itemId} at ${planet.name}.")
                                    summary.add("${planet.name}: Commissioned ${curBuild.itemId.uppercase()}")
                                }
                                BuildItemType.TERRAFORM -> {
                                    updatedType = when (planet.type) {
                                        PlanetType.BARREN, PlanetType.VOLCANIC, PlanetType.ARID, PlanetType.TUNDRA -> PlanetType.TERRAN
                                        PlanetType.TERRAN, PlanetType.OCEAN -> PlanetType.GAIA
                                        PlanetType.GAIA -> PlanetType.GAIA
                                    }
                                    updatedMaxPop = min(22, updatedMaxPop + 3)
                                    logs.add("Turn $nextTurn: Terraformed ${planet.name} to ${updatedType.name}!")
                                    summary.add("${planet.name}: Terraformed to ${updatedType.name}")
                                }
                                BuildItemType.MEGASTRUCTURE -> {
                                    val mType = MegastructureType.valueOf(curBuild.itemId)
                                    nextMega = Megastructure(mType, mType.displayName, sys.id, mType.cost, mType.cost, true, mType.bonusDesc)
                                    if (mType == MegastructureType.RING_WORLD) {
                                        updatedType = PlanetType.GAIA
                                        updatedMaxPop = 30
                                    }
                                    logs.add("Turn $nextTurn: Completed Megastructure ${mType.displayName} in ${sys.name}!")
                                    summary.add("MEGASTRUCTURE: ${mType.displayName} online in ${sys.name}")
                                }
                                else -> {}
                            }
                            curBuild = nextQueue.firstOrNull()
                            nextQueue = if (nextQueue.isNotEmpty()) nextQueue.drop(1) else emptyList()
                        } else {
                            curBuild = curBuild.copy(progress = nextProg)
                        }
                    }

                    if (curBuild == null && planet.autoGovernor) {
                        val candidate = listOf(BuildingType.FACTORY, BuildingType.RESEARCH_LAB, BuildingType.ECOLOGY_PURIFIER, BuildingType.ALLOY_FOUNDRY)
                            .firstOrNull { b ->
                                val req = GameData.BUILDINGS[b]?.requiredTechId
                                !updatedBuildings.contains(b) && (req == null || emp.researchedTechs.contains(req))
                            }
                        if (candidate != null) {
                            val bDef = GameData.BUILDINGS.getValue(candidate)
                            curBuild = BuildQueueItem(BuildItemType.BUILDING, candidate.name, 0, bDef.cost)
                        }
                    }

                    planet.copy(
                        type = updatedType,
                        maxPopulation = updatedMaxPop,
                        pops = newPops,
                        buildings = updatedBuildings,
                        currentBuild = curBuild,
                        buildQueue = nextQueue,
                        pollution = nextPollution,
                        morale = targetMorale,
                        blockadedBy = hostileBlockader
                    )
                }
                if (changed) {
                    sys.copy(
                        planets = updatedPlanets,
                        megastructure = nextMega,
                        culturalInfluence = sys.culturalInfluence + (emp.id to ((sys.culturalInfluence[emp.id] ?: 0) + 12))
                    )
                } else sys
            }.toMutableList()

            // Leader XP gain & auto-leveling
            val updatedLeaders = emp.leaders.map { ldr ->
                val newXp = ldr.xp + 15
                if (newXp >= 100 && ldr.level < 5) ldr.copy(xp = newXp - 100, level = ldr.level + 1)
                else ldr.copy(xp = newXp)
            }

            // Fleet Upkeep
            val empFleets = fleets.filter { it.empireId == emp.id }
            val fleetUpkeepRaw = empFleets.sumOf { f ->
                f.ships.sumOf { s ->
                    val hull = HullSize.entries.firstOrNull { it.name.equals(s.designId, true) }
                    (hull?.let { GameData.SHIP_HULLS[it]?.upkeepBc } ?: 2) * s.count
                }
            }
            val fleetUpkeep = (fleetUpkeepRaw * (1.0 + emp.bonuses.upkeepMod + govUpkeep + (if (armsLimitActive) 0.15 else 0.0))).roundToInt().coerceAtLeast(0)
            val tradeRouteIncome = (emp.tradeRoutes.sumOf { it.value } * (1.0 + emp.bonuses.trade + govTrade + polTrade + (if (freeTradeActive) 0.15 else 0.0))).roundToInt()

            // Research calculation with MoO2 Exclusive Lockouts
            var updatedTechId = emp.currentTechId
            val updatedResearched = emp.researchedTechs.toMutableList()
            val updatedLocked = emp.lockedTechIds.toMutableList()
            val updatedProgress = emp.techProgress.toMutableMap()

            if (updatedTechId != null) {
                val tech = GameData.TECHNOLOGIES.firstOrNull { it.id == updatedTechId }
                if (tech != null) {
                    val dirBonus = when (emp.researchDirective) {
                        ResearchDirective.WEAPONS_FOCUS -> if (tech.category == TechCategory.WEAPONS) 0.25 else -0.05
                        ResearchDirective.PROPULSION_FOCUS -> if (tech.category == TechCategory.PROPULSION) 0.25 else -0.05
                        ResearchDirective.ECONOMY_FOCUS -> if (tech.category == TechCategory.CONSTRUCTION || tech.category == TechCategory.PLANETOLOGY) 0.25 else -0.05
                        ResearchDirective.BALANCED -> 0.0
                    }
                    val openSciBonus = if (openScienceActive) 0.15 else 0.0
                    val effectiveRp = max(20, ((totalRpGain + emp.researchedTechs.size * 4) * (1.0 + emp.bonuses.research + govRes + polRes + leadSciBonus + dirBonus + openSciBonus)).roundToInt())
                    val newProg = (updatedProgress[tech.id] ?: 0) + effectiveRp
                    updatedProgress[tech.id] = newProg
                    if (newProg >= tech.cost) {
                        updatedResearched.add(tech.id)
                        if (state.settings.researchMode == ResearchMode.MOO2_EXCLUSIVE && !emp.bonuses.creativeResearch && tech.exclusiveGroup != null) {
                            GameData.TECHNOLOGIES
                                .filter { it.exclusiveGroup == tech.exclusiveGroup && it.id != tech.id }
                                .forEach { sib -> if (!updatedLocked.contains(sib.id)) updatedLocked.add(sib.id) }
                        }
                        updatedTechId = null
                        logs.add("Turn $nextTurn: ${emp.name} researched ${tech.name}!")
                        summary.add("Breakthrough: ${tech.name}")
                    }
                }
            }

            val epGain = (totalEpGain * (1.0 + emp.bonuses.espionageBonus + polShadow)).roundToInt()
            val netBc = totalBcDelta + tradeRouteIncome - fleetUpkeep
            val nextScore = (colonyCount * 50) + (updatedResearched.size * 35) + (empFleets.sumOf { f -> f.ships.sumOf { it.count } } * 15) + ((emp.bc + netBc) / 25)

            emp = emp.copy(
                bc = max(0, emp.bc + netBc),
                alloys = emp.alloys + totalAlloysGain,
                neutronium = emp.neutronium + totalNeutroniumGain,
                xenon = emp.xenon + totalXenonGain,
                antimatter = emp.antimatter + totalAntimatterGain,
                espionagePoints = emp.espionagePoints + epGain,
                leaders = updatedLeaders,
                currentTechId = updatedTechId,
                researchedTechs = updatedResearched,
                lockedTechIds = updatedLocked,
                techProgress = updatedProgress,
                empireScore = nextScore
            )
            val empIdx = empires.indexOfFirst { it.id == emp.id }
            if (empIdx >= 0) empires[empIdx] = emp
            if (emp.id == humanEmpires.first().id) {
                summary.add("Economy: ${if (netBc >= 0) "+$netBc" else "$netBc"} BC, +$totalAlloysGain Alloys • Score $nextScore")
            }
        }

        // 2. Human Fleet Movements, Auto-Explore & Fog of War Exploration
        var combatTriggeredSystem: StarSystem? = null
        var combatAttackerId: String? = null
        var combatEnemyId: String? = null

        val humanIds = humanEmpires.map { it.id }.toSet()
        fleets = fleets.map { fleet ->
            if (!humanIds.contains(fleet.empireId)) return@map fleet

            // Auto-Explore assignment if idle & toggled
            var activeFleet = fleet
            if (activeFleet.autoExplore && activeFleet.targetSystemId == null) {
                val nearestUnexplored = systems
                    .filter { !it.exploredBy.contains(activeFleet.empireId) && it.id != activeFleet.originSystemId }
                    .minByOrNull { hypot(it.x - activeFleet.x, it.y - activeFleet.y) }
                if (nearestUnexplored != null) {
                    val dist = hypot(nearestUnexplored.x - activeFleet.x, nearestUnexplored.y - activeFleet.y)
                    activeFleet = activeFleet.copy(
                        targetSystemId = nearestUnexplored.id,
                        progress = 0,
                        currentTurn = 0,
                        totalTurns = max(1, ceil(dist * 7.5f).toInt())
                    )
                }
            }

            if (activeFleet.targetSystemId == null) return@map activeFleet
            val nextCur = activeFleet.currentTurn + 1
            val prog = min(100, (nextCur * 100) / max(1, activeFleet.totalTurns))
            val targetSys = systems.firstOrNull { it.id == activeFleet.targetSystemId }

            if (nextCur >= activeFleet.totalTurns && targetSys != null) {
                systems = systems.map { s ->
                    if (s.id == targetSys.id && !s.exploredBy.contains(activeFleet.empireId)) {
                        s.copy(exploredBy = s.exploredBy + activeFleet.empireId)
                    } else s
                }.toMutableList()

                val hostilePlanet = targetSys.planets.firstOrNull { it.owner != null && !humanIds.contains(it.owner) }
                val hostileFleet = fleets.firstOrNull { it.originSystemId == targetSys.id && it.targetSystemId == null && it.empireId != activeFleet.empireId }
                val enemyOwner = hostileFleet?.empireId ?: hostilePlanet?.owner
                if (enemyOwner != null && combatTriggeredSystem == null) {
                    combatTriggeredSystem = targetSys
                    combatAttackerId = activeFleet.empireId
                    combatEnemyId = enemyOwner
                }
                logs.add("Turn $nextTurn: Fleet arrived at ${targetSys.name}.")
                summary.add("Fleet arrived at ${targetSys.name}")
                activeFleet.copy(
                    x = targetSys.x,
                    y = targetSys.y,
                    originSystemId = targetSys.id,
                    targetSystemId = null,
                    progress = 100,
                    currentTurn = 0
                )
            } else if (targetSys != null) {
                val remaining = max(1, activeFleet.totalTurns - activeFleet.currentTurn)
                val stepFraction = 1f / remaining.toFloat()
                activeFleet.copy(
                    x = activeFleet.x + (targetSys.x - activeFleet.x) * stepFraction,
                    y = activeFleet.y + (targetSys.y - activeFleet.y) * stepFraction,
                    currentTurn = nextCur,
                    progress = prog
                )
            } else activeFleet
        }.toMutableList()

        // 3. AI Empires Turn
        val aiOutcome = runAITurn(empires, systems, fleets, humanIds.first(), nextTurn, logs)
        empires.clear()
        empires.addAll(aiOutcome.empires)
        systems = aiOutcome.systems.toMutableList()
        fleets = aiOutcome.fleets.toMutableList()

        // 4. Galactic Senate Sessions
        if (senate.activeResolution == null && nextTurn >= senate.nextSessionTurn) {
            val resDef = senatePool[(nextTurn / 6) % senatePool.size]
            senate = senate.copy(
                activeResolution = SenateResolution(
                    id = resDef.first,
                    title = resDef.second,
                    description = resDef.third,
                    effectCode = resDef.first,
                    votesFor = Random.nextInt(1, 3),
                    votesAgainst = Random.nextInt(0, 2),
                    playerVoted = false
                ),
                nextSessionTurn = nextTurn + 6
            )
            summary.add("Senate Session: ${resDef.second}")
            logs.add("Turn $nextTurn [SENATE]: ${resDef.second} brought to Galactic Vote.")
        }

        // 5. Endgame Crisis Trigger
        if (state.settings.enableCrisis && !crisis.isActive && nextTurn >= 24) {
            val outerSys = systems.lastOrNull()
            if (outerSys != null) {
                crisis = CrisisState(
                    isActive = true,
                    name = "The Cybernetic Void Purge",
                    waveCount = 1,
                    targetSystemId = outerSys.id
                )
                val crisisEmpireId = "emp_crisis"
                if (empires.none { it.id == crisisEmpireId }) {
                    empires.add(
                        Empire(
                            id = crisisEmpireId,
                            name = "Void Purge Vanguard",
                            race = RaceId.VALHALLA_ENGINES,
                            category = RaceCategory.MECHANICAL,
                            leader = "Harbinger-Omega",
                            colorHex = 0xFFFF0055,
                            isPlayer = false,
                            bc = 9999,
                            status = empires.associate { it.id to DiplomaticStatus.WAR },
                            relations = empires.associate { it.id to -100 }
                        )
                    )
                }
                fleets.add(
                    Fleet(
                        id = "fleet_crisis_$nextTurn",
                        empireId = crisisEmpireId,
                        x = outerSys.x,
                        y = outerSys.y,
                        originSystemId = outerSys.id,
                        targetSystemId = systems.first().id,
                        progress = 0,
                        totalTurns = 4,
                        currentTurn = 0,
                        ships = listOf(FleetShip("dreadnought", 2), FleetShip("cruiser", 4))
                    )
                )
                summary.add("CRISIS: Void Purge Armada detected at ${outerSys.name}!")
                logs.add("Turn $nextTurn [CRISIS]: Cybernetic Void Purge vanguard entered ${outerSys.name}!")
            }
        }

        // 6. Random & Choice Events
        var triggeredEvent: RandomEvent? = null
        if (state.settings.randomEventsEnabled && Random.nextFloat() < 0.18f) {
            val ev = GameData.RANDOM_EVENTS.random()
            triggeredEvent = ev
            logs.add("Turn $nextTurn [EVENT]: ${ev.title}")
            if (ev.effectType != RandomEventEffect.CHOICE_DILEMMA) {
                empires.replaceAll { emp ->
                    if (!emp.isPlayer) return@replaceAll emp
                    when (ev.effectType) {
                        RandomEventEffect.BONUS_BC, RandomEventEffect.COMET_DISCOVERY -> emp.copy(bc = emp.bc + ev.effectValue)
                        RandomEventEffect.PIRATE_ATTACK, RandomEventEffect.PLAGUE_OUTBREAK -> emp.copy(bc = max(0, emp.bc - ev.effectValue))
                        RandomEventEffect.ALLOY_CACHE -> emp.copy(alloys = emp.alloys + ev.effectValue)
                        RandomEventEffect.ANTIMATTER_SURGE -> emp.copy(antimatter = emp.antimatter + ev.effectValue)
                        RandomEventEffect.TECH_BOOST -> {
                            val tid = emp.currentTechId
                            if (tid != null) {
                                val newMap = emp.techProgress.toMutableMap()
                                newMap[tid] = (newMap[tid] ?: 0) + ev.effectValue
                                emp.copy(techProgress = newMap)
                            } else emp
                        }
                        RandomEventEffect.CHOICE_DILEMMA -> emp
                    }
                }
            }
        }

        // 7. 4X Multi-Victory Check
        val firstPlayerId = humanEmpires.first().id
        val firstPlayer = empires.first { it.id == firstPlayerId }
        val playerPlanets = systems.sumOf { sys -> sys.planets.count { it.owner == firstPlayerId } }
        val totalPlanets = systems.sumOf { it.planets.size }
        val hasScienceVictory = firstPlayer.researchedTechs.contains("mega_2") &&
            systems.any { s ->
                val ms = s.megastructure
                ms != null && ms.id == MegastructureType.SCIENCE_NEXUS && ms.isComplete
            }
        val hasEcoVictory = firstPlayer.bc >= 15000 && firstPlayer.tradeRoutes.size >= 2
        val nonCrisisRivals = empires.filter { !it.isPlayer && it.id != "emp_crisis" }
        val hasDiploVictory = nonCrisisRivals.isNotEmpty() && nonCrisisRivals.all { firstPlayer.status[it.id] == DiplomaticStatus.ALLIANCE }
        val scoreLimitReached = nextTurn >= state.settings.maxTurnsScoreLimit
        val topScoreEmpire = empires.maxByOrNull { it.empireScore }

        var detectedVictoryType: String? = state.victoryType
        val newStatus = when {
            humanEmpires.all { h -> systems.sumOf { s -> s.planets.count { it.owner == h.id } } == 0 } -> GameStateStatus.DEFEAT
            totalPlanets > 0 && playerPlanets >= ceil(totalPlanets * 0.7) -> {
                detectedVictoryType = "Galactic Conquest"
                GameStateStatus.VICTORY
            }
            hasScienceVictory -> {
                detectedVictoryType = "Scientific Ascension"
                GameStateStatus.VICTORY
            }
            hasEcoVictory -> {
                detectedVictoryType = "Economic Hegemony"
                GameStateStatus.VICTORY
            }
            hasDiploVictory -> {
                detectedVictoryType = "Diplomatic Federation"
                GameStateStatus.VICTORY
            }
            scoreLimitReached -> {
                if (topScoreEmpire?.isPlayer == true) {
                    detectedVictoryType = "Score Supremacy (${topScoreEmpire.empireScore} pts)"
                    GameStateStatus.VICTORY
                } else GameStateStatus.DEFEAT
            }
            else -> state.status
        }

        val activeCombat = if (combatTriggeredSystem != null && combatAttackerId != null && combatEnemyId != null) {
            createCombatState(combatTriggeredSystem!!.id, combatAttackerId!!, combatEnemyId!!, state.copy(empires = empires, systems = systems, fleets = fleets))
        } else null

        val nextState = state.copy(
            turn = nextTurn,
            playerEmpireId = firstPlayerId,
            activeHumanIndex = 0,
            awaitingHotseatHandoff = humanEmpires.size > 1,
            empires = empires,
            systems = systems,
            fleets = fleets,
            status = newStatus,
            victoryType = detectedVictoryType,
            activeEvent = triggeredEvent,
            activeCombat = activeCombat,
            senate = senate,
            crisis = crisis,
            lastTurnSummary = summary.ifEmpty { listOf("Turn $nextTurn processed smoothly.") }
        )
        return TurnResult(nextState, logs)
    }

    fun applyEventChoice(state: GameState, choiceId: String): GameState {
        val ev = state.activeEvent ?: return state
        val choice = ev.choices.firstOrNull { it.id == choiceId } ?: return state.copy(activeEvent = null)
        val updatedEmpires = state.empires.map { emp ->
            if (emp.id != state.playerEmpireId) emp
            else {
                val tid = emp.currentTechId
                val prog = emp.techProgress.toMutableMap()
                if (tid != null && choice.rpDelta != 0) prog[tid] = (prog[tid] ?: 0) + choice.rpDelta
                emp.copy(
                    bc = max(0, emp.bc + choice.bcDelta),
                    alloys = max(0, emp.alloys + choice.alloysDelta),
                    espionagePoints = max(0, emp.espionagePoints + choice.epDelta),
                    techProgress = prog
                )
            }
        }
        val updatedSystems = if (choice.moraleDelta != 0) {
            state.systems.map { sys ->
                sys.copy(planets = sys.planets.map { p ->
                    if (p.owner == state.playerEmpireId) p.copy(morale = (p.morale + choice.moraleDelta).coerceIn(15, 100)) else p
                })
            }
        } else state.systems

        return state.copy(
            empires = updatedEmpires,
            systems = updatedSystems,
            activeEvent = null,
            lastTurnSummary = state.lastTurnSummary + "${ev.title}: ${choice.effectSummary}"
        )
    }

    private fun addShipToSystemFleet(
        fleets: MutableList<Fleet>,
        empireId: String,
        sys: StarSystem,
        designId: String
    ): MutableList<Fleet> {
        val existingIdx = fleets.indexOfFirst { it.empireId == empireId && it.originSystemId == sys.id && it.targetSystemId == null }
        if (existingIdx >= 0) {
            val existing = fleets[existingIdx]
            val ships = existing.ships.toMutableList()
            val shipIdx = ships.indexOfFirst { it.designId == designId }
            if (shipIdx >= 0) {
                ships[shipIdx] = ships[shipIdx].copy(count = ships[shipIdx].count + 1)
            } else {
                ships.add(FleetShip(designId, 1))
            }
            fleets[existingIdx] = existing.copy(ships = ships)
        } else {
            fleets.add(
                Fleet(
                    id = "fleet_${UUID.randomUUID().toString().take(7)}",
                    empireId = empireId,
                    x = sys.x,
                    y = sys.y,
                    originSystemId = sys.id,
                    targetSystemId = null,
                    progress = 100,
                    totalTurns = 1,
                    currentTurn = 1,
                    ships = listOf(FleetShip(designId, 1))
                )
            )
        }
        return fleets
    }

    private data class AIOutcome(
        val empires: List<Empire>,
        val systems: List<StarSystem>,
        val fleets: List<Fleet>
    )

    private fun runAITurn(
        inputEmpires: List<Empire>,
        inputSystems: List<StarSystem>,
        inputFleets: List<Fleet>,
        primaryPlayerId: String,
        turnNum: Int,
        logs: MutableList<String>
    ): AIOutcome {
        val empires = inputEmpires.toMutableList()
        var systems = inputSystems.toMutableList()
        var fleets = inputFleets.toMutableList()

        for (i in empires.indices) {
            val emp = empires[i]
            if (emp.isPlayer) continue

            var currentTechId = emp.currentTechId
            val researched = emp.researchedTechs.toMutableList()
            val progress = emp.techProgress.toMutableMap()
            if (currentTechId == null) {
                val available = GameData.TECHNOLOGIES.filter { t ->
                    !researched.contains(t.id) && !emp.lockedTechIds.contains(t.id) && t.prereqs.all { researched.contains(it) }
                }
                if (available.isNotEmpty()) currentTechId = available.random().id
            } else {
                val tech = GameData.TECHNOLOGIES.firstOrNull { it.id == currentTechId }
                if (tech != null) {
                    val gain = ((24 + Random.nextInt(14)) * (1.0 + emp.bonuses.research)).roundToInt()
                    val cur = (progress[tech.id] ?: 0) + gain
                    progress[tech.id] = cur
                    if (cur >= tech.cost) {
                        researched.add(tech.id)
                        currentTechId = null
                    }
                }
            }

            var bcDelta = 0
            // The AI keeps a colony ship in stock so it can keep expanding
            // (colonization consumes the ship).
            val hasColonyShip = fleets.any { f -> f.empireId == emp.id && f.ships.any { it.designId == "colony_ship" && it.count > 0 } }
            var colonyShipQueued = systems.any { s -> s.planets.any { p -> p.owner == emp.id && p.currentBuild?.itemId == "colony_ship" } }
            systems = systems.map { sys ->
                val newPlanets = sys.planets.map { planet ->
                    if (planet.owner != emp.id) return@map planet

                    val newPops = if (planet.pops.size < planet.maxPopulation && Random.nextFloat() < 0.30f) {
                        planet.pops + PopUnit("pop_${UUID.randomUUID().toString().take(5)}", emp.race, PopJob.WORKER, 85)
                    } else planet.pops
                    bcDelta += newPops.size * 4

                    val curBuild = planet.currentBuild
                    if (curBuild == null) {
                        val unbuilt = if (planet.buildings.size < 4) {
                            listOf(BuildingType.FACTORY, BuildingType.ORBITAL_SHIPYARD, BuildingType.RESEARCH_LAB, BuildingType.HYDROPONICS_FARM)
                                .firstOrNull { !planet.buildings.contains(it) }
                        } else null
                        if (unbuilt != null) {
                            planet.copy(
                                pops = newPops,
                                currentBuild = BuildQueueItem(BuildItemType.BUILDING, unbuilt.name, 0, GameData.BUILDINGS.getValue(unbuilt).cost)
                            )
                        } else if (!hasColonyShip && !colonyShipQueued) {
                            colonyShipQueued = true
                            planet.copy(
                                pops = newPops,
                                currentBuild = BuildQueueItem(BuildItemType.SHIP, "colony_ship", 0, GameData.SHIP_HULLS.getValue(HullSize.COLONY_SHIP).cost)
                            )
                        } else {
                            planet.copy(
                                pops = newPops,
                                currentBuild = BuildQueueItem(BuildItemType.SHIP, "destroyer", 0, GameData.SHIP_HULLS.getValue(HullSize.DESTROYER).cost)
                            )
                        }
                    } else {
                        val nextProg = curBuild.progress + max(5, newPops.size * 4)
                        if (nextProg >= curBuild.cost) {
                            if (curBuild.type == BuildItemType.BUILDING) {
                                planet.copy(
                                    pops = newPops,
                                    buildings = planet.buildings + BuildingType.valueOf(curBuild.itemId),
                                    currentBuild = null
                                )
                            } else {
                                fleets = addShipToSystemFleet(fleets, emp.id, sys, curBuild.itemId)
                                planet.copy(pops = newPops, currentBuild = null)
                            }
                        } else {
                            planet.copy(pops = newPops, currentBuild = curBuild.copy(progress = nextProg))
                        }
                    }
                }
                sys.copy(planets = newPlanets)
            }.toMutableList()

            fleets = fleets.mapNotNull { fleet ->
                if (fleet.empireId != emp.id) return@mapNotNull fleet
                if (fleet.targetSystemId == null) {
                    val unclaimedSys = systems.firstOrNull { s -> s.id != fleet.originSystemId && s.planets.any { it.owner == null } }
                    val atWar = emp.status[primaryPlayerId] == DiplomaticStatus.WAR
                    val warTarget = if (atWar) {
                        systems.firstOrNull { s -> s.id != fleet.originSystemId && s.planets.any { it.owner == primaryPlayerId } }
                    } else null
                    val nextDest = warTarget ?: unclaimedSys
                    if (nextDest != null) {
                        val d = hypot(nextDest.x - fleet.x, nextDest.y - fleet.y)
                        val turns = max(1, ceil(d * 8f).toInt())
                        fleet.copy(targetSystemId = nextDest.id, progress = 0, totalTurns = turns, currentTurn = 0)
                    } else fleet
                } else {
                    val nextTurnCnt = fleet.currentTurn + 1
                    if (nextTurnCnt >= fleet.totalTurns) {
                        val targetSys = systems.firstOrNull { it.id == fleet.targetSystemId }
                        if (targetSys != null) {
                            val uncol = targetSys.planets.firstOrNull { it.owner == null }
                            val colonyShip = fleet.ships.firstOrNull { it.designId == "colony_ship" && it.count > 0 }
                            if (uncol != null && colonyShip != null && emp.id != "emp_crisis") {
                                systems = systems.map { s ->
                                    if (s.id == targetSys.id) {
                                        s.copy(planets = s.planets.map { p ->
                                            if (p.id == uncol.id) {
                                                p.copy(owner = emp.id, pops = listOf(PopUnit("pop_${UUID.randomUUID().toString().take(5)}", emp.race, PopJob.WORKER, 80)))
                                            } else p
                                        })
                                    } else s
                                }.toMutableList()
                                logs.add("Turn $turnNum: ${emp.name} colonized ${uncol.name}.")
                            }
                            val remainingShips = fleet.ships.mapNotNull { s ->
                                if (uncol != null && colonyShip != null && s.designId == "colony_ship") {
                                    val next = s.count - 1
                                    if (next > 0) s.copy(count = next) else null
                                } else s
                            }
                            if (remainingShips.isEmpty()) null
                            else fleet.copy(
                                ships = remainingShips,
                                x = targetSys.x,
                                y = targetSys.y,
                                originSystemId = targetSys.id,
                                targetSystemId = null,
                                progress = 100,
                                currentTurn = 0
                            )
                        } else fleet
                    } else {
                        fleet.copy(currentTurn = nextTurnCnt, progress = (nextTurnCnt * 100) / max(1, fleet.totalTurns))
                    }
                }
            }.toMutableList()

            empires[i] = emp.copy(
                bc = emp.bc + bcDelta,
                currentTechId = currentTechId,
                researchedTechs = researched,
                techProgress = progress,
                empireScore = emp.empireScore + 25
            )
        }

        return AIOutcome(empires, systems, fleets)
    }

    fun createCombatState(
        systemId: String,
        attackerId: String,
        defenderId: String,
        gameState: GameState? = null
    ): CombatState {
        val atkEmp = gameState?.empires?.firstOrNull { it.id == attackerId }
        val defEmp = gameState?.empires?.firstOrNull { it.id == defenderId }
        val atkFleet = gameState?.fleets?.firstOrNull { it.empireId == attackerId && it.originSystemId == systemId }
            ?: gameState?.fleets?.firstOrNull { it.empireId == attackerId }
        val defFleet = gameState?.fleets?.firstOrNull { it.empireId == defenderId && it.originSystemId == systemId }
        val sys = gameState?.systems?.firstOrNull { it.id == systemId }
        val isNebula = sys?.nebula == true

        val atkUnits = mutableListOf<TacticalUnit>()
        val atkFormation = atkFleet?.formation ?: BattleFormation.STANDARD
        val atkAdmiral = atkEmp?.leaders?.firstOrNull { it.id == atkFleet?.admiralId && it.role == LeaderRole.ADMIRAL }
        val govCombat = if (atkEmp?.government == GovernmentType.AUTOCRACY) 0.20 else 0.0
        val admiralBonus = (atkAdmiral?.bonusVal ?: 0.0) * (1.0 + ((atkAdmiral?.level ?: 1) - 1) * 0.2)
        val atkMod = 1.0 + (atkEmp?.bonuses?.combat ?: 0.0) + govCombat + admiralBonus + (if (atkFormation == BattleFormation.WEDGE) 0.20 else 0.0)
        val atkDefMod = 1.0 + (if (atkFormation == BattleFormation.PHALANX) 0.25 else 0.0)
        val atkSpdBonus = (if (atkFormation == BattleFormation.FLANK) 1 else 0) + (if (atkAdmiral != null) 1 else 0)
        val atkShieldMod = 1.0 + (atkEmp?.bonuses?.shieldBonus ?: 0.0)

        val rawAtkShips = atkFleet?.ships?.filter { it.designId != "colony_ship" && it.designId != "transport_ship" }.orEmpty()
        if (rawAtkShips.isNotEmpty()) {
            rawAtkShips.take(4).forEachIndexed { idx, fs ->
                val custom = atkEmp?.customDesigns?.firstOrNull { it.id == fs.designId }
                val hull = custom?.hull ?: HullSize.entries.firstOrNull { it.name.equals(fs.designId, true) } ?: HullSize.DESTROYER
                val hullDef = GameData.SHIP_HULLS.getValue(hull)
                val vetMult = 1.0 + (fs.vetLevel * 0.12)
                val baseHp = ((custom?.hp ?: hullDef.hp) * vetMult).roundToInt()
                val baseAtk = custom?.attack ?: (hullDef.defaultSlots * 6)
                val baseDef = custom?.defense ?: (hullDef.defaultSlots * 4)
                val maxShd = (30 * atkShieldMod + idx * 10).roundToInt()
                val spec = custom?.special ?: SpecialModule.NONE
                atkUnits.add(
                    TacticalUnit(
                        id = "atk_${idx + 1}",
                        designId = fs.designId,
                        name = "${custom?.name ?: hullDef.name} (${fs.count}x)",
                        empireId = attackerId,
                        hull = hull,
                        x = 1,
                        y = (1 + (idx * 2)) % 7,
                        hp = baseHp,
                        maxHp = baseHp,
                        shield = maxShd,
                        maxShield = maxShd,
                        shieldRegen = 10,
                        attack = (baseAtk * atkMod * vetMult).roundToInt(),
                        defense = (baseDef * atkDefMod).roundToInt(),
                        range = if (hull == HullSize.DREADNOUGHT || hull == HullSize.BATTLESHIP) 5 else 4,
                        speed = (if (hull == HullSize.SCOUT || hull == HullSize.DESTROYER) 3 else 2) + atkSpdBonus,
                        special = spec,
                        pointDefense = if (spec == SpecialModule.POINT_DEFENSE) 30 else 0,
                        vetLevel = fs.vetLevel
                    )
                )
            }
        } else {
            atkUnits.add(TacticalUnit("u1", "destroyer", "Vanguard Alpha", attackerId, HullSize.DESTROYER, 1, 2, 100, 100, 35, 35, 10, (38 * atkMod).roundToInt(), 20, 4, 3))
            atkUnits.add(TacticalUnit("u2", "cruiser", "Vanguard Beta", attackerId, HullSize.CRUISER, 1, 4, 160, 160, 50, 50, 12, (48 * atkMod).roundToInt(), 26, 4, 2))
        }

        val defUnits = mutableListOf<TacticalUnit>()
        if (sys?.starbase != null) {
            defUnits.add(
                TacticalUnit(
                    id = "def_sb",
                    designId = "starbase",
                    name = sys.starbase.name,
                    empireId = defenderId,
                    hull = HullSize.BATTLESHIP,
                    x = 8,
                    y = 3,
                    hp = 140 + sys.starbase.level * 50,
                    maxHp = 140 + sys.starbase.level * 50,
                    shield = sys.starbase.shieldStrength,
                    maxShield = sys.starbase.shieldStrength,
                    shieldRegen = 15,
                    attack = sys.starbase.weaponPower,
                    defense = 30 + sys.starbase.level * 8,
                    range = 5,
                    speed = 0,
                    pointDefense = 20,
                    isStarbase = true
                )
            )
        }
        val rawDefShips = defFleet?.ships.orEmpty()
        if (rawDefShips.isNotEmpty()) {
            rawDefShips.take(3).forEachIndexed { idx, fs ->
                val hull = HullSize.entries.firstOrNull { it.name.equals(fs.designId, true) } ?: HullSize.DESTROYER
                val hullDef = GameData.SHIP_HULLS.getValue(hull)
                defUnits.add(
                    TacticalUnit(
                        id = "def_${idx + 1}",
                        designId = fs.designId,
                        name = "${hullDef.name} (${fs.count}x)",
                        empireId = defenderId,
                        hull = hull,
                        x = 7,
                        y = (1 + idx * 2) % 7,
                        hp = hullDef.hp,
                        maxHp = hullDef.hp,
                        shield = 30,
                        maxShield = 30,
                        attack = hullDef.defaultSlots * 6,
                        defense = hullDef.defaultSlots * 4,
                        range = 4,
                        speed = 2
                    )
                )
            }
        } else if (defUnits.isEmpty()) {
            defUnits.add(TacticalUnit("u3", "starbase", "Orbital Battery", defenderId, HullSize.CRUISER, 8, 2, 130, 130, 45, 45, 12, 40, 28, 4, 0, isStarbase = true))
            defUnits.add(TacticalUnit("u4", "destroyer", "System Patrol", defenderId, HullSize.DESTROYER, 7, 5, 110, 110, 30, 30, 8, 32, 22, 4, 2))
        }

        val nebNote = if (isNebula) " Nebula interference (-15% accuracy) detected!" else ""
        return CombatState(
            systemId = systemId,
            attackerEmpireId = attackerId,
            defenderEmpireId = defenderId,
            units = atkUnits + defUnits,
            log = listOf(
                "Tactical combat initiated (${atkFormation.displayName}).$nebNote",
                "Tap cyan cells to MOVE, or tap enemy hulls to FIRE."
            ),
            turn = 1,
            isNebula = isNebula
        )
    }

    fun moveTacticalUnit(combat: CombatState, unitId: String, targetX: Int, targetY: Int): CombatState {
        if (combat.isFinished) return combat
        val unit = combat.units.firstOrNull { it.id == unitId } ?: return combat
        if (unit.hasMoved || unit.empStunned || unit.speed <= 0) return combat
        if (targetX !in 0..9 || targetY !in 0..6) return combat
        if (combat.units.any { it.x == targetX && it.y == targetY }) return combat

        val dist = max(abs(targetX - unit.x), abs(targetY - unit.y))
        if (dist > unit.speed) return combat

        val updated = combat.units.map {
            if (it.id == unitId) it.copy(x = targetX, y = targetY, hasMoved = true) else it
        }
        return combat.copy(
            units = updated,
            log = combat.log + "${unit.name} maneuvered to ($targetX, $targetY)."
        )
    }

    fun activateOverdrive(combat: CombatState, unitId: String): CombatState {
        if (combat.isFinished) return combat
        val unit = combat.units.firstOrNull { it.id == unitId } ?: return combat
        if (unit.overdriveUsed || unit.empStunned) return combat
        val updated = combat.units.map {
            if (it.id == unitId) it.copy(
                overdriveUsed = true,
                speed = it.speed + 2,
                attack = (it.attack * 1.25).roundToInt(),
                shield = min(it.maxShield, it.shield + 15)
            ) else it
        }
        return combat.copy(
            units = updated,
            log = combat.log + "${unit.name} engaged REACTOR OVERDRIVE (+2 SPD, +25% ATK, +15 SHD)!"
        )
    }

    fun resolveTacticalAttack(combat: CombatState, attackerUnitId: String, targetUnitId: String): CombatState {
        val attacker = combat.units.firstOrNull { it.id == attackerUnitId } ?: return combat
        val defender = combat.units.firstOrNull { it.id == targetUnitId } ?: return combat
        if (attacker.empireId == defender.empireId || attacker.hasActed || attacker.empStunned) return combat

        val dist = max(abs(attacker.x - defender.x), abs(attacker.y - defender.y))
        if (dist > attacker.range) {
            return combat.copy(log = combat.log + "${attacker.name}: Target out of range (Dist $dist > Rng ${attacker.range}). Move closer!")
        }

        if (defender.special == SpecialModule.CLOAKING && Random.nextFloat() < 0.25f) {
            val unitsAfterMiss = combat.units.map { if (it.id == attackerUnitId) it.copy(hasActed = true) else it }
            return combat.copy(
                units = unitsAfterMiss,
                log = combat.log + "${defender.name}'s Phase Cloak evaded ${attacker.name}'s volley!",
                lastBeamFromX = attacker.x,
                lastBeamFromY = attacker.y,
                lastBeamToX = defender.x,
                lastBeamToY = defender.y
            )
        }

        val bonusMod = if (attacker.special == SpecialModule.PLANETARY_BOMBS) 1.25 else 1.0
        val nebulaMod = if (combat.isNebula) 0.85 else 1.0
        val pdReduction = if (defender.pointDefense > 0) 0.72 else 1.0
        val rawDmg = max(12, (((attacker.attack * bonusMod * nebulaMod) - defender.defense / 3.0) * pdReduction).roundToInt())
        val absorbed = min(defender.shield, rawDmg)
        val remainingShield = defender.shield - absorbed
        val hullDmg = rawDmg - absorbed
        val remainingHp = max(0, defender.hp - hullDmg)
        val stunApplied = attacker.special == SpecialModule.EMP_PULSE

        val updatedUnits = combat.units.mapNotNull { u ->
            when (u.id) {
                targetUnitId -> if (remainingHp > 0) {
                    u.copy(hp = remainingHp, shield = remainingShield, empStunned = stunApplied || u.empStunned)
                } else null
                attackerUnitId -> u.copy(hasActed = true)
                else -> u
            }
        }

        val pdTag = if (defender.pointDefense > 0) " [PD Flak]" else ""
        val stunTxt = if (stunApplied && remainingHp > 0) " [EMP STUNNED!]" else ""
        val newLog = combat.log + "T${combat.turn}: ${attacker.name} hits ${defender.name} ($absorbed SHD, $hullDmg HP)$pdTag$stunTxt."
        val attackersLeft = updatedUnits.any { it.empireId == combat.attackerEmpireId }
        val defendersLeft = updatedUnits.any { it.empireId == combat.defenderEmpireId }

        val winner = when {
            !defendersLeft -> combat.attackerEmpireId
            !attackersLeft -> combat.defenderEmpireId
            else -> null
        }

        return combat.copy(
            units = updatedUnits,
            log = newLog,
            isFinished = winner != null,
            winner = winner,
            lastBeamFromX = attacker.x,
            lastBeamFromY = attacker.y,
            lastBeamToX = defender.x,
            lastBeamToY = defender.y,
            lastActionType = if (stunApplied) "EMP" else "BEAM"
        )
    }

    fun endTacticalTurn(combat: CombatState): CombatState {
        if (combat.isFinished) return combat
        var units = combat.units.map { u ->
            val regenHp = if (u.special == SpecialModule.REPAIR_BOTS) min(u.maxHp, u.hp + 18) else u.hp
            val regenShd = min(u.maxShield, u.shield + u.shieldRegen)
            u.copy(hp = regenHp, shield = regenShd, hasActed = false, hasMoved = false, empStunned = false)
        }.toMutableList()
        val newLogs = combat.log.toMutableList()

        val enemies = units.filter { it.empireId == combat.defenderEmpireId }
        for (enemy in enemies) {
            val targets = units.filter { it.empireId == combat.attackerEmpireId }
            if (targets.isEmpty()) break
            val target = targets.minByOrNull { max(abs(it.x - enemy.x), abs(it.y - enemy.y)) } ?: break
            var currentEnemy = units.firstOrNull { it.id == enemy.id } ?: continue
            var dist = max(abs(target.x - currentEnemy.x), abs(target.y - currentEnemy.y))

            if (dist > currentEnemy.range && currentEnemy.speed > 0) {
                val dx = (target.x - currentEnemy.x).coerceIn(-currentEnemy.speed, currentEnemy.speed)
                val dy = (target.y - currentEnemy.y).coerceIn(-currentEnemy.speed, currentEnemy.speed)
                val nx = (currentEnemy.x + dx).coerceIn(0, 9)
                val ny = (currentEnemy.y + dy).coerceIn(0, 6)
                if (units.none { it.x == nx && it.y == ny }) {
                    currentEnemy = currentEnemy.copy(x = nx, y = ny)
                    units = units.map { if (it.id == currentEnemy.id) currentEnemy else it }.toMutableList()
                    dist = max(abs(target.x - currentEnemy.x), abs(target.y - currentEnemy.y))
                }
            }

            if (dist <= currentEnemy.range) {
                val pdMult = if (target.pointDefense > 0) 0.72 else 1.0
                val rawDmg = max(10, ((currentEnemy.attack - target.defense / 3) * pdMult).roundToInt())
                val absorbed = min(target.shield, rawDmg)
                val nextShd = target.shield - absorbed
                val hullDmg = rawDmg - absorbed
                val nextHp = max(0, target.hp - hullDmg)
                units = units.mapNotNull { u ->
                    if (u.id == target.id) {
                        if (nextHp > 0) u.copy(hp = nextHp, shield = nextShd) else null
                    } else u
                }.toMutableList()
                newLogs.add("Enemy ${currentEnemy.name} fires on ${target.name} ($absorbed SHD, $hullDmg HP)!")
            }
        }

        val attackersLeft = units.any { it.empireId == combat.attackerEmpireId }
        val defendersLeft = units.any { it.empireId == combat.defenderEmpireId }
        val winner = when {
            !defendersLeft -> combat.attackerEmpireId
            !attackersLeft -> combat.defenderEmpireId
            else -> null
        }

        return combat.copy(
            units = units,
            log = newLogs,
            turn = combat.turn + 1,
            isFinished = winner != null,
            winner = winner,
            lastBeamFromX = null,
            lastBeamFromY = null,
            lastBeamToX = null,
            lastBeamToY = null
        )
    }

    fun applyOrbitalBombardment(invasion: InvasionState): InvasionState {
        if (invasion.isFinished || !invasion.bombardmentAvailable) return invasion
        val shieldBreak = min(invasion.shieldRemaining, Random.nextInt(30, 50))
        val garrisonKills = Random.nextInt(2, 5)
        val nextDef = max(1, invasion.defenderTroops - garrisonKills)
        return invasion.copy(
            shieldRemaining = invasion.shieldRemaining - shieldBreak,
            defenderTroops = nextDef,
            bombardmentAvailable = false,
            log = invasion.log + "Orbital Bombardment reduced shield by $shieldBreak and eliminated $garrisonKills garrison divisions!"
        )
    }

    fun resolveInvasionRound(invasion: InvasionState): InvasionState {
        if (invasion.isFinished) return invasion
        if (invasion.shieldRemaining > 0) {
            val shieldDmg = when (invasion.tactic) {
                InvasionTactic.BLITZ -> Random.nextInt(25, 42)
                InvasionTactic.SIEGE -> Random.nextInt(18, 28)
                InvasionTactic.STANDARD -> Random.nextInt(20, 35)
            }
            val nextShield = max(0, invasion.shieldRemaining - shieldDmg)
            val loss = if (invasion.tactic == InvasionTactic.SIEGE) 1 else Random.nextInt(1, 3)
            val nextAttacker = max(0, invasion.attackerTroops - loss)
            return invasion.copy(
                shieldRemaining = nextShield,
                attackerTroops = nextAttacker,
                log = invasion.log + "[${invasion.tactic.displayName}] hammered planetary shield ($nextShield left); lost $loss squadrons.",
                isFinished = nextAttacker == 0,
                success = false
            )
        }

        val attackLoss = when (invasion.tactic) {
            InvasionTactic.BLITZ -> Random.nextInt(2, 5)
            InvasionTactic.SIEGE -> Random.nextInt(1, 2)
            InvasionTactic.STANDARD -> Random.nextInt(1, 4)
        }
        val defendLoss = when (invasion.tactic) {
            InvasionTactic.BLITZ -> Random.nextInt(3, 7)
            InvasionTactic.SIEGE -> Random.nextInt(2, 4)
            InvasionTactic.STANDARD -> Random.nextInt(2, 6)
        }

        val newAttacker = max(0, invasion.attackerTroops - attackLoss)
        val newDefender = max(0, invasion.defenderTroops - defendLoss)
        val newLog = invasion.log + "[${invasion.tactic.displayName}] Neutralized $defendLoss garrison troops, lost $attackLoss divisions."

        val finished = newDefender == 0 || newAttacker == 0
        return invasion.copy(
            attackerTroops = newAttacker,
            defenderTroops = newDefender,
            log = newLog,
            isFinished = finished,
            success = newDefender == 0
        )
    }
}
