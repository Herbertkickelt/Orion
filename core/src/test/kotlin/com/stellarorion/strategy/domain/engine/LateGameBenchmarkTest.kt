package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.GameSettings
import com.stellarorion.strategy.domain.model.GameState
import com.stellarorion.strategy.domain.model.GameStateStatus
import com.stellarorion.strategy.domain.model.RaceId
import com.stellarorion.strategy.network.NetChecksum
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Roadmap #30: late-game performance benchmark + save round-trip integrity.
 * Large galaxy, 7 AI empires, 200 seeded turns. The campaign runs once
 * (companion lazy) and is shared by both test cases.
 */
class LateGameBenchmarkTest {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private data class CampaignResult(
        val finalState: GameState,
        val checksums: List<String>,
        val elapsedMs: Long
    )

    private fun runLargeCampaign(turns: Int): CampaignResult {
        engineRandom = Random(2026)
        engineIdCounter = 0
        var state = GameEngine.createNewGame(
            RaceId.TERRAN,
            GameSettings(
                aiCount = 7,
                randomEventsEnabled = false,
                enableCrisis = false,
                wormholesEnabled = true,
                guardiansEnabled = true,
                maxTurnsScoreLimit = 200
            )
        )
        val checksums = mutableListOf<String>()
        val started = System.currentTimeMillis()
        repeat(turns) {
            state = state.copy(activeEvent = null, pendingProposal = null, pendingTalent = null)
            state = GameEngine.processNextTurn(state).nextState
            checksums += NetChecksum.of(json.encodeToString(state))
        }
        return CampaignResult(state, checksums, System.currentTimeMillis() - started)
    }

    private val campaign: CampaignResult by lazy { runLargeCampaign(200) }

    @Test
    fun `200 turn late game completes inside the time budget`() {
        // 200 Runden grosse Galaxie: Budget 120s im CI (lokal deutlich schneller).
        assertTrue(
            campaign.elapsedMs < 120_000,
            "Late-game benchmark too slow: ${campaign.elapsedMs}ms for 200 turns"
        )
        println("[BENCH] 200 turns completed in ${campaign.elapsedMs}ms")
    }

    @Test
    fun `turn 200 state survives a serialization round trip`() {
        val serialized = json.encodeToString(campaign.finalState)
        val restored = json.decodeFromString<GameState>(serialized)
        assertEquals(
            NetChecksum.of(json.encodeToString(campaign.finalState)),
            NetChecksum.of(json.encodeToString(restored)),
            "Save round trip changed the late-game state!"
        )
        assertTrue(
            campaign.finalState.status == GameStateStatus.PLAYING ||
                campaign.finalState.status == GameStateStatus.VICTORY
        )
        println("[BENCH] round trip OK, turn-200 checksum: ${campaign.checksums.last()}")
    }
}
