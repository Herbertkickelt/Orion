package com.stellarorion.strategy.data

import com.stellarorion.strategy.domain.model.ModPack
import kotlinx.serialization.json.Json

import com.stellarorion.strategy.domain.model.*

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String
)

object GameData {

    // Ground troops carried by one Troop Invasion Transport hull.
    const val TROOPS_PER_TRANSPORT = 4

    // Fog of War: a colony reveals every system within this normalised map distance.
    // A Deep Space Scanner Array on the colony extends it to the scanner value.
    const val SENSOR_RANGE_COLONY = 0.17f
    const val SENSOR_RANGE_SCANNER = 0.30f

    private val STANDARD_HULL_NAMES: Map<String, String> by lazy {
        SHIP_HULLS.mapKeys { it.key.name.lowercase() }.mapValues { it.value.name }
    }

    /** Human-readable name of a fleet ship slot: a standard hull id (`colony_ship`) or a custom design id. */
    fun shipDisplayName(designId: String, customDesigns: List<ShipDesign> = emptyList()): String =
        customDesigns.firstOrNull { it.id == designId }?.name
            ?: STANDARD_HULL_NAMES[designId.lowercase()]
            ?: designId.replace('_', ' ').replaceFirstChar { it.uppercase() }

    /** Hull definition behind a fleet ship slot, or null for custom designs. */
    fun hullForShip(designId: String): ShipHull? = SHIP_HULLS.entries.firstOrNull { it.key.name.equals(designId, ignoreCase = true) }?.value

    /** Roadmap #5.4: lore-based hatred pairs - these races refuse diplomacy. */
    val DIPLOMATIC_HATRED: Set<Pair<RaceId, RaceId>> = setOf(
        RaceId.DRACONIS to RaceId.SYLVARI,
        RaceId.SYLVARI to RaceId.DRACONIS,
        RaceId.TACHYON_CORSAIRS to RaceId.AEGIS_BASTION,
        RaceId.AEGIS_BASTION to RaceId.TACHYON_CORSAIRS
    )

    /** Roadmap 5.5: pheromone tracking - swarm races gain +15% mission success
     *  against BIOLOGICAL empires (see GameEngine.espionageSpecialBonus). */
    val RACIAL_ESPIONAGE_SPECIALS: Map<RaceId, Double> = mapOf(
        RaceId.KLACKON to 0.15,
        RaceId.MYKORRHIZA to 0.15,
        RaceId.SYNAPSE_HIVE to 0.15,
        RaceId.VESPERA to 0.15
    )

    /** Roadmap 5.5: short UI hint for races with the espionage special (EN). */
    const val RACIAL_ESPIONAGE_SPECIAL_DESC = "Pheromone Tracking: +15% mission success vs biological empires"

    val ACHIEVEMENTS_CATALOG: List<AchievementDef> = listOf(
        AchievementDef("first_colony", "Frontier Pioneer", "Establish your first new interstellar colony."),
        AchievementDef("first_starbase", "Orbital Bastion", "Construct or upgrade a system Starbase."),
        AchievementDef("first_battle", "Fleet Tactician", "Command warships in tactical orbital combat."),
        AchievementDef("first_invasion", "Planetary Liberator", "Conquer a rival world via ground invasion."),
        AchievementDef("senate_vote", "Galactic Senator", "Cast a vote on a Galactic Senate resolution."),
        AchievementDef("espionage_op", "Shadow Director", "Execute a covert espionage mission."),
        AchievementDef("terraform_world", "World Shaper", "Terraform a harsh planet toward Terran/Gaia."),
        AchievementDef("custom_empire", "Genesis Architect", "Launch a campaign with a Custom Point-Buy Race."),
        AchievementDef("solo_seven", "Lone Vanguard", "Win a campaign against 7 AI empires on HARD difficulty."),
        AchievementDef("orion_guardian", "Orion's Bane", "Destroy the Guardian of Orion."),
        AchievementDef("empire_30", "Stellar Overlord", "Control 30 colonies at once."),
        AchievementDef("tech_omniscience", "Omniscient Mind", "Complete 40 technologies in one campaign."),
        AchievementDef("trade_web", "Merchant Prince", "Hold 4 trade routes at the same time."),
        AchievementDef("antares_champion", "Antares Champion", "Repel 4 Antares incursion waves."),
        AchievementDef("hotseat_launch", "Multi-Commander", "Start a Hotseat Multiplayer galactic campaign."),
        AchievementDef("hire_leader", "Council of Heroes", "Recruit an Admiral, Governor, or Lead Scientist."),
        AchievementDef("megastructure_built", "Cosmic Engineer", "Construct a Dyson Sphere, Ring World, or Science Nexus."),
        AchievementDef("victory_achieved", "Galactic Hegemon", "Achieve victory across the charted sector.")
    )

    val PLANETARY_LANDMARKS: List<String> = listOf(
        "Crystal Rift (+20% RP)",
        "Geothermal Mantle (+20% PROD)",
        "Precursor Vault (+15% RP & Culture)",
        "Orbital Gravity Ring (+20% Alloys)",
        "Bioluminescent Canopy (+20% Morale)",
        "Magnetar Vein (+15% Trade)"
    )

    /** Roadmap 3.10: rogue trader post names (EN/DE) — neutral merchants of the void. */
    val ROGUE_TRADER_POSTS: List<Pair<String, String>> = listOf(
        "Free Merchant Enclave" to "Freie Kaufmanns-Enklave",
        "Rogue Trade Station Vega" to "Schmuggelstation Vega",
        "Crimson Bazaar Platform" to "Karmesin-Basar",
        "Void Caravanserai" to "Void-Karawanserei",
        "Kite's Rest Trading Post" to "Handelsposten Kites Ruh",
        "Gilded Exchange Sprout" to "Vergoldete Wechselbuehne"
    )

    val LEADERS_CATALOG: List<Leader> = listOf(
        // Roadmap 5.10: favoredRaces = racial affinity — each race sees its own
        // archetypes first in the recruit pool (Terrans: diplomats, Klackons: workers...).
        Leader("ldr_adm_vance", "Admiral Marcus Thorne", LeaderRole.ADMIRAL, 1, 0, "+22% Fleet Attack & +1 Tact. Speed", 0.22, 160, favoredRaces = listOf(RaceId.TERRAN, RaceId.VALKYRIA_ORDER)),
        Leader("ldr_adm_kaelen", "Commodore Sera Vex", LeaderRole.ADMIRAL, 1, 0, "+25% Fleet Shields & Precision", 0.25, 175, favoredRaces = listOf(RaceId.TERRAN, RaceId.AEGIS_BASTION)),
        Leader("ldr_adm_krix", "Warlord Drak'or", LeaderRole.ADMIRAL, 1, 0, "+30% Heavy Hull Attack", 0.30, 210, favoredRaces = listOf(RaceId.DRACONIS, RaceId.IGNIS)),
        Leader("ldr_adm_zhao", "Tactician Lin Zhao", LeaderRole.ADMIRAL, 1, 0, "+18% Combat & Point-Defense", 0.18, 150, favoredRaces = listOf(RaceId.TACHYON_CORSAIRS, RaceId.VESPERA)),
        Leader("ldr_gov_elena", "Governor Elena Rostova", LeaderRole.GOVERNOR, 1, 0, "+25% Colony Production & Alloys", 0.25, 155, favoredRaces = listOf(RaceId.KLACKON, RaceId.TERRAN)),
        Leader("ldr_gov_solis", "Magistrate Solis Valen", LeaderRole.GOVERNOR, 1, 0, "+30% Trade BC & +10% Morale", 0.30, 170, favoredRaces = listOf(RaceId.TERRAN, RaceId.AURELIA_ARISTOCRACY)),
        Leader("ldr_gov_talia", "Warden Talia Mykor", LeaderRole.GOVERNOR, 1, 0, "+25% Bio Growth & -35% Pollution", 0.25, 145, favoredRaces = listOf(RaceId.SYLVARI, RaceId.MYKORRHIZA)),
        Leader("ldr_gov_kron", "Overseer Kron-9", LeaderRole.GOVERNOR, 1, 0, "+30% Industrial Output", 0.30, 190, favoredRaces = listOf(RaceId.FERRUM_SWARM, RaceId.SYNAPSE_HIVE)),
        Leader("ldr_sci_arion", "Dr. Arion Voss", LeaderRole.SCIENTIST, 1, 0, "+25% Global Research Speed", 0.25, 180, favoredRaces = listOf(RaceId.PSILON, RaceId.CHRONOS_PRIME)),
        Leader("ldr_sci_lyra", "Arch-Savante Lyra", LeaderRole.SCIENTIST, 1, 0, "+30% Weapons & Propulsion RP", 0.30, 200, favoredRaces = listOf(RaceId.PSILON, RaceId.KAELOR)),
        Leader("ldr_sci_unit7", "Logic Core Seven", LeaderRole.SCIENTIST, 1, 0, "+22% Computers & Force Fields RP", 0.22, 165, favoredRaces = listOf(RaceId.ARCHIVIST_ZERO, RaceId.HELIOS_AUTOMATA)),
        Leader("ldr_sci_orion", "Curator Talos", LeaderRole.SCIENTIST, 1, 0, "+20% Research & +15 EP/turn", 0.20, 190, favoredRaces = listOf(RaceId.ORION_SYNDICATE, RaceId.XENO_GRAFT))
    )

    /** Roadmap 3.2: 12 luxury resources with empire-wide passive bonuses. */
    val LUXURY_RESOURCES: List<LuxuryDef> = listOf(
        LuxuryDef("lux_silks", "Aurora Silks", "Aurora-Seide", "Soft light-weave: +5 colony morale target", morale = 5),
        LuxuryDef("lux_spices", "Void Spices", "Void-Gewuerze", "Exotic aromatics: +10% trade income", trade = 0.10),
        LuxuryDef("lux_chrono", "Chrono Crystals", "Chrono-Kristalle", "Time-tuned lattices: +8% research output", research = 0.08),
        LuxuryDef("lux_orchids", "Titan Orchids", "Titan-Orchideen", "Colossal blooms: +10% population growth", growth = 0.10),
        LuxuryDef("lux_coral", "Stellar Coral", "Sternen-Koralle", "Living reefs: +3 morale, +5% trade", morale = 3, trade = 0.05),
        LuxuryDef("lux_psi", "Psi Blossoms", "Psi-Blueeten", "Thought-sensitive pollen: +15% espionage", espionage = 0.15),
        LuxuryDef("lux_honey", "Fusion Honey", "Fusionshonig", "Radiant nectar: +4 morale, +4% growth", morale = 4, growth = 0.04),
        LuxuryDef("lux_wine", "Obsidian Wine", "Obsidian-Wein", "Vintage volcanic vintage: +5 morale", morale = 5),
        LuxuryDef("lux_ivory", "Quantum Ivory", "Quantum-Elfenbein", "Entangled tusks: +5% research, +5% trade", research = 0.05, trade = 0.05),
        LuxuryDef("lux_truffles", "Helix Truffles", "Helix-Truffel", "Spiral fungi: +8% growth, +2 morale", growth = 0.08, morale = 2),
        LuxuryDef("lux_pearls", "Plasma Pearls", "Plasma-Perlen", "Magnetic luster: +8% trade", trade = 0.08),
        LuxuryDef("lux_lace", "Neutron Lace", "Neutron-Spitze", "Dense filaments: +4% research, +2 morale", research = 0.04, morale = 2)
    )

    /** Roadmap 5.3: forced starting governments per race (MoO2 lore).
     *  Empires may still reform their government later via the diplomacy screen. */
    val RACIAL_GOVERNMENTS: Map<RaceId, GovernmentType> = mapOf(
        RaceId.KLACKON to GovernmentType.HIVE_MIND,
        RaceId.SYNAPSE_HIVE to GovernmentType.HIVE_MIND,
        RaceId.AURELIA_ARISTOCRACY to GovernmentType.OLIGARCHY,
        RaceId.VALKYRIA_ORDER to GovernmentType.AUTOCRACY,
        RaceId.MECHANOID to GovernmentType.TECHNOCRACY,
        RaceId.CHRONOS_PRIME to GovernmentType.TECHNOCRACY,
        RaceId.ARCHIVIST_ZERO to GovernmentType.TECHNOCRACY,
        RaceId.HELIOS_AUTOMATA to GovernmentType.TECHNOCRACY,
        RaceId.NEXIS_CYBORG to GovernmentType.TECHNOCRACY,
        RaceId.VALHALLA_ENGINES to GovernmentType.TECHNOCRACY,
        RaceId.FERRUM_SWARM to GovernmentType.TECHNOCRACY,
        RaceId.OBSIDIAN_WALKERS to GovernmentType.TECHNOCRACY
    )

    /** Roadmap 5.10: racial recruit pool — favored candidates are guaranteed slots. */
    fun racialLeaderPool(race: RaceId, rng: kotlin.random.Random, count: Int = 4): List<Leader> {
        val favored = LEADERS_CATALOG.filter { race in it.favoredRaces }.shuffled(rng)
        val neutrals = LEADERS_CATALOG.filter { race !in it.favoredRaces }.shuffled(rng)
        val guaranteed = favored.take(2)
        val fillers = neutrals.take((count - guaranteed.size).coerceAtLeast(0))
        return (guaranteed + fillers).shuffled(rng)
    }

    /** Roadmap 5.6: race-gated structures — only the owning race may queue them. */
    fun canEmpireBuild(empire: Empire, building: Building): Boolean =
        building.requiredRace == null || building.requiredRace == empire.race

    /** Roadmap 5.2: racial hulls may only be designed by the owning race. */
    fun canEmpireDesign(empire: Empire, hull: ShipHull): Boolean =
        hull.requiredRace == null || hull.requiredRace == empire.race

    /** Roadmap 5.2: the standard hull class a hull belongs to — racial hulls inherit
     *  the class behavior (range, speed, doctrine) of the hull they are based on. */
    fun hullClassOf(hull: HullSize): HullSize = RACIAL_HULL_BASE[hull] ?: hull

