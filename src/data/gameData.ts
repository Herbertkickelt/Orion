import { RaceTrait, TechItem, Building, ShipHull, ShipComponent, RandomEvent } from '../types/game';

export const RACES: Record<string, RaceTrait> = {
  terran: {
    id: 'terran',
    name: 'Terran Directorate',
    adjective: 'Terran',
    leader: 'President Arthur Vance',
    color: '#3B82F6',
    description: 'Balanced diplomats and explorers with strong adaptability across all colonial environments.',
    bonuses: { research: 0.1, production: 0.1, culture: 0.2 }
  },
  mechanoid: {
    id: 'mechanoid',
    name: 'Cybertronic Mechanoids',
    adjective: 'Mechanoid',
    leader: 'Unit-Zero',
    color: '#06B6D4',
    description: 'Synthetic hive mind with extreme industrial production and advanced computing power.',
    bonuses: { production: 0.25, research: 0.15 }
  },
  psilon: {
    id: 'psilon',
    name: 'Psilon Technocracy',
    adjective: 'Psilon',
    leader: 'Supreme Counciler Vos',
    color: '#8B5CF6',
    description: 'Master scientists whose technological research speed outpaces all other galactic civilizations.',
    bonuses: { research: 0.35 }
  },
  klackon: {
    id: 'klackon',
    name: 'Klackon Swarm',
    adjective: 'Klackon',
    leader: 'Queen Xrixa',
    color: '#10B981',
    description: 'Industrious insectoid collective that converts minerals into planetary output with zero waste.',
    bonuses: { production: 0.3, growth: 0.2 }
  },
  silicoid: {
    id: 'silicoid',
    name: 'Silicoid Lithovores',
    adjective: 'Silicoid',
    leader: 'Lithos Prime',
    color: '#F59E0B',
    description: 'Rock-based lifeforms unaffected by hostile planet conditions or pollution.',
    bonuses: { combat: 0.2, culture: 0.1 }
  },
  draconis: {
    id: 'draconis',
    name: 'Draconis Star Empire',
    adjective: 'Draconian',
    leader: 'Emperor Krixus',
    color: '#EF4444',
    description: 'Fierce reptilian warlords with formidable warship attack bonuses and aggressive expansionism.',
    bonuses: { combat: 0.3, production: 0.1 }
  },
  zeedian: {
    id: 'zeedian',
    name: 'Zeedian Collective',
    adjective: 'Zeedian',
    leader: 'Prime Overseer Zix',
    color: '#14B8A6',
    description: 'Psionic telepathic masters who excel in diplomacy, intelligence gathering, and cultural influence.',
    bonuses: { culture: 0.3, research: 0.1 }
  },
  orionSyndicate: {
    id: 'orionSyndicate',
    name: 'Orion Trade Syndicate',
    adjective: 'Syndicate',
    leader: 'Director Cash',
    color: '#EAB308',
    description: 'Master merchants and smugglers generating massive MegaCredit revenues from interstellar trade.',
    bonuses: { trade: 0.35, production: 0.1 }
  }
};

export const RANDOM_EVENTS: RandomEvent[] = [
  {
    id: 'event_boom',
    title: 'Interstellar Economic Boom',
    description: 'A surge in merchant activity across trade lanes has injected substantial capital into your imperial treasuries.',
    effectType: 'bonus_bc',
    effectValue: 400,
    choices: [
      { id: 'bank', label: 'Bank the windfall (+400 BC)', effectType: 'bonus_bc', effectValue: 400 },
      { id: 'reinvest', label: 'Reinvest in research (+150 RP)', effectType: 'tech_boost', effectValue: 150 }
    ]
  },
  {
    id: 'event_breakthrough',
    title: 'Ancient Precursor Cache',
    description: 'Scout probes discovered a derelict precursor research station, yielding valuable scientific breakthroughs.',
    effectType: 'tech_boost',
    effectValue: 250,
    choices: [
      { id: 'salvage', label: 'Salvage the data cores (+250 RP)', effectType: 'tech_boost', effectValue: 250 },
      { id: 'sell', label: 'Sell artifacts on the market (+300 BC)', effectType: 'bonus_bc', effectValue: 300 }
    ]
  },
  {
    id: 'event_pirates',
    title: 'Space Pirate Raid',
    description: 'A rogue armada of deep-space marauders launched a surprise raid on outer colonies!',
    effectType: 'pirate_attack',
    effectValue: 150,
    choices: [
      { id: 'pay', label: 'Pay the privateers (-150 BC)', effectType: 'pirate_attack', effectValue: 150 },
      { id: 'defy', label: 'Defy them, salvage raider tech (+100 RP)', effectType: 'tech_boost', effectValue: 100 }
    ]
  },
  {
    id: 'event_comet',
    title: 'Rich Mineral Comet Sighting',
    description: 'A comet rich in rare neutronium and heavy isotopes entered orbit around a colony system.',
    effectType: 'comet_discovery',
    effectValue: 200,
    choices: [
      { id: 'mine', label: 'Mine the comet (+200 BC)', effectType: 'comet_discovery', effectValue: 200 },
      { id: 'study', label: 'Study its composition (+120 RP)', effectType: 'tech_boost', effectValue: 120 }
    ]
  }
];

