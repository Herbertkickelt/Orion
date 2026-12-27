package com.stellarorion.strategy.data

import com.stellarorion.strategy.domain.model.*

object GameData {
    val RACES: Map<RaceId, RaceTrait> = mapOf(
        RaceId.TERRAN to RaceTrait(
            id = RaceId.TERRAN,
            name = "Terran Directorate",
            adjective = "Terran",
            leader = "President Arthur Vance",
            colorHex = 0xFF3B82F6,
            description = "Balanced diplomats and explorers with strong adaptability across all colonial environments.",
            bonuses = RaceBonuses(research = 0.1, production = 0.1, culture = 0.2)
        ),
        RaceId.MECHANOID to RaceTrait(
            id = RaceId.MECHANOID,
            name = "Cybertronic Mechanoids",
            adjective = "Mechanoid",
            leader = "Unit-Zero",
            colorHex = 0xFF06B6D4,
            description = "Synthetic hive mind with extreme industrial production and advanced computing power.",
            bonuses = RaceBonuses(production = 0.25, research = 0.15)
        ),
        RaceId.PSILON to RaceTrait(
            id = RaceId.PSILON,
            name = "Psilon Technocracy",
            adjective = "Psilon",
            leader = "Supreme Counciler Vos",
            colorHex = 0xFF8B5CF6,
            description = "Master scientists whose technological research speed outpaces all other galactic civilizations.",
            bonuses = RaceBonuses(research = 0.35)
        ),
        RaceId.KLACKON to RaceTrait(
            id = RaceId.KLACKON,
            name = "Klackon Swarm",
            adjective = "Klackon",
            leader = "Queen Xrixa",
            colorHex = 0xFF10B981,
            description = "Industrious insectoid collective that converts minerals into planetary output with zero waste.",
            bonuses = RaceBonuses(production = 0.3, growth = 0.2)
        ),
        RaceId.SILICOID to RaceTrait(
            id = RaceId.SILICOID,
            name = "Silicoid Lithovores",
            adjective = "Silicoid",
            leader = "Lithos Prime",
            colorHex = 0xFFF59E0B,
            description = "Rock-based lifeforms unaffected by hostile planet conditions or pollution.",
            bonuses = RaceBonuses(combat = 0.2, culture = 0.1)
        ),
        RaceId.DRACONIS to RaceTrait(
            id = RaceId.DRACONIS,
            name = "Draconis Star Empire",
            adjective = "Draconian",
            leader = "Emperor Krixus",
            colorHex = 0xFFEF4444,
            description = "Fierce reptilian warlords with formidable warship attack bonuses and aggressive expansionism.",
            bonuses = RaceBonuses(combat = 0.3, production = 0.1)
        ),
        RaceId.ZEEDIAN to RaceTrait(
            id = RaceId.ZEEDIAN,
            name = "Zeedian Collective",
            adjective = "Zeedian",
            leader = "Prime Overseer Zix",
            colorHex = 0xFF14B8A6,
            description = "Psionic telepathic masters who excel in diplomacy, intelligence gathering, and cultural influence.",
            bonuses = RaceBonuses(culture = 0.3, research = 0.1)
        ),
        RaceId.ORION_SYNDICATE to RaceTrait(
            id = RaceId.ORION_SYNDICATE,
            name = "Orion Trade Syndicate",
            adjective = "Syndicate",
            leader = "Director Cash",
            colorHex = 0xFFEAB308,
            description = "Master merchants and smugglers generating massive MegaCredit revenues from interstellar trade.",
            bonuses = RaceBonuses(trade = 0.35, production = 0.1)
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
        )
    )