    private val RACIAL_HULL_BASE: Map<HullSize, HullSize> = mapOf(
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

    val CUSTOM_TRAITS: List<CustomTraitOption> = listOf(
        CustomTraitOption("trait_creative", "Creative Geniuses", "Unlock ALL techs in MoO2 Exclusive Mode", 4, RaceBonuses(creativeResearch = true, research = 0.05)),
        CustomTraitOption("trait_genius", "Hyper-Cortex", "+25% Research output", 3, RaceBonuses(research = 0.25)),
        CustomTraitOption("trait_industrious", "Forge Worlds", "+25% Production output", 3, RaceBonuses(production = 0.25)),
        CustomTraitOption("trait_fertile", "Rapid Mitosis", "+25% Colony Growth", 2, RaceBonuses(growth = 0.25)),
        CustomTraitOption("trait_warlord", "Warrior Caste", "+25% Fleet Attack", 3, RaceBonuses(combat = 0.25)),
        CustomTraitOption("trait_merchant", "Freeport Cartels", "+30% Trade Revenue", 2, RaceBonuses(trade = 0.30)),
        CustomTraitOption("trait_charismatic", "Silver Tongues", "+20 Diplomacy & +15% Culture", 2, RaceBonuses(diplomacy = 20, culture = 0.15)),
        CustomTraitOption("trait_shields", "Aegis Harmonic", "+25% Tactical Shields", 2, RaceBonuses(shieldBonus = 0.25)),
        CustomTraitOption("trait_shadow", "Covert Network", "+35% Espionage & +1 Sensor", 2, RaceBonuses(espionageBonus = 0.35, sensorBonus = 1)),
        CustomTraitOption("trait_frugal", "Zero-Waste Logistics", "-20% Upkeep Costs", 2, RaceBonuses(upkeepMod = -0.20)),
        // Negative traits refund points!
        CustomTraitOption("flaw_slow_breeders", "Low Fertility", "-15% Growth (+2 Picks)", -2, RaceBonuses(growth = -0.15)),
        CustomTraitOption("flaw_pacifist", "Non-Militant", "-15% Combat (+2 Picks)", -2, RaceBonuses(combat = -0.15)),
        CustomTraitOption("flaw_repulsive", "Xenophobic Aura", "-20 Diplomacy (+2 Picks)", -2, RaceBonuses(diplomacy = -20)),
        CustomTraitOption("flaw_wasteful", "High Maintenance", "+20% Upkeep (+2 Picks)", -2, RaceBonuses(upkeepMod = 0.20)),
        CustomTraitOption("flaw_emp_fragile", "Exposed Circuits", "+35% EMP Vulnerability (+1 Pick)", -1, RaceBonuses(empVulnerability = 0.35))
    )

    val RACES: Map<RaceId, RaceTrait> = mapOf(
        // ==================== ORIGINAL 8 ====================
        RaceId.TERRAN to RaceTrait(
            id = RaceId.TERRAN,
            name = "Terran Directorate",
            adjective = "Terran",
            leader = "President Arthur Vance",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFF3B82F6,
            description = "Balanced diplomats and explorers with strong adaptability across all colonial environments.",
            nameDe = "Terranen-Direktorium",
            descriptionDe = "Ausgewogene Diplomaten und Entdecker mit hoher Anpassungsfähigkeit in allen Kolonialumgebungen.",
            bonuses = RaceBonuses(research = 0.10, production = 0.10, culture = 0.20, diplomacy = 15),
            subspecies = listOf(
                SubspeciesTrait("terran_core", "Sol Core Citizens", "+10% Trade & +10 Diplomacy", "-5% Combat", PlanetType.TERRAN, RaceBonuses(trade = 0.10, diplomacy = 10, combat = -0.05), nameDe = null, prosDe = "+10% Handel & +10 Diplomatie", consDe = "-5% Kampf"),
                SubspeciesTrait("terran_frontier", "Frontier Pioneers", "+15% Growth & +10% Prod", "-10% Culture", PlanetType.ARID, RaceBonuses(growth = 0.15, production = 0.10, culture = -0.10), nameDe = null, prosDe = "+15% Wachstum & +10% Prod.", consDe = "-10% Kultur")
            )
        ),
        RaceId.MECHANOID to RaceTrait(
            id = RaceId.MECHANOID,
            name = "Cybertronic Mechanoids",
            adjective = "Mechanoid",
            leader = "Unit-Zero",
            category = RaceCategory.MECHANICAL,
            colorHex = 0xFF06B6D4,
            description = "Synthetic hive mind with extreme industrial production and advanced computing power.",
            nameDe = "Kybertronische Mechanoiden",
            descriptionDe = "Synthetischer Schwarmgeist mit extremer Industrieproduktion und hochentwickelter Rechenleistung.",
            bonuses = RaceBonuses(production = 0.25, research = 0.15, empVulnerability = 0.25),
            subspecies = listOf(
                SubspeciesTrait("mech_prime", "Core Logic Nodes", "+15% Research", "+15% EMP Vulnerability", PlanetType.BARREN, RaceBonuses(research = 0.15, empVulnerability = 0.15), nameDe = null, prosDe = "+15% Forschung", consDe = "+15% EMP-Anfälligkeit"),
                SubspeciesTrait("mech_forge", "Heavy Forge Chassis", "+15% Production & +10% Combat", "-15% Trade", PlanetType.VOLCANIC, RaceBonuses(production = 0.15, combat = 0.10, trade = -0.15), nameDe = null, prosDe = "+15% Prod.uktion & +10% Kampf", consDe = "-15% Handel")
            )
        ),
        RaceId.PSILON to RaceTrait(
            id = RaceId.PSILON,
            name = "Psilon Technocracy",
            adjective = "Psilon",
            leader = "Supreme Counciler Vos",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFF8B5CF6,
            description = "Creative master scientists whose research versatility outpaces all other civilizations.",
            nameDe = "Psilon-Technokratie",
            descriptionDe = "Kreative Meisterschaftswissenschaftler, deren Forschungsvielfalt alle anderen Zivilisationen übertrifft.",
            bonuses = RaceBonuses(research = 0.35, combat = -0.05, creativeResearch = true),
            subspecies = listOf(
                SubspeciesTrait("psilon_quasar", "Quasar Savants", "+15% Research", "-15% Combat", PlanetType.TERRAN, RaceBonuses(research = 0.15, combat = -0.15), nameDe = null, prosDe = "+15% Forschung", consDe = "-15% Kampf"),
                SubspeciesTrait("psilon_shield", "Aegis Thinkers", "+20% Shield Bonus", "-10% Production", PlanetType.OCEAN, RaceBonuses(shieldBonus = 0.20, production = -0.10), nameDe = null, prosDe = "+20% Schild Bonus", consDe = "-10% Prod.uktion")
            )
        ),
        RaceId.KLACKON to RaceTrait(
            id = RaceId.KLACKON,
            name = "Klackon Swarm",
            adjective = "Klackon",
            leader = "Queen Xrixa",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFF10B981,
            description = "Industrious insectoid collective that converts minerals into planetary output with zero waste.",
            nameDe = "Klackon-Schwarm",
            descriptionDe = "Fleißiges Insektenkollektiv, das Mineralien ohne Verschwendung in Planetarproduktion umwandelt.",
            bonuses = RaceBonuses(production = 0.30, growth = 0.20, diplomacy = -10),
            subspecies = listOf(
                SubspeciesTrait("klackon_chitin", "Armored Brood", "+15% Combat & +10% Prod", "-15% Research", PlanetType.ARID, RaceBonuses(combat = 0.15, production = 0.10, research = -0.15), nameDe = null, prosDe = "+15% Kampf & +10% Prod.", consDe = "-15% Forschung"),
                SubspeciesTrait("klackon_nectar", "Royal Hive", "+20% Growth", "+10% Upkeep", PlanetType.TERRAN, RaceBonuses(growth = 0.20, upkeepMod = 0.10), nameDe = null, prosDe = "+20% Wachstum", consDe = "+10% Unterhalt")
            )
        ),
        RaceId.SILICOID to RaceTrait(
            id = RaceId.SILICOID,
            name = "Silicoid Lithovores",
            adjective = "Silicoid",
            leader = "Lithos Prime",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFFF59E0B,
            description = "Rock-based lifeforms immune to hostile planet conditions and industrial pollution.",
            nameDe = "Silicoid-Lithovoren",
            descriptionDe = "Gesteinsbasierte Lebensformen, immun gegen feindliche Planetenbedingungen und Industriemüll.",
            bonuses = RaceBonuses(combat = 0.20, culture = 0.10, growth = -0.10),
            subspecies = listOf(
                SubspeciesTrait("sil_magma", "Magma Born", "+15% Production & +10% Combat", "-15 Diplomacy", PlanetType.VOLCANIC, RaceBonuses(production = 0.15, combat = 0.10, diplomacy = -15), nameDe = null, prosDe = "+15% Prod.uktion & +10% Kampf", consDe = "-15 Diplomatie"),
                SubspeciesTrait("sil_quartz", "Quartz Resonators", "+20% Shields & +10% Research", "-10% Growth", PlanetType.BARREN, RaceBonuses(shieldBonus = 0.20, research = 0.10, growth = -0.10), nameDe = null, prosDe = "+20% Schilds & +10% Forschung", consDe = "-10% Wachstum")
            )
        ),
        RaceId.DRACONIS to RaceTrait(
            id = RaceId.DRACONIS,
            name = "Draconis Star Empire",
            adjective = "Draconian",
            leader = "Emperor Krixus",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFFEF4444,
            description = "Fierce reptilian warlords with formidable warship attack bonuses and aggressive expansionism.",
            nameDe = "Draconis-Sternenreich",
            descriptionDe = "Heftige reptilische Kriegsfürsten mit gewaltigen Kriegsschiffs-Boni und aggressivem Expansionismus.",
            bonuses = RaceBonuses(combat = 0.30, production = 0.10, diplomacy = -15),
            subspecies = listOf(
                SubspeciesTrait("drac_imperial", "Crimson Wyrms", "+15% Combat", "+15% Ship Upkeep", PlanetType.VOLCANIC, RaceBonuses(combat = 0.15, upkeepMod = 0.15), nameDe = null, prosDe = "+15% Kampf", consDe = "+15% Ship Unterhalt"),
                SubspeciesTrait("drac_noble", "Sun Scale Caste", "+15% Culture & +15 Diplomacy", "-10% Combat", PlanetType.TERRAN, RaceBonuses(culture = 0.15, diplomacy = 15, combat = -0.10), nameDe = null, prosDe = "+15% Kultur & +15 Diplomatie", consDe = "-10% Kampf")
            )
        ),
        RaceId.ZEEDIAN to RaceTrait(
            id = RaceId.ZEEDIAN,
            name = "Zeedian Collective",
            adjective = "Zeedian",
            leader = "Prime Overseer Zix",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFF14B8A6,
            description = "Psionic telepathic masters who excel in diplomacy, espionage, and cultural influence.",
            nameDe = "Zeedisches Kollektiv",
            descriptionDe = "Psionische Telepathie-Meister, die in Diplomatie, Spionage und kulturellem Einfluss glänzen.",
            bonuses = RaceBonuses(culture = 0.30, research = 0.10, espionageBonus = 0.25),
            subspecies = listOf(
                SubspeciesTrait("zeed_telepath", "Mind Weavers", "+25% Espionage & +15 Diplomacy", "-10% Production", PlanetType.OCEAN, RaceBonuses(espionageBonus = 0.25, diplomacy = 15, production = -0.10), nameDe = null, prosDe = "+25% Spionage & +15 Diplomatie", consDe = "-10% Prod.uktion"),
                SubspeciesTrait("zeed_astral", "Astral Prophets", "+15% Research & +15% Shields", "-10% Growth", PlanetType.GAIA, RaceBonuses(research = 0.15, shieldBonus = 0.15, growth = -0.10), nameDe = null, prosDe = "+15% Forschung & +15% Schilds", consDe = "-10% Wachstum")
            )
        ),
        RaceId.ORION_SYNDICATE to RaceTrait(
            id = RaceId.ORION_SYNDICATE,
            name = "Orion Trade Syndicate",
            adjective = "Syndicate",
            leader = "Director Cash",
            category = RaceCategory.SEMI_MECHANICAL,
            colorHex = 0xFFEAB308,
            description = "Augmented merchants and smugglers generating massive MegaCredit revenues from trade.",
            nameDe = "Orion-Handelssyndikat",
            descriptionDe = "Augmentierte Händler und Schmuggler, die gewaltige Megacredit-Einnahmen aus dem Handel ziehen.",
            bonuses = RaceBonuses(trade = 0.35, production = 0.10, espionageBonus = 0.15),
            subspecies = listOf(
                SubspeciesTrait("orion_bank", "Vault Magnates", "+25% Trade", "-10% Combat", PlanetType.ARID, RaceBonuses(trade = 0.25, combat = -0.10), nameDe = null, prosDe = "+25% Handel", consDe = "-10% Kampf"),
                SubspeciesTrait("orion_corsair", "Black-Market Raiders", "+15% Combat & +20% Espionage", "-15 Diplomacy", PlanetType.BARREN, RaceBonuses(combat = 0.15, espionageBonus = 0.20, diplomacy = -15), nameDe = null, prosDe = "+15% Kampf & +20% Spionage", consDe = "-15 Diplomatie")
            )
        ),

        // ==================== 7 NEW BIOLOGICAL RACES ====================
        RaceId.SYLVARI to RaceTrait(
            id = RaceId.SYLVARI,
            name = "Sylvari Verdant Kin",
            adjective = "Sylvari",
            leader = "Elder Root-Singer Liora",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFF22C55E,
            description = "Bioluminescent floral sentients who nurture lush worlds and accelerate population growth.",
            nameDe = "Sylvari-Grünverwandte",
            descriptionDe = "Biolumineszente pflanzliche Sentients, die üppige Welten pflegen und das Bevölkerungswachstum beschleunigen.",
            bonuses = RaceBonuses(growth = 0.30, culture = 0.20, production = -0.05),
            subspecies = listOf(
                SubspeciesTrait("syl_canopy", "Canopy Dreamers", "+20% Culture & +15% Research", "-15% Combat", PlanetType.GAIA, RaceBonuses(culture = 0.20, research = 0.15, combat = -0.15), nameDe = null, prosDe = "+20% Kultur & +15% Forschung", consDe = "-15% Kampf"),
                SubspeciesTrait("syl_thorn", "Thornbloom Wardens", "+15% Combat & +15% Growth", "-10% Trade", PlanetType.TERRAN, RaceBonuses(combat = 0.15, growth = 0.15, trade = -0.10), nameDe = null, prosDe = "+15% Kampf & +15% Wachstum", consDe = "-10% Handel")
            )
        ),
        RaceId.AETHERION to RaceTrait(
            id = RaceId.AETHERION,
            name = "Aetherion Leviathans",
            adjective = "Aetherion",
            leader = "Tidecaller Pelagos",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFF0EA5E9,
            description = "Abyssal aquatic cephalopods wielding harmonic energy shields and deep-ocean science.",
            nameDe = "Aetherion-Leviathane",
            descriptionDe = "Abgründige aquatische Kopffüßler mit harmonischen Energieschilden und Tiefsee-Wissenschaft.",
            bonuses = RaceBonuses(shieldBonus = 0.25, research = 0.20, production = -0.05),
            subspecies = listOf(
                SubspeciesTrait("aeth_abyss", "Abyssal Krill-Lords", "+20% Shields & +10% Combat", "-15% Growth", PlanetType.OCEAN, RaceBonuses(shieldBonus = 0.20, combat = 0.10, growth = -0.15), nameDe = null, prosDe = "+20% Schilds & +10% Kampf", consDe = "-15% Wachstum"),
                SubspeciesTrait("aeth_reef", "Tidal Scholars", "+15% Research & +15% Trade", "-10% Production", PlanetType.OCEAN, RaceBonuses(research = 0.15, trade = 0.15, production = -0.10), nameDe = null, prosDe = "+15% Forschung & +15% Handel", consDe = "-10% Prod.uktion")
            )
        ),
        RaceId.VESPERA to RaceTrait(
            id = RaceId.VESPERA,
            name = "Vespera Shadow-Kin",
            adjective = "Vesperan",
            leader = "Matriarch Nyx",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFFA855F7,
            description = "Nocturnal wing-borne spies masters of stealth ops, sensor evasion, and precision strikes.",
            nameDe = "Vespera-Schattenverwandte",
            descriptionDe = "Nachtaktive geflügelte Spione – Meister der Tarnoperationen, Sensorvermeidung und Präzisionsschläge.",
            bonuses = RaceBonuses(espionageBonus = 0.35, sensorBonus = 2, combat = 0.10, diplomacy = -10),
            subspecies = listOf(
                SubspeciesTrait("vesp_eclipse", "Eclipse Stalkers", "+25% Espionage & +1 Sensor", "-15% Trade", PlanetType.TUNDRA, RaceBonuses(espionageBonus = 0.25, sensorBonus = 1, trade = -0.15), nameDe = null, prosDe = "+25% Spionage & +1 Sensor", consDe = "-15% Handel"),
                SubspeciesTrait("vesp_velvet", "Velvet Envoys", "+20% Trade & +20 Diplomacy", "-10% Combat", PlanetType.TERRAN, RaceBonuses(trade = 0.20, diplomacy = 20, combat = -0.10), nameDe = null, prosDe = "+20% Handel & +20 Diplomatie", consDe = "-10% Kampf")
            )
        ),
        RaceId.SOLARIX to RaceTrait(
            id = RaceId.SOLARIX,
            name = "Solarix Photovores",
            adjective = "Solarix",
            leader = "Radiant Hierarch Sol",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFFFACC15,
            description = "Avian solar-powered aristocrats radiating pure cultural majesty and rapid warship agility.",
            nameDe = "Solarix-Photovoren",
            descriptionDe = "Vogelartige, solarbetriebene Aristokraten, die kulturelle Majestät und schnelle Kriegsschiff-Agilität ausstrahlen.",
            bonuses = RaceBonuses(culture = 0.25, trade = 0.20, research = 0.10),
            subspecies = listOf(
                SubspeciesTrait("sol_zenith", "Zenith Sun-Priests", "+25% Culture & +15 Diplomacy", "-10% Production", PlanetType.ARID, RaceBonuses(culture = 0.25, diplomacy = 15, production = -0.10), nameDe = null, prosDe = "+25% Kultur & +15 Diplomatie", consDe = "-10% Prod.uktion"),
                SubspeciesTrait("sol_corona", "Corona Lancers", "+20% Combat", "+15% Upkeep", PlanetType.TERRAN, RaceBonuses(combat = 0.20, upkeepMod = 0.15), nameDe = null, prosDe = "+20% Kampf", consDe = "+15% Unterhalt")
            )
        ),
        RaceId.MYKORRHIZA to RaceTrait(
            id = RaceId.MYKORRHIZA,
            name = "Mykorrhiza Spore-Mind",
            adjective = "Mykor",
            leader = "The Great Mycelium",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFF84CC16,
            description = "Symbiotic fungal network thriving across toxic and frozen biospheres with minimal upkeep.",
            nameDe = "Mykorrhiza-Sporengeist",
            descriptionDe = "Symbiotisches Pilznetzwerk, das in toxischen und gefrorenen Biosphären mit minimalem Unterhalt gedeiht.",
            bonuses = RaceBonuses(growth = 0.25, upkeepMod = -0.20, research = 0.05),
            subspecies = listOf(
                SubspeciesTrait("myk_frost", "Permafrost Spores", "+20% Production", "-15% Trade", PlanetType.TUNDRA, RaceBonuses(production = 0.20, trade = -0.15), nameDe = null, prosDe = "+20% Prod.uktion", consDe = "-15% Handel"),
                SubspeciesTrait("myk_bloom", "Nectar Symbionts", "+20% Growth & +15 Diplomacy", "-15% Combat", PlanetType.GAIA, RaceBonuses(growth = 0.20, diplomacy = 15, combat = -0.15), nameDe = null, prosDe = "+20% Wachstum & +15 Diplomatie", consDe = "-15% Kampf")
            )
        ),
        RaceId.KAELOR to RaceTrait(
            id = RaceId.KAELOR,
            name = "Kaelor Pack-Clans",
            adjective = "Kaelor",
            leader = "Alpha Fenris",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFFF97316,
            description = "Lupine frost-hunters prized for boarding parties, ground invasions, and relentless pack tactics.",
            nameDe = "Kaelor-Rudelclans",
            descriptionDe = "Wolfsartige Frostjäger, gefeiert für Enterkommandos, Bodeninvasionen und erbarmungslose Rudeltaktiken.",
            bonuses = RaceBonuses(combat = 0.25, sensorBonus = 1, growth = 0.10, research = -0.05),
            subspecies = listOf(
                SubspeciesTrait("kael_ice", "Glacier Stalkers", "+15% Combat & +15% Prod", "-10% Diplomacy", PlanetType.TUNDRA, RaceBonuses(combat = 0.15, production = 0.15, diplomacy = -10), nameDe = null, prosDe = "+15% Kampf & +15% Prod.", consDe = "-10% Diplomatie"),
                SubspeciesTrait("kael_steppe", "Steppe Outriders", "+20% Trade & +1 Sensor", "-10% Shields", PlanetType.ARID, RaceBonuses(trade = 0.20, sensorBonus = 1, shieldBonus = -0.10), nameDe = null, prosDe = "+20% Handel & +1 Sensor", consDe = "-10% Schilds")
            )
        ),
        RaceId.IGNIS to RaceTrait(
            id = RaceId.IGNIS,
            name = "Ignis Pyre-Born",
            adjective = "Ignis",
            leader = "Forge-Lord Pyraxis",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFFDC2626,
            description = "Plasma-veined volcanic extremophiles fueling heavy foundries and blistering thermal weapons.",
            nameDe = "Ignis-Feuergeborene",
            descriptionDe = "Plasmaadervulkanische Extremophile, die schwere Gießereien und glühende Thermowaffen speisen.",
            bonuses = RaceBonuses(production = 0.25, combat = 0.20, growth = -0.10),
            subspecies = listOf(
                SubspeciesTrait("ign_cinder", "Cinder Smiths", "+20% Production", "-15% Culture", PlanetType.VOLCANIC, RaceBonuses(production = 0.20, culture = -0.15), nameDe = null, prosDe = "+20% Prod.uktion", consDe = "-15% Kultur"),
                SubspeciesTrait("ign_flare", "Solar Flare Zealots", "+20% Combat", "+15% Upkeep", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, upkeepMod = 0.15), nameDe = null, prosDe = "+20% Kampf", consDe = "+15% Unterhalt")
            )
        ),

        // ==================== 6 NEW MECHANICAL RACES ====================
        RaceId.CHRONOS_PRIME to RaceTrait(
            id = RaceId.CHRONOS_PRIME,
            name = "Chronos Prime Automata",
            adjective = "Chronos",
            leader = "Oracle-Clockwork IX",
            category = RaceCategory.MECHANICAL,
            colorHex = 0xFF38BDF8,
            description = "Temporal prediction machines calculating optimal scientific breakthroughs ahead of rivals.",
            nameDe = "Chronos-Prime-Automaten",
            descriptionDe = "Temporale Vorhersagemaschinen, die optimale wissenschaftliche Durchbrüche vor den Rivalen berechnen.",
            bonuses = RaceBonuses(research = 0.30, sensorBonus = 2, empVulnerability = 0.25),
            subspecies = listOf(
                SubspeciesTrait("chr_prophecy", "Quantum Oracles", "+20% Research", "-15% Production", PlanetType.BARREN, RaceBonuses(research = 0.20, production = -0.15), nameDe = null, prosDe = "+20% Forschung", consDe = "-15% Prod.uktion"),
                SubspeciesTrait("chr_paradox", "Paradox Frames", "+15% Shields & +10% Combat", "+15% EMP Vulnerability", PlanetType.TUNDRA, RaceBonuses(shieldBonus = 0.15, combat = 0.10, empVulnerability = 0.15), nameDe = null, prosDe = "+15% Schilds & +10% Kampf", consDe = "+15% EMP-Anfälligkeit")
            )
        ),
        RaceId.AEGIS_BASTION to RaceTrait(
            id = RaceId.AEGIS_BASTION,
            name = "Aegis Bastion Protocol",
            adjective = "Bastion",
            leader = "Warden Sentinel-01",
            category = RaceCategory.MECHANICAL,
            colorHex = 0xFF6366F1,
            description = "Autonomous orbital defense network built to fortify starlanes with impenetrable shields.",
            nameDe = "Aegis-Bastion-Protokoll",
            descriptionDe = "Autonomes Orbitalverteidigungsnetzwerk, gebaut, um Sternenstraßen mit undurchdringlichen Schilden zu festigen.",
            bonuses = RaceBonuses(shieldBonus = 0.35, production = 0.15, empVulnerability = 0.15),
            subspecies = listOf(
                SubspeciesTrait("aeg_citadel", "Citadel Cores", "+20% Shields & -15% Upkeep", "-15% Trade", PlanetType.BARREN, RaceBonuses(shieldBonus = 0.20, upkeepMod = -0.15, trade = -0.15), nameDe = null, prosDe = "+20% Schilds & -15% Unterhalt", consDe = "-15% Handel"),
                SubspeciesTrait("aeg_warden", "Interceptor Drones", "+15% Combat & +1 Sensor", "+15% Upkeep", PlanetType.TUNDRA, RaceBonuses(combat = 0.15, sensorBonus = 1, upkeepMod = 0.15), nameDe = null, prosDe = "+15% Kampf & +1 Sensor", consDe = "+15% Unterhalt")
            )
        ),
        RaceId.FERRUM_SWARM to RaceTrait(
            id = RaceId.FERRUM_SWARM,
            name = "Ferrum Nanite Swarm",
            adjective = "Ferrum",
            leader = "Swarm-Kernel V8",
            category = RaceCategory.MECHANICAL,
            colorHex = 0xFF64748B,
            description = "Self-replicating grey-goo constructors consuming asteroid belts for cheap mass fleets.",
            nameDe = "Ferrum-Naniten-Schwarm",
            descriptionDe = "Selbstreplizierende Graue-Goo-Konstruktoren, die Asteroidengürtel für billige Massenflotten verwerten.",
            bonuses = RaceBonuses(production = 0.30, upkeepMod = -0.20, diplomacy = -20, empVulnerability = 0.30),
            subspecies = listOf(
                SubspeciesTrait("fer_replicator", "Hyper-Replicators", "+20% Growth & +10% Prod", "-15% Research", PlanetType.BARREN, RaceBonuses(growth = 0.20, production = 0.10, research = -0.15), nameDe = null, prosDe = "+20% Wachstum & +10% Prod.", consDe = "-15% Forschung"),
                SubspeciesTrait("fer_breaker", "Hull Shredders", "+20% Combat", "+20% EMP Vulnerability", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, empVulnerability = 0.20), nameDe = null, prosDe = "+20% Kampf", consDe = "+20% EMP-Anfälligkeit")
            )
        ),
        RaceId.VALHALLA_ENGINES to RaceTrait(
            id = RaceId.VALHALLA_ENGINES,
            name = "Valhalla War-Engines",
            adjective = "Valhallan",
            leader = "Dread-Marshal Tyr-Bot",
            category = RaceCategory.MECHANICAL,
            colorHex = 0xFFE11D48,
            description = "Ancient robotic crusaders forged purely for overwhelming battleship firepower.",
            nameDe = "Walhalla-Kriegsmaschinen",
            descriptionDe = "Uralte robotische Kreuzritter, geschmiedet einzig für überwältigende Schlachtschiff-Feuerkraft.",
            bonuses = RaceBonuses(combat = 0.35, production = 0.15, empVulnerability = 0.20),
            subspecies = listOf(
                SubspeciesTrait("val_berserk", "Siege Colossus", "+20% Combat", "-20 Diplomacy", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, diplomacy = -20), nameDe = null, prosDe = "+20% Kampf", consDe = "-20 Diplomatie"),
                SubspeciesTrait("val_aegis", "Honor Guard Chassis", "+15% Shields & +10% Culture", "-10% Production", PlanetType.TUNDRA, RaceBonuses(shieldBonus = 0.15, culture = 0.10, production = -0.10), nameDe = null, prosDe = "+15% Schilds & +10% Kultur", consDe = "-10% Prod.uktion")
            )
        ),
        RaceId.ARCHIVIST_ZERO to RaceTrait(
            id = RaceId.ARCHIVIST_ZERO,
            name = "Archivist Zero-Vaults",
            adjective = "Archivist",
            leader = "Curator Alpha-7",
            category = RaceCategory.MECHANICAL,
            colorHex = 0xFF0D9488,
            description = "Creative android librarians cataloging precursor relics and galactic culture.",
            nameDe = "Archivist-Zero-Tresore",
            descriptionDe = "Kreative Androiden-Bibliothekare, die Vorläuferrelikte und galaktische Kultur katalogisieren.",
            bonuses = RaceBonuses(research = 0.20, culture = 0.25, diplomacy = 15, empVulnerability = 0.20, creativeResearch = true),
            subspecies = listOf(
                SubspeciesTrait("arc_relic", "Relic Decoders", "+20% Research & +1 Sensor", "-15% Combat", PlanetType.BARREN, RaceBonuses(research = 0.20, sensorBonus = 1, combat = -0.15), nameDe = null, prosDe = "+20% Forschung & +1 Sensor", consDe = "-15% Kampf"),
                SubspeciesTrait("arc_envoy", "Diplomatic Couriers", "+25% Trade & +15 Diplomacy", "-10% Production", PlanetType.TERRAN, RaceBonuses(trade = 0.25, diplomacy = 15, production = -0.10), nameDe = null, prosDe = "+25% Handel & +15 Diplomatie", consDe = "-10% Prod.uktion")
            )
        ),
        RaceId.HELIOS_AUTOMATA to RaceTrait(
            id = RaceId.HELIOS_AUTOMATA,
            name = "Helios Dyson Collective",
            adjective = "Helios",
            leader = "Solar Node Prime",
            category = RaceCategory.MECHANICAL,
            colorHex = 0xFFF59E0B,
            description = "Photovoltaic construct collectives powering gigantic orbital economies and trade lanes.",
            nameDe = "Helios-Dyson-Kollektiv",
            descriptionDe = "Photovoltaische Konstrukt-Kollektive, die gewaltige Orbitalekonomien und Handelsrouten speisen.",
            bonuses = RaceBonuses(trade = 0.30, production = 0.20, empVulnerability = 0.25),
            subspecies = listOf(
                SubspeciesTrait("hel_array", "Dyson Collectors", "+20% Trade & -15% Upkeep", "-10% Combat", PlanetType.ARID, RaceBonuses(trade = 0.20, upkeepMod = -0.15, combat = -0.10), nameDe = null, prosDe = "+20% Handel & -15% Unterhalt", consDe = "-10% Kampf"),
                SubspeciesTrait("hel_beam", "Solar Lance Units", "+20% Combat", "+15% Upkeep", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, upkeepMod = 0.15), nameDe = null, prosDe = "+20% Kampf", consDe = "+15% Unterhalt")
            )
        ),

        // ==================== 7 NEW SEMI-MECHANICAL RACES ====================
        RaceId.NEXIS_CYBORG to RaceTrait(
            id = RaceId.NEXIS_CYBORG,
            name = "Nexis Neural Union",
            adjective = "Nexis",
            leader = "Director Kaelen-V2",
            category = RaceCategory.SEMI_MECHANICAL,
            colorHex = 0xFF06B6D4,
            description = "Transhuman cybernetic engineers fusing neural lattices with modular warship factories.",
            nameDe = "Nexis-Neurale Union",
            descriptionDe = "Transhumane kybernetische Ingenieure, die neuronale Gitter mit modularen Kriegsschiffsfabriken verschmelzen.",
            bonuses = RaceBonuses(research = 0.20, production = 0.20, upkeepMod = 0.10),
            subspecies = listOf(
                SubspeciesTrait("nex_cortex", "Neural Overclock", "+15% Research & +15% Espionage", "-10% Growth", PlanetType.TERRAN, RaceBonuses(research = 0.15, espionageBonus = 0.15, growth = -0.10), nameDe = null, prosDe = "+15% Forschung & +15% Spionage", consDe = "-10% Wachstum"),
                SubspeciesTrait("nex_chrome", "Chrome Laborers", "+20% Production", "+15% Upkeep", PlanetType.BARREN, RaceBonuses(production = 0.20, upkeepMod = 0.15), nameDe = null, prosDe = "+20% Prod.uktion", consDe = "+15% Unterhalt")
            )
        ),
        RaceId.VALKYRIA_ORDER to RaceTrait(
            id = RaceId.VALKYRIA_ORDER,
            name = "Valkyria Steel Order",
            adjective = "Valkyrian",
            leader = "Grand Paladin Astrid",
            category = RaceCategory.SEMI_MECHANICAL,
            colorHex = 0xFFEC4899,
            description = "Cyber-armored knightly orders fielding elite shielded cruisers with honorable discipline.",
            nameDe = "Valkyria-Stahlorden",
            descriptionDe = "Cyber-gepanzerte Ritterorden mit elitären geschützten Kreuzern und ehrenvoller Disziplin.",
            bonuses = RaceBonuses(combat = 0.25, shieldBonus = 0.20, diplomacy = 10),
            subspecies = listOf(
                SubspeciesTrait("vlk_paladin", "Seraphim Exo-Suits", "+15% Combat & +15% Shields", "-15% Growth", PlanetType.TUNDRA, RaceBonuses(combat = 0.15, shieldBonus = 0.15, growth = -0.15), nameDe = null, prosDe = "+15% Kampf & +15% Schilds", consDe = "-15% Wachstum"),
                SubspeciesTrait("vlk_herald", "Star Heralds", "+20% Culture & +15 Diplomacy", "-10% Production", PlanetType.TERRAN, RaceBonuses(culture = 0.20, diplomacy = 15, production = -0.10), nameDe = null, prosDe = "+20% Kultur & +15 Diplomatie", consDe = "-10% Prod.uktion")
            )
        ),
        RaceId.SYNAPSE_HIVE to RaceTrait(
            id = RaceId.SYNAPSE_HIVE,
            name = "Synapse Biomech Hive",
            adjective = "Synapse",
            leader = "Overmind Nexus-9",
            category = RaceCategory.SEMI_MECHANICAL,
            colorHex = 0xFF10B981,
            description = "Organic brains wired into cybernetic drones, uniting rapid growth with precision targeting.",
            nameDe = "Synapse-Biomech-Schwarm",
            descriptionDe = "Organische Gehirne, vernetzt mit kybernetischen Drohnen – vereinen schnelles Wachstum mit Präzisionszielung.",
            bonuses = RaceBonuses(growth = 0.20, research = 0.15, production = 0.10, diplomacy = -15),
            subspecies = listOf(
                SubspeciesTrait("syn_drone", "Worker Drones", "+20% Production & +10% Growth", "-15% Culture", PlanetType.ARID, RaceBonuses(production = 0.20, growth = 0.10, culture = -0.15), nameDe = null, prosDe = "+20% Prod.uktion & +10% Wachstum", consDe = "-15% Kultur"),
                SubspeciesTrait("syn_psilink", "Psi-Link Savants", "+20% Research & +15% Espionage", "+15% EMP Vulnerability", PlanetType.OCEAN, RaceBonuses(research = 0.20, espionageBonus = 0.15, empVulnerability = 0.15), nameDe = null, prosDe = "+20% Forschung & +15% Spionage", consDe = "+15% EMP-Anfälligkeit")
            )
        ),
        RaceId.TACHYON_CORSAIRS to RaceTrait(
            id = RaceId.TACHYON_CORSAIRS,
            name = "Tachyon Cyber-Corsairs",
            adjective = "Corsair",
            leader = "Captain Veyra Chrome",
            category = RaceCategory.SEMI_MECHANICAL,
            colorHex = 0xFFF43F5E,
            description = "Void-augmented raiders striking supply lines with cloaked scouts and black-market trade.",
            nameDe = "Tachyon-Cyber-Korsaren",
            descriptionDe = "Void-augmentierte Räuber, die Nachschublinien mit getarnten Aufklärern und Schwarzmarkthandel treffen.",
            bonuses = RaceBonuses(trade = 0.20, combat = 0.15, espionageBonus = 0.25, sensorBonus = 1),
            subspecies = listOf(
                SubspeciesTrait("tac_ghost", "Phase Raiders", "+25% Espionage & +15% Combat", "-20 Diplomacy", PlanetType.BARREN, RaceBonuses(espionageBonus = 0.25, combat = 0.15, diplomacy = -20), nameDe = null, prosDe = "+25% Spionage & +15% Kampf", consDe = "-20 Diplomatie"),
                SubspeciesTrait("tac_broker", "Freebooter Brokers", "+25% Trade", "-10% Shields", PlanetType.OCEAN, RaceBonuses(trade = 0.25, shieldBonus = -0.10), nameDe = null, prosDe = "+25% Handel", consDe = "-10% Schilds")
            )
        ),
        RaceId.XENO_GRAFT to RaceTrait(
            id = RaceId.XENO_GRAFT,
            name = "Xeno-Graft Directorate",
            adjective = "Grafted",
            leader = "Chief Surgeon Vex",
            category = RaceCategory.SEMI_MECHANICAL,
            colorHex = 0xFF8B5CF6,
            description = "Flesh-and-chrome geneticists adapting seamlessly to toxic worlds through synthetic organs.",
            nameDe = "Xeno-Graft-Direktorium",
            descriptionDe = "Fleisch-und-Chrom-Genetiker, die sich durch synthetische Organe nahtlos an Giftwelten anpassen.",
            bonuses = RaceBonuses(growth = 0.20, research = 0.15, shieldBonus = 0.10),
            subspecies = listOf(
                SubspeciesTrait("xeno_titan", "Titan Splicers", "+20% Combat & +10% Prod", "-15% Diplomacy", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, production = 0.10, diplomacy = -15), nameDe = null, prosDe = "+20% Kampf & +10% Prod.", consDe = "-15% Diplomatie"),
                SubspeciesTrait("xeno_synth", "Bio-Circuit Guild", "+20% Research & -15% Upkeep", "-10% Combat", PlanetType.GAIA, RaceBonuses(research = 0.20, upkeepMod = -0.15, combat = -0.10), nameDe = null, prosDe = "+20% Forschung & -15% Unterhalt", consDe = "-10% Kampf")
            )
        ),
        RaceId.AURELIA_ARISTOCRACY to RaceTrait(
            id = RaceId.AURELIA_ARISTOCRACY,
            name = "Aurelia Gilded Cyborgs",
            adjective = "Aurelian",
            leader = "Grand Doge Aurelius",
            category = RaceCategory.SEMI_MECHANICAL,
            colorHex = 0xFFEAB308,
            description = "Immortal golden-plated nobles commanding boundless trade guilds and cultural dominance.",
            nameDe = "Aurelia-Vergoldete Cyborgs",
            descriptionDe = "Unsterbliche goldgepanzerte Adlige, die grenzenlose Handelsgilden und kulturelle Dominanz befehligen.",
            bonuses = RaceBonuses(trade = 0.30, culture = 0.25, diplomacy = 20, upkeepMod = 0.10),
            subspecies = listOf(
                SubspeciesTrait("aur_patron", "Artisan Patrons", "+25% Culture & +15% Research", "-15% Combat", PlanetType.GAIA, RaceBonuses(culture = 0.25, research = 0.15, combat = -0.15), nameDe = null, prosDe = "+25% Kultur & +15% Forschung", consDe = "-15% Kampf"),
                SubspeciesTrait("aur_gilded", "Gilded Mercenaries", "+15% Combat & +20% Trade", "+20% Upkeep", PlanetType.TERRAN, RaceBonuses(combat = 0.15, trade = 0.20, upkeepMod = 0.20), nameDe = null, prosDe = "+15% Kampf & +20% Handel", consDe = "+20% Unterhalt")
            )
        ),
        RaceId.OBSIDIAN_WALKERS to RaceTrait(
            id = RaceId.OBSIDIAN_WALKERS,
            name = "Obsidian Mech-Ascetics",
            adjective = "Obsidian",
            leader = "Prelate Korr",
            category = RaceCategory.SEMI_MECHANICAL,
            colorHex = 0xFF78716C,
            description = "Stoic cyber-monks who trade bodily frailty for obsidian exoskeletons and zero upkeep.",
            nameDe = "Obsidian-Mech-Asketen",
            descriptionDe = "Stoische Cyber-Mönche, die körperliche Gebrechen gegen Obsidian-Exoskelette und null Unterhalt tauschen.",
            bonuses = RaceBonuses(upkeepMod = -0.25, shieldBonus = 0.20, production = 0.15),
            subspecies = listOf(
                SubspeciesTrait("obs_monk", "Silent Monolith", "+20% Research & -15% Upkeep", "-15% Growth", PlanetType.BARREN, RaceBonuses(research = 0.20, upkeepMod = -0.15, growth = -0.15), nameDe = null, prosDe = "+20% Forschung & -15% Unterhalt", consDe = "-15% Wachstum"),
                SubspeciesTrait("obs_templar", "Iron Templars", "+20% Combat & +10% Shields", "-15% Trade", PlanetType.ARID, RaceBonuses(combat = 0.20, shieldBonus = 0.10, trade = -0.15), nameDe = null, prosDe = "+20% Kampf & +10% Schilds", consDe = "-15% Handel")
            )
        ),

        // ==================== CUSTOM RACE TEMPLATE ====================
        RaceId.CUSTOM to RaceTrait(
            id = RaceId.CUSTOM,
            name = "Custom Empire",
            adjective = "Custom",
            leader = "Archon Lyra",
            category = RaceCategory.BIOLOGICAL,
            colorHex = 0xFF06B6D4,
            description = "Player-designed civilization assembled via the Custom Point-Buy Trait Matrix.",
            nameDe = "Eigenes Imperium",
            descriptionDe = "Spielerentworfene Zivilisation aus der Punktematrix für eigene Rasseneigenschaften.",
            bonuses = RaceBonuses(research = 0.10, production = 0.10)
        )
    )

    val RANDOM_EVENTS: List<RandomEvent> = listOf(
        RandomEvent(
            id = "event_boom",
            title = "Interstellar Economic Boom",
            description = "A surge in merchant activity across trade lanes injected 400 BC into your treasury.",
            titleDe = "Interstellarer Wirtschaftsboom",
            descriptionDe = "Eine Händlerschwemme auf den Handelsrouten spülte 400 BC in deine Schatzkammer.",
            effectType = RandomEventEffect.BONUS_BC,
            effectValue = 400
        ),
        RandomEvent(
            id = "event_breakthrough",
            title = "Ancient Precursor Cache",
            description = "Scout probes discovered a derelict precursor lab, boosting your active research by 250 RP.",
            titleDe = "Uralter Vorläufer-Schatz",
            descriptionDe = "Aufklärer entdeckten ein Vorläufer-Labor: +250 FP aktive Forschung.",
            effectType = RandomEventEffect.TECH_BOOST,
            effectValue = 250
        ),
        RandomEvent(
            id = "event_pirates",
            title = "Space Pirate Raid",
            description = "A rogue armada of deep-space marauders raided outer lanes, costing 75 BC in defense.",
            titleDe = "Überfall der Weltraumpiraten",
            descriptionDe = "Eine Raubarmada plünderte die äußeren Routen: 75 BC Verteidigungskosten.",
            effectType = RandomEventEffect.PIRATE_ATTACK,
            effectValue = 75
        ),
        RandomEvent(
            id = "event_comet",
            title = "Rich Mineral Comet Sighting",
            description = "A rare neutronium comet entered orbit, adding 200 BC in orbital mining yield.",
            titleDe = "Mineralreicher Komet",
            descriptionDe = "Ein seltener Neutronium-Komet trat in den Orbit: +200 BC durch Orbitbergbau.",
            effectType = RandomEventEffect.COMET_DISCOVERY,
            effectValue = 200
        ),
        RandomEvent(
            id = "event_alloys",
            title = "Derelict Fleet Salvage",
            description = "Recovery tugs dismantled a forgotten dreadnought hulk, yielding +90 Refined Alloys.",
            titleDe = "Wrackbergung einer Altflotte",
            descriptionDe = "Bergungsschlepper zerlegten ein vergessenes Dreadnought-Wrack: +90 Legierungen.",
            effectType = RandomEventEffect.ALLOY_CACHE,
            effectValue = 90
        ),
        RandomEvent(
            id = "event_antimatter",
            title = "Subspace Antimatter Surge",
            description = "Orbital collectors harvested a passing particle wake for +12 Antimatter Pods.",
            titleDe = "Subraum-Antimaterie-Welle",
            descriptionDe = "Orbitalsammler ernteten eine Teilchenwake: +12 Antimaterie-Pods.",
            effectType = RandomEventEffect.ANTIMATTER_SURGE,
            effectValue = 12
        ),
        RandomEvent(
            id = "event_plague",
            title = "Nebula Spore Outbreak",
            description = "Quarantine sweeps across outer colonies cost 60 BC in emergency medical containment.",
            titleDe = "Nebel-Sporenausbruch",
            descriptionDe = "Quarantänemaßnahmen in Außenkolonien: 60 BC Notfallmedizin.",
            effectType = RandomEventEffect.PLAGUE_OUTBREAK,
            effectValue = 60
        ),
        RandomEvent(
            id = "choice_precursor_ai",
            title = "Dormant Precursor AI Core",
            description = "Deep-core surveyors unearthed a sentient machine vault humming beneath an outer world.",
            titleDe = "Schlafender Vorläufer-KI-Kern",
            descriptionDe = "Tiefkern-Surveyoren fanden einen sentienten Maschinentresor unter einer Außenwelt.",
            effectType = RandomEventEffect.CHOICE_DILEMMA,
            effectValue = 0,
            choices = listOf(
                EventChoice("c_ai_link", "Integrate Neural Archives", "+260 Research RP, -10 Colony Morale", rpDelta = 260, moraleDelta = -10),
                EventChoice("c_ai_scrap", "Dismantle for Neutronium", "+140 Alloys & +150 BC", bcDelta = 150, alloysDelta = 140),
                EventChoice("c_ai_muse", "Enshrine as Cultural Relic", "+15 Colony Morale & +25 EP", moraleDelta = 15, epDelta = 25)
            )
        ),
        RandomEvent(
            id = "choice_refugee_convoy",
            title = "Nomadic Ark Fleet Arrives",
            description = "A damaged civilian convoy requests sanctuary in imperial space, offering star charts and engineers.",
            titleDe = "Nomadische Arkenflotte",
            descriptionDe = "Ein beschädigtes Zivilkonvoi bittet um Asyl und bietet Sternkarten und Ingenieure.",
            effectType = RandomEventEffect.CHOICE_DILEMMA,
            effectValue = 0,
            choices = listOf(
                EventChoice("c_ref_welcome", "Grant Imperial Sanctuary", "-100 BC, +120 RP & +10 Morale", bcDelta = -100, rpDelta = 120, moraleDelta = 10),
                EventChoice("c_ref_tax", "Enforce Transit Tariffs", "+280 BC, -8 Colony Morale", bcDelta = 280, moraleDelta = -8),
                EventChoice("c_ref_recruit", "Draft Into Shadow Intel", "+40 Espionage EP & +50 Alloys", epDelta = 40, alloysDelta = 50)
            )
        ),
        RandomEvent(
            id = "choice_solar_flare",
            title = "Hyper-Magnetic Solar Storm",
            description = "Unprecedented coronal ejections threaten orbital stations unless emergency countermeasures deploy.",
            titleDe = "Hyper-Magnetischer Sonnensturm",
            descriptionDe = "Ohnegleiche koronale Auswürfe bedrohen Orbitalstationen.",
            effectType = RandomEventEffect.CHOICE_DILEMMA,
            effectValue = 0,
            choices = listOf(
                EventChoice("c_sf_harvest", "Harvest Flare Energy", "+300 BC, -80 Alloys repair cost",
                labelDe = "Flare-Energie ernten",
                effectSummaryDe = "+300 BC, -80 Legierungen Reparatur", bcDelta = 300, alloysDelta = -80),
                EventChoice("c_sf_shield", "Brace Planetary Grids", "-90 BC, +10 Colony Morale",
                labelDe = "Planetare Netze koppeln",
                effectSummaryDe = "-90 BC, +10 Koloniemoral", bcDelta = -90, moraleDelta = 10)
            )
        )
    )

    val ARTIFACTS: List<ArtifactDef> = listOf(
        ArtifactDef("art_shieldgen", "Precursor Shield Matrix", "Vorlaeufer-Schildmatrix", "+15% shield capacity empire-wide.", "+15% Schildkapazitaet im ganzen Imperium."),
        ArtifactDef("art_warcode", "War Chronicle of Khad", "Kriegschronik von Khad", "+10% weapon damage empire-wide.", "+10% Waffenschaden im ganzen Imperium."),
        ArtifactDef("art_treasury", "Megacredit Hoard", "Megacredit-Hort", "Instant treasury windfall of +2000 BC.", "Sofortiger Schatz von +2000 BC."),
        ArtifactDef("art_factory", "Fabricator Manual", "Fabrikanten-Handbuch", "+10% production empire-wide.", "+10% Produktion im ganzen Imperium."),
        ArtifactDef("art_archive", "Archive of Ages", "Archiv der Zeitalter", "+10% research output empire-wide.", "+10% Forschungsertrag im ganzen Imperium."),
        ArtifactDef("art_seed", "Genesis Seed", "Genesis-Saatgut", "+5% population growth empire-wide.", "+5% Bevoelkerungswachstum im ganzen Imperium.")
    )

    /** Roadmap #27: names of installed mods (for the Codex mod list). */
    var installedModNames: List<String> = emptyList()
        private set

    /** Roadmap #27: mod packs replace entries by id or append new techs. */
    fun installModPacks(packs: List<ModPack>) {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        installedModNames = packs.map { it.modName }
        for (pack in packs) {
            if (pack.techs.isNotEmpty()) {
                val overrides = pack.techs.associateBy { it.id }
                val merged = TECHNOLOGIES.map { overrides[it.id] ?: it } +
                    pack.techs.filter { pt -> TECHNOLOGIES.none { it.id == pt.id } }
                TECHNOLOGIES = merged
            }
            if (pack.buildings.isNotEmpty()) {
                val overrides = pack.buildings.associateBy { it.id }
                val merged = BUILDINGS.mapValues { overrides[it.key] ?: it.value } +
                    pack.buildings.filterNot { BUILDINGS.containsKey(it.id) }.associateBy { it.id }
                BUILDINGS = merged
            }
        }
    }

    var TECHNOLOGIES: List<TechItem> = listOf(
        TechItem("comp_1", "Positronic Computer", TechCategory.COMPUTERS, 1, 50, "Advanced processing cores for targeting and guidance.", emptyList(), TechUnlocks(shipComponent = "comp_basic"), nameDe = "Positronenrechner", descriptionDe = "Fortschrittliche Rechenkerne fuer Zielung und Navigation."),
        TechItem("comp_2", "Subspace Scanner", TechCategory.COMPUTERS, 2, 120, "Long-range sensors revealing Fog of War & Spy Academies.", listOf("comp_1"), TechUnlocks(building = BuildingType.DEEP_SPACE_SCANNER, hull = HullSize.SCIENCE_VESSEL), nameDe = "Subraum-Scanner", descriptionDe = "Langstrecken-Sensoren: Nebel des Krieges und Spionageschulen."),
        TechItem("comp_2b", "Cybernetic Trade Ledger", TechCategory.COMPUTERS, 2, 120, "Algorithmic galactic trade optimization hubs.", listOf("comp_1"), TechUnlocks(building = BuildingType.TRADE_EXCHANGE), nameDe = "Kybernetisches Handelsbuch", descriptionDe = "Algorithmische Handelsoptimierungs-Zentren."),
        TechItem("comp_3", "Quantum AI Matrix", TechCategory.COMPUTERS, 3, 300, "Autonomous battlefield AI & cloak emitters.", listOf("comp_2"), TechUnlocks(shipComponent = "comp_quantum", building = BuildingType.SPY_ACADEMY), nameDe = "Quanten-KI-Matrix", descriptionDe = "Autonome Gefechts-KI und Tarnungsemitter."),

        TechItem("const_1", "Automated Factories", TechCategory.CONSTRUCTION, 1, 40, "Robotic assembly lines boosting industrial output.", emptyList(), TechUnlocks(building = BuildingType.FACTORY), nameDe = "Automatisierte Fabriken", descriptionDe = "Robotische Montagestrassen fuer Industrieoutput."),
        TechItem("const_2", "Orbital Shipyard", TechCategory.CONSTRUCTION, 2, 110, "Space docks accelerating warship production.", listOf("const_1"), TechUnlocks(building = BuildingType.ORBITAL_SHIPYARD), nameDe = "Orbitale Werft", descriptionDe = "Weltraumdocks beschleunigen den Kriegsschiffbau."),
        TechItem("const_2b", "Heavy Alloy Smelting", TechCategory.CONSTRUCTION, 2, 110, "High-density ore smelters fueling Dreadnoughts.", listOf("const_1"), TechUnlocks(building = BuildingType.ALLOY_FOUNDRY), nameDe = "Schwere Legierungsschmelze", descriptionDe = "Hochdichte Erzschmelzen fuer Dreadnoughts."),
        TechItem("const_3", "Neutronium Armor", TechCategory.CONSTRUCTION, 3, 250, "Ultra-dense molecular armor & Imperial Dreadnought hulls.", listOf("const_2"), TechUnlocks(shipComponent = "armor_neutronium", hull = HullSize.DREADNOUGHT), nameDe = "Neutronium-Panzerung", descriptionDe = "Ultra-dichte Molekularpanzerung und Imperiale Dreadnought-Ruempfe."),
        TechItem("hull_adv", "Advanced Hull Frames", TechCategory.CONSTRUCTION, 4, 900, "Reinforced spaceframes unlock Heavy (Mk II) hull variants of all combat hulls.", listOf("const_3"), nameDe = "Verstaerkte Raumrahmen", descriptionDe = "Verstaerkte Raumrahmen schalten alle Mk-II-Rumpfvarianten frei."),
        TechItem("hull_nova", "Nova Hull Lattices", TechCategory.CONSTRUCTION, 7, 2600, "Exotic lattice matrices unlock Nova (Mk III) hull variants of all combat hulls.", listOf("hull_adv"), nameDe = "Nova-Rumpfgitter", descriptionDe = "Exotische Gittermatrizen schalten alle Mk-III-Rumpfvarianten frei."),

        TechItem("field_1", "Deflector Shields", TechCategory.FORCE_FIELDS, 1, 60, "Electromagnetic energy barrier deflecting incoming energy bolts.", emptyList(), TechUnlocks(shipComponent = "shield_deflector", building = BuildingType.PLANETARY_SHIELD), nameDe = "Deflektor-Schilde", descriptionDe = "Elektromagnetische Energieschilde gegen feindliche Salven."),
        TechItem("field_2", "Class III Shield", TechCategory.FORCE_FIELDS, 2, 150, "Heavy multi-layered shielding.", listOf("field_1"), TechUnlocks(shipComponent = "shield_class3"), nameDe = "Klasse-III-Schild", descriptionDe = "Schwere mehrschichtige Abschirmung."),
        TechItem("field_2b", "Point-Defense Flak Matrix", TechCategory.FORCE_FIELDS, 2, 150, "Intercepts enemy volleys & phase torpedoes.", listOf("field_1"), TechUnlocks(shipComponent = "spec_pd"), nameDe = "Nahabwehr-Flakmatrix", descriptionDe = "Fingt feindliche Salven und Phasentorpedos ab."),
        TechItem("field_3", "Planetary Dissolver Shield", TechCategory.FORCE_FIELDS, 3, 350, "Impenetrable planetary defense shield & EMP emitters.", listOf("field_2"), TechUnlocks(shipComponent = "spec_emp"), nameDe = "Planetarer Dissolver-Schild", descriptionDe = "Undurchdringlicher Planetarschild und EMP-Emitter."),

        TechItem("planet_1", "Controlled Atmosphere", TechCategory.PLANETOLOGY, 1, 50, "Atmospheric domes allowing colonization & Hydroponics.", emptyList(), TechUnlocks(building = BuildingType.HYDROPONICS_FARM), nameDe = "Kontrollierte Atmosphaere", descriptionDe = "Atmosphaerenkuppeln: Kolonisierung und Hydroponik."),
        TechItem("planet_2", "Ecology Restoration", TechCategory.PLANETOLOGY, 2, 120, "Unlocks Ecology Purifiers to eliminate industrial pollution.", listOf("planet_1"), TechUnlocks(building = BuildingType.ECOLOGY_PURIFIER), nameDe = "Oekologie-Restauration", descriptionDe = "Schaltet Oekologie-Reiniger gegen Industriemuell frei."),
        TechItem("planet_3", "Gaia Terraforming", TechCategory.PLANETOLOGY, 3, 280, "Reshape barren or volcanic worlds into lush Terran & Gaia gardens.", listOf("planet_2"), TechUnlocks(building = BuildingType.CULTURAL_CENTER), nameDe = "Gaia-Terraforming", descriptionDe = "Verwandelt Oed- und Vulkanwelten in gruenende Gaerten."),
        TechItem("planet_4", "Bio-Synthetic Ascension", TechCategory.PLANETOLOGY, 4, 460, "Pinnacle genetics & synthetic longevity adding +25% empire morale.", listOf("planet_3"), nameDe = "Bio-Synthetischer Aufstieg", descriptionDe = "Spitzengenetik: +25% Imperiumsmoral."),

        TechItem("prop_1", "Nuclear Engines", TechCategory.PROPULSION, 1, 40, "Reliable sublight and warp drives for star system transit.", emptyList(), TechUnlocks(shipComponent = "engine_nuclear"), nameDe = "Nukleare Antriebe", descriptionDe = "Zuverlaessige Antriebe fuer Systemtransit."),
        TechItem("prop_2", "Subspace Interdriver", TechCategory.PROPULSION, 2, 110, "Faster warp corridors cutting inter-system travel times.", listOf("prop_1"), TechUnlocks(shipComponent = "engine_subspace"), nameDe = "Subraum-Interantrieb", descriptionDe = "Schnellere Warp-Korridore verkuerzen Reisezeiten."),
        TechItem("prop_3", "Hyper-Drive Core", TechCategory.PROPULSION, 3, 270, "Instantaneous fold-space propulsion across the galaxy.", listOf("prop_2"), TechUnlocks(shipComponent = "engine_hyper"), nameDe = "Hyperantriebs-Kern", descriptionDe = "Sofortige Faltraum-Propulsion ueber die Galaxie."),

        TechItem("weap_1", "Laser Beam", TechCategory.WEAPONS, 1, 45, "Focused beam energy weapon standard for corvette defense.", emptyList(), TechUnlocks(shipComponent = "weapon_laser"), nameDe = "Laserstrahl", descriptionDe = "Fokussierter Energiestrahl als Standardbewaffnung."),
        TechItem("weap_2", "Plasma Torpedoes", TechCategory.WEAPONS, 2, 130, "Self-guided energetic plasma warheads punching through armor.", listOf("weap_1"), TechUnlocks(shipComponent = "weapon_plasma"), nameDe = "Plasmatorpedos", descriptionDe = "Selbstlenkende Plasmakoepfe durchschlagen Panzer."),
        TechItem("weap_2b", "Subspace Tractor Beam", TechCategory.WEAPONS, 2, 130, "Captures fleeing hulls & boosts boarding strikes.", listOf("weap_1"), TechUnlocks(shipComponent = "spec_tractor"), nameDe = "Subraum-Traktorstrahl", descriptionDe = "Fingt fliehende Ruempfe und staerkt Entertrupps."),
        TechItem("weap_3", "Death Ray Disruptor", TechCategory.WEAPONS, 3, 320, "Devastating focal disintegration beam & Orbital Bombs.", listOf("weap_2"), TechUnlocks(shipComponent = "weapon_deathray"), nameDe = "Todesstrahl-Disruptor", descriptionDe = "Vernichtender Disintegrationsstrahl und Orbit-Bomben."),

        TechItem("mega_1", "Megastructure Engineering", TechCategory.MEGASTRUCTURES, 3, 500, "Enables Dyson Spheres, Ring Worlds, and Science Nexuses.", listOf("const_3", "field_3"), TechUnlocks(megastructure = MegastructureType.DYSON_SPHERE), nameDe = "Megastruktur-Ingenieurwesen", descriptionDe = "Dyson-Sphaeren, Ringwelten und Wissenschafts-Nexusse."),
        TechItem("mega_2", "Galactic Ascension Synthesis", TechCategory.MEGASTRUCTURES, 4, 750, "Unlocks Supreme Hegemon Science Victory upon Nexus completion.", listOf("mega_1", "planet_4"), TechUnlocks(megastructure = MegastructureType.SCIENCE_NEXUS), nameDe = "Galaktische Aufstiegssynthese", descriptionDe = "Wissenschafts-Sieg durch Nexus-Vollendung."),
            TechItem("comp_4", "Neural Administration", TechCategory.COMPUTERS, 4, 1800, "Economy and administration doctrine.", listOf("comp_3"), nameDe = "Neurale Verwaltung", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("comp_5", "Quantum Analytics", TechCategory.COMPUTERS, 4, 1800, "Economy and administration doctrine. Effect: +10% research output.", listOf("comp_4"), nameDe = "Quantenanalyse", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +10% Forschungsertrag."),
            TechItem("comp_6", "Predictive Logistics", TechCategory.COMPUTERS, 4, 1800, "Economy and administration doctrine.", listOf("comp_5"), nameDe = "Praediktive Logistik", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("comp_7", "Self-Optimizing Code", TechCategory.COMPUTERS, 4, 1800, "Economy and administration doctrine.", listOf("comp_6"), nameDe = "Selbstoptimierender Code", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("comp_8", "Logistics Oracle", TechCategory.COMPUTERS, 5, 2600, "Economy and administration doctrine.", listOf("comp_7"), nameDe = "Logistik-Orakel", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("comp_9", "Synthetic Intuition", TechCategory.COMPUTERS, 5, 2600, "Economy and administration doctrine. Effect: +10% research output.", listOf("comp_8"), nameDe = "Synthetische Intuition", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +10% Forschungsertrag."),
            TechItem("comp_10", "Empire Dataweb", TechCategory.COMPUTERS, 5, 2600, "Economy and administration doctrine. Effect: +10% trade income.", listOf("comp_9"), nameDe = "Imperiums-Datennetz", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +10% Handelseinkommen."),
            TechItem("comp_11", "Oracle Mainframe", TechCategory.COMPUTERS, 5, 2600, "Economy and administration doctrine.", listOf("comp_10"), nameDe = "Orakel-Mainframe", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("comp_12", "Ascendant Intelligence", TechCategory.COMPUTERS, 6, 3600, "Economy and administration doctrine.", listOf("comp_11"), nameDe = "Aufsteigende Intelligenz", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("comp_13", "Battle Forecast AI", TechCategory.COMPUTERS, 6, 3600, "Warfare and security doctrine. Effect: +8% weapon damage.", listOf("comp_12"), nameDe = "Gefechtsprognose-KI", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +8% Waffenschaden."),
            TechItem("comp_14", "Tactical Simulacra", TechCategory.COMPUTERS, 6, 3600, "Warfare and security doctrine.", listOf("comp_13"), nameDe = "Taktische Simulacra", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("comp_15", "Signal Intrusion Suite", TechCategory.COMPUTERS, 6, 3600, "Warfare and security doctrine.", listOf("comp_14"), nameDe = "Signalintrusions-Suite", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("comp_16", "Deep Signals", TechCategory.COMPUTERS, 6, 3600, "Warfare and security doctrine. Effect: +15% espionage progress.", listOf("comp_15"), nameDe = "Tiefensignale", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +15% Spionage-Fortschritt."),
            TechItem("comp_17", "Counter-Intel Mesh", TechCategory.COMPUTERS, 7, 5000, "Warfare and security doctrine.", listOf("comp_16"), nameDe = "Gegenspionage-Masche", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("comp_18", "Cyber Sabotage Doctrine", TechCategory.COMPUTERS, 7, 5000, "Warfare and security doctrine.", listOf("comp_17"), nameDe = "Cyber-Sabotage-Doktrin", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("comp_19", "Battlefield Telepathy Net", TechCategory.COMPUTERS, 7, 5000, "Warfare and security doctrine.", listOf("comp_18"), nameDe = "Gefechts-Telepathie-Netz", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("comp_20", "War Oracle", TechCategory.COMPUTERS, 7, 5000, "Warfare and security doctrine. Effect: +8% weapon damage.", listOf("comp_19"), nameDe = "Kriegs-Orakel", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +8% Waffenschaden."),
            TechItem("comp_21", "Optical Computing", TechCategory.COMPUTERS, 8, 6800, "Foundational science doctrine.", listOf("comp_20"), nameDe = "Optisches Rechnen", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("comp_22", "Quantum Lattice CPUs", TechCategory.COMPUTERS, 8, 6800, "Foundational science doctrine.", listOf("comp_21"), nameDe = "Quanten-Gitter-CPUs", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("comp_23", "Bio-Digital Fusion", TechCategory.COMPUTERS, 8, 6800, "Foundational science doctrine.", listOf("comp_22"), nameDe = "Bio-Digitale Fusion", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("comp_24", "Tachyon Cognition", TechCategory.COMPUTERS, 8, 6800, "Foundational science doctrine.", listOf("comp_23"), nameDe = "Tachyon-Kognition", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("comp_25", "Dimensional Matrices", TechCategory.COMPUTERS, 9, 9000, "Foundational science doctrine.", listOf("comp_24"), nameDe = "Dimensionale Matrizen", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("comp_26", "Chrono-Computation", TechCategory.COMPUTERS, 9, 9000, "Foundational science doctrine.", listOf("comp_25"), nameDe = "Chrono-Berechnung", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("comp_27", "Probabilistic Oracles", TechCategory.COMPUTERS, 9, 9000, "Foundational science doctrine.", listOf("comp_26"), nameDe = "Probabilistische Orakel", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("comp_28", "Mind-Machine Continuum", TechCategory.COMPUTERS, 9, 9000, "Foundational science doctrine.", listOf("comp_27"), nameDe = "Geist-Maschine-Kontinuum", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("comp_29", "Transcendent Code", TechCategory.COMPUTERS, 9, 9000, "Foundational science doctrine.", listOf("comp_28"), nameDe = "Transzendenter Code", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_4", "Nano-Assembly", TechCategory.CONSTRUCTION, 4, 1800, "Economy and administration doctrine. Effect: +10% production.", listOf("const_3"), nameDe = "Nano-Montage", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +10% Produktion."),
            TechItem("const_5", "Orbital Logistics", TechCategory.CONSTRUCTION, 4, 1800, "Economy and administration doctrine. Effect: +10% production.", listOf("const_4"), nameDe = "Orbitale Logistik", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +10% Produktion."),
            TechItem("const_6", "Robotic Yards", TechCategory.CONSTRUCTION, 4, 1800, "Economy and administration doctrine.", listOf("const_5"), nameDe = "Roboterwerften", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("const_7", "Modular Megaframes", TechCategory.CONSTRUCTION, 4, 1800, "Economy and administration doctrine.", listOf("const_6"), nameDe = "Modulare Megarahmen", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("const_8", "Gravitic Scaffolds", TechCategory.CONSTRUCTION, 5, 2600, "Economy and administration doctrine.", listOf("const_7"), nameDe = "Gravitationstraeger", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("const_9", "Automated Mining Rigs", TechCategory.CONSTRUCTION, 5, 2600, "Economy and administration doctrine.", listOf("const_8"), nameDe = "Automatische Bergbaurigger", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("const_10", "Deep Core Taps", TechCategory.CONSTRUCTION, 5, 2600, "Economy and administration doctrine.", listOf("const_9"), nameDe = "Tiefkern-Anzapfungen", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("const_11", "Planetary Foundry Grid", TechCategory.CONSTRUCTION, 5, 2600, "Economy and administration doctrine. Effect: +10% production.", listOf("const_10"), nameDe = "Planetare Gießerei-Matrix", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +10% Produktion."),
            TechItem("const_12", "Infinity Foundries", TechCategory.CONSTRUCTION, 6, 3600, "Economy and administration doctrine.", listOf("const_11"), nameDe = "Unendlichkeits-Giessereien", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("const_13", "Reinforced Trilarium", TechCategory.CONSTRUCTION, 6, 3600, "Warfare and security doctrine.", listOf("const_12"), nameDe = "Verstaerktes Trilarium", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("const_14", "Ablative Carbide", TechCategory.CONSTRUCTION, 6, 3600, "Warfare and security doctrine. Effect: +10% ground defense.", listOf("const_13"), nameDe = "Ablatives Karbid", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +10% Bodenverteidigung."),
            TechItem("const_15", "Crystalline Armor", TechCategory.CONSTRUCTION, 6, 3600, "Warfare and security doctrine.", listOf("const_14"), nameDe = "Kristalline Panzerung", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("const_16", "Neutronium Forges", TechCategory.CONSTRUCTION, 6, 3600, "Warfare and security doctrine. Effect: +10% ground defense.", listOf("const_15"), nameDe = "Neutronium-Schmelzen", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +10% Bodenverteidigung."),
            TechItem("const_17", "Self-Repairing Hulls", TechCategory.CONSTRUCTION, 7, 5000, "Warfare and security doctrine. Effect: +10% ground defense.", listOf("const_16"), nameDe = "Selbstreparierende Rumpfe", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +10% Bodenverteidigung."),
            TechItem("const_18", "Dense Composite Plating", TechCategory.CONSTRUCTION, 7, 5000, "Warfare and security doctrine.", listOf("const_17"), nameDe = "Dichte Kompositpanzerung", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("const_19", "Reactive Armor Weave", TechCategory.CONSTRUCTION, 7, 5000, "Warfare and security doctrine.", listOf("const_18"), nameDe = "Reaktive Panzerwirkung", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("const_20", "Monomolecular Layers", TechCategory.CONSTRUCTION, 7, 5000, "Warfare and security doctrine.", listOf("const_19"), nameDe = "Monomolekulare Schichten", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("const_21", "Zero-G Construction", TechCategory.CONSTRUCTION, 8, 6800, "Foundational science doctrine.", listOf("const_20"), nameDe = "Schwerelose Bauweise", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_22", "Fusion-Forges", TechCategory.CONSTRUCTION, 8, 6800, "Foundational science doctrine.", listOf("const_21"), nameDe = "Fusions-Giessereien", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_23", "Antimatter Containment", TechCategory.CONSTRUCTION, 8, 6800, "Foundational science doctrine.", listOf("const_22"), nameDe = "Antimaterie-Behaelter", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_24", "Stellar Scaffolding", TechCategory.CONSTRUCTION, 8, 6800, "Foundational science doctrine.", listOf("const_23"), nameDe = "Stellare Gerueste", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_25", "Molecular Riveters", TechCategory.CONSTRUCTION, 9, 9000, "Foundational science doctrine.", listOf("const_24"), nameDe = "Molekulare Nietwerke", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_26", "Industrial Teleporters", TechCategory.CONSTRUCTION, 9, 9000, "Foundational science doctrine.", listOf("const_25"), nameDe = "Industrielle Teleporter", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_27", "Quantum Assembly Lines", TechCategory.CONSTRUCTION, 9, 9000, "Foundational science doctrine.", listOf("const_26"), nameDe = "Quanten-Montagestrassen", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_28", "Matter Compilers", TechCategory.CONSTRUCTION, 9, 9000, "Foundational science doctrine.", listOf("const_27"), nameDe = "Materie-Compiler", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("const_29", "Planetary Transformers", TechCategory.CONSTRUCTION, 9, 9000, "Foundational science doctrine.", listOf("const_28"), nameDe = "Planetare Transformer", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("field_4", "Dispersion Fields", TechCategory.FORCE_FIELDS, 4, 1800, "Economy and administration doctrine.", listOf("field_3"), nameDe = "Dispersionsfelder", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("field_5", "Refractive Barriers", TechCategory.FORCE_FIELDS, 4, 1800, "Economy and administration doctrine. Effect: +20% shield capacity.", listOf("field_4"), nameDe = "Refraktive Barrieren", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +20% Schildkapazitaet."),
            TechItem("field_6", "Harmonic Shielding", TechCategory.FORCE_FIELDS, 4, 1800, "Economy and administration doctrine. Effect: +20% shield capacity.", listOf("field_5"), nameDe = "Harmonische Schilde", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +20% Schildkapazitaet."),
            TechItem("field_7", "Multiphase Barriers", TechCategory.FORCE_FIELDS, 4, 1800, "Economy and administration doctrine.", listOf("field_6"), nameDe = "Multiphasen-Barrieren", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("field_8", "Resonant Deflectors", TechCategory.FORCE_FIELDS, 5, 2600, "Economy and administration doctrine.", listOf("field_7"), nameDe = "Resonanz-Deflektoren", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("field_9", "Polarized Arcs", TechCategory.FORCE_FIELDS, 5, 2600, "Economy and administration doctrine.", listOf("field_8"), nameDe = "Polarisierte Boegen", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("field_10", "Amplified Emitters", TechCategory.FORCE_FIELDS, 5, 2600, "Economy and administration doctrine. Effect: +20% shield capacity.", listOf("field_9"), nameDe = "Verstaerkte Emitter", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +20% Schildkapazitaet."),
            TechItem("field_11", "Adaptive Shield Matrices", TechCategory.FORCE_FIELDS, 5, 2600, "Economy and administration doctrine.", listOf("field_10"), nameDe = "Adaptive Schildmatrizen", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("field_12", "Omega Barrier Grid", TechCategory.FORCE_FIELDS, 6, 3600, "Economy and administration doctrine.", listOf("field_11"), nameDe = "Omega-Barrieregitter", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("field_13", "Defense Net Uplink", TechCategory.FORCE_FIELDS, 6, 3600, "Warfare and security doctrine.", listOf("field_12"), nameDe = "Verteidigungsnetz-Uplink", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("field_14", "Fortress Shielding", TechCategory.FORCE_FIELDS, 6, 3600, "Warfare and security doctrine.", listOf("field_13"), nameDe = "Festungsschilde", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("field_15", "Planetary Barriers", TechCategory.FORCE_FIELDS, 6, 3600, "Warfare and security doctrine.", listOf("field_14"), nameDe = "Planetare Barrieren", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("field_16", "Aegis Harmonics", TechCategory.FORCE_FIELDS, 6, 3600, "Warfare and security doctrine.", listOf("field_15"), nameDe = "Aegis-Harmonik", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("field_17", "Bastion Emitters", TechCategory.FORCE_FIELDS, 7, 5000, "Warfare and security doctrine.", listOf("field_16"), nameDe = "Bastion-Emitter", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("field_18", "Citadel Fields", TechCategory.FORCE_FIELDS, 7, 5000, "Warfare and security doctrine.", listOf("field_17"), nameDe = "Zitadellen-Felder", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("field_19", "Bulwark Resonators", TechCategory.FORCE_FIELDS, 7, 5000, "Warfare and security doctrine.", listOf("field_18"), nameDe = "Bollwerk-Resonatoren", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("field_20", "Immovable Aegis", TechCategory.FORCE_FIELDS, 7, 5000, "Warfare and security doctrine.", listOf("field_19"), nameDe = "Unbewegliche Aegis", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("field_21", "Graviton Walls", TechCategory.FORCE_FIELDS, 8, 6800, "Foundational science doctrine. Effect: +20% shield capacity.", listOf("field_20"), nameDe = "Gravitonwaende", descriptionDe = "Grundlagenwissenschaft. Wirkung: +20% Schildkapazitaet."),
            TechItem("field_22", "Phased Deflectors", TechCategory.FORCE_FIELDS, 8, 6800, "Foundational science doctrine.", listOf("field_21"), nameDe = "Phasen-Deflektoren", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("field_23", "Biometric Field Sync", TechCategory.FORCE_FIELDS, 8, 6800, "Foundational science doctrine.", listOf("field_22"), nameDe = "Biometrischer Feld-Sync", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("field_24", "Spatial Anchors", TechCategory.FORCE_FIELDS, 8, 6800, "Foundational science doctrine.", listOf("field_23"), nameDe = "Raumanker", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("field_25", "Null-Point Shields", TechCategory.FORCE_FIELDS, 9, 9000, "Foundational science doctrine.", listOf("field_24"), nameDe = "Nullpunkt-Schilde", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("field_26", "Entropy Bleed Barriers", TechCategory.FORCE_FIELDS, 9, 9000, "Foundational science doctrine.", listOf("field_25"), nameDe = "Entropie-Barrieren", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("field_27", "Vacuum Lattices", TechCategory.FORCE_FIELDS, 9, 9000, "Foundational science doctrine.", listOf("field_26"), nameDe = "Vakuum-Gitter", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("field_28", "Quantum Void Shields", TechCategory.FORCE_FIELDS, 9, 9000, "Foundational science doctrine.", listOf("field_27"), nameDe = "Quanten-Void-Schilde", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("field_29", "Absolute Barrier", TechCategory.FORCE_FIELDS, 9, 9000, "Foundational science doctrine.", listOf("field_28"), nameDe = "Absolute Barriere", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_5", "Eco-Symbiosis", TechCategory.PLANETOLOGY, 4, 1800, "Economy and administration doctrine. Effect: +5% population growth.", listOf("planet_4"), nameDe = "Oeko-Symbiose", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +5% Bevoelkerungswachstum."),
            TechItem("planet_6", "Cloning Vats", TechCategory.PLANETOLOGY, 4, 1800, "Economy and administration doctrine. Effect: +5% population growth.", listOf("planet_5"), nameDe = "Klonierungsbecken", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +5% Bevoelkerungswachstum."),
            TechItem("planet_7", "Hydroponic Towers", TechCategory.PLANETOLOGY, 4, 1800, "Economy and administration doctrine.", listOf("planet_6"), nameDe = "Hydroponik-Tuerme", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("planet_8", "Weather Control", TechCategory.PLANETOLOGY, 4, 1800, "Economy and administration doctrine.", listOf("planet_7"), nameDe = "Wetterkontrolle", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("planet_9", "Deep Ecology", TechCategory.PLANETOLOGY, 5, 2600, "Economy and administration doctrine. Effect: -20% pollution.", listOf("planet_8"), nameDe = "Tiefe Oekologie", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: -20% Verschmutzung."),
            TechItem("planet_10", "Bio-Ascension", TechCategory.PLANETOLOGY, 5, 2600, "Economy and administration doctrine.", listOf("planet_9"), nameDe = "Bio-Aufstieg", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("planet_11", "Universal Symbionts", TechCategory.PLANETOLOGY, 5, 2600, "Economy and administration doctrine.", listOf("planet_10"), nameDe = "Universelle Symbionten", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("planet_12", "Genesis Spores", TechCategory.PLANETOLOGY, 5, 2600, "Economy and administration doctrine.", listOf("planet_11"), nameDe = "Genesis-Sporen", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("planet_13", "Living Planets", TechCategory.PLANETOLOGY, 6, 3600, "Economy and administration doctrine.", listOf("planet_12"), nameDe = "Lebende Welten", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("planet_14", "Advanced Terraforming", TechCategory.PLANETOLOGY, 6, 3600, "Warfare and security doctrine.", listOf("planet_13"), nameDe = "Fortgeschrittenes Terraforming", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("planet_15", "Atmospheric Sculptors", TechCategory.PLANETOLOGY, 6, 3600, "Warfare and security doctrine.", listOf("planet_14"), nameDe = "Atmosphaeren-Bildner", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("planet_16", "Crust Re Architects", TechCategory.PLANETOLOGY, 6, 3600, "Warfare and security doctrine.", listOf("planet_15"), nameDe = "Krustenneu-Gestalter", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("planet_17", "Core Stabilizers", TechCategory.PLANETOLOGY, 6, 3600, "Warfare and security doctrine.", listOf("planet_16"), nameDe = "Kern-Stabilisatoren", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("planet_18", "Ocean Generators", TechCategory.PLANETOLOGY, 7, 5000, "Warfare and security doctrine.", listOf("planet_17"), nameDe = "Ozean-Generatoren", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("planet_19", "Magnetic Field Weavers", TechCategory.PLANETOLOGY, 7, 5000, "Warfare and security doctrine.", listOf("planet_18"), nameDe = "Magnetfeld-Weber", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("planet_20", "Tectonic Dampers", TechCategory.PLANETOLOGY, 7, 5000, "Warfare and security doctrine.", listOf("planet_19"), nameDe = "Tektonik-Daempfer", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("planet_21", "World Engineers", TechCategory.PLANETOLOGY, 7, 5000, "Warfare and security doctrine.", listOf("planet_20"), nameDe = "Welten-Ingenieure", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("planet_22", "Bacterial Mining", TechCategory.PLANETOLOGY, 8, 6800, "Foundational science doctrine.", listOf("planet_21"), nameDe = "Bakterien-Bergbau", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_23", "Photosynthetic Skin", TechCategory.PLANETOLOGY, 8, 6800, "Foundational science doctrine.", listOf("planet_22"), nameDe = "Photosynthese-Haut", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_24", "Fungal Networks", TechCategory.PLANETOLOGY, 8, 6800, "Foundational science doctrine.", listOf("planet_23"), nameDe = "Pilz-Netzwerke", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_25", "Gene Orchards", TechCategory.PLANETOLOGY, 8, 6800, "Foundational science doctrine.", listOf("planet_24"), nameDe = "Genen-Plantagen", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_26", "Ecosystem Architecting", TechCategory.PLANETOLOGY, 9, 9000, "Foundational science doctrine.", listOf("planet_25"), nameDe = "Oekosystem-Architektur", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_27", "Immortality Strain", TechCategory.PLANETOLOGY, 9, 9000, "Foundational science doctrine.", listOf("planet_26"), nameDe = "Unsterblichkeits-Stamm", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_28", "Planetary Consciousness", TechCategory.PLANETOLOGY, 9, 9000, "Foundational science doctrine.", listOf("planet_27"), nameDe = "Planetares Bewusstsein", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_29", "Biosphere Ascendance", TechCategory.PLANETOLOGY, 9, 9000, "Foundational science doctrine.", listOf("planet_28"), nameDe = "Biosphaeren-Aufstieg", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("planet_30", "Gaia Completion", TechCategory.PLANETOLOGY, 9, 9000, "Foundational science doctrine.", listOf("planet_29"), nameDe = "Gaia-Vollendung", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("prop_4", "Subspace Commerce Routes", TechCategory.PROPULSION, 4, 1800, "Economy and administration doctrine. Effect: +10% trade income.", listOf("prop_3"), nameDe = "Subraum-Handelsrouten", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +10% Handelseinkommen."),
            TechItem("prop_5", "Ion Drive Refit", TechCategory.PROPULSION, 4, 1800, "Economy and administration doctrine.", listOf("prop_4"), nameDe = "Ionenantriebs-Nachruestung", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("prop_6", "Fusion Torch Upgrade", TechCategory.PROPULSION, 4, 1800, "Economy and administration doctrine.", listOf("prop_5"), nameDe = "Fusionsschleier-Upgrade", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("prop_7", "Inertial Dampeners", TechCategory.PROPULSION, 4, 1800, "Economy and administration doctrine.", listOf("prop_6"), nameDe = "Traegheits-Daempfer", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("prop_8", "Slipstream Harnessing", TechCategory.PROPULSION, 5, 2600, "Economy and administration doctrine.", listOf("prop_7"), nameDe = "Slipstream-Nutzung", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("prop_9", "Warp Interdictors", TechCategory.PROPULSION, 5, 2600, "Economy and administration doctrine.", listOf("prop_8"), nameDe = "Warp-Interzeptoren", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("prop_10", "Ram-Scoop Arrays", TechCategory.PROPULSION, 5, 2600, "Economy and administration doctrine.", listOf("prop_9"), nameDe = "Ram-Scoop-Arrays", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("prop_11", "Hyperspace Corridors", TechCategory.PROPULSION, 5, 2600, "Economy and administration doctrine.", listOf("prop_10"), nameDe = "Hyperraum-Korridore", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("prop_12", "Antimatter Drives", TechCategory.PROPULSION, 6, 3600, "Warfare and security doctrine.", listOf("prop_11"), nameDe = "Antimaterie-Antriebe", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("prop_13", "Photon Thrusters", TechCategory.PROPULSION, 6, 3600, "Warfare and security doctrine.", listOf("prop_12"), nameDe = "Photonen-Schubwerke", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("prop_14", "Singularity Cores", TechCategory.PROPULSION, 6, 3600, "Warfare and security doctrine.", listOf("prop_13"), nameDe = "Singularitaets-Kerne", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("prop_15", "Zero-Point Propulsion", TechCategory.PROPULSION, 6, 3600, "Warfare and security doctrine.", listOf("prop_14"), nameDe = "Nullpunkt-Antriebe", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("prop_16", "Tachyon Sail Arrays", TechCategory.PROPULSION, 7, 5000, "Warfare and security doctrine.", listOf("prop_15"), nameDe = "Tachyon-Segel-Arrays", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("prop_17", "Wormhole Harnessing", TechCategory.PROPULSION, 7, 5000, "Warfare and security doctrine.", listOf("prop_16"), nameDe = "Wurmloch-Nutzung", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("prop_18", "Trans-Warp Navigators", TechCategory.PROPULSION, 7, 5000, "Warfare and security doctrine.", listOf("prop_17"), nameDe = "Trans-Warp-Navigatoren", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("prop_19", "Rift Skimmers", TechCategory.PROPULSION, 7, 5000, "Warfare and security doctrine.", listOf("prop_18"), nameDe = "Riff-Skimmer", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("prop_20", "Long-Range Sensors", TechCategory.PROPULSION, 8, 6800, "Foundational science doctrine. Effect: +1 sensor range.", listOf("prop_19"), nameDe = "Langstrecken-Sensoren", descriptionDe = "Grundlagenwissenschaft. Wirkung: +1 Sensorreichweite."),
            TechItem("prop_21", "Deep Space Scanners", TechCategory.PROPULSION, 8, 6800, "Foundational science doctrine.", listOf("prop_20"), nameDe = "Tiefraum-Scanner", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("prop_22", "Predictive Navigation", TechCategory.PROPULSION, 8, 6800, "Foundational science doctrine.", listOf("prop_21"), nameDe = "Praediktive Navigation", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("prop_23", "Gravity Well Mappers", TechCategory.PROPULSION, 8, 6800, "Foundational science doctrine.", listOf("prop_22"), nameDe = "Gravitationswellen-Kartierer", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("prop_24", "Subspace Beacons", TechCategory.PROPULSION, 9, 9000, "Foundational science doctrine.", listOf("prop_23"), nameDe = "Subraum-Baken", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("prop_25", "Fleet Sync Drives", TechCategory.PROPULSION, 9, 9000, "Foundational science doctrine.", listOf("prop_24"), nameDe = "Flotten-Sync-Antriebe", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("prop_26", "Dimensional Slipspace", TechCategory.PROPULSION, 9, 9000, "Foundational science doctrine.", listOf("prop_25"), nameDe = "Dimensionaler Schlupfraum", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("prop_27", "Event Horizon Riders", TechCategory.PROPULSION, 9, 9000, "Foundational science doctrine.", listOf("prop_26"), nameDe = "Ereignishorizont-Reiter", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("prop_28", "Galactic Expressways", TechCategory.PROPULSION, 9, 9000, "Foundational science doctrine.", listOf("prop_27"), nameDe = "Galaktische Autobahnen", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("weap_4", "Targeting Overdrive", TechCategory.WEAPONS, 4, 1800, "Economy and administration doctrine. Effect: +8% weapon damage.", listOf("weap_3"), nameDe = "Ziel-Ubersteuerung", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +8% Waffenschaden."),
            TechItem("weap_5", "Mass Drivers II", TechCategory.WEAPONS, 4, 1800, "Economy and administration doctrine.", listOf("weap_4"), nameDe = "Massentreiber II", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("weap_6", "Heavy Plasma Lances", TechCategory.WEAPONS, 4, 1800, "Economy and administration doctrine. Effect: +8% weapon damage.", listOf("weap_5"), nameDe = "Schwere Plasmalanzen", descriptionDe = "Wirtschafts- und Verwaltungslehre. Wirkung: +8% Waffenschaden."),
            TechItem("weap_7", "Pulse Cannons", TechCategory.WEAPONS, 4, 1800, "Economy and administration doctrine.", listOf("weap_6"), nameDe = "Impulskanonen", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("weap_8", "Exotic Munitions", TechCategory.WEAPONS, 5, 2600, "Economy and administration doctrine.", listOf("weap_7"), nameDe = "Exotische Munition", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("weap_9", "Scatter Pack Batteries", TechCategory.WEAPONS, 5, 2600, "Economy and administration doctrine.", listOf("weap_8"), nameDe = "Streuverbund-Batterien", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("weap_10", "Focused Beam Arrays", TechCategory.WEAPONS, 5, 2600, "Economy and administration doctrine.", listOf("weap_9"), nameDe = "Fokussierte Strahl-Arrays", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("weap_11", "Mauler Cannons", TechCategory.WEAPONS, 5, 2600, "Economy and administration doctrine.", listOf("weap_10"), nameDe = "Schlachter-Kanonen", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("weap_12", "Graviton Cannons", TechCategory.WEAPONS, 6, 3600, "Warfare and security doctrine. Effect: +8% weapon damage.", listOf("weap_11"), nameDe = "Gravitonkanonen", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +8% Waffenschaden."),
            TechItem("weap_13", "Ion Distorters", TechCategory.WEAPONS, 6, 3600, "Warfare and security doctrine. Effect: +8% weapon damage.", listOf("weap_12"), nameDe = "Ion-Verzerrer", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +8% Waffenschaden."),
            TechItem("weap_14", "Neutron Blasters", TechCategory.WEAPONS, 6, 3600, "Warfare and security doctrine. Effect: +8% weapon damage.", listOf("weap_13"), nameDe = "Neutronenblaster", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +8% Waffenschaden."),
            TechItem("weap_15", "Stream Projectors", TechCategory.WEAPONS, 6, 3600, "Warfare and security doctrine.", listOf("weap_14"), nameDe = "Strom-Projektoren", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("weap_16", "Arc Emitter Upgrades", TechCategory.WEAPONS, 7, 5000, "Warfare and security doctrine.", listOf("weap_15"), nameDe = "Bogen-Emitter-Upgrades", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("weap_17", "Coherent Superbeams", TechCategory.WEAPONS, 7, 5000, "Warfare and security doctrine.", listOf("weap_16"), nameDe = "Koharente Superstrahlen", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("weap_18", "Phased Disruptors", TechCategory.WEAPONS, 7, 5000, "Warfare and security doctrine.", listOf("weap_17"), nameDe = "Phasen-Stoerer", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("weap_19", "Death Ray Prototypes", TechCategory.WEAPONS, 7, 5000, "Warfare and security doctrine.", listOf("weap_18"), nameDe = "Todesstrahl-Prototypen", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("weap_20", "Merculite Refits", TechCategory.WEAPONS, 8, 6800, "Foundational science doctrine.", listOf("weap_19"), nameDe = "Merculit-Nachruestungen", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("weap_21", "Heavy Missile Racks", TechCategory.WEAPONS, 8, 6800, "Foundational science doctrine.", listOf("weap_20"), nameDe = "Schwere Raketen-Racks", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("weap_22", "Mirv Warheads", TechCategory.WEAPONS, 8, 6800, "Foundational science doctrine.", listOf("weap_21"), nameDe = "MIRV-Sprengkoepfe", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("weap_23", "Point Defense Upgrades", TechCategory.WEAPONS, 8, 6800, "Foundational science doctrine.", listOf("weap_22"), nameDe = "Nahbereichs-Upgrades", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("weap_24", "Torpedo Dispersion", TechCategory.WEAPONS, 9, 9000, "Foundational science doctrine.", listOf("weap_23"), nameDe = "Torpedo-Dispersionszuege", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("weap_25", "Plasma Torpedoes", TechCategory.WEAPONS, 9, 9000, "Foundational science doctrine. Effect: +8% weapon damage.", listOf("weap_24"), nameDe = "Plasmatorpedos", descriptionDe = "Grundlagenwissenschaft. Wirkung: +8% Waffenschaden."),
            TechItem("weap_26", "Stellar Converter Shells", TechCategory.WEAPONS, 9, 9000, "Foundational science doctrine.", listOf("weap_25"), nameDe = "Sternwandler-Geschosse", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("weap_27", "Herald of Oblivion", TechCategory.WEAPONS, 9, 9000, "Foundational science doctrine.", listOf("weap_26"), nameDe = "Vorbote des Verderbens", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_3", "Grand Gate Nexus", TechCategory.MEGASTRUCTURES, 4, 1800, "Economy and administration doctrine.", listOf("mega_2"), nameDe = "Grosses Tor-Nexus", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_4", "Dyson Spine", TechCategory.MEGASTRUCTURES, 4, 1800, "Economy and administration doctrine.", listOf("mega_3"), nameDe = "Dyson-Wirbelsaeule", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_5", "Science Nexus Prime", TechCategory.MEGASTRUCTURES, 4, 1800, "Economy and administration doctrine.", listOf("mega_4"), nameDe = "Wissenschafts-Nexus Prime", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_6", "Titan Works", TechCategory.MEGASTRUCTURES, 4, 1800, "Economy and administration doctrine.", listOf("mega_5"), nameDe = "Titan-Werke", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_7", "Observatory Array", TechCategory.MEGASTRUCTURES, 5, 2600, "Economy and administration doctrine.", listOf("mega_6"), nameDe = "Observatoriums-Array", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_8", "Trade Galleria", TechCategory.MEGASTRUCTURES, 5, 2600, "Economy and administration doctrine.", listOf("mega_7"), nameDe = "Handels-Galleria", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_9", "Salvage Yards", TechCategory.MEGASTRUCTURES, 5, 2600, "Economy and administration doctrine.", listOf("mega_8"), nameDe = "Bergungswerften", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_10", "Colossus Cradle", TechCategory.MEGASTRUCTURES, 5, 2600, "Economy and administration doctrine.", listOf("mega_9"), nameDe = "Koloss-Wiege", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_11", "Star Loom", TechCategory.MEGASTRUCTURES, 6, 3600, "Economy and administration doctrine.", listOf("mega_10"), nameDe = "Sternen-Webstuhl", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_12", "Gaia Foundry", TechCategory.MEGASTRUCTURES, 6, 3600, "Economy and administration doctrine.", listOf("mega_11"), nameDe = "Gaia-Giesserei", descriptionDe = "Wirtschafts- und Verwaltungslehre."),
            TechItem("mega_13", "Deep Space Citadel", TechCategory.MEGASTRUCTURES, 6, 3600, "Warfare and security doctrine.", listOf("mega_12"), nameDe = "Tiefraum-Zitadelle", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_14", "Hyperlane Stabilizers", TechCategory.MEGASTRUCTURES, 6, 3600, "Warfare and security doctrine.", listOf("mega_13"), nameDe = "Hyperlane-Stabilisatoren", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_15", "Nebula Refineries", TechCategory.MEGASTRUCTURES, 6, 3600, "Warfare and security doctrine.", listOf("mega_14"), nameDe = "Nebel-Raffinerien", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_16", "Quantum Fabricators", TechCategory.MEGASTRUCTURES, 6, 3600, "Warfare and security doctrine.", listOf("mega_15"), nameDe = "Quanten-Fabrikanten", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_17", "Orion Reliquary", TechCategory.MEGASTRUCTURES, 7, 5000, "Warfare and security doctrine.", listOf("mega_16"), nameDe = "Orion-Reliquiar", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_18", "Precursor Beacon", TechCategory.MEGASTRUCTURES, 7, 5000, "Warfare and security doctrine.", listOf("mega_17"), nameDe = "Vorlaeufer-Bake", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_19", "Void Pylons", TechCategory.MEGASTRUCTURES, 7, 5000, "Warfare and security doctrine.", listOf("mega_18"), nameDe = "Void-Pylonen", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_20", "Grand Archive", TechCategory.MEGASTRUCTURES, 7, 5000, "Warfare and security doctrine.", listOf("mega_19"), nameDe = "Grosses Archiv", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_21", "Solar Harness", TechCategory.MEGASTRUCTURES, 8, 6800, "Warfare and security doctrine.", listOf("mega_20"), nameDe = "Solar-Spanner", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_22", "Rift Anchor", TechCategory.MEGASTRUCTURES, 8, 6800, "Warfare and security doctrine.", listOf("mega_21"), nameDe = "Riss-Anker", descriptionDe = "Kriegs- und Sicherheitslehre."),
            TechItem("mega_23", "Ascension Spire", TechCategory.MEGASTRUCTURES, 8, 6800, "Foundational science doctrine.", listOf("mega_22"), nameDe = "Aufstiegs-Spitze", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_24", "Galactic University", TechCategory.MEGASTRUCTURES, 8, 6800, "Foundational science doctrine.", listOf("mega_23"), nameDe = "Galaktische Universitaet", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_25", "War Foundry Prime", TechCategory.MEGASTRUCTURES, 8, 6800, "Foundational science doctrine.", listOf("mega_24"), nameDe = "Kriegs-Giesserei Prime", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_26", "Sanctuary Ring", TechCategory.MEGASTRUCTURES, 8, 6800, "Foundational science doctrine.", listOf("mega_25"), nameDe = "Zufluchts-Ring", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_27", "Infinity Vault", TechCategory.MEGASTRUCTURES, 9, 9000, "Foundational science doctrine.", listOf("mega_26"), nameDe = "Unendlichkeits-Tresor", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_28", "Reality Anchor", TechCategory.MEGASTRUCTURES, 9, 9000, "Foundational science doctrine.", listOf("mega_27"), nameDe = "Realitaets-Anker", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_29", "Eternity Engine", TechCategory.MEGASTRUCTURES, 9, 9000, "Foundational science doctrine.", listOf("mega_28"), nameDe = "Ewigkeits-Maschine", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_30", "Cosmic Keystone", TechCategory.MEGASTRUCTURES, 9, 9000, "Foundational science doctrine.", listOf("mega_29"), nameDe = "Kosmischer Schlussstein", descriptionDe = "Grundlagenwissenschaft."),
            TechItem("mega_31", "Harmonic Convergence", TechCategory.MEGASTRUCTURES, 9, 9000, "Foundational science doctrine. Effect: unifies all megastructure output.", listOf("mega_30"), nameDe = "Harmonische Konvergenz", descriptionDe = "Grundlagenwissenschaft. Wirkung: vereint alle Megastruktur-Ertraege."),
            TechItem("prop_29", "Interspecies Trade Lanes", TechCategory.PROPULSION, 9, 9000, "Foundational science doctrine. Effect: +10% trade income.", listOf("prop_28"), nameDe = "Interspezies-Handelsrouten", descriptionDe = "Grundlagenwissenschaft. Wirkung: +10% Handelseinkommen."),
            TechItem("prop_30", "Trans-Galactic Express", TechCategory.PROPULSION, 9, 9000, "Foundational science doctrine. Effect: +1 sensor range.", listOf("prop_29"), nameDe = "Trans-Galaktischer Express", descriptionDe = "Grundlagenwissenschaft. Wirkung: +1 Sensorreichweite."),
            TechItem("weap_28", "Nova Lance Array", TechCategory.WEAPONS, 9, 9000, "Warfare and security doctrine. Effect: +8% weapon damage.", listOf("weap_27"), nameDe = "Nova-Lanzen-Array", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +8% Waffenschaden."),
            TechItem("weap_29", "Omega Warheads", TechCategory.WEAPONS, 9, 9000, "Warfare and security doctrine. Effect: +8% weapon damage.", listOf("weap_28"), nameDe = "Omega-Sprengkoepfe", descriptionDe = "Kriegs- und Sicherheitslehre. Wirkung: +8% Waffenschaden."),
            TechItem("const_31", "War Academy Doctrine", TechCategory.CONSTRUCTION, 7, 3600, "Warfare and security doctrine. Unlocks the War Academy building (+25% garrison).", listOf("const_13"), nameDe = "Kriegsakademie-Doktrin", descriptionDe = "Kriegs- und Sicherheitslehre. Schaltet die Kriegsakademie frei (+25% Garnison)."),
            TechItem("planet_31", "Trophy Gardens", TechCategory.PLANETOLOGY, 7, 3600, "Foundational science doctrine. Celebrates conquests, boosting colony morale.", listOf("planet_21"), nameDe = "Trophaeen-Gaerten", descriptionDe = "Grundlagenwissenschaft. Feiert Eroberungen und staerkt die Kolonialmoral."),
    )

    var BUILDINGS: Map<BuildingType, Building> = mapOf(
        BuildingType.FACTORY to Building(BuildingType.FACTORY, "Robotic Factory", 95, 2, BuildingOutputBonus(production = 8), "Increases industrial manufacturing output of the colony.", nameDe = "Roboterfabrik", descriptionDe = "Erhoeht den industriellen Output der Kolonie."),
        BuildingType.ALLOY_FOUNDRY to Building(BuildingType.ALLOY_FOUNDRY, "Alloy Smelter Foundry", 110, 2, BuildingOutputBonus(production = 4, alloys = 12), "Refines ore into Alloys (+12 Alloys/turn) for warship hulls.", nameDe = "Legierungsschmelze", descriptionDe = "Verhuettet Erz zu Legierungen (+12/Runde)."),
        BuildingType.ORBITAL_SHIPYARD to Building(BuildingType.ORBITAL_SHIPYARD, "Orbital Shipyard", 170, 4, BuildingOutputBonus(production = 14, alloys = 6), "Orbital dockyards accelerating starship construction.", requiredTechId = "const_2", nameDe = "Orbitale Werft", descriptionDe = "Weltraumdocks beschleunigen den Kriegsschiffbau."),
        BuildingType.RESEARCH_LAB to Building(BuildingType.RESEARCH_LAB, "Research Laboratory", 115, 3, BuildingOutputBonus(research = 12), "Generates advanced scientific research points per turn.", nameDe = "Forschungslabor", descriptionDe = "Labor-Module steigern den Forschungsertrag."),
        BuildingType.CULTURAL_CENTER to Building(BuildingType.CULTURAL_CENTER, "Cultural Holo-Center", 130, 2, BuildingOutputBonus(culture = 18), "Broadcasts imperial art, expanding cultural borders & morale.", nameDe = "Kulturzentrum", descriptionDe = "Hebt Moral und kulturellen Einfluss der Kolonie."),
        BuildingType.TRADE_EXCHANGE to Building(BuildingType.TRADE_EXCHANGE, "Interstellar Trade Exchange", 150, 2, BuildingOutputBonus(trade = 28), "Boosts merchant shipping and galactic taxation revenue.", nameDe = "Handelsboerse", descriptionDe = "Zentrale fuer galaktische Handelskontrakte."),
        BuildingType.DEEP_SPACE_SCANNER to Building(BuildingType.DEEP_SPACE_SCANNER, "Deep Space Scanner Array", 180, 3, BuildingOutputBonus(sensor = 5), "Reveals Fog of War & detects cloaked fleets.", requiredTechId = "comp_2", nameDe = "Tiefraum-Scanner", descriptionDe = "Erweitert die Sensorreichweite der Kolonie erheblich."),
        BuildingType.PLANETARY_SHIELD to Building(BuildingType.PLANETARY_SHIELD, "Planetary Shield Generator", 230, 5, BuildingOutputBonus(shield = 60), "Protects surface population from orbital bombardment.", requiredTechId = "field_1", nameDe = "Planetarschild", descriptionDe = "Schuetzt die Kolonie vor Bombardement und Invasionsbeschuss."),
        BuildingType.MISSILE_BASE to Building(BuildingType.MISSILE_BASE, "Surface Missile Base", 140, 3, BuildingOutputBonus(shield = 30), "Automated ground-to-orbit defense missile battery.", nameDe = "Raketenbasis", descriptionDe = "Orbitale Raketenbatterie fuer die Planetarverteidigung."),
        BuildingType.HYDROPONICS_FARM to Building(BuildingType.HYDROPONICS_FARM, "Hydroponics Biodome", 80, 1, BuildingOutputBonus(food = 10), "Produces abundant sustenance to support biological growth.", nameDe = "Hydroponik-Farm", descriptionDe = "Nahrungsproduktion ohne Ackerflaeche."),
        BuildingType.ECOLOGY_PURIFIER to Building(BuildingType.ECOLOGY_PURIFIER, "Atmospheric Purifier", 120, 2, BuildingOutputBonus(cleanup = 12, food = 4), "Eliminates industrial pollution (-12 Pollution/turn) & boosts morale.", requiredTechId = "planet_2", nameDe = "Oekologie-Reiniger", descriptionDe = "Baut industrielle Verschmutzung ab."),
        BuildingType.SPY_ACADEMY to Building(BuildingType.SPY_ACADEMY, "Imperial Shadow Academy", 160, 3, BuildingOutputBonus(espionage = 12), "Trains covert operatives (+12 EP/turn) for espionage missions.", requiredTechId = "comp_3", nameDe = "Schatten-Akademie", descriptionDe = "Bildet Geheimagenten aus (+12 EP/Runde)."),
        BuildingType.MILITARY_ACADEMY to Building(BuildingType.MILITARY_ACADEMY, "War Academy", 180, 2, BuildingOutputBonus(), "Elite drill instructors: +25% garrison troops on this colony (roadmap #11).", requiredTechId = "const_31", nameDe = "Kriegsakademie", descriptionDe = "Eliteausbildung: +25% Garnison dieser Kolonie."),
        BuildingType.DEEP_CORE_MINE to Building(BuildingType.DEEP_CORE_MINE, "Deep Core Mine", 150, 2, BuildingOutputBonus(alloys = 4), "Strips the planetary core for +4 alloys/turn. Requires RICH or ULTRA_RICH deposits.", requiredTechId = "const_2b", nameDe = "Tiefkern-Mine", descriptionDe = "Tiefkern-Foerderung: +4 Legierungen/Runde."),
        BuildingType.WORMHOLE_GATE to Building(BuildingType.WORMHOLE_GATE, "Wormhole Gate", 400, 1, BuildingOutputBonus(), "Fleets jump between your gates in a single turn (roadmap #10).", requiredTechId = "prop_11", nameDe = "Wurmloch-Tor", descriptionDe = "Flotten springen zwischen eigenen Toren in einer Runde."),
        // Roadmap 5.6: racial colony buildings — race-gated (no tech gate), early but pricey.
        BuildingType.TERRAN_CHARTER_HALL to Building(BuildingType.TERRAN_CHARTER_HALL, "Charter Embassy", 140, 2, BuildingOutputBonus(trade = 18, culture = 10), "Terran diplomatic hub: merchant charters and galactic prestige under one roof.", requiredRace = RaceId.TERRAN, nameDe = "Charta-Botschaft", descriptionDe = "Terranische Diplomatiezentrale: Handelscharta und galaktisches Prestige."),
        BuildingType.MECHANOID_FORGE_CORE to Building(BuildingType.MECHANOID_FORGE_CORE, "Cybertronic Assembly Core", 170, 3, BuildingOutputBonus(production = 12), "Mechanoid production nexus: self-optimizing assembly lines that never idle.", requiredRace = RaceId.MECHANOID, nameDe = "Kybertronischer Montagekern", descriptionDe = "Mechanoide Produktionszentrale: selbstoptimierende Montagelinien ohne Stillstand."),
        BuildingType.PSILON_ARCHIVE_MATRIX to Building(BuildingType.PSILON_ARCHIVE_MATRIX, "Cognitive Archive", 160, 2, BuildingOutputBonus(research = 16), "Psilon thought-lattice storing every research insight of the Technocracy.", requiredRace = RaceId.PSILON, nameDe = "Kognitiv-Archiv", descriptionDe = "Psilon-Gedankengitter, das jede Forschungseinsicht der Technokratie speichert."),
        BuildingType.KLACKON_HIVE_WARRENS to Building(BuildingType.KLACKON_HIVE_WARRENS, "Hive Warrens", 130, 2, BuildingOutputBonus(production = 8, food = 8), "Klackon brood tunnels: countless workers toiling in perfect unison.", requiredRace = RaceId.KLACKON, nameDe = "Brutstollen", descriptionDe = "Klackon-Brutgaenge: unzaehlige Arbeiter schuften in perfekter Eintracht."),
        BuildingType.SILICOID_CRYSTAL_FOUNDRY to Building(BuildingType.SILICOID_CRYSTAL_FOUNDRY, "Crystal Foundry", 150, 2, BuildingOutputBonus(alloys = 10), "Silicoid lithovores grow refined alloys straight from the living rock.", requiredRace = RaceId.SILICOID, nameDe = "Kristallgiesserei", descriptionDe = "Silicoid-Lithovoren zuechten reine Legierungen direkt aus dem lebendigen Gestein."),
        BuildingType.DRACONIS_PYRE_CITADEL to Building(BuildingType.DRACONIS_PYRE_CITADEL, "Pyre Citadel", 160, 3, BuildingOutputBonus(alloys = 6, shield = 25), "Draconian fortress-furnace: forges warship plate beneath flame-batteries.", requiredRace = RaceId.DRACONIS, nameDe = "Pyra-Zitadelle", descriptionDe = "Draconische Festungsessen: schmiedet Panzerplatten unter Flammenbatterien."),
        BuildingType.ZEEDIAN_TELEPATH_SPIRE to Building(BuildingType.ZEEDIAN_TELEPATH_SPIRE, "Telepath Spire", 150, 2, BuildingOutputBonus(espionage = 12), "Zeedian mind-choir listens in on every rival thought on the continent.", requiredRace = RaceId.ZEEDIAN, nameDe = "Telepathen-Turm", descriptionDe = "Zeedianischer Gedankenchor belauscht jede fremde Regung auf dem Kontinent."),
        BuildingType.ORION_GUILD_EXCHANGE to Building(BuildingType.ORION_GUILD_EXCHANGE, "Guild Exchange Hall", 150, 2, BuildingOutputBonus(trade = 24), "Syndicate guild floor where smuggled cargo becomes clean MegaCredits.", requiredRace = RaceId.ORION_SYNDICATE, nameDe = "Gilden-Boersen-Halle", descriptionDe = "Syndikats-Gildenboden: geschmuggelte Fracht wird hier zu sauberen MegaCredits."),
        BuildingType.SYLVARI_BIO_GARDEN to Building(BuildingType.SYLVARI_BIO_GARDEN, "Bio-Garden", 130, 1, BuildingOutputBonus(food = 12, cleanup = 6), "Sylvari living canopy: fragrant blooms feed the populace and scrub the air.", requiredRace = RaceId.SYLVARI, nameDe = "Bio-Garten", descriptionDe = "Sylvarisches Lebendach: duftende Bluete nahren die Bevoelkerung und reinigen die Luft."),
        BuildingType.AETHERION_ABYSS_LAB to Building(BuildingType.AETHERION_ABYSS_LAB, "Abyssal Laboratory", 150, 2, BuildingOutputBonus(research = 10, shield = 15), "Aetherion trench-science vault humming with harmonic shield resonance.", requiredRace = RaceId.AETHERION, nameDe = "Tiefsee-Labor", descriptionDe = "Aetherionisches Grabenlabor, erfuellt von harmonischer Schildresonanz."),
        BuildingType.VESPERA_SHADOW_ROOST to Building(BuildingType.VESPERA_SHADOW_ROOST, "Shadow Roost", 150, 2, BuildingOutputBonus(espionage = 14), "Vesperan night-perch from which winged spies slip into rival vaults.", requiredRace = RaceId.VESPERA, nameDe = "Schattenhorst", descriptionDe = "Vesperanische Nachtstatio, von der gefluegelte Spione in fremde Tresore gleiten."),
        BuildingType.SOLARIX_CORONA_CATHEDRAL to Building(BuildingType.SOLARIX_CORONA_CATHEDRAL, "Corona Cathedral", 140, 1, BuildingOutputBonus(culture = 20), "Solarix sun-choir radiates majestic culture across the sector.", requiredRace = RaceId.SOLARIX, nameDe = "Korona-Kathedrale", descriptionDe = "Solarix-Sonnenchor: majestaetische Kultur strahlt ueber den Sektor."),
        BuildingType.MYKORRHIZA_SPORE_NODE to Building(BuildingType.MYKORRHIZA_SPORE_NODE, "Mycelium Spore Node", 120, 1, BuildingOutputBonus(food = 8, cleanup = 8), "Mykorrhiza fruiting body: feeds colonies and filters toxic residue.", requiredRace = RaceId.MYKORRHIZA, nameDe = "Myzel-Sporenknoten", descriptionDe = "Mykorrhiza-Fruchtkoerper: ernaehrt Kolonien und filtert giftige Rueckstaende."),
        BuildingType.KAELOR_PACK_LODGE to Building(BuildingType.KAELOR_PACK_LODGE, "Pack Lodge", 130, 1, BuildingOutputBonus(food = 10, production = 4), "Kaelor hunting lodges feed the clans and tan their legendary gear.", requiredRace = RaceId.KAELOR, nameDe = "Rudel-Lodge", descriptionDe = "Kaelor-Jagdhuette ernaehrt die Clans und gerbt ihre legendaere Ausruestung."),
        BuildingType.IGNIS_MAGMA_FORGE to Building(BuildingType.IGNIS_MAGMA_FORGE, "Magma Forge", 150, 3, BuildingOutputBonus(alloys = 8, production = 5), "Ignis plasma-veins tap the mantle for blistering foundry heat.", requiredRace = RaceId.IGNIS, nameDe = "Magma-Schmiede", descriptionDe = "Ignis-Plasmaadern nutzen den Mantel fuer gluehende Giessereihitze."),
        BuildingType.CHRONOS_TEMPORAL_ENGINE to Building(BuildingType.CHRONOS_TEMPORAL_ENGINE, "Temporal Engine", 180, 2, BuildingOutputBonus(research = 18), "Chronos calculation orrery predicts tomorrow's breakthroughs today.", requiredRace = RaceId.CHRONOS_PRIME, nameDe = "Temporal-Maschine", descriptionDe = "Chronos-Rechenplanetarium sagt morgen Durchbrueche heute voraus."),
        BuildingType.AEGIS_BULWARK_GRID to Building(BuildingType.AEGIS_BULWARK_GRID, "Bulwark Grid", 170, 3, BuildingOutputBonus(shield = 45), "Aegis fortification lattice hardens the colony against any orbital strike.", requiredRace = RaceId.AEGIS_BASTION, nameDe = "Bollwerk-Gitter", descriptionDe = "Aegis-Befestigungsgitter haertet die Kolonie gegen jeden Orbitalschlag ab."),
        BuildingType.FERRUM_NANITE_YARD to Building(BuildingType.FERRUM_NANITE_YARD, "Nanite Fabrication Yard", 150, 2, BuildingOutputBonus(alloys = 12), "Ferrum grey-goo pools strip asteroids into finished alloy stock.", requiredRace = RaceId.FERRUM_SWARM, nameDe = "Nanit-Fertigungshof", descriptionDe = "Ferrum-Nanitschichten zerlegen Asteroiden in fertige Legierungen."),
        BuildingType.VALHALLA_WAR_SHRINE to Building(BuildingType.VALHALLA_WAR_SHRINE, "War Shrine", 170, 3, BuildingOutputBonus(alloys = 8, shield = 20), "Valhalla reliquary-crane consecrates battleship plate before launch.", requiredRace = RaceId.VALHALLA_ENGINES, nameDe = "Kriegsschrein", descriptionDe = "Valhalla-Reliquienkran weiht Panzerplatten vor dem Stapellauf."),
        BuildingType.ARCHIVIST_ZERO_VAULT to Building(BuildingType.ARCHIVIST_ZERO_VAULT, "Zero-Vault", 150, 2, BuildingOutputBonus(research = 8, culture = 12), "Archivist curated stacks catalog precursor relics for all to admire.", requiredRace = RaceId.ARCHIVIST_ZERO, nameDe = "Null-Archiv", descriptionDe = "Archivisten-Katalog: praekursorische Reliquien fuer alle bewunderbar katalogisiert."),
        BuildingType.HELIOS_PHOTON_LATTICE to Building(BuildingType.HELIOS_PHOTON_LATTICE, "Photon Lattice", 150, 1, BuildingOutputBonus(trade = 18), "Helios photovoltaic weave beams surplus power into trade-lane credit.", requiredRace = RaceId.HELIOS_AUTOMATA, nameDe = "Photonen-Gitter", descriptionDe = "Helios-Photovoltaikgewebe strahlt Ueberschussenergie in Handels-Credit um."),
        BuildingType.NEXIS_NEURAL_FOUNDRY to Building(BuildingType.NEXIS_NEURAL_FOUNDRY, "Neural Foundry", 170, 3, BuildingOutputBonus(production = 8, research = 8), "Nexis cyber-mind: modular factories that think while they toil.", requiredRace = RaceId.NEXIS_CYBORG, nameDe = "Neurale Giesserei", descriptionDe = "Nexis-Cybergeist: modulare Fabriken, die beim Arbeiten mitdenken."),
        BuildingType.VALKYRIA_CHAPTER_KEEP to Building(BuildingType.VALKYRIA_CHAPTER_KEEP, "Chapter Keep", 160, 2, BuildingOutputBonus(shield = 30), "Valkyria chapter-house: knightly discipline guards the colonial shieldwall.", requiredRace = RaceId.VALKYRIA_ORDER, nameDe = "Ordensfeste", descriptionDe = "Valkyria-Kapitelshaus: ritterliche Disziplin traegt die koloniale Schildmauer."),
        BuildingType.SYNAPSE_BIO_REACTOR to Building(BuildingType.SYNAPSE_BIO_REACTOR, "Synapse Bio-Reactor", 150, 2, BuildingOutputBonus(food = 10, espionage = 6), "Synapse neural tissue nurtures growth and whispers enemy secrets.", requiredRace = RaceId.SYNAPSE_HIVE, nameDe = "Synapsen-Bioreaktor", descriptionDe = "Synapsen-Nervengewebe foerdert Wachstum und raunt Feindgeheimnisse zu."),
        BuildingType.TACHYON_RAIDER_COVE to Building(BuildingType.TACHYON_RAIDER_COVE, "Raider Cove", 140, 2, BuildingOutputBonus(trade = 14, espionage = 8), "Tachyon smuggler berth fences hot cargo and taps black-market wires.", requiredRace = RaceId.TACHYON_CORSAIRS, nameDe = "Raeuberbucht", descriptionDe = "Tachyon-Schmugglerliegeplatz verschiebt Heiße Ware und tappt Schwarzmarktdraehte ab."),
        BuildingType.XENO_GRAFT_CLINIC to Building(BuildingType.XENO_GRAFT_CLINIC, "Graft Clinic", 140, 2, BuildingOutputBonus(cleanup = 8, food = 6), "Xeno-Graft chirurgeons rewrite colonists for toxic Eden worlds.", requiredRace = RaceId.XENO_GRAFT, nameDe = "Xeno-Graft-Klinik", descriptionDe = "Xeno-Graft-Chirurgen passen Kolonisten fuer giftige Edenwelten an."),
        BuildingType.AURELIA_GILDED_PALACE to Building(BuildingType.AURELIA_GILDED_PALACE, "Gilded Palace", 180, 3, BuildingOutputBonus(trade = 20, culture = 10), "Aurelia noble court: gilded salons where guild fortunes turn to fame.", requiredRace = RaceId.AURELIA_ARISTOCRACY, nameDe = "Vergoldeter Palast", descriptionDe = "Aurelia-Adelshof: vergoldete Salons, in denen Gildenvermoegen zu Ruhm wird."),
        BuildingType.OBSIDIAN_MONASTERY to Building(BuildingType.OBSIDIAN_MONASTERY, "Obsidian Monastery", 140, 1, BuildingOutputBonus(cleanup = 10, culture = 8), "Obsidian mech-ascetics meditate waste into stillness and quiet awe.", requiredRace = RaceId.OBSIDIAN_WALKERS, nameDe = "Obsidian-Kloster", descriptionDe = "Obsidian-Mechasketen meditieren Abfall zu Stille und stillem Ehrfurcht.")
    )

    val SHIP_HULLS: Map<HullSize, ShipHull> = mapOf(
        HullSize.SCOUT to ShipHull(HullSize.SCOUT, "Scout Corvette", 40, 15, 1, 4, 35, 3),
        HullSize.SCIENCE_VESSEL to ShipHull(HullSize.SCIENCE_VESSEL, "Science Explorer", 75, 25, 2, 5, 55, 4, isCivilian = true, requiredTechId = "comp_2"),
        HullSize.DESTROYER to ShipHull(HullSize.DESTROYER, "Destroyer", 90, 35, 2, 6, 80, 5),
        HullSize.CRUISER to ShipHull(HullSize.CRUISER, "Combat Cruiser", 170, 75, 4, 8, 160, 7),
        HullSize.BATTLESHIP to ShipHull(HullSize.BATTLESHIP, "Command Battleship", 330, 140, 7, 11, 320, 10),
        HullSize.DREADNOUGHT to ShipHull(HullSize.DREADNOUGHT, "Imperial Dreadnought", 580, 260, 12, 16, 600, 14, requiredTechId = "const_3"),
        HullSize.COLONY_SHIP to ShipHull(HullSize.COLONY_SHIP, "Colony Ark", 110, 40, 2, 3, 50, 2, isCivilian = true),
        HullSize.TRANSPORT_SHIP to ShipHull(HullSize.TRANSPORT_SHIP, "Troop Invasion Transport", 130, 45, 2, 4, 70, 3, isCivilian = true),

        // Roadmap 5.2: racial ship hulls — one signature hull per race (requiredRace-gated) with built-in bonuses.
        // Stats rule: copy of the base class, cost & alloyCost +15% (rounded up to the nearest 5), otherwise identical.
        HullSize.TERRAN_FLAGCRUISER to ShipHull(HullSize.TERRAN_FLAGCRUISER, "Charter Flagcruiser", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.TERRAN, bonusAttack = 2, bonusDefense = 2, bonusSpeed = 1, bonusDesc = "chartered versatility pays in every theater", bonusDescDe = "Charta-Vielseitigkeit zahlt sich in jedem Gefecht aus", nameDe = "Charta-Flaggkreuzer"),
        HullSize.MECHANOID_BULWARK to ShipHull(HullSize.MECHANOID_BULWARK, "Cybertronic Bulwark", 380, 165, 7, 11, 320, 10, requiredRace = RaceId.MECHANOID, bonusDefense = 6, bonusDesc = "self-optimizing armor matrix", bonusDescDe = "selbstoptimierende Panzermatrix", nameDe = "Kybertronisches Bollwerk"),
        HullSize.PSILON_LANCE to ShipHull(HullSize.PSILON_LANCE, "Cognitive Lance", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.PSILON, bonusAttack = 4, bonusDesc = "predictive targeting algorithms", bonusDescDe = "praediktive Zielalgorithmen", nameDe = "Kognitive Lanze"),
        HullSize.KLACKON_HIVE_BASTION to ShipHull(HullSize.KLACKON_HIVE_BASTION, "Hive Bastion", 380, 165, 7, 11, 320, 10, requiredRace = RaceId.KLACKON, bonusHp = 70, bonusDesc = "brood-built hull mass", bonusDescDe = "brutgezogene Rumpfmasse", nameDe = "Brut-Bastion"),
        HullSize.SILICOID_CRYSTAL_HULK to ShipHull(HullSize.SILICOID_CRYSTAL_HULK, "Crystalline Hulk", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.SILICOID, bonusHp = 90, bonusDesc = "grown from living rock", bonusDescDe = "aus lebendigem Gestein gewachsen", nameDe = "Kristallkoloss"),
        HullSize.DRACONIS_PYRE_DREAD to ShipHull(HullSize.DRACONIS_PYRE_DREAD, "Pyre Dreadnought", 670, 300, 12, 16, 600, 14, requiredTechId = "const_3", requiredRace = RaceId.DRACONIS, bonusAttack = 8, bonusDesc = "flame-battery broadsides", bonusDescDe = "Breitseiten der Flammenbatterien", nameDe = "Pyra-Dreadnought"),
        HullSize.ZEEDIAN_MINDSPIKE to ShipHull(HullSize.ZEEDIAN_MINDSPIKE, "Mindspike Corvette", 105, 45, 2, 6, 80, 5, requiredRace = RaceId.ZEEDIAN, bonusAttack = 3, bonusSpeed = 1, bonusDesc = "telepathic fire coordination", bonusDescDe = "telepathische Feuerkoordination", nameDe = "Gedankendorn-Korvette"),
        HullSize.SYNDICATE_CUTTER to ShipHull(HullSize.SYNDICATE_CUTTER, "Smuggler's Cutter", 105, 45, 2, 6, 80, 5, requiredRace = RaceId.ORION_SYNDICATE, bonusSpeed = 2, bonusDesc = "blockade-running hull lines", bonusDescDe = "blockadebrechende Rumpflinien", nameDe = "Schmuggler-Kutter"),
        HullSize.SYLVARI_CANOPY to ShipHull(HullSize.SYLVARI_CANOPY, "Living Canopy Ship", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.SYLVARI, bonusDefense = 2, bonusHp = 40, bonusDesc = "photosynthetic armor weave", bonusDescDe = "photosynthetisches Panzergewebe", nameDe = "Lebendiges Baldachin-Schiff"),
        HullSize.AETHERION_ABYSSAL to ShipHull(HullSize.AETHERION_ABYSSAL, "Abyssal Cruiser", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.AETHERION, bonusDefense = 4, bonusDesc = "harmonic resonance shielding", bonusDescDe = "harmonische Resonanzschilde", nameDe = "Tiefsee-Kreuzer"),
        HullSize.VESPERA_NIGHTWING to ShipHull(HullSize.VESPERA_NIGHTWING, "Nightwing Raider", 105, 45, 2, 6, 80, 5, requiredRace = RaceId.VESPERA, bonusAttack = 2, bonusSpeed = 2, bonusDesc = "strikes from darkness", bonusDescDe = "schlaegt aus der Dunkelheit zu", nameDe = "Nachtfluegel-Raeuber"),
        HullSize.SOLARIX_CLIPPER to ShipHull(HullSize.SOLARIX_CLIPPER, "Solar Clipper", 50, 20, 1, 4, 35, 3, requiredRace = RaceId.SOLARIX, bonusSpeed = 2, bonusHp = 10, bonusDesc = "solar-sail sprint", bonusDescDe = "Sonnensegel-Sprint", nameDe = "Solar-Clipper"),
        HullSize.MYKORRHIZA_MYCELIUM to ShipHull(HullSize.MYKORRHIZA_MYCELIUM, "Mycelium Grove Ship", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.MYKORRHIZA, bonusHp = 50, bonusDesc = "self-regenerating tissue", bonusDescDe = "selbstregenerierendes Gewebe", nameDe = "Myzel-Hainschiff"),
        HullSize.KAELOR_PACKHUNTER to ShipHull(HullSize.KAELOR_PACKHUNTER, "Pack Hunter", 105, 45, 2, 6, 80, 5, requiredRace = RaceId.KAELOR, bonusAttack = 4, bonusDesc = "coordinated pack strikes", bonusDescDe = "koordinierte Rudelangriffe", nameDe = "Rudeljaeger"),
        HullSize.IGNIS_MAGMA_FORGE to ShipHull(HullSize.IGNIS_MAGMA_FORGE, "Magma Forge Ship", 380, 165, 7, 11, 320, 10, requiredRace = RaceId.IGNIS, bonusAttack = 6, bonusDesc = "plasma-vein weapon forge", bonusDescDe = "Plasmaader-Waffenschmiede", nameDe = "Magma-Schmiedeschiff"),
        HullSize.CHRONOS_ORRERY to ShipHull(HullSize.CHRONOS_ORRERY, "Temporal Orrery", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.CHRONOS_PRIME, bonusSpeed = 2, bonusDefense = 3, bonusDesc = "evades what has not happened yet", bonusDescDe = "weicht aus, was noch nicht geschah", nameDe = "Temporal-Planetarium"),
        HullSize.AEGIS_BULWARK_CARRIER to ShipHull(HullSize.AEGIS_BULWARK_CARRIER, "Bulwark Carrier", 380, 165, 7, 11, 320, 10, requiredRace = RaceId.AEGIS_BASTION, bonusDefense = 8, bonusDesc = "fortification lattice plating", bonusDescDe = "Befestigungsgitter-Panzerung", nameDe = "Bollwerk-Traeger"),
        HullSize.FERRUM_NANITE_CLOUD to ShipHull(HullSize.FERRUM_NANITE_CLOUD, "Nanite Cloud", 105, 45, 2, 6, 80, 5, requiredRace = RaceId.FERRUM_SWARM, bonusHp = 40, bonusSpeed = 1, bonusDesc = "redundant swarm architecture", bonusDescDe = "redundante Schwarmarchitektur", nameDe = "Nanit-Schwarm"),
        HullSize.VALHALLA_WARSHRINE to ShipHull(HullSize.VALHALLA_WARSHRINE, "Warshrine Battleship", 380, 165, 7, 11, 320, 10, requiredRace = RaceId.VALHALLA_ENGINES, bonusAttack = 8, bonusDesc = "consecrated charge", bonusDescDe = "geweihter Ansturm", nameDe = "Kriegsschrein-Schlachtschiff"),
        HullSize.ARCHIVIST_VAULTSHIP to ShipHull(HullSize.ARCHIVIST_VAULTSHIP, "Archive Vault Ship", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.ARCHIVIST_ZERO, bonusDefense = 3, bonusHp = 30, bonusDesc = "curated precursor alloys", bonusDescDe = "katalogisierte Praekursor-Legierungen", nameDe = "Archiv-Tresorschiff"),
        HullSize.HELIOS_PHOTON_BARQUE to ShipHull(HullSize.HELIOS_PHOTON_BARQUE, "Photon Barque", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.HELIOS_AUTOMATA, bonusSpeed = 1, bonusDefense = 2, bonusDesc = "photon-weave skin", bonusDescDe = "Photonengewebe-Huelle", nameDe = "Photonen-Barke"),
        HullSize.NEXIS_NEURAL_BLADE to ShipHull(HullSize.NEXIS_NEURAL_BLADE, "Neural Blade", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.NEXIS_CYBORG, bonusAttack = 5, bonusDesc = "thinking gun-decks", bonusDescDe = "denkende Geschützdecks", nameDe = "Neurale Klinge"),
        HullSize.VALKYRIA_BANNER_SHIP to ShipHull(HullSize.VALKYRIA_BANNER_SHIP, "Chapter Banner Ship", 380, 165, 7, 11, 320, 10, requiredRace = RaceId.VALKYRIA_ORDER, bonusDefense = 5, bonusHp = 40, bonusDesc = "knightly shieldwall discipline", bonusDescDe = "ritterliche Schildwall-Disziplin", nameDe = "Ordensbanner-Schiff"),
        HullSize.SYNAPSE_NODE_SHIP to ShipHull(HullSize.SYNAPSE_NODE_SHIP, "Synapse Node Ship", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.SYNAPSE_HIVE, bonusDefense = 3, bonusSpeed = 2, bonusDesc = "distributed reflex mesh", bonusDescDe = "verteiltes Reflexnetz", nameDe = "Synapsen-Knotenschiff"),
        HullSize.TACHYON_SKIFF to ShipHull(HullSize.TACHYON_SKIFF, "Tachyon Skiff", 105, 45, 2, 6, 80, 5, requiredRace = RaceId.TACHYON_CORSAIRS, bonusSpeed = 3, bonusDesc = "outruns its own wake", bonusDescDe = "ueberholt sein eigenes Kielwasser", nameDe = "Tachyon-Kahn"),
        HullSize.XENOGRAFT_CHIRURG to ShipHull(HullSize.XENOGRAFT_CHIRURG, "Graft Surgeon Ship", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.XENO_GRAFT, bonusHp = 50, bonusDesc = "adaptive graft tissue", bonusDescDe = "adaptives Transplantatgewebe", nameDe = "Graft-Chirurgen-Schiff"),
        HullSize.AURELIA_GILDED_FLAGSHIP to ShipHull(HullSize.AURELIA_GILDED_FLAGSHIP, "Gilded Flagship", 380, 165, 7, 11, 320, 10, requiredRace = RaceId.AURELIA_ARISTOCRACY, bonusDefense = 5, bonusSpeed = 2, bonusDesc = "prestige-honed maneuvering", bonusDescDe = "prestige-geschliffene Manoever", nameDe = "Vergoldetes Flaggschiff"),
        HullSize.OBSIDIAN_ZENITH to ShipHull(HullSize.OBSIDIAN_ZENITH, "Obsidian Zenith", 200, 90, 4, 8, 160, 7, requiredRace = RaceId.OBSIDIAN_WALKERS, bonusDefense = 4, bonusDesc = "meditative stillness armor", bonusDescDe = "meditative Stille-Panzerung", nameDe = "Obsidian-Zenit")
    )

    val SHIP_COMPONENTS: List<ShipComponent> = listOf(
        ShipComponent("engine_nuclear", "Nuclear Drive", ComponentType.ENGINE, 2, 10, 1),
        ShipComponent("engine_subspace", "Subspace Drive", ComponentType.ENGINE, 2, 25, 2, requiredTechId = "prop_2"),
        ShipComponent("engine_hyper", "Hyper-Drive", ComponentType.ENGINE, 3, 50, 3, requiredTechId = "prop_3"),

        ShipComponent("armor_titanium", "Titanium Armor", ComponentType.ARMOR, 3, 15, 30),
        ShipComponent("armor_neutronium", "Neutronium Armor", ComponentType.ARMOR, 4, 40, 75, requiredTechId = "const_3", requiredResource = "neutronium", resourceCost = 2),

        ShipComponent("shield_deflector", "Deflector Shield", ComponentType.SHIELD, 3, 20, 30, requiredTechId = "field_1"),
        ShipComponent("shield_class3", "Class III Shield", ComponentType.SHIELD, 4, 45, 65, requiredTechId = "field_2"),

        ShipComponent("weapon_laser", "Laser Beam", ComponentType.WEAPON, 3, 25, 18, range = 3),
        ShipComponent("weapon_plasma", "Plasma Torpedo", ComponentType.WEAPON, 5, 60, 42, range = 4, requiredTechId = "weap_2"),
        ShipComponent("weapon_deathray", "Death Ray", ComponentType.WEAPON, 8, 120, 95, range = 5, requiredTechId = "weap_3", requiredResource = "antimatter", resourceCost = 2),

        ShipComponent("comp_basic", "Targeting Computer", ComponentType.COMPUTER, 1, 15, 12),
        ShipComponent("comp_quantum", "Quantum AI Computer", ComponentType.COMPUTER, 2, 40, 35, requiredTechId = "comp_3"),

        // Tactical Special Modules
        ShipComponent("spec_cloak", "Phase Cloaking Field", ComponentType.SPECIAL, 2, 55, 25, special = SpecialModule.CLOAKING, requiredTechId = "field_2", requiredResource = "xenon", resourceCost = 2),
        ShipComponent("spec_repair", "Nanite Repair Bots", ComponentType.SPECIAL, 2, 45, 20, special = SpecialModule.REPAIR_BOTS),
        ShipComponent("spec_pd", "Point-Defense Flak", ComponentType.SPECIAL, 2, 40, 22, special = SpecialModule.POINT_DEFENSE),
        ShipComponent("spec_emp", "EMP Shockwave Emitter", ComponentType.SPECIAL, 3, 70, 30, range = 3, special = SpecialModule.EMP_PULSE, requiredTechId = "field_3"),
        ShipComponent("spec_tractor", "Subspace Tractor Beam", ComponentType.SPECIAL, 2, 40, 15, range = 3, special = SpecialModule.TRACTOR_BEAM),
        ShipComponent("spec_bombs", "Antimatter Bomb Bay", ComponentType.SPECIAL, 3, 65, 45, range = 2, special = SpecialModule.PLANETARY_BOMBS, requiredTechId = "weap_3", requiredResource = "antimatter", resourceCost = 1)
    )

    /** Roadmap 1.8: Mk II / Mk III upgrade tiers for the combat hulls (Heavy & Nova variants). */
    val HULL_UPGRADES: List<HullUpgrade> = listOf(
        HullUpgrade(HullSize.DESTROYER, 2, "Heavy Destroyer", 150, 60, 3, 9, 125, "hull_adv"),
        HullUpgrade(HullSize.DESTROYER, 3, "Nova Destroyer", 240, 95, 5, 13, 180, "hull_nova"),
        HullUpgrade(HullSize.CRUISER, 2, "Heavy Cruiser", 280, 120, 6, 12, 240, "hull_adv"),
        HullUpgrade(HullSize.CRUISER, 3, "Nova Cruiser", 460, 190, 9, 17, 350, "hull_nova"),
        HullUpgrade(HullSize.BATTLESHIP, 2, "Heavy Battleship", 530, 230, 11, 16, 480, "hull_adv"),
        HullUpgrade(HullSize.BATTLESHIP, 3, "Nova Battleship", 880, 370, 16, 22, 700, "hull_nova"),
        HullUpgrade(HullSize.DREADNOUGHT, 2, "Heavy Dreadnought", 920, 410, 18, 24, 900, "hull_adv"),
        HullUpgrade(HullSize.DREADNOUGHT, 3, "Nova Dreadnought", 1500, 650, 26, 32, 1350, "hull_nova")
    )

    /** Roadmap 1.8: the upgrade tier defined for (hull, tier), or null for base tiers. */
    fun hullUpgradeFor(hull: HullSize, tier: Int): HullUpgrade? =
        HULL_UPGRADES.firstOrNull { it.hull == hull && it.tier == tier }

    /** Roadmap 1.8: hull stats at the given tier — upgrade stats apply only once its tech is researched. */
    fun effectiveHull(hull: HullSize, tier: Int, researchedTechs: Set<String>): ShipHull {
        val base = SHIP_HULLS.getValue(hull)
        val upgrade = hullUpgradeFor(hull, tier)?.takeIf { researchedTechs.contains(it.requiredTechId) } ?: return base
        return base.copy(
            name = upgrade.name,
            cost = upgrade.cost,
            alloyCost = upgrade.alloyCost,
            upkeepBc = upgrade.upkeepBc,
            space = upgrade.space,
            hp = upgrade.hp
        )
    }

    /** Roadmap 1.8: hull tiers the empire may currently design — [1] plus each researched upgrade tier. */
    fun availableHullTiers(hull: HullSize, researchedTechs: Set<String>): List<Int> =
        listOf(1) + HULL_UPGRADES.filter { it.hull == hull && researchedTechs.contains(it.requiredTechId) }.map { it.tier }

    /** Roadmap 1.4: does the empire own a colony with a deposit of the strategic resource? */
    fun empireHasResourceDeposit(ownerId: String, planets: List<Planet>, resource: String): Boolean =
        planets.any { it.owner == ownerId && it.rarityYield?.equals(resource, ignoreCase = true) == true }

    fun resolveEffectiveRaceTrait(raceId: RaceId, customConfig: CustomRaceConfig?): RaceTrait {
        if (raceId == RaceId.CUSTOM && customConfig != null) {
            val picked = CUSTOM_TRAITS.filter { customConfig.selectedTraitIds.contains(it.id) }
            val merged = RaceBonuses(
                research = picked.sumOf { it.bonuses.research },
                production = picked.sumOf { it.bonuses.production },
                growth = picked.sumOf { it.bonuses.growth },
                combat = picked.sumOf { it.bonuses.combat },
                culture = picked.sumOf { it.bonuses.culture },
                trade = picked.sumOf { it.bonuses.trade },
                diplomacy = picked.sumOf { it.bonuses.diplomacy },
                upkeepMod = picked.sumOf { it.bonuses.upkeepMod },
                shieldBonus = picked.sumOf { it.bonuses.shieldBonus },
                empVulnerability = picked.sumOf { it.bonuses.empVulnerability },
                espionageBonus = picked.sumOf { it.bonuses.espionageBonus },
                sensorBonus = picked.sumOf { it.bonuses.sensorBonus },
                creativeResearch = picked.any { it.bonuses.creativeResearch }
            )
            return RaceTrait(
                id = RaceId.CUSTOM,
                name = customConfig.name.ifBlank { "Custom Empire" },
                adjective = customConfig.adjective.ifBlank { "Custom" },
                leader = customConfig.leader.ifBlank { "Supreme Archon" },
                category = customConfig.category,
                colorHex = customConfig.colorHex,
                description = "Custom civilization (${customConfig.category.displayName}, ${customConfig.preferredBiome.name} Homeworld).",
                bonuses = merged
            )
        }
        return RACES.getValue(raceId)
    }

    fun combineBonuses(base: RaceBonuses, sub: SubspeciesTrait?): RaceBonuses {
        if (sub == null) return base
        val sb = sub.bonuses
        return RaceBonuses(
            research = base.research + sb.research,
            production = base.production + sb.production,
            growth = base.growth + sb.growth,
            combat = base.combat + sb.combat,
            culture = base.culture + sb.culture,
            trade = base.trade + sb.trade,
            diplomacy = base.diplomacy + sb.diplomacy,
            upkeepMod = base.upkeepMod + sb.upkeepMod,
            shieldBonus = base.shieldBonus + sb.shieldBonus,
            empVulnerability = base.empVulnerability + sb.empVulnerability,
            espionageBonus = base.espionageBonus + sb.espionageBonus,
            sensorBonus = base.sensorBonus + sb.sensorBonus,
            creativeResearch = base.creativeResearch || sb.creativeResearch
        )
    }
}
