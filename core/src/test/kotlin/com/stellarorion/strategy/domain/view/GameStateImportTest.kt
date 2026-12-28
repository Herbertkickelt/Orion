package com.stellarorion.strategy.domain.view

import com.stellarorion.strategy.domain.engine.EngineRuntime
import com.stellarorion.strategy.domain.engine.GameEngine
import com.stellarorion.strategy.domain.model.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class GameStateImportTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun aDecodedOfferWithoutARecipientIsDroppedInsteadOfReExported() {
        val base = GameEngine.createNewGame(
            RaceId.TERRAN, GameSettings(aiCount = 1, randomEventsEnabled = false), EngineRuntime.seeded(51)
        )
        val human = base.playerEmpireId
        val ai = base.empires.single { !it.isPlayer }.id
        val addressed = base.copy(
            pendingProposal = DiplomaticProposal(ai, TreatyKind.TRADE, base.turn, targetEmpireId = human)
        )
        assertEquals(addressed.pendingProposal, addressed.dropUnaddressedProposal().pendingProposal)

        val decoded = json.decodeFromString<GameState>(json.encodeToString(addressed))
        assertNotNull(decoded.pendingProposal)
        assertNull(decoded.pendingProposal?.targetEmpireId)
        assertNull(decoded.dropUnaddressedProposal().pendingProposal)

        val quiet = base.copy(pendingProposal = null)
        assertEquals(quiet, quiet.dropUnaddressedProposal())
    }
}
