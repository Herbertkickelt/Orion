package com.stellarorion.strategy.domain.engine

import com.stellarorion.strategy.data.GameData
import com.stellarorion.strategy.domain.model.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Roadmap 5.2: racial ship hulls — one signature hull per non-custom race (requiredRace-gated)
 * with built-in combat bonuses, analogous to the 5.6 racial buildings pattern.
 */
class RacialHullContentTest {

    private val standardHulls = listOf(
        HullSize.SCOUT, HullSize.DESTROYER, HullSize.CRUISER, HullSize.BATTLESHIP,
        HullSize.DREADNOUGHT, HullSize.COLONY_SHIP, HullSize.TRANSPORT_SHIP, HullSize.SCIENCE_VESSEL
    )

    /** Racial hull -> the base class its stats are derived from (premium-priced copy). */
    private val racialBaseClasses: Map<HullSize, HullSize> = mapOf(
        HullSize.TERRAN_FLAGCRUISER to HullSize.CRUISER,
        HullSize.MECHANOID_BULWARK to HullSize.BATTLESHIP,
        HullSize.PSILON_LANCE to HullSize.CRUISER,
        HullSize.KLACKON_HIVE_BASTION to HullSize.BATTLESHIP,
        HullSize.SILICOID_CRYSTAL_HULK to HullSize.CRUISER,
        HullSize.DRACONIS_PYRE_DREAD to HullSize.DREADNOUGHT,
        HullSize.ZEEDIAN_MINDSPIKE to HullSize.DESTROYER,
        HullSize.SYNDICATE_CUTTER to HullSize.DESTROYER,
        HullSize.SYLVARI_CANOPY to HullSize.CRUISER,
        HullSize.AETHERION_ABYSSAL to HullSize.CRUISER,
        HullSize.VESPERA_NIGHTWING to HullSize.DESTROYER,
        HullSize.SOLARIX_CLIPPER to HullSize.SCOUT,
        HullSize.MYKORRHIZA_MYCELIUM to HullSize.CRUISER,
        HullSize.KAELOR_PACKHUNTER to HullSize.DESTROYER,
        HullSize.IGNIS_MAGMA_FORGE to HullSize.BATTLESHIP,
        HullSize.CHRONOS_ORRERY to HullSize.CRUISER,
        HullSize.AEGIS_BULWARK_CARRIER to HullSize.BATTLESHIP,
        HullSize.FERRUM_NANITE_CLOUD to HullSize.DESTROYER,
        HullSize.VALHALLA_WARSHRINE to HullSize.BATTLESHIP,
        HullSize.ARCHIVIST_VAULTSHIP to HullSize.CRUISER,
        HullSize.HELIOS_PHOTON_BARQUE to HullSize.CRUISER,
        HullSize.NEXIS_NEURAL_BLADE to HullSize.CRUISER,
        HullSize.VALKYRIA_BANNER_SHIP to HullSize.BATTLESHIP,
        HullSize.SYNAPSE_NODE_SHIP to HullSize.CRUISER,
        HullSize.TACHYON_SKIFF to HullSize.DESTROYER,
        HullSize.XENOGRAFT_CHIRURG to HullSize.CRUISER,
        HullSize.AURELIA_GILDED_FLAGSHIP to HullSize.BATTLESHIP,
        HullSize.OBSIDIAN_ZENITH to HullSize.CRUISER
    )

    private fun newGame(race: RaceId): GameState {
        engineRandom = Random(4242)
        engineIdCounter = 0
        val state = GameEngine.createNewGame(
            race,
            GameSettings(aiCount = 3, randomEventsEnabled = false, enableCrisis = false)
        )
        engineRandom = Random
        return state
    }

    private fun empire(id: String, race: RaceId, category: RaceCategory): Empire = Empire(
        id = id, name = id, race = race, category = category, leader = "L", colorHex = 0L,
        isPlayer = false, bc = 100
    )

    @Test
    fun `every non-custom race owns exactly one racial hull`() {
        val nonCustomRaces = RaceId.entries.filter { it != RaceId.CUSTOM }
        for (race in nonCustomRaces) {
            assertEquals(
                1,
                GameData.SHIP_HULLS.values.count { it.requiredRace == race },
                "expected exactly one racial hull for $race"
            )
        }
        val locked = GameData.SHIP_HULLS.values.mapNotNull { it.requiredRace }
        assertEquals(28, locked.size, "28 racial hulls total (one per non-custom race)")
        assertEquals(locked.distinct().size, locked.size, "racial hulls must not share a race")
        assertTrue(locked.none { it == RaceId.CUSTOM }, "racial locks never point at CUSTOM")
    }

    @Test
    fun `standard hulls have no racial gate`() {
        for (size in standardHulls) {
            val hull = GameData.SHIP_HULLS.getValue(size)
            assertNull(hull.requiredRace, "${size} must stay universal")
        }
    }

