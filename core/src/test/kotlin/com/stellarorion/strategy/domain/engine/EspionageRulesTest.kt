package com.stellarorion.strategy.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class EspionageRulesTest {
    @Test
    fun missionChanceAddsTenPointsPerTrainedAgentUntilTheNinetyFivePercentCap() {
        assertEquals(0.55, EspionageRules.missionSuccessChance(spyAgents = 0, espionageBonus = 0.0), 1e-9)
        assertEquals(0.65, EspionageRules.missionSuccessChance(spyAgents = 1, espionageBonus = 0.0), 1e-9)
        assertEquals(0.85, EspionageRules.missionSuccessChance(spyAgents = 3, espionageBonus = 0.0), 1e-9)
        assertEquals(0.95, EspionageRules.missionSuccessChance(spyAgents = 4, espionageBonus = 0.0), 1e-9)
        assertEquals(0.95, EspionageRules.missionSuccessChance(spyAgents = 5, espionageBonus = 0.0), 1e-9)
        assertEquals(0.65, EspionageRules.missionSuccessChance(spyAgents = 0, espionageBonus = 0.10), 1e-9)
        assertEquals(0.95, EspionageRules.missionSuccessChance(spyAgents = 4, espionageBonus = 0.20), 1e-9)
        assertEquals(0.30, EspionageRules.missionSuccessChance(spyAgents = 0, espionageBonus = -0.50), 1e-9)
    }

    @Test
    fun counterEspionageChanceTracksTheDefenderNetworkAndCapsAtSeventyPercent() {
        assertEquals(0.10, EspionageRules.counterEspionageChance(defenderAgents = 0), 1e-9)
        assertEquals(0.22, EspionageRules.counterEspionageChance(defenderAgents = 1), 1e-9)
        assertEquals(0.70, EspionageRules.counterEspionageChance(defenderAgents = 5), 1e-9)
        assertEquals(0.70, EspionageRules.counterEspionageChance(defenderAgents = 9), 1e-9)
    }
}
