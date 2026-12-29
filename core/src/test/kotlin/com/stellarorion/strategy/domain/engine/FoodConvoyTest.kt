package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.domain.model.*
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Roadmap 3.7: surplus farms automatically feed deficit colonies (growth boost).
 */
class FoodConvoyTest {

    private fun planet(owner: String? = "emp_p", foodAlloc: Int = 30) = Planet(
        id = "p_${foodAlloc}_${owner}", systemId = "sys_1", name = "Colony",
        type = PlanetType.TERRAN, maxPopulation = 8,
        mineralRichness = MineralRichness.MODERATE, pops = emptyList(),
        foodAlloc = foodAlloc, owner = owner
    )

    private fun systems(vararg planets: Planet) = listOf(
        StarSystem(id = "sys_1", name = "Sys", x = 0.5f, y = 0.5f, planets = planets.toList())
    )

    @Test
    fun `deficit colony grows faster when a surplus farm exists`() {
        val deficit = planet(foodAlloc = 10)
        val farm = planet(owner = "emp_p", foodAlloc = 70)
        assertEquals(0.06f, GameEngine.foodConvoyBonus(deficit, systems(deficit, farm), "emp_p"))
    }

    @Test
    fun `no surplus farm means no convoy`() {
        val deficit = planet(foodAlloc = 10)
        assertEquals(0f, GameEngine.foodConvoyBonus(deficit, systems(deficit), "emp_p"))
    }

    @Test
    fun `comfortable colonies and foreign farms do not trigger convoys`() {
        val comfy = planet(foodAlloc = 40)
        assertEquals(0f, GameEngine.foodConvoyBonus(comfy, systems(comfy, planet(foodAlloc = 70)), "emp_p"))
        val deficit = planet(foodAlloc = 10)
        val foreignFarm = planet(owner = "emp_r", foodAlloc = 70)
        assertEquals(0f, GameEngine.foodConvoyBonus(deficit, systems(deficit, foreignFarm), "emp_p"))
    }
}