    val TECHNOLOGIES: List<TechItem> = listOf(
        TechItem("comp_1", "Positronic Computer", TechCategory.COMPUTERS, 1, 50, "Advanced processing cores for targeting and guidance.", emptyList(), TechUnlocks(shipComponent = "comp_basic")),
        TechItem("comp_2", "Subspace Scanner", TechCategory.COMPUTERS, 2, 120, "Long-range sensors revealing enemy fleet movements.", listOf("comp_1"), TechUnlocks(building = BuildingType.DEEP_SPACE_SCANNER)),
        TechItem("comp_3", "Quantum AI Matrix", TechCategory.COMPUTERS, 3, 300, "Autonomous battlefield AI calculating tactical evasion.", listOf("comp_2"), TechUnlocks(shipComponent = "comp_quantum")),

        TechItem("const_1", "Automated Factories", TechCategory.CONSTRUCTION, 1, 40, "Robotic assembly lines boosting industrial output.", emptyList(), TechUnlocks(building = BuildingType.FACTORY)),
        TechItem("const_2", "Orbital Shipyard", TechCategory.CONSTRUCTION, 2, 110, "Advanced space docks accelerating starship production.", listOf("const_1"), TechUnlocks(building = BuildingType.ORBITAL_SHIPYARD)),
        TechItem("const_3", "Neutronium Armor", TechCategory.CONSTRUCTION, 3, 250, "Ultra-dense molecular armor resisting heavy plasma weaponry.", listOf("const_2"), TechUnlocks(shipComponent = "armor_neutronium", hull = HullSize.DREADNOUGHT)),

        TechItem("field_1", "Deflector Shields", TechCategory.FORCE_FIELDS, 1, 60, "Electromagnetic energy barrier deflecting incoming energy bolts.", emptyList(), TechUnlocks(shipComponent = "shield_deflector", building = BuildingType.PLANETARY_SHIELD)),
        TechItem("field_2", "Class III Shield", TechCategory.FORCE_FIELDS, 2, 150, "Heavy multi-layered shielding absorbing massive explosive yields.", listOf("field_1"), TechUnlocks(shipComponent = "shield_class3")),
        TechItem("field_3", "Planetary Dissolver Shield", TechCategory.FORCE_FIELDS, 3, 350, "Impenetrable planetary defense shield against orbital bombardment.", listOf("field_2"), TechUnlocks(building = BuildingType.PLANETARY_SHIELD)),

        TechItem("planet_1", "Controlled Atmosphere", TechCategory.PLANETOLOGY, 1, 50, "Atmospheric domes allowing colonization of arid worlds.", emptyList(), TechUnlocks(building = BuildingType.HYDROPONICS_FARM)),
        TechItem("planet_2", "Advanced Soil Enrichment", TechCategory.PLANETOLOGY, 2, 120, "Genetically engineered crops multiplying food yields.", listOf("planet_1"), TechUnlocks(building = BuildingType.CULTURAL_CENTER)),
        TechItem("planet_3", "Ecological Restoration", TechCategory.PLANETOLOGY, 3, 280, "Terraforming harsh volcanic worlds into lush garden planets.", listOf("planet_2")),

        TechItem("prop_1", "Nuclear Engines", TechCategory.PROPULSION, 1, 40, "Reliable sublight and warp drives for star system transit.", emptyList(), TechUnlocks(shipComponent = "engine_nuclear")),
        TechItem("prop_2", "Subspace Interdriver", TechCategory.PROPULSION, 2, 110, "Faster warp corridors cutting inter-system travel times.", listOf("prop_1"), TechUnlocks(shipComponent = "engine_subspace")),
        TechItem("prop_3", "Hyper-Drive Core", TechCategory.PROPULSION, 3, 270, "Instantaneous fold-space propulsion across the galaxy.", listOf("prop_2"), TechUnlocks(shipComponent = "engine_hyper")),

        TechItem("weap_1", "Laser Beam", TechCategory.WEAPONS, 1, 45, "Focused beam energy weapon standard for corvette defense.", emptyList(), TechUnlocks(shipComponent = "weapon_laser")),
        TechItem("weap_2", "Plasma Torpedoes", TechCategory.WEAPONS, 2, 130, "Self-guided energetic plasma warheads punching through armor.", listOf("weap_1"), TechUnlocks(shipComponent = "weapon_plasma")),
        TechItem("weap_3", "Death Ray Disruptor", TechCategory.WEAPONS, 3, 320, "Devastating focal disintegration beam weapon.", listOf("weap_2"), TechUnlocks(shipComponent = "weapon_deathray")),

        TechItem("mega_1", "Megastructure Engineering", TechCategory.MEGASTRUCTURES, 3, 500, "Enables construction of Dyson Spheres and Ringworlds.", listOf("const_3", "field_3"), TechUnlocks(megastructure = MegastructureType.DYSON_SPHERE))
    )