    @Test
    fun `racial hulls only designable by their race`() {
        val terran = empire("ter", RaceId.TERRAN, RaceCategory.BIOLOGICAL)
        val klackon = empire("kla", RaceId.KLACKON, RaceCategory.BIOLOGICAL)
        val terranHull = GameData.SHIP_HULLS.getValue(HullSize.TERRAN_FLAGCRUISER)
        val cruiser = GameData.SHIP_HULLS.getValue(HullSize.CRUISER)

        // Own race: allowed. Foreign race: forbidden. Generic: always allowed.
        assertTrue(GameData.canEmpireDesign(terran, terranHull))
        assertFalse(GameData.canEmpireDesign(klackon, terranHull))
        assertTrue(GameData.canEmpireDesign(terran, cruiser))
        assertTrue(GameData.canEmpireDesign(klackon, cruiser))
        // No generic hull is accidentally race-locked.
        for (hull in GameData.SHIP_HULLS.values) {
            if (hull.requiredRace == null) {
                assertTrue(GameData.canEmpireDesign(terran, hull), "${hull.id} must stay universal")
            }
        }
    }

    @Test
    fun `every HullSize entry has a catalog definition`() {
        assertEquals(HullSize.entries.size, GameData.SHIP_HULLS.size, "no getValue crash possible")
        for (size in HullSize.entries) {
            assertEquals(size, GameData.SHIP_HULLS.getValue(size).id)
        }
    }

    @Test
    fun `racial hulls cost a premium over their base class`() {
        for ((racial, base) in racialBaseClasses) {
            val r = GameData.SHIP_HULLS.getValue(racial)
            val b = GameData.SHIP_HULLS.getValue(base)
            assertTrue(r.cost > b.cost, "$racial must cost more than $base")
            assertTrue(r.alloyCost > b.alloyCost, "$racial must spend more alloys than $base")
            // Otherwise the stats are a copy of the base class.
            assertEquals(b.upkeepBc, r.upkeepBc, "$racial upkeep must match $base")
            assertEquals(b.space, r.space, "$racial space must match $base")
            assertEquals(b.hp, r.hp, "$racial base hp must match $base (bonus lives in bonusHp)")
            assertEquals(b.defaultSlots, r.defaultSlots, "$racial slots must match $base")
        }
    }

    @Test
    fun `racial hulls keep dreadnought tech gate`() {
        for ((racial, _) in racialBaseClasses) {
            val hull = GameData.SHIP_HULLS.getValue(racial)
            if (racial == HullSize.DRACONIS_PYRE_DREAD) {
                assertEquals("const_3", hull.requiredTechId, "the racial dreadnought keeps the base tech gate")
            } else {
                assertNull(hull.requiredTechId, "$racial must not carry a tech gate")
            }
        }
    }

    @Test
    fun `racial hulls carry at least one bonus and localized texts`() {
        for ((racial, _) in racialBaseClasses) {
            val hull = GameData.SHIP_HULLS.getValue(racial)
            assertTrue(
                hull.bonusAttack + hull.bonusDefense + hull.bonusHp + hull.bonusSpeed > 0,
                "$racial needs at least one positive combat bonus"
            )
            assertTrue(!hull.bonusDesc.isNullOrBlank(), "$racial needs an EN bonus text")
            assertTrue(!hull.bonusDescDe.isNullOrBlank(), "$racial needs a DE bonus text")
            assertTrue(!hull.nameDe.isNullOrBlank(), "$racial needs a DE hull name")
        }
    }

    @Test
    fun `designer hull list contains own racial hull`() {
        val state = newGame(RaceId.TERRAN)
        val player = state.empires.first { it.isPlayer }
        val designable = HullSize.entries.filter { GameData.canEmpireDesign(player, GameData.SHIP_HULLS.getValue(it)) }

        // The player's own racial hull is offered; foreign racial hulls are not.
        assertTrue(HullSize.TERRAN_FLAGCRUISER in designable)
        assertFalse(HullSize.MECHANOID_BULWARK in designable)
        assertFalse(HullSize.KLACKON_HIVE_BASTION in designable)
        // Standard hulls are always offered.
        assertTrue(standardHulls.all { it in designable })
        // Exactly the 8 standards plus the one own racial hull.
        assertEquals(standardHulls.size + 1, designable.size)

        // A custom-race empire designs no racial hull at all.
        val custom = empire("cus", RaceId.CUSTOM, RaceCategory.BIOLOGICAL)
        val designableCustom = HullSize.entries.filter { GameData.canEmpireDesign(custom, GameData.SHIP_HULLS.getValue(it)) }
        assertEquals(standardHulls, designableCustom)
    }