export const TECHNOLOGIES: TechItem[] = [
  { id: 'comp_1', name: 'Positronic Computer', category: 'computers', tier: 1, cost: 50, description: 'Advanced processing cores for targeting and guidance.', prereqs: [], unlocks: { shipComponent: 'comp_basic' } },
  { id: 'comp_2', name: 'Subspace Scanner', category: 'computers', tier: 2, cost: 120, description: 'Long-range sensors revealing enemy fleet movements.', prereqs: ['comp_1'], unlocks: { shipComponent: 'sensor_subspace', building: 'deepSpaceScanner' } },
  { id: 'comp_3', name: 'Quantum AI Matrix', category: 'computers', tier: 3, cost: 300, description: 'Autonomous battlefield AI calculating tactical evasion.', prereqs: ['comp_2'], unlocks: { shipComponent: 'comp_quantum' } },

  { id: 'const_1', name: 'Automated Factories', category: 'construction', tier: 1, cost: 40, description: 'Robotic assembly lines boosting industrial output.', prereqs: [], unlocks: { building: 'factory' } },
  { id: 'const_2', name: 'Orbital Shipyard', category: 'construction', tier: 2, cost: 110, description: 'Advanced space docks accelerating starship production.', prereqs: ['const_1'], unlocks: { building: 'orbitalShipyard' } },
  { id: 'const_3', name: 'Neutronium Armor', category: 'construction', tier: 3, cost: 250, description: 'Ultra-dense molecular armor resisting heavy plasma weaponry.', prereqs: ['const_2'], unlocks: { shipComponent: 'armor_neutronium', hull: 'dreadnought' } },

  { id: 'field_1', name: 'Deflector Shields', category: 'forceFields', tier: 1, cost: 60, description: 'Electromagnetic energy barrier deflecting incoming energy bolts.', prereqs: [], unlocks: { shipComponent: 'shield_deflector', building: 'planetaryShield' } },
  { id: 'field_2', name: 'Class III Shield', category: 'forceFields', tier: 2, cost: 150, description: 'Heavy multi-layered shielding absorbing massive explosive yields.', prereqs: ['field_1'], unlocks: { shipComponent: 'shield_class3' } },
  { id: 'field_3', name: 'Planetary Dissolver Shield', category: 'forceFields', tier: 3, cost: 350, description: 'Impenetrable planetary defense shield against orbital bombardment.', prereqs: ['field_2'], unlocks: { building: 'planetaryShield' } },

  { id: 'planet_1', name: 'Controlled Atmosphere', category: 'planetology', tier: 1, cost: 50, description: 'Atmospheric domes allowing colonization of arid worlds.', prereqs: [], unlocks: { building: 'hydroponicsFarm' } },
  { id: 'planet_2', name: 'Advanced Soil Enrichment', category: 'planetology', tier: 2, cost: 120, description: 'Genetically engineered crops multiplying food yields.', prereqs: ['planet_1'], unlocks: { building: 'culturalCenter' } },
  { id: 'planet_3', name: 'Ecological Restoration', category: 'planetology', tier: 3, cost: 280, description: 'Terraforming harsh volcanic worlds into lush garden planets.', prereqs: ['planet_2'], unlocks: {} },

  { id: 'prop_1', name: 'Nuclear Engines', category: 'propulsion', tier: 1, cost: 40, description: 'Reliable sublight and warp drives for star system transit.', prereqs: [], unlocks: { shipComponent: 'engine_nuclear' } },
  { id: 'prop_2', name: 'Subspace Interdriver', category: 'propulsion', tier: 2, cost: 110, description: 'Faster warp corridors cutting inter-system travel times.', prereqs: ['prop_1'], unlocks: { shipComponent: 'engine_subspace' } },
  { id: 'prop_3', name: 'Hyper-Drive Core', category: 'propulsion', tier: 3, cost: 270, description: 'Instantaneous fold-space propulsion across the galaxy.', prereqs: ['prop_2'], unlocks: { shipComponent: 'engine_hyper' } },

  { id: 'weap_1', name: 'Laser Beam', category: 'weapons', tier: 1, cost: 45, description: 'Focused beam energy weapon standard for corvette defense.', prereqs: [], unlocks: { shipComponent: 'weapon_laser' } },
  { id: 'weap_2', name: 'Plasma Torpedoes', category: 'weapons', tier: 2, cost: 130, description: 'Self-guided energetic plasma warheads punching through armor.', prereqs: ['weap_1'], unlocks: { shipComponent: 'weapon_plasma' } },
  { id: 'weap_3', name: 'Death Ray Disruptor', category: 'weapons', tier: 3, cost: 320, description: 'Devastating focal disintegration beam weapon.', prereqs: ['weap_2'], unlocks: { shipComponent: 'weapon_deathray' } },

  { id: 'mega_1', name: 'Megastructure Engineering', category: 'megastructures', tier: 3, cost: 500, description: 'Enables construction of Dyson Spheres and Ringworlds.', prereqs: ['const_3', 'field_3'], unlocks: { megastructure: 'dysonSphere' } }
];