    val BUILDINGS: Map<BuildingType, Building> = mapOf(
        BuildingType.FACTORY to Building(BuildingType.FACTORY, "Robotic Factory", 100, 2, BuildingOutputBonus(production = 6), "Increases industrial manufacturing output of the colony."),
        BuildingType.ORBITAL_SHIPYARD to Building(BuildingType.ORBITAL_SHIPYARD, "Orbital Shipyard", 180, 4, BuildingOutputBonus(production = 12), "Orbital dockyards accelerating starship construction speed."),
        BuildingType.RESEARCH_LAB to Building(BuildingType.RESEARCH_LAB, "Research Laboratory", 120, 3, BuildingOutputBonus(research = 10), "Generates advanced scientific research points per turn."),
        BuildingType.CULTURAL_CENTER to Building(BuildingType.CULTURAL_CENTER, "Cultural Broadcasting Center", 140, 2, BuildingOutputBonus(culture = 15), "Broadcasts imperial art and values, expanding cultural borders."),
        BuildingType.TRADE_EXCHANGE to Building(BuildingType.TRADE_EXCHANGE, "Interstellar Trade Exchange", 160, 2, BuildingOutputBonus(trade = 25), "Boosts private merchant shipping and taxation revenue."),
        BuildingType.DEEP_SPACE_SCANNER to Building(BuildingType.DEEP_SPACE_SCANNER, "Deep Space Scanner Array", 200, 4, BuildingOutputBonus(sensor = 5), "Advanced sensor array tracking fleet movements across sectors."),
        BuildingType.PLANETARY_SHIELD to Building(BuildingType.PLANETARY_SHIELD, "Planetary Shield Generator", 250, 5, BuildingOutputBonus(shield = 60), "Protects surface population from orbital bombardment."),
        BuildingType.MISSILE_BASE to Building(BuildingType.MISSILE_BASE, "Surface Missile Base", 150, 3, BuildingOutputBonus(shield = 30), "Automated ground-to-orbit defense missile battery."),
        BuildingType.HYDROPONICS_FARM to Building(BuildingType.HYDROPONICS_FARM, "Hydroponics Farm", 80, 1, BuildingOutputBonus(food = 8), "Produces abundant sustenance to support colony population.")
    )

    val SHIP_HULLS: Map<HullSize, ShipHull> = mapOf(
        HullSize.SCOUT to ShipHull(HullSize.SCOUT, "Scout Corvette", 40, 20, 30, 3),
        HullSize.DESTROYER to ShipHull(HullSize.DESTROYER, "Destroyer", 90, 50, 70, 5),
        HullSize.CRUISER to ShipHull(HullSize.CRUISER, "Combat Cruiser", 180, 100, 150, 7),
        HullSize.BATTLESHIP to ShipHull(HullSize.BATTLESHIP, "Command Battleship", 350, 200, 300, 10),
        HullSize.DREADNOUGHT to ShipHull(HullSize.DREADNOUGHT, "Imperial Dreadnought", 600, 350, 550, 14),
        HullSize.COLONY_SHIP to ShipHull(HullSize.COLONY_SHIP, "Colony Transport", 120, 40, 40, 2, isCivilian = true),
        HullSize.TRANSPORT_SHIP to ShipHull(HullSize.TRANSPORT_SHIP, "Troop Invasion Transport", 150, 60, 60, 3, isCivilian = true)
    )

    val SHIP_COMPONENTS: List<ShipComponent> = listOf(
        ShipComponent("engine_nuclear", "Nuclear Drive", ComponentType.ENGINE, 2, 10, 1),
        ShipComponent("engine_subspace", "Subspace Drive", ComponentType.ENGINE, 2, 25, 2),
        ShipComponent("engine_hyper", "Hyper-Drive", ComponentType.ENGINE, 3, 50, 3),

        ShipComponent("armor_titanium", "Titanium Armor", ComponentType.ARMOR, 3, 15, 25),
        ShipComponent("armor_neutronium", "Neutronium Armor", ComponentType.ARMOR, 4, 40, 60),

        ShipComponent("shield_deflector", "Deflector Shield", ComponentType.SHIELD, 3, 20, 20),
        ShipComponent("shield_class3", "Class III Shield", ComponentType.SHIELD, 4, 45, 40),

        ShipComponent("weapon_laser", "Laser Beam", ComponentType.WEAPON, 3, 25, 15, range = 3),
        ShipComponent("weapon_plasma", "Plasma Torpedo", ComponentType.WEAPON, 5, 60, 35, range = 4),
        ShipComponent("weapon_deathray", "Death Ray", ComponentType.WEAPON, 8, 120, 85, range = 5),

        ShipComponent("comp_basic", "Targeting Computer", ComponentType.COMPUTER, 1, 15, 10),
        ShipComponent("comp_quantum", "Quantum AI Computer", ComponentType.COMPUTER, 2, 40, 30)
    )
}
