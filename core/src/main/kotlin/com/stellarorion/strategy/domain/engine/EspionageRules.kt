package com.stellarorion.strategy.domain.engine

internal object EspionageRules {
    /** Each trained agent adds ten percentage points to the mission chance, up to 95%. */
    fun missionSuccessChance(spyAgents: Int, espionageBonus: Double): Double =
        (0.55 + spyAgents * 0.10 + espionageBonus).coerceIn(0.3, 0.95)

    /** A failed operation can be exposed by the defender's network; five agents reach the cap. */
    fun counterEspionageChance(defenderAgents: Int): Double =
        (0.10 + defenderAgents * 0.12).coerceAtMost(0.70)
}