export const BUILDINGS: Record<string, Building> = {
  factory: {
    id: 'factory',
    name: 'Robotic Factory',
    cost: 100,
    maintenance: 2,
    outputBonus: { production: 6 },
    description: 'Increases industrial manufacturing output of the colony.'
  },
  orbitalShipyard: {
    id: 'orbitalShipyard',
    name: 'Orbital Shipyard',
    cost: 180,
    maintenance: 4,
    outputBonus: { production: 12 },
    description: 'Orbital dockyards accelerating starship construction speed.'
  },
  researchLab: {
    id: 'researchLab',
    name: 'Research Laboratory',
    cost: 120,
    maintenance: 3,
    outputBonus: { research: 10 },
    description: 'Generates advanced scientific research points per turn.'
  },
  culturalCenter: {
    id: 'culturalCenter',
    name: 'Cultural Broadcasting Center',
    cost: 140,
    maintenance: 2,
    outputBonus: { culture: 15 },
    description: 'Broadcasts imperial art and values, expanding cultural borders.'
  },
  tradeExchange: {
    id: 'tradeExchange',
    name: 'Interstellar Trade Exchange',
    cost: 160,
    maintenance: 2,
    outputBonus: { trade: 25 },
    description: 'Boosts private merchant shipping and taxation revenue.'
  },
  deepSpaceScanner: {
    id: 'deepSpaceScanner',
    name: 'Deep Space Scanner Array',
    cost: 200,
    maintenance: 4,
    outputBonus: { sensor: 5 },
    description: 'Advanced sensor array tracking fleet movements across multiple star sectors.'
  },
  planetaryShield: {
    id: 'planetaryShield',
    name: 'Planetary Shield Generator',
    cost: 250,
    maintenance: 5,
    outputBonus: { shield: 60 },
    description: 'Protects surface population and structures from orbital bombardment.'
  },
  missileBase: {
    id: 'missileBase',
    name: 'Surface Missile Base',
    cost: 150,
    maintenance: 3,
    outputBonus: { shield: 30 },
    description: 'Automated ground-to-orbit defense missile battery.'
  },
  hydroponicsFarm: {
    id: 'hydroponicsFarm',
    name: 'Hydroponics Farm',
    cost: 80,
    maintenance: 1,
    outputBonus: { food: 8 },
    description: 'Produces abundant sustenance to support colony population.'
  }
};

export const SHIP_HULLS: Record<string, ShipHull> = {
  scout: { id: 'scout', name: 'Scout Corvette', cost: 40, space: 20, hp: 30, defaultSlots: 3 },
  destroyer: { id: 'destroyer', name: 'Destroyer', cost: 90, space: 50, hp: 70, defaultSlots: 5 },
  cruiser: { id: 'cruiser', name: 'Combat Cruiser', cost: 180, space: 100, hp: 150, defaultSlots: 7 },
  battleship: { id: 'battleship', name: 'Command Battleship', cost: 350, space: 200, hp: 300, defaultSlots: 10 },
  dreadnought: { id: 'dreadnought', name: 'Imperial Dreadnought', cost: 600, space: 350, hp: 550, defaultSlots: 14 },
  colonyShip: { id: 'colonyShip', name: 'Colony Transport', cost: 120, space: 40, hp: 40, defaultSlots: 2, isCivilian: true },
  transportShip: { id: 'transportShip', name: 'Troop Invasion Transport', cost: 150, space: 60, hp: 60, defaultSlots: 3, isCivilian: true }
};

export const SHIP_COMPONENTS: ShipComponent[] = [
  { id: 'engine_nuclear', name: 'Nuclear Drive', type: 'engine', space: 2, cost: 10, power: 1 },
  { id: 'engine_subspace', name: 'Subspace Drive', type: 'engine', space: 2, cost: 25, power: 2 },
  { id: 'engine_hyper', name: 'Hyper-Drive', type: 'engine', space: 3, cost: 50, power: 3 },

  { id: 'armor_titanium', name: 'Titanium Armor', type: 'armor', space: 3, cost: 15, power: 25 },
  { id: 'armor_neutronium', name: 'Neutronium Armor', type: 'armor', space: 4, cost: 40, power: 60 },

  { id: 'shield_deflector', name: 'Deflector Shield', type: 'shield', space: 3, cost: 20, power: 20 },
  { id: 'shield_class3', name: 'Class III Shield', type: 'shield', space: 4, cost: 45, power: 40 },

  { id: 'weapon_laser', name: 'Laser Beam', type: 'weapon', space: 3, cost: 25, power: 15, range: 3 },
  { id: 'weapon_plasma', name: 'Plasma Torpedo', type: 'weapon', space: 5, cost: 60, power: 35, range: 4 },
  { id: 'weapon_deathray', name: 'Death Ray', type: 'weapon', space: 8, cost: 120, power: 85, range: 5 },

  { id: 'comp_basic', name: 'Targeting Computer', type: 'computer', space: 1, cost: 15, power: 10 },
  { id: 'comp_quantum', name: 'Quantum AI Computer', type: 'computer', space: 2, cost: 40, power: 30 }
];
