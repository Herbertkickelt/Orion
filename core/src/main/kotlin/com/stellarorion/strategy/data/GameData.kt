package com.stellarorion.strategy.data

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

    val ACHIEVEMENTS_CATALOG: List<AchievementDef> = listOf(
        AchievementDef("first_colony", "Frontier Pioneer", "Establish your first new interstellar colony."),
        AchievementDef("first_starbase", "Orbital Bastion", "Construct or upgrade a system Starbase."),
        AchievementDef("first_battle", "Fleet Tactician", "Command warships in tactical orbital combat."),
        AchievementDef("first_invasion", "Planetary Liberator", "Conquer a rival world via ground invasion."),
        AchievementDef("senate_vote", "Galactic Senator", "Cast a vote on a Galactic Senate resolution."),
        AchievementDef("espionage_op", "Shadow Director", "Execute a covert espionage mission."),
        AchievementDef("terraform_world", "World Shaper", "Terraform a harsh planet toward Terran/Gaia."),
        AchievementDef("custom_empire", "Genesis Architect", "Launch a campaign with a Custom Point-Buy Race."),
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

    val LEADERS_CATALOG: List<Leader> = listOf(
        Leader("ldr_adm_vance", "Admiral Marcus Thorne", LeaderRole.ADMIRAL, 1, 0, "+22% Fleet Attack & +1 Tact. Speed", 0.22, 160),
        Leader("ldr_adm_kaelen", "Commodore Sera Vex", LeaderRole.ADMIRAL, 1, 0, "+25% Fleet Shields & Precision", 0.25, 175),
        Leader("ldr_adm_krix", "Warlord Drak'or", LeaderRole.ADMIRAL, 1, 0, "+30% Heavy Hull Attack", 0.30, 210),
        Leader("ldr_adm_zhao", "Tactician Lin Zhao", LeaderRole.ADMIRAL, 1, 0, "+18% Combat & Point-Defense", 0.18, 150),
        Leader("ldr_gov_elena", "Governor Elena Rostova", LeaderRole.GOVERNOR, 1, 0, "+25% Colony Production & Alloys", 0.25, 155),
        Leader("ldr_gov_solis", "Magistrate Solis Valen", LeaderRole.GOVERNOR, 1, 0, "+30% Trade BC & +10% Morale", 0.30, 170),
        Leader("ldr_gov_talia", "Warden Talia Mykor", LeaderRole.GOVERNOR, 1, 0, "+25% Bio Growth & -35% Pollution", 0.25, 145),
        Leader("ldr_gov_kron", "Overseer Kron-9", LeaderRole.GOVERNOR, 1, 0, "+30% Industrial Output", 0.30, 190),
        Leader("ldr_sci_arion", "Dr. Arion Voss", LeaderRole.SCIENTIST, 1, 0, "+25% Global Research Speed", 0.25, 180),
        Leader("ldr_sci_lyra", "Arch-Savante Lyra", LeaderRole.SCIENTIST, 1, 0, "+30% Weapons & Propulsion RP", 0.30, 200),
        Leader("ldr_sci_unit7", "Logic Core Seven", LeaderRole.SCIENTIST, 1, 0, "+22% Computers & Force Fields RP", 0.22, 165),
        Leader("ldr_sci_orion", "Curator Talos", LeaderRole.SCIENTIST, 1, 0, "+20% Research & +15 EP/turn", 0.20, 190)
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
                SubspeciesTrait("terran_core", "Sol Core Citizens", "+10% Trade & +10 Diplomacy", "-5% Combat", PlanetType.TERRAN, RaceBonuses(trade = 0.10, diplomacy = 10, combat = -0.05, nameDe = null, prosDe = "+10% Handel & +10 Diplomatie", consDe = "-5% Kampf")),
                SubspeciesTrait("terran_frontier", "Frontier Pioneers", "+15% Growth & +10% Prod", "-10% Culture", PlanetType.ARID, RaceBonuses(growth = 0.15, production = 0.10, culture = -0.10, nameDe = null, prosDe = "+15% Wachstum & +10% Prod.", consDe = "-10% Kultur"))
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
                SubspeciesTrait("mech_prime", "Core Logic Nodes", "+15% Research", "+15% EMP Vulnerability", PlanetType.BARREN, RaceBonuses(research = 0.15, empVulnerability = 0.15, nameDe = null, prosDe = "+15% Forschung", consDe = "+15% EMP-Anfälligkeit")),
                SubspeciesTrait("mech_forge", "Heavy Forge Chassis", "+15% Production & +10% Combat", "-15% Trade", PlanetType.VOLCANIC, RaceBonuses(production = 0.15, combat = 0.10, trade = -0.15, nameDe = null, prosDe = "+15% Prod.uktion & +10% Kampf", consDe = "-15% Handel"))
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
                SubspeciesTrait("psilon_quasar", "Quasar Savants", "+15% Research", "-15% Combat", PlanetType.TERRAN, RaceBonuses(research = 0.15, combat = -0.15, nameDe = null, prosDe = "+15% Forschung", consDe = "-15% Kampf")),
                SubspeciesTrait("psilon_shield", "Aegis Thinkers", "+20% Shield Bonus", "-10% Production", PlanetType.OCEAN, RaceBonuses(shieldBonus = 0.20, production = -0.10, nameDe = null, prosDe = "+20% Schild Bonus", consDe = "-10% Prod.uktion"))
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
                SubspeciesTrait("klackon_chitin", "Armored Brood", "+15% Combat & +10% Prod", "-15% Research", PlanetType.ARID, RaceBonuses(combat = 0.15, production = 0.10, research = -0.15, nameDe = null, prosDe = "+15% Kampf & +10% Prod.", consDe = "-15% Forschung")),
                SubspeciesTrait("klackon_nectar", "Royal Hive", "+20% Growth", "+10% Upkeep", PlanetType.TERRAN, RaceBonuses(growth = 0.20, upkeepMod = 0.10, nameDe = null, prosDe = "+20% Wachstum", consDe = "+10% Unterhalt"))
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
                SubspeciesTrait("sil_magma", "Magma Born", "+15% Production & +10% Combat", "-15 Diplomacy", PlanetType.VOLCANIC, RaceBonuses(production = 0.15, combat = 0.10, diplomacy = -15, nameDe = null, prosDe = "+15% Prod.uktion & +10% Kampf", consDe = "-15 Diplomatie")),
                SubspeciesTrait("sil_quartz", "Quartz Resonators", "+20% Shields & +10% Research", "-10% Growth", PlanetType.BARREN, RaceBonuses(shieldBonus = 0.20, research = 0.10, growth = -0.10, nameDe = null, prosDe = "+20% Schilds & +10% Forschung", consDe = "-10% Wachstum"))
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
                SubspeciesTrait("drac_imperial", "Crimson Wyrms", "+15% Combat", "+15% Ship Upkeep", PlanetType.VOLCANIC, RaceBonuses(combat = 0.15, upkeepMod = 0.15, nameDe = null, prosDe = "+15% Kampf", consDe = "+15% Ship Unterhalt")),
                SubspeciesTrait("drac_noble", "Sun Scale Caste", "+15% Culture & +15 Diplomacy", "-10% Combat", PlanetType.TERRAN, RaceBonuses(culture = 0.15, diplomacy = 15, combat = -0.10, nameDe = null, prosDe = "+15% Kultur & +15 Diplomatie", consDe = "-10% Kampf"))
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
                SubspeciesTrait("zeed_telepath", "Mind Weavers", "+25% Espionage & +15 Diplomacy", "-10% Production", PlanetType.OCEAN, RaceBonuses(espionageBonus = 0.25, diplomacy = 15, production = -0.10, nameDe = null, prosDe = "+25% Spionage & +15 Diplomatie", consDe = "-10% Prod.uktion")),
                SubspeciesTrait("zeed_astral", "Astral Prophets", "+15% Research & +15% Shields", "-10% Growth", PlanetType.GAIA, RaceBonuses(research = 0.15, shieldBonus = 0.15, growth = -0.10, nameDe = null, prosDe = "+15% Forschung & +15% Schilds", consDe = "-10% Wachstum"))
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
                SubspeciesTrait("orion_bank", "Vault Magnates", "+25% Trade", "-10% Combat", PlanetType.ARID, RaceBonuses(trade = 0.25, combat = -0.10, nameDe = null, prosDe = "+25% Handel", consDe = "-10% Kampf")),
                SubspeciesTrait("orion_corsair", "Black-Market Raiders", "+15% Combat & +20% Espionage", "-15 Diplomacy", PlanetType.BARREN, RaceBonuses(combat = 0.15, espionageBonus = 0.20, diplomacy = -15, nameDe = null, prosDe = "+15% Kampf & +20% Spionage", consDe = "-15 Diplomatie"))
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
                SubspeciesTrait("syl_canopy", "Canopy Dreamers", "+20% Culture & +15% Research", "-15% Combat", PlanetType.GAIA, RaceBonuses(culture = 0.20, research = 0.15, combat = -0.15, nameDe = null, prosDe = "+20% Kultur & +15% Forschung", consDe = "-15% Kampf")),
                SubspeciesTrait("syl_thorn", "Thornbloom Wardens", "+15% Combat & +15% Growth", "-10% Trade", PlanetType.TERRAN, RaceBonuses(combat = 0.15, growth = 0.15, trade = -0.10, nameDe = null, prosDe = "+15% Kampf & +15% Wachstum", consDe = "-10% Handel"))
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
                SubspeciesTrait("aeth_abyss", "Abyssal Krill-Lords", "+20% Shields & +10% Combat", "-15% Growth", PlanetType.OCEAN, RaceBonuses(shieldBonus = 0.20, combat = 0.10, growth = -0.15, nameDe = null, prosDe = "+20% Schilds & +10% Kampf", consDe = "-15% Wachstum")),
                SubspeciesTrait("aeth_reef", "Tidal Scholars", "+15% Research & +15% Trade", "-10% Production", PlanetType.OCEAN, RaceBonuses(research = 0.15, trade = 0.15, production = -0.10, nameDe = null, prosDe = "+15% Forschung & +15% Handel", consDe = "-10% Prod.uktion"))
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
                SubspeciesTrait("vesp_eclipse", "Eclipse Stalkers", "+25% Espionage & +1 Sensor", "-15% Trade", PlanetType.TUNDRA, RaceBonuses(espionageBonus = 0.25, sensorBonus = 1, trade = -0.15, nameDe = null, prosDe = "+25% Spionage & +1 Sensor", consDe = "-15% Handel")),
                SubspeciesTrait("vesp_velvet", "Velvet Envoys", "+20% Trade & +20 Diplomacy", "-10% Combat", PlanetType.TERRAN, RaceBonuses(trade = 0.20, diplomacy = 20, combat = -0.10, nameDe = null, prosDe = "+20% Handel & +20 Diplomatie", consDe = "-10% Kampf"))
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
                SubspeciesTrait("sol_zenith", "Zenith Sun-Priests", "+25% Culture & +15 Diplomacy", "-10% Production", PlanetType.ARID, RaceBonuses(culture = 0.25, diplomacy = 15, production = -0.10, nameDe = null, prosDe = "+25% Kultur & +15 Diplomatie", consDe = "-10% Prod.uktion")),
                SubspeciesTrait("sol_corona", "Corona Lancers", "+20% Combat", "+15% Upkeep", PlanetType.TERRAN, RaceBonuses(combat = 0.20, upkeepMod = 0.15, nameDe = null, prosDe = "+20% Kampf", consDe = "+15% Unterhalt"))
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
                SubspeciesTrait("myk_frost", "Permafrost Spores", "+20% Production", "-15% Trade", PlanetType.TUNDRA, RaceBonuses(production = 0.20, trade = -0.15, nameDe = null, prosDe = "+20% Prod.uktion", consDe = "-15% Handel")),
                SubspeciesTrait("myk_bloom", "Nectar Symbionts", "+20% Growth & +15 Diplomacy", "-15% Combat", PlanetType.GAIA, RaceBonuses(growth = 0.20, diplomacy = 15, combat = -0.15, nameDe = null, prosDe = "+20% Wachstum & +15 Diplomatie", consDe = "-15% Kampf"))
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
                SubspeciesTrait("kael_ice", "Glacier Stalkers", "+15% Combat & +15% Prod", "-10% Diplomacy", PlanetType.TUNDRA, RaceBonuses(combat = 0.15, production = 0.15, diplomacy = -10, nameDe = null, prosDe = "+15% Kampf & +15% Prod.", consDe = "-10% Diplomatie")),
                SubspeciesTrait("kael_steppe", "Steppe Outriders", "+20% Trade & +1 Sensor", "-10% Shields", PlanetType.ARID, RaceBonuses(trade = 0.20, sensorBonus = 1, shieldBonus = -0.10, nameDe = null, prosDe = "+20% Handel & +1 Sensor", consDe = "-10% Schilds"))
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
                SubspeciesTrait("ign_cinder", "Cinder Smiths", "+20% Production", "-15% Culture", PlanetType.VOLCANIC, RaceBonuses(production = 0.20, culture = -0.15, nameDe = null, prosDe = "+20% Prod.uktion", consDe = "-15% Kultur")),
                SubspeciesTrait("ign_flare", "Solar Flare Zealots", "+20% Combat", "+15% Upkeep", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, upkeepMod = 0.15, nameDe = null, prosDe = "+20% Kampf", consDe = "+15% Unterhalt"))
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
                SubspeciesTrait("chr_prophecy", "Quantum Oracles", "+20% Research", "-15% Production", PlanetType.BARREN, RaceBonuses(research = 0.20, production = -0.15, nameDe = null, prosDe = "+20% Forschung", consDe = "-15% Prod.uktion")),
                SubspeciesTrait("chr_paradox", "Paradox Frames", "+15% Shields & +10% Combat", "+15% EMP Vulnerability", PlanetType.TUNDRA, RaceBonuses(shieldBonus = 0.15, combat = 0.10, empVulnerability = 0.15, nameDe = null, prosDe = "+15% Schilds & +10% Kampf", consDe = "+15% EMP-Anfälligkeit"))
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
                SubspeciesTrait("aeg_citadel", "Citadel Cores", "+20% Shields & -15% Upkeep", "-15% Trade", PlanetType.BARREN, RaceBonuses(shieldBonus = 0.20, upkeepMod = -0.15, trade = -0.15, nameDe = null, prosDe = "+20% Schilds & -15% Unterhalt", consDe = "-15% Handel")),
                SubspeciesTrait("aeg_warden", "Interceptor Drones", "+15% Combat & +1 Sensor", "+15% Upkeep", PlanetType.TUNDRA, RaceBonuses(combat = 0.15, sensorBonus = 1, upkeepMod = 0.15, nameDe = null, prosDe = "+15% Kampf & +1 Sensor", consDe = "+15% Unterhalt"))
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
                SubspeciesTrait("fer_replicator", "Hyper-Replicators", "+20% Growth & +10% Prod", "-15% Research", PlanetType.BARREN, RaceBonuses(growth = 0.20, production = 0.10, research = -0.15, nameDe = null, prosDe = "+20% Wachstum & +10% Prod.", consDe = "-15% Forschung")),
                SubspeciesTrait("fer_breaker", "Hull Shredders", "+20% Combat", "+20% EMP Vulnerability", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, empVulnerability = 0.20, nameDe = null, prosDe = "+20% Kampf", consDe = "+20% EMP-Anfälligkeit"))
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
                SubspeciesTrait("val_berserk", "Siege Colossus", "+20% Combat", "-20 Diplomacy", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, diplomacy = -20, nameDe = null, prosDe = "+20% Kampf", consDe = "-20 Diplomatie")),
                SubspeciesTrait("val_aegis", "Honor Guard Chassis", "+15% Shields & +10% Culture", "-10% Production", PlanetType.TUNDRA, RaceBonuses(shieldBonus = 0.15, culture = 0.10, production = -0.10, nameDe = null, prosDe = "+15% Schilds & +10% Kultur", consDe = "-10% Prod.uktion"))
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
                SubspeciesTrait("arc_relic", "Relic Decoders", "+20% Research & +1 Sensor", "-15% Combat", PlanetType.BARREN, RaceBonuses(research = 0.20, sensorBonus = 1, combat = -0.15, nameDe = null, prosDe = "+20% Forschung & +1 Sensor", consDe = "-15% Kampf")),
                SubspeciesTrait("arc_envoy", "Diplomatic Couriers", "+25% Trade & +15 Diplomacy", "-10% Production", PlanetType.TERRAN, RaceBonuses(trade = 0.25, diplomacy = 15, production = -0.10, nameDe = null, prosDe = "+25% Handel & +15 Diplomatie", consDe = "-10% Prod.uktion"))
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
                SubspeciesTrait("hel_array", "Dyson Collectors", "+20% Trade & -15% Upkeep", "-10% Combat", PlanetType.ARID, RaceBonuses(trade = 0.20, upkeepMod = -0.15, combat = -0.10, nameDe = null, prosDe = "+20% Handel & -15% Unterhalt", consDe = "-10% Kampf")),
                SubspeciesTrait("hel_beam", "Solar Lance Units", "+20% Combat", "+15% Upkeep", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, upkeepMod = 0.15, nameDe = null, prosDe = "+20% Kampf", consDe = "+15% Unterhalt"))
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
                SubspeciesTrait("nex_cortex", "Neural Overclock", "+15% Research & +15% Espionage", "-10% Growth", PlanetType.TERRAN, RaceBonuses(research = 0.15, espionageBonus = 0.15, growth = -0.10, nameDe = null, prosDe = "+15% Forschung & +15% Spionage", consDe = "-10% Wachstum")),
                SubspeciesTrait("nex_chrome", "Chrome Laborers", "+20% Production", "+15% Upkeep", PlanetType.BARREN, RaceBonuses(production = 0.20, upkeepMod = 0.15, nameDe = null, prosDe = "+20% Prod.uktion", consDe = "+15% Unterhalt"))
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
                SubspeciesTrait("vlk_paladin", "Seraphim Exo-Suits", "+15% Combat & +15% Shields", "-15% Growth", PlanetType.TUNDRA, RaceBonuses(combat = 0.15, shieldBonus = 0.15, growth = -0.15, nameDe = null, prosDe = "+15% Kampf & +15% Schilds", consDe = "-15% Wachstum")),
                SubspeciesTrait("vlk_herald", "Star Heralds", "+20% Culture & +15 Diplomacy", "-10% Production", PlanetType.TERRAN, RaceBonuses(culture = 0.20, diplomacy = 15, production = -0.10, nameDe = null, prosDe = "+20% Kultur & +15 Diplomatie", consDe = "-10% Prod.uktion"))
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
                SubspeciesTrait("syn_drone", "Worker Drones", "+20% Production & +10% Growth", "-15% Culture", PlanetType.ARID, RaceBonuses(production = 0.20, growth = 0.10, culture = -0.15, nameDe = null, prosDe = "+20% Prod.uktion & +10% Wachstum", consDe = "-15% Kultur")),
                SubspeciesTrait("syn_psilink", "Psi-Link Savants", "+20% Research & +15% Espionage", "+15% EMP Vulnerability", PlanetType.OCEAN, RaceBonuses(research = 0.20, espionageBonus = 0.15, empVulnerability = 0.15, nameDe = null, prosDe = "+20% Forschung & +15% Spionage", consDe = "+15% EMP-Anfälligkeit"))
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
                SubspeciesTrait("tac_ghost", "Phase Raiders", "+25% Espionage & +15% Combat", "-20 Diplomacy", PlanetType.BARREN, RaceBonuses(espionageBonus = 0.25, combat = 0.15, diplomacy = -20, nameDe = null, prosDe = "+25% Spionage & +15% Kampf", consDe = "-20 Diplomatie")),
                SubspeciesTrait("tac_broker", "Freebooter Brokers", "+25% Trade", "-10% Shields", PlanetType.OCEAN, RaceBonuses(trade = 0.25, shieldBonus = -0.10, nameDe = null, prosDe = "+25% Handel", consDe = "-10% Schilds"))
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
                SubspeciesTrait("xeno_titan", "Titan Splicers", "+20% Combat & +10% Prod", "-15% Diplomacy", PlanetType.VOLCANIC, RaceBonuses(combat = 0.20, production = 0.10, diplomacy = -15, nameDe = null, prosDe = "+20% Kampf & +10% Prod.", consDe = "-15% Diplomatie")),
                SubspeciesTrait("xeno_synth", "Bio-Circuit Guild", "+20% Research & -15% Upkeep", "-10% Combat", PlanetType.GAIA, RaceBonuses(research = 0.20, upkeepMod = -0.15, combat = -0.10, nameDe = null, prosDe = "+20% Forschung & -15% Unterhalt", consDe = "-10% Kampf"))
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
                SubspeciesTrait("aur_patron", "Artisan Patrons", "+25% Culture & +15% Research", "-15% Combat", PlanetType.GAIA, RaceBonuses(culture = 0.25, research = 0.15, combat = -0.15, nameDe = null, prosDe = "+25% Kultur & +15% Forschung", consDe = "-15% Kampf")),
                SubspeciesTrait("aur_gilded", "Gilded Mercenaries", "+15% Combat & +20% Trade", "+20% Upkeep", PlanetType.TERRAN, RaceBonuses(combat = 0.15, trade = 0.20, upkeepMod = 0.20, nameDe = null, prosDe = "+15% Kampf & +20% Handel", consDe = "+20% Unterhalt"))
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
                SubspeciesTrait("obs_monk", "Silent Monolith", "+20% Research & -15% Upkeep", "-15% Growth", PlanetType.BARREN, RaceBonuses(research = 0.20, upkeepMod = -0.15, growth = -0.15, nameDe = null, prosDe = "+20% Forschung & -15% Unterhalt", consDe = "-15% Wachstum")),
                SubspeciesTrait("obs_templar", "Iron Templars", "+20% Combat & +10% Shields", "-15% Trade", PlanetType.ARID, RaceBonuses(combat = 0.20, shieldBonus = 0.10, trade = -0.15, nameDe = null, prosDe = "+20% Kampf & +10% Schilds", consDe = "-15% Handel"))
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
            effectType = RandomEventEffect.BONUS_BC,
            effectValue = 400
        ),
        RandomEvent(
            id = "event_breakthrough",
            title = "Ancient Precursor Cache",
            description = "Scout probes discovered a derelict precursor lab, boosting your active research by 250 RP.",
            effectType = RandomEventEffect.TECH_BOOST,
            effectValue = 250
        ),
        RandomEvent(
            id = "event_pirates",
            title = "Space Pirate Raid",
            description = "A rogue armada of deep-space marauders raided outer lanes, costing 75 BC in defense.",
            effectType = RandomEventEffect.PIRATE_ATTACK,
            effectValue = 75
        ),
        RandomEvent(
            id = "event_comet",
            title = "Rich Mineral Comet Sighting",
            description = "A rare neutronium comet entered orbit, adding 200 BC in orbital mining yield.",
            effectType = RandomEventEffect.COMET_DISCOVERY,
            effectValue = 200
        ),
        RandomEvent(
            id = "event_alloys",
            title = "Derelict Fleet Salvage",
            description = "Recovery tugs dismantled a forgotten dreadnought hulk, yielding +90 Refined Alloys.",
            effectType = RandomEventEffect.ALLOY_CACHE,
            effectValue = 90
        ),
        RandomEvent(
            id = "event_antimatter",
            title = "Subspace Antimatter Surge",
            description = "Orbital collectors harvested a passing particle wake for +12 Antimatter Pods.",
            effectType = RandomEventEffect.ANTIMATTER_SURGE,
            effectValue = 12
        ),
        RandomEvent(
            id = "event_plague",
            title = "Nebula Spore Outbreak",
            description = "Quarantine sweeps across outer colonies cost 60 BC in emergency medical containment.",
            effectType = RandomEventEffect.PLAGUE_OUTBREAK,
            effectValue = 60
        ),
        RandomEvent(
            id = "choice_precursor_ai",
            title = "Dormant Precursor AI Core",
            description = "Deep-core surveyors unearthed a sentient machine vault humming beneath an outer world.",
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
            effectType = RandomEventEffect.CHOICE_DILEMMA,
            effectValue = 0,
            choices = listOf(
                EventChoice("c_sf_harvest", "Harvest Flare Energy", "+300 BC, -80 Alloys repair cost", bcDelta = 300, alloysDelta = -80),
                EventChoice("c_sf_shield", "Brace Planetary Grids", "-90 BC, +10 Colony Morale", bcDelta = -90, moraleDelta = 10)
            )
        )
    )

    val TECHNOLOGIES: List<TechItem> = listOf(
        TechItem("comp_1", "Positronic Computer", TechCategory.COMPUTERS, 1, 50, "Advanced processing cores for targeting and guidance.", emptyList(), TechUnlocks(shipComponent = "comp_basic")),
        TechItem("comp_2", "Subspace Scanner", TechCategory.COMPUTERS, 2, 120, "Long-range sensors revealing Fog of War & Spy Academies.", listOf("comp_1"), TechUnlocks(building = BuildingType.DEEP_SPACE_SCANNER, hull = HullSize.SCIENCE_VESSEL), exclusiveGroup = "comp_t2"),
        TechItem("comp_2b", "Cybernetic Trade Ledger", TechCategory.COMPUTERS, 2, 120, "Algorithmic galactic trade optimization hubs.", listOf("comp_1"), TechUnlocks(building = BuildingType.TRADE_EXCHANGE), exclusiveGroup = "comp_t2"),
        TechItem("comp_3", "Quantum AI Matrix", TechCategory.COMPUTERS, 3, 300, "Autonomous battlefield AI & cloak emitters.", listOf("comp_2"), TechUnlocks(shipComponent = "comp_quantum", building = BuildingType.SPY_ACADEMY)),

        TechItem("const_1", "Automated Factories", TechCategory.CONSTRUCTION, 1, 40, "Robotic assembly lines boosting industrial output.", emptyList(), TechUnlocks(building = BuildingType.FACTORY)),
        TechItem("const_2", "Orbital Shipyard", TechCategory.CONSTRUCTION, 2, 110, "Space docks accelerating warship production.", listOf("const_1"), TechUnlocks(building = BuildingType.ORBITAL_SHIPYARD), exclusiveGroup = "const_t2"),
        TechItem("const_2b", "Heavy Alloy Smelting", TechCategory.CONSTRUCTION, 2, 110, "High-density ore smelters fueling Dreadnoughts.", listOf("const_1"), TechUnlocks(building = BuildingType.ALLOY_FOUNDRY), exclusiveGroup = "const_t2"),
        TechItem("const_3", "Neutronium Armor", TechCategory.CONSTRUCTION, 3, 250, "Ultra-dense molecular armor & Imperial Dreadnought hulls.", listOf("const_2"), TechUnlocks(shipComponent = "armor_neutronium", hull = HullSize.DREADNOUGHT)),

        TechItem("field_1", "Deflector Shields", TechCategory.FORCE_FIELDS, 1, 60, "Electromagnetic energy barrier deflecting incoming energy bolts.", emptyList(), TechUnlocks(shipComponent = "shield_deflector", building = BuildingType.PLANETARY_SHIELD)),
        TechItem("field_2", "Class III Shield", TechCategory.FORCE_FIELDS, 2, 150, "Heavy multi-layered shielding.", listOf("field_1"), TechUnlocks(shipComponent = "shield_class3"), exclusiveGroup = "field_t2"),
        TechItem("field_2b", "Point-Defense Flak Matrix", TechCategory.FORCE_FIELDS, 2, 150, "Intercepts enemy volleys & phase torpedoes.", listOf("field_1"), TechUnlocks(shipComponent = "spec_pd"), exclusiveGroup = "field_t2"),
        TechItem("field_3", "Planetary Dissolver Shield", TechCategory.FORCE_FIELDS, 3, 350, "Impenetrable planetary defense shield & EMP emitters.", listOf("field_2"), TechUnlocks(shipComponent = "spec_emp")),

        TechItem("planet_1", "Controlled Atmosphere", TechCategory.PLANETOLOGY, 1, 50, "Atmospheric domes allowing colonization & Hydroponics.", emptyList(), TechUnlocks(building = BuildingType.HYDROPONICS_FARM)),
        TechItem("planet_2", "Ecology Restoration", TechCategory.PLANETOLOGY, 2, 120, "Unlocks Ecology Purifiers to eliminate industrial pollution.", listOf("planet_1"), TechUnlocks(building = BuildingType.ECOLOGY_PURIFIER)),
        TechItem("planet_3", "Gaia Terraforming", TechCategory.PLANETOLOGY, 3, 280, "Reshape barren or volcanic worlds into lush Terran & Gaia gardens.", listOf("planet_2"), TechUnlocks(building = BuildingType.CULTURAL_CENTER)),
        TechItem("planet_4", "Bio-Synthetic Ascension", TechCategory.PLANETOLOGY, 4, 460, "Pinnacle genetics & synthetic longevity adding +25% empire morale.", listOf("planet_3")),

        TechItem("prop_1", "Nuclear Engines", TechCategory.PROPULSION, 1, 40, "Reliable sublight and warp drives for star system transit.", emptyList(), TechUnlocks(shipComponent = "engine_nuclear")),
        TechItem("prop_2", "Subspace Interdriver", TechCategory.PROPULSION, 2, 110, "Faster warp corridors cutting inter-system travel times.", listOf("prop_1"), TechUnlocks(shipComponent = "engine_subspace")),
        TechItem("prop_3", "Hyper-Drive Core", TechCategory.PROPULSION, 3, 270, "Instantaneous fold-space propulsion across the galaxy.", listOf("prop_2"), TechUnlocks(shipComponent = "engine_hyper")),

        TechItem("weap_1", "Laser Beam", TechCategory.WEAPONS, 1, 45, "Focused beam energy weapon standard for corvette defense.", emptyList(), TechUnlocks(shipComponent = "weapon_laser")),
        TechItem("weap_2", "Plasma Torpedoes", TechCategory.WEAPONS, 2, 130, "Self-guided energetic plasma warheads punching through armor.", listOf("weap_1"), TechUnlocks(shipComponent = "weapon_plasma"), exclusiveGroup = "weap_t2"),
        TechItem("weap_2b", "Subspace Tractor Beam", TechCategory.WEAPONS, 2, 130, "Captures fleeing hulls & boosts boarding strikes.", listOf("weap_1"), TechUnlocks(shipComponent = "spec_tractor"), exclusiveGroup = "weap_t2"),
        TechItem("weap_3", "Death Ray Disruptor", TechCategory.WEAPONS, 3, 320, "Devastating focal disintegration beam & Orbital Bombs.", listOf("weap_2"), TechUnlocks(shipComponent = "weapon_deathray")),

        TechItem("mega_1", "Megastructure Engineering", TechCategory.MEGASTRUCTURES, 3, 500, "Enables Dyson Spheres, Ring Worlds, and Science Nexuses.", listOf("const_3", "field_3"), TechUnlocks(megastructure = MegastructureType.DYSON_SPHERE)),
        TechItem("mega_2", "Galactic Ascension Synthesis", TechCategory.MEGASTRUCTURES, 4, 750, "Unlocks Supreme Hegemon Science Victory upon Nexus completion.", listOf("mega_1", "planet_4"), TechUnlocks(megastructure = MegastructureType.SCIENCE_NEXUS))
    )

    val BUILDINGS: Map<BuildingType, Building> = mapOf(
        BuildingType.FACTORY to Building(BuildingType.FACTORY, "Robotic Factory", 95, 2, BuildingOutputBonus(production = 8), "Increases industrial manufacturing output of the colony."),
        BuildingType.ALLOY_FOUNDRY to Building(BuildingType.ALLOY_FOUNDRY, "Alloy Smelter Foundry", 110, 2, BuildingOutputBonus(production = 4, alloys = 12), "Refines ore into Alloys (+12 Alloys/turn) for warship hulls."),
        BuildingType.ORBITAL_SHIPYARD to Building(BuildingType.ORBITAL_SHIPYARD, "Orbital Shipyard", 170, 4, BuildingOutputBonus(production = 14, alloys = 6), "Orbital dockyards accelerating starship construction.", requiredTechId = "const_2"),
        BuildingType.RESEARCH_LAB to Building(BuildingType.RESEARCH_LAB, "Research Laboratory", 115, 3, BuildingOutputBonus(research = 12), "Generates advanced scientific research points per turn."),
        BuildingType.CULTURAL_CENTER to Building(BuildingType.CULTURAL_CENTER, "Cultural Holo-Center", 130, 2, BuildingOutputBonus(culture = 18), "Broadcasts imperial art, expanding cultural borders & morale."),
        BuildingType.TRADE_EXCHANGE to Building(BuildingType.TRADE_EXCHANGE, "Interstellar Trade Exchange", 150, 2, BuildingOutputBonus(trade = 28), "Boosts merchant shipping and galactic taxation revenue."),
        BuildingType.DEEP_SPACE_SCANNER to Building(BuildingType.DEEP_SPACE_SCANNER, "Deep Space Scanner Array", 180, 3, BuildingOutputBonus(sensor = 5), "Reveals Fog of War & detects cloaked fleets.", requiredTechId = "comp_2"),
        BuildingType.PLANETARY_SHIELD to Building(BuildingType.PLANETARY_SHIELD, "Planetary Shield Generator", 230, 5, BuildingOutputBonus(shield = 60), "Protects surface population from orbital bombardment.", requiredTechId = "field_1"),
        BuildingType.MISSILE_BASE to Building(BuildingType.MISSILE_BASE, "Surface Missile Base", 140, 3, BuildingOutputBonus(shield = 30), "Automated ground-to-orbit defense missile battery."),
        BuildingType.HYDROPONICS_FARM to Building(BuildingType.HYDROPONICS_FARM, "Hydroponics Biodome", 80, 1, BuildingOutputBonus(food = 10), "Produces abundant sustenance to support biological growth."),
        BuildingType.ECOLOGY_PURIFIER to Building(BuildingType.ECOLOGY_PURIFIER, "Atmospheric Purifier", 120, 2, BuildingOutputBonus(cleanup = 12, food = 4), "Eliminates industrial pollution (-12 Pollution/turn) & boosts morale.", requiredTechId = "planet_2"),
        BuildingType.SPY_ACADEMY to Building(BuildingType.SPY_ACADEMY, "Imperial Shadow Academy", 160, 3, BuildingOutputBonus(espionage = 12), "Trains covert operatives (+12 EP/turn) for espionage missions.", requiredTechId = "comp_3")
    )

    val SHIP_HULLS: Map<HullSize, ShipHull> = mapOf(
        HullSize.SCOUT to ShipHull(HullSize.SCOUT, "Scout Corvette", 40, 15, 1, 4, 35, 3),
        HullSize.SCIENCE_VESSEL to ShipHull(HullSize.SCIENCE_VESSEL, "Science Explorer", 75, 25, 2, 5, 55, 4, isCivilian = true, requiredTechId = "comp_2"),
        HullSize.DESTROYER to ShipHull(HullSize.DESTROYER, "Destroyer", 90, 35, 2, 6, 80, 5),
        HullSize.CRUISER to ShipHull(HullSize.CRUISER, "Combat Cruiser", 170, 75, 4, 8, 160, 7),
        HullSize.BATTLESHIP to ShipHull(HullSize.BATTLESHIP, "Command Battleship", 330, 140, 7, 11, 320, 10),
        HullSize.DREADNOUGHT to ShipHull(HullSize.DREADNOUGHT, "Imperial Dreadnought", 580, 260, 12, 16, 600, 14, requiredTechId = "const_3"),
        HullSize.COLONY_SHIP to ShipHull(HullSize.COLONY_SHIP, "Colony Ark", 110, 40, 2, 3, 50, 2, isCivilian = true),
        HullSize.TRANSPORT_SHIP to ShipHull(HullSize.TRANSPORT_SHIP, "Troop Invasion Transport", 130, 45, 2, 4, 70, 3, isCivilian = true)
    )

    val SHIP_COMPONENTS: List<ShipComponent> = listOf(
        ShipComponent("engine_nuclear", "Nuclear Drive", ComponentType.ENGINE, 2, 10, 1),
        ShipComponent("engine_subspace", "Subspace Drive", ComponentType.ENGINE, 2, 25, 2, requiredTechId = "prop_2"),
        ShipComponent("engine_hyper", "Hyper-Drive", ComponentType.ENGINE, 3, 50, 3, requiredTechId = "prop_3"),

        ShipComponent("armor_titanium", "Titanium Armor", ComponentType.ARMOR, 3, 15, 30),
        ShipComponent("armor_neutronium", "Neutronium Armor", ComponentType.ARMOR, 4, 40, 75, requiredTechId = "const_3"),

        ShipComponent("shield_deflector", "Deflector Shield", ComponentType.SHIELD, 3, 20, 30, requiredTechId = "field_1"),
        ShipComponent("shield_class3", "Class III Shield", ComponentType.SHIELD, 4, 45, 65, requiredTechId = "field_2"),

        ShipComponent("weapon_laser", "Laser Beam", ComponentType.WEAPON, 3, 25, 18, range = 3),
        ShipComponent("weapon_plasma", "Plasma Torpedo", ComponentType.WEAPON, 5, 60, 42, range = 4, requiredTechId = "weap_2"),
        ShipComponent("weapon_deathray", "Death Ray", ComponentType.WEAPON, 8, 120, 95, range = 5, requiredTechId = "weap_3"),

        ShipComponent("comp_basic", "Targeting Computer", ComponentType.COMPUTER, 1, 15, 12),
        ShipComponent("comp_quantum", "Quantum AI Computer", ComponentType.COMPUTER, 2, 40, 35, requiredTechId = "comp_3"),

        // Tactical Special Modules
        ShipComponent("spec_cloak", "Phase Cloaking Field", ComponentType.SPECIAL, 2, 55, 25, special = SpecialModule.CLOAKING, requiredTechId = "field_2"),
        ShipComponent("spec_repair", "Nanite Repair Bots", ComponentType.SPECIAL, 2, 45, 20, special = SpecialModule.REPAIR_BOTS),
        ShipComponent("spec_pd", "Point-Defense Flak", ComponentType.SPECIAL, 2, 40, 22, special = SpecialModule.POINT_DEFENSE),
        ShipComponent("spec_emp", "EMP Shockwave Emitter", ComponentType.SPECIAL, 3, 70, 30, range = 3, special = SpecialModule.EMP_PULSE, requiredTechId = "field_3"),
        ShipComponent("spec_tractor", "Subspace Tractor Beam", ComponentType.SPECIAL, 2, 40, 15, range = 3, special = SpecialModule.TRACTOR_BEAM),
        ShipComponent("spec_bombs", "Antimatter Bomb Bay", ComponentType.SPECIAL, 3, 65, 45, range = 2, special = SpecialModule.PLANETARY_BOMBS, requiredTechId = "weap_3")
    )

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
