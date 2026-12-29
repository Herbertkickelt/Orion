package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Real starmap flavor: catalog stars carry their astronomical spectral class,
 * and the NEIGHBORHOOD galaxy shape projects real solar-neighborhood positions.
 */
class RealStarmapTest {

    private fun newGame(shape: GalaxyShape = GalaxyShape.SPIRAL): GameState {
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(
            RaceId.TERRAN,
            GameSettings(
                galaxyShape = shape,
                galaxySize = GalaxySize.MEDIUM,
                aiCount = 3,
                randomEventsEnabled = false,
                enableCrisis = false
            )
        )
        engineRandom = Random
        return state
    }

    @Test
    fun `catalog stars keep their real spectral classes`() {
        val byName = newGame().systems.associate { it.name to it.spectralClass }
        assertEquals(StarSpectralClass.YELLOW_G, byName["Sol"], "Sol is a G2V star")
        assertEquals(StarSpectralClass.YELLOW_G, byName["Capella"], "Capella is a G8 giant")
        assertEquals(StarSpectralClass.WHITE_A, byName["Vega"], "Vega is an A0V star")
        assertEquals(StarSpectralClass.WHITE_A, byName["Altair"], "Altair is an A7V star")
        assertEquals(StarSpectralClass.BLUE_O, byName["Spica"], "Spica is a B1 giant")
        assertEquals(StarSpectralClass.BLUE_O, byName["Orion"], "The Trapezium is O-type")
        assertEquals(StarSpectralClass.RED_M, byName["Betelgeuse"], "Betelgeuse is an M supergiant")
        assertEquals(StarSpectralClass.RED_M, byName["Antares"], "Antares is an M supergiant")
        assertEquals(StarSpectralClass.ORANGE_K, byName["Arcturus"], "Arcturus is a K giant")
        assertEquals(StarSpectralClass.ORANGE_K, byName["Aldebaran"], "Aldebaran is a K giant")
    }

    @Test
    fun `wormhole endpoints render as pulsar markers`() {
        val byName = newGame().systems.associate { it.name to it.spectralClass }
        assertEquals(StarSpectralClass.PULSAR, byName["Sirius"], "wormhole pair A (idx 3)")
        assertEquals(StarSpectralClass.PULSAR, byName["Bellatrix"], "wormhole pair B (idx 21)")
    }

    @Test
    fun `neighborhood layout places Sol near the center`() {
        val state = newGame(GalaxyShape.NEIGHBORHOOD)
        val sol = state.systems.first { it.name == "Sol" }
        assertTrue(hypot(sol.x - 0.5f, sol.y - 0.5f) < 0.08f, "Sol drifted: ${sol.x}/${sol.y}")
    }

    @Test
    fun `neighborhood layout stays in bounds and separated`() {
        val state = newGame(GalaxyShape.NEIGHBORHOOD)
        assertEquals(24, state.systems.size)
        state.systems.forEach { s ->
            assertTrue(s.x in 0.08f..0.92f, "${s.name} x=${s.x} out of bounds")
            assertTrue(s.y in 0.08f..0.92f, "${s.name} y=${s.y} out of bounds")
        }
        val minDist = state.systems.flatMapIndexed { i, a ->
            state.systems.drop(i + 1).map { b -> hypot(a.x - b.x, a.y - b.y) }
        }.min()
        assertTrue(minDist >= 0.06f, "systems overlap, min separation=$minDist")
    }

    @Test
    fun `neighborhood layout is deterministic`() {
        val a = newGame(GalaxyShape.NEIGHBORHOOD)
        val b = newGame(GalaxyShape.NEIGHBORHOOD)
        assertEquals(
            a.systems.map { it.name to (it.x to it.y) },
            b.systems.map { it.name to (it.x to it.y) }
        )
    }

    @Test
    fun `arriving fleet is flagged for the warp flash`() {
        engineRandom = Random(4242)
        engineIdCounter = 0
        var state = GameEngine.createNewGame(
            RaceId.TERRAN,
            GameSettings(
                galaxySize = GalaxySize.SMALL,
                aiCount = 3,
                randomEventsEnabled = false,
                enableCrisis = false,
                guardiansEnabled = false
            )
        )
        engineRandom = Random
        val fleet = state.fleets.first { it.empireId == state.playerEmpireId }
        val target = state.systems.first { sys ->
            sys.id != fleet.originSystemId && sys.planets.all { it.owner == null }
        }
        state = state.copy(
            fleets = state.fleets.map {
                if (it.id == fleet.id) it.copy(targetSystemId = target.id, totalTurns = 1, currentTurn = 0, progress = 0) else it
            }
        )
        val after = GameEngine.processNextTurn(state).nextState
        val moved = after.fleets.first { it.id == fleet.id }
        assertEquals(target.id, moved.originSystemId, "fleet should be docked at the target")
        assertEquals(after.turn, moved.arrivalTurn, "arrival must be flagged for the warp flash")
        assertEquals(null, moved.targetSystemId)
    }
}
