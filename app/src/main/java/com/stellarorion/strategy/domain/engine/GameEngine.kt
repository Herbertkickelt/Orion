package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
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
        "Diphda", "Hamal", "Rastaban", "Eltanin", "Sadr", "Alpheratz"
    )

    fun createNewGame(raceId: RaceId, settings: GameSettings): GameState {
        val playerRace = GameData.RACES.getValue(raceId)
        val aiRaces = GameData.RACES.keys.filter { it != raceId }
        val aiEmpires = (0 until min(settings.aiCount, aiRaces.size)).map { idx ->
            val rId = aiRaces[idx]
            val trait = GameData.RACES.getValue(rId)
            Empire(
                id = "emp_ai${idx + 1}",
                name = trait.name,
                race = rId,
                leader = trait.leader,
                colorHex = trait.colorHex,
                isPlayer = false,
                bc = if (settings.difficulty == Difficulty.HARD) 1200 else 900,
                relations = mapOf("emp_player" to (50 - idx * 20)),
                status = mapOf("emp_player" to DiplomaticStatus.PEACE)
            )
        }

        val playerEmpire = Empire(
            id = "emp_player",
            name = playerRace.name,
            race = raceId,
            leader = playerRace.leader,
            colorHex = playerRace.colorHex,
            isPlayer = true,
            bc = when (settings.difficulty) {
                Difficulty.EASY -> 1400
                Difficulty.HARD -> 700
                Difficulty.NORMAL -> 1000
            },
            currentTechId = "comp_1",
            relations = aiEmpires.mapIndexed { idx, ai -> ai.id to (50 - idx * 15) }.toMap(),
            status = aiEmpires.associate { it.id to DiplomaticStatus.PEACE }
        )

        val systemCount = when (settings.galaxySize) {
            GalaxySize.SMALL -> 12
            GalaxySize.MEDIUM -> 22
            GalaxySize.MASSIVE -> 32
        }

        val placedCoords = mutableListOf<Pair<Float, Float>>()
        for (i in 0 until systemCount) {
            var bestX = 0.5f
            var bestY = 0.5f
            for (attempt in 0 until 60) {
                val cx = 0.08f + Random.nextFloat() * 0.84f
                val cy = 0.08f + Random.nextFloat() * 0.84f
                if (placedCoords.all { (px, py) -> hypot(cx - px, cy - py) >= 0.11f }) {
                    bestX = cx
                    bestY = cy
                    break
                }
                if (attempt == 59) {
                    bestX = cx
                    bestY = cy
                }
            }
            placedCoords.add(bestX to bestY)
        }

        val systems = (0 until systemCount).map { i ->
            val sysName = systemNames.getOrNull(i) ?: "Sector ${i + 1}"
            val ownerId = when {
                i == 0 -> playerEmpire.id
                i in 1..aiEmpires.size -> aiEmpires[i - 1].id
                else -> null
            }
            val ownerRace = when (ownerId) {
                playerEmpire.id -> playerEmpire.race
                null -> null
                else -> aiEmpires.firstOrNull { it.id == ownerId }?.race
            }
            val pops = if (ownerId != null && ownerRace != null) {
                listOf(
                    PopUnit("pop_${i}_1", ownerRace, PopJob.WORKER, 85),
                    PopUnit("pop_${i}_2", ownerRace, PopJob.SCIENTIST, 90)
                )
            } else emptyList()

            val planetTypes = PlanetType.entries
            val pType = if (i == 0) PlanetType.TERRAN else planetTypes[(i * 3) % planetTypes.size]

            StarSystem(
                id = "sys_$i",
                name = sysName,
                x = placedCoords[i].first,
                y = placedCoords[i].second,
                isOrion = sysName == "Orion",
                nebula = i % 4 == 0,
                culturalInfluence = if (i == 0) mapOf(playerEmpire.id to 100) else emptyMap(),
                planets = listOf(
                    Planet(
                        id = "planet_${i}_1",
                        systemId = "sys_$i",
                        name = "$sysName Prime",
                        type = pType,
                        maxPopulation = 14,
                        mineralRichness = if (i == 0 || sysName == "Orion") MineralRichness.RICH else MineralRichness.MODERATE,
                        pops = pops,
                        owner = ownerId,
                        cultureScore = if (i == 0) 50 else 10,
                        buildings = if (i == 0) listOf(BuildingType.FACTORY, BuildingType.CULTURAL_CENTER) else emptyList()
                    )
                )
            )
        }

        val initialFleets = listOf(
            Fleet(
                id = "fleet_player_1",
                empireId = playerEmpire.id,
                x = systems[0].x,
                y = systems[0].y,
                originSystemId = systems[0].id,
                targetSystemId = null,
                progress = 100,
                totalTurns = 1,
                currentTurn = 1,
                ships = listOf(FleetShip("destroyer", 4))
            )
        )

        return GameState(
            status = GameStateStatus.PLAYING,
            turn = 1,
            playerEmpireId = playerEmpire.id,
            empires = listOf(playerEmpire) + aiEmpires,
            systems = systems,
            fleets = initialFleets,
            settings = settings
        )
    }

    fun processNextTurn(state: GameState): TurnResult {
        val logs = mutableListOf<String>()
        val nextTurn = state.turn + 1

        val empires = state.empires.toMutableList()
        var systems = state.systems.toMutableList()
        var fleets = state.fleets.toMutableList()

        // 1. Player empire research + trade income
        empires.replaceAll { emp ->
            if (!emp.isPlayer) return@replaceAll emp

            val tradeIncome = emp.tradeRoutes.sumOf { it.value }
            val researchBuildings = systems.sumOf { sys ->
                sys.planets.filter { it.owner == emp.id }.sumOf { p ->
                    p.buildings.sumOf { b -> GameData.BUILDINGS[b]?.outputBonus?.research ?: 0 } +
                        (p.pops.count { it.job == PopJob.SCIENTIST } * 10) +
                        (p.researchAlloc / 2)
                }
            }
            val rpGain = max(30, researchBuildings + emp.researchedTechs.size * 5)

            var updatedTechId = emp.currentTechId
            val updatedResearched = emp.researchedTechs.toMutableList()
            val updatedProgress = emp.techProgress.toMutableMap()

            if (updatedTechId != null) {
                val tech = GameData.TECHNOLOGIES.firstOrNull { it.id == updatedTechId }
                if (tech != null) {
                    val newProg = (updatedProgress[tech.id] ?: 0) + rpGain
                    updatedProgress[tech.id] = newProg
                    if (newProg >= tech.cost) {
                        updatedResearched.add(tech.id)
                        updatedTechId = null
                        logs.add("Turn $nextTurn: Breakthrough! Researched ${tech.name}.")
                    }
                }
            }

            emp.copy(
                bc = emp.bc + tradeIncome,
                currentTechId = updatedTechId,
                researchedTechs = updatedResearched,
                techProgress = updatedProgress
            )
        }

        // 2. Player colonies production, growth, and ship spawning
        var playerTreasuryDelta = 0
        systems = systems.map { sys ->
            val updatedPlanets = sys.planets.map { planet ->
                if (planet.owner != state.playerEmpireId) return@map planet

                val popCount = planet.pops.size
                val tradeBonus = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.trade ?: 0 }
                playerTreasuryDelta += (popCount * 5) + tradeBonus

                val newPops = if (popCount < planet.maxPopulation && Random.nextFloat() < (0.15f + planet.foodAlloc / 200f)) {
                    val playerRace = empires.first { it.isPlayer }.race
                    planet.pops + PopUnit(
                        id = "pop_${UUID.randomUUID().toString().take(6)}",
                        species = playerRace,
                        job = PopJob.entries[popCount % PopJob.entries.size],
                        happiness = 85
                    )
                } else planet.pops

                val build = planet.currentBuild
                if (build != null) {
                    val prodBonus = planet.buildings.sumOf { GameData.BUILDINGS[it]?.outputBonus?.production ?: 0 }
                    val prodGain = max(5, (popCount * 6) + prodBonus + (planet.prodAlloc / 4))
                    val newProgress = build.progress + prodGain
                    if (newProgress >= build.cost) {
                        when (build.type) {
                            BuildItemType.BUILDING -> {
                                val bType = BuildingType.valueOf(build.itemId)
                                logs.add("Turn $nextTurn: Completed ${GameData.BUILDINGS[bType]?.name ?: bType.name} on ${planet.name}.")
                                planet.copy(
                                    pops = newPops,
                                    buildings = (planet.buildings + bType).distinct(),
                                    currentBuild = null
                                )
                            }
                            BuildItemType.SHIP -> {
                                fleets = addShipToSystemFleet(fleets, state.playerEmpireId, sys, build.itemId)
                                logs.add("Turn $nextTurn: Commissioned new ${build.itemId} vessel at ${planet.name}.")
                                planet.copy(pops = newPops, currentBuild = null)
                            }
                            else -> planet.copy(pops = newPops, currentBuild = null)
                        }
                    } else {
                        planet.copy(pops = newPops, currentBuild = build.copy(progress = newProgress))
                    }
                } else {
                    planet.copy(pops = newPops)
                }
            }
            sys.copy(planets = updatedPlanets)
        }.toMutableList()

        // Apply player colony BC revenue
        empires.replaceAll { emp ->
            if (emp.isPlayer) emp.copy(bc = emp.bc + playerTreasuryDelta) else emp
        }

        // 3. Player fleet movements
        var combatTriggeredSystem: StarSystem? = null
        var combatEnemyId: String? = null

        fleets = fleets.map { fleet ->
            if (fleet.empireId == state.playerEmpireId && fleet.targetSystemId != null) {
                val nextCur = fleet.currentTurn + 1
                val prog = min(100, (nextCur * 100) / max(1, fleet.totalTurns))
                val targetSys = systems.firstOrNull { it.id == fleet.targetSystemId }
                if (nextCur >= fleet.totalTurns && targetSys != null) {
                    val hostilePlanet = targetSys.planets.firstOrNull { it.owner != null && it.owner != state.playerEmpireId }
                    if (hostilePlanet?.owner != null) {
                        combatTriggeredSystem = targetSys
                        combatEnemyId = hostilePlanet.owner
                    }
                    logs.add("Turn $nextTurn: Fleet arrived at ${targetSys.name}.")
                    fleet.copy(
                        x = targetSys.x,
                        y = targetSys.y,
                        originSystemId = targetSys.id,
                        targetSystemId = null,
                        progress = 100,
                        currentTurn = 0
                    )
                } else if (targetSys != null) {
                    val remaining = max(1, fleet.totalTurns - fleet.currentTurn)
                    val stepFraction = 1f / remaining.toFloat()
                    fleet.copy(
                        x = fleet.x + (targetSys.x - fleet.x) * stepFraction,
                        y = fleet.y + (targetSys.y - fleet.y) * stepFraction,
                        currentTurn = nextCur,
                        progress = prog
                    )
                } else fleet
            } else fleet
        }.toMutableList()

        // 4. AI Empires turn
        val aiOutcome = runAITurn(empires, systems, fleets, state.playerEmpireId, nextTurn, logs)
        empires.clear()
        empires.addAll(aiOutcome.empires)
        systems = aiOutcome.systems.toMutableList()
        fleets = aiOutcome.fleets.toMutableList()

        // 5. Random events
        var triggeredEvent: RandomEvent? = null
        if (state.settings.randomEventsEnabled && Random.nextFloat() < 0.18f) {
            val ev = GameData.RANDOM_EVENTS.random()
            triggeredEvent = ev
            logs.add("Turn $nextTurn [EVENT]: ${ev.title} - ${ev.description}")
            empires.replaceAll { emp ->
                if (!emp.isPlayer) return@replaceAll emp
                when (ev.effectType) {
                    RandomEventEffect.BONUS_BC, RandomEventEffect.COMET_DISCOVERY -> emp.copy(bc = emp.bc + ev.effectValue)
                    RandomEventEffect.PIRATE_ATTACK -> emp.copy(bc = max(0, emp.bc - ev.effectValue))
                    RandomEventEffect.TECH_BOOST -> {
                        val tid = emp.currentTechId
                        if (tid != null) {
                            val newMap = emp.techProgress.toMutableMap()
                            newMap[tid] = (newMap[tid] ?: 0) + ev.effectValue
                            emp.copy(techProgress = newMap)
                        } else emp
                    }
                }
            }
        }

        // 6. Victory / Defeat Check
        val playerPlanets = systems.sumOf { sys -> sys.planets.count { it.owner == state.playerEmpireId } }
        val totalPlanets = systems.sumOf { it.planets.size }
        val newStatus = when {
            playerPlanets == 0 -> GameStateStatus.DEFEAT
            totalPlanets > 0 && playerPlanets >= ceil(totalPlanets * 0.7) -> GameStateStatus.VICTORY
            else -> state.status
        }

        val activeCombat = if (combatTriggeredSystem != null && combatEnemyId != null) {
            createCombatState(combatTriggeredSystem!!.id, state.playerEmpireId, combatEnemyId!!)
        } else null

        logs.add("Turn $nextTurn: Economic cycle complete (+$playerTreasuryDelta BC).")

        val nextState = state.copy(
            turn = nextTurn,
            empires = empires,
            systems = systems,
            fleets = fleets,
            status = newStatus,
            victoryType = if (newStatus == GameStateStatus.VICTORY) "conquest" else state.victoryType,
            activeEvent = triggeredEvent,
            activeCombat = activeCombat
        )
        return TurnResult(nextState, logs)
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
        playerId: String,
        turnNum: Int,
        logs: MutableList<String>
    ): AIOutcome {
        val empires = inputEmpires.toMutableList()
        var systems = inputSystems.toMutableList()
        var fleets = inputFleets.toMutableList()

        for (i in empires.indices) {
            val emp = empires[i]
            if (emp.isPlayer) continue

            // Research
            var currentTechId = emp.currentTechId
            val researched = emp.researchedTechs.toMutableList()
            val progress = emp.techProgress.toMutableMap()
            if (currentTechId == null) {
                val available = GameData.TECHNOLOGIES.filter { t ->
                    !researched.contains(t.id) && t.prereqs.all { researched.contains(it) }
                }
                if (available.isNotEmpty()) currentTechId = available.random().id
            } else {
                val tech = GameData.TECHNOLOGIES.firstOrNull { it.id == currentTechId }
                if (tech != null) {
                    val cur = (progress[tech.id] ?: 0) + 25 + Random.nextInt(15)
                    progress[tech.id] = cur
                    if (cur >= tech.cost) {
                        researched.add(tech.id)
                        currentTechId = null
                    }
                }
            }

            var bcDelta = 0
            systems = systems.map { sys ->
                val newPlanets = sys.planets.map { planet ->
                    if (planet.owner != emp.id) return@map planet

                    val newPops = if (planet.pops.size < planet.maxPopulation && Random.nextFloat() < 0.35f) {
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
                        } else {
                            planet.copy(
                                pops = newPops,
                                currentBuild = BuildQueueItem(BuildItemType.SHIP, "destroyer", 0, GameData.SHIP_HULLS.getValue(HullSize.DESTROYER).cost)
                            )
                        }
                    } else {
                        val nextProg = curBuild.progress + max(4, newPops.size * 4)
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

            // AI Fleet exploration & colonization
            fleets = fleets.map { fleet ->
                if (fleet.empireId != emp.id) return@map fleet
                if (fleet.targetSystemId == null) {
                    val unclaimedSys = systems.firstOrNull { s -> s.id != fleet.originSystemId && s.planets.any { it.owner == null } }
                    val atWar = emp.status[playerId] == DiplomaticStatus.WAR
                    val warTarget = if (atWar) {
                        systems.firstOrNull { s -> s.id != fleet.originSystemId && s.planets.any { it.owner == playerId } }
                    } else null
                    val nextDest = unclaimedSys ?: warTarget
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
                            if (uncol != null) {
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
                            fleet.copy(x = targetSys.x, y = targetSys.y, originSystemId = targetSys.id, targetSystemId = null, progress = 100, currentTurn = 0)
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
                techProgress = progress
            )
        }

        return AIOutcome(empires, systems, fleets)
    }

    fun createCombatState(systemId: String, attackerId: String, defenderId: String): CombatState {
        return CombatState(
            systemId = systemId,
            attackerEmpireId = attackerId,
            defenderEmpireId = defenderId,
            units = listOf(
                TacticalUnit("u1", "destroyer", "Vanguard Alpha", attackerId, 2, 3, 100, 100, 35, 20, 3, false),
                TacticalUnit("u2", "cruiser", "Vanguard Beta", attackerId, 2, 5, 150, 150, 45, 25, 4, false),
                TacticalUnit("u3", "starbase", "Orbital Battery 1", defenderId, 8, 3, 120, 120, 40, 30, 4, false),
                TacticalUnit("u4", "destroyer", "System Patrol 2", defenderId, 8, 5, 110, 110, 32, 22, 3, false)
            ),
            log = listOf(
                "Tactical combat initiated on orbital hex grid.",
                "Select an attacking vessel and tap an enemy target to fire."
            ),
            turn = 1
        )
    }

    fun resolveTacticalAttack(combat: CombatState, attackerUnitId: String, targetUnitId: String): CombatState {
        val attacker = combat.units.firstOrNull { it.id == attackerUnitId } ?: return combat
        val defender = combat.units.firstOrNull { it.id == targetUnitId } ?: return combat
        if (attacker.empireId == defender.empireId || attacker.hasActed) return combat

        val damage = max(12, attacker.attack - defender.defense / 2)
        val remainingHp = max(0, defender.hp - damage)
        val updatedUnits = combat.units.mapNotNull { u ->
            when (u.id) {
                targetUnitId -> if (remainingHp > 0) u.copy(hp = remainingHp) else null
                attackerUnitId -> u.copy(hasActed = true)
                else -> u
            }
        }

        val newLog = combat.log + "Turn ${combat.turn}: ${attacker.name} strikes ${defender.name} for $damage DMG ($remainingHp/${defender.maxHp} HP left)."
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
            winner = winner
        )
    }

    fun endTacticalTurn(combat: CombatState): CombatState {
        if (combat.isFinished) return combat
        var units = combat.units.map { it.copy(hasActed = false) }.toMutableList()
        val newLogs = combat.log.toMutableList()

        // Enemy counter-fire
        val enemies = units.filter { it.empireId == combat.defenderEmpireId }
        val targets = units.filter { it.empireId == combat.attackerEmpireId }
        if (enemies.isNotEmpty() && targets.isNotEmpty()) {
            val eUnit = enemies.first()
            val tUnit = targets.first()
            val dmg = max(10, eUnit.attack - tUnit.defense / 2)
            val newHp = max(0, tUnit.hp - dmg)
            units = units.mapNotNull { u ->
                if (u.id == tUnit.id) {
                    if (newHp > 0) u.copy(hp = newHp) else null
                } else u
            }.toMutableList()
            newLogs.add("Enemy ${eUnit.name} returns fire on ${tUnit.name} for $dmg DMG!")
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
            winner = winner
        )
    }

    fun resolveInvasionRound(invasion: InvasionState): InvasionState {
        if (invasion.isFinished) return invasion
        val attackLoss = Random.nextInt(1, 4)
        val defendLoss = Random.nextInt(2, 6)

        val newAttacker = max(0, invasion.attackerTroops - attackLoss)
        val newDefender = max(0, invasion.defenderTroops - defendLoss)
        val newLog = invasion.log + "Assault wave: Neutralized $defendLoss garrison troops, lost $attackLoss divisions."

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