    @Test
    fun `hullClassOf maps every racial hull to its base class`() {
        for ((racial, base) in racialBaseClasses) {
            assertEquals(base, GameData.hullClassOf(racial), "$racial must map to its base class $base")
        }
        assertEquals(28, racialBaseClasses.size, "all 28 racial hulls are covered")
        // Standard hulls are their own class (identity fallback).
        for (size in standardHulls) {
            assertEquals(size, GameData.hullClassOf(size), "$size must map to itself")
        }
    }

    @Test
    fun `combat fallback applies racial hull bonuses`() {
        // Neutral combat modifiers so expected values are exactly the hull formulas.
        val base = newGame(RaceId.TERRAN).let { s ->
            s.copy(empires = s.empires.map { if (it.id == s.playerEmpireId) it.copy(bonuses = RaceBonuses()) else it })
        }
        val home = base.systems.first { s -> s.planets.any { it.owner == base.playerEmpireId } }
        val aiId = base.empires.first { !it.isPlayer }.id
        val attacker = Fleet(
            id = "fleet_atk_racial", empireId = aiId, x = home.x, y = home.y,
            originSystemId = home.id, targetSystemId = null, progress = 100, totalTurns = 1, currentTurn = 1,
            ships = listOf(FleetShip("destroyer", 2))
        )
        val hulls = listOf(HullSize.TERRAN_FLAGCRUISER, HullSize.MECHANOID_BULWARK, HullSize.SOLARIX_CLIPPER)
        for (hull in hulls) {
            // Standard-queue racial hull ships (no custom design) orbit as the defender.
            val state = base.copy(
                fleets = base.fleets.map { f ->
                    if (f.empireId == base.playerEmpireId && f.originSystemId == home.id)
                        f.copy(ships = listOf(FleetShip(hull.name.lowercase(), 2)))
                    else f
                } + attacker
            )
            val combat = GameEngine.createCombatState(home.id, aiId, base.playerEmpireId, state)
            assertNotNull(combat, "combat must spawn for $hull")
            val unit = combat!!.units.first { it.designId == hull.name.lowercase() }
            val hullDef = GameData.SHIP_HULLS.getValue(hull)
            val baseDef = GameData.SHIP_HULLS.getValue(racialBaseClasses.getValue(hull))
            // The fallback (non-custom) spawn prices the racial bonuses in —
            // a queued racial hull is never weaker than its base class in combat.
            assertEquals(hullDef.defaultSlots * 6 + hullDef.bonusAttack, unit.attack, "$hull attack carries its racial bonus")
            assertEquals(hullDef.defaultSlots * 4 + hullDef.bonusDefense, unit.defense, "$hull defense carries its racial bonus")
            assertEquals(hullDef.hp + hullDef.bonusHp, unit.hp, "$hull hull points carry the racial bonus")
            assertTrue(
                unit.attack >= baseDef.defaultSlots * 6 && unit.defense >= baseDef.defaultSlots * 4 && unit.hp >= baseDef.hp,
                "$hull fallback stats must not fall below ${racialBaseClasses.getValue(hull)}"
            )
            // Roadmap 5.2: racial hulls inherit their base class behavior (range/speed).
            when (racialBaseClasses.getValue(hull)) {
                HullSize.BATTLESHIP, HullSize.DREADNOUGHT -> {
                    assertEquals(5, unit.range, "$hull inherits capital range")
                    assertEquals(2, unit.speed, "$hull inherits capital speed")
                }
                HullSize.SCOUT, HullSize.DESTROYER -> {
                    assertEquals(4, unit.range, "$hull inherits escort range")
                    assertEquals(3, unit.speed, "$hull inherits escort speed")
                }
                else -> {
                    assertEquals(4, unit.range, "$hull inherits cruiser range")
                    assertEquals(2, unit.speed, "$hull inherits cruiser speed")
                }
            }
        }

        // No double counting: a custom design keeps exactly its designed stats
        // (racial hull bonuses are priced in at design time, not again at spawn).
        val custom = ShipDesign(
            id = "design_flag_1", empireId = base.playerEmpireId, name = "Sovereign Charter",
            hull = HullSize.TERRAN_FLAGCRUISER, components = listOf("weapon_laser"),
            attack = 50, defense = 21, hp = 123, speed = 3, cost = 300
        )
        val state = base.copy(
            empires = base.empires.map { if (it.id == base.playerEmpireId) it.copy(customDesigns = it.customDesigns + custom) else it },
            fleets = base.fleets.map { f ->
                if (f.empireId == base.playerEmpireId && f.originSystemId == home.id)
                    f.copy(ships = listOf(FleetShip("design_flag_1", 1)))
                else f
            } + attacker
        )
        val combat = GameEngine.createCombatState(home.id, aiId, base.playerEmpireId, state)
        assertNotNull(combat)
        val unit = combat!!.units.first { it.designId == "design_flag_1" }
        assertEquals(50, unit.attack, "custom designs keep their designed attack")
        assertEquals(21, unit.defense, "custom designs keep their designed defense")
        assertEquals(123, unit.hp, "custom designs keep their designed hp")
    }
}
