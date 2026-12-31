export type GameStateStatus = 'TITLE' | 'PLAYING' | 'COMBAT' | 'INVASION' | 'EVENT' | 'VICTORY' | 'DEFEAT';

export type RaceId = 'terran' | 'mechanoid' | 'psilon' | 'klackon' | 'silicoid' | 'draconis' | 'zeedian' | 'orionSyndicate';

export interface RaceTrait {
  id: RaceId;
  name: string;
  adjective: string;
  leader: string;
  color: string;
  description: string;
  bonuses: {
    research?: number;
    production?: number;
    growth?: number;
    combat?: number;
    culture?: number;
    trade?: number;
  };
}

export type TechCategory = 'computers' | 'construction' | 'forceFields' | 'planetology' | 'propulsion' | 'weapons' | 'megastructures';

export interface TechItem {
  id: string;
  name: string;
  category: TechCategory;
  tier: number;
  cost: number;
  description: string;
  prereqs: string[];
  unlocks: {
    building?: string;
    shipComponent?: string;
    hull?: string;
    megastructure?: string;
  };
}

export type BuildingType = 'factory' | 'orbitalShipyard' | 'researchLab' | 'planetaryShield' | 'missileBase' | 'hydroponicsFarm' | 'culturalCenter' | 'tradeExchange' | 'deepSpaceScanner';

export interface Building {
  id: BuildingType;
  name: string;
  cost: number;
  maintenance: number;
  outputBonus: {
    production?: number;
    research?: number;
    food?: number;
    shield?: number;
    culture?: number;
    trade?: number;
    sensor?: number;
  };
  description: string;
}

export type MegastructureType = 'dysonSphere' | 'ringWorld' | 'scienceNexus' | 'titanShipyard';

export interface Megastructure {
  id: MegastructureType;
  name: string;
  systemId: string;
  cost: number;
  progress: number;
  isComplete: boolean;
  bonus: string;
}

export interface Starbase {
  id: string;
  systemId: string;
  name: string;
  level: 1 | 2 | 3;
  shieldStrength: number;
  weaponPower: number;
  modules: string[];
}

export interface PopUnit {
  id: string;
  species: RaceId;
  job: 'worker' | 'scientist' | 'administrator';
  happiness: number;
}

export type PlanetType = 'terran' | 'ocean' | 'arid' | 'barren' | 'tundra' | 'volcanic' | 'gaia';

export interface Planet {
  id: string;
  systemId: string;
  name: string;
  type: PlanetType;
  maxPopulation: number;
  mineralRichness: 'poor' | 'moderate' | 'rich' | 'ultra-rich';
  pops: PopUnit[];
  foodAlloc: number;
  prodAlloc: number;
  researchAlloc: number;
  owner: string | null;
  cultureScore: number;
  buildings: BuildingType[];
  currentBuild: {
    type: 'building' | 'ship' | 'starbase' | 'megastructure';
    itemId: string;
    progress: number;
    cost: number;
  } | null;
}

export interface StarSystem {
  id: string;
  name: string;
  x: number;
  y: number;
  planets: Planet[];
  starbase?: Starbase;
  megastructure?: Megastructure;
  isOrion?: boolean;
  nebula?: boolean;
  culturalInfluence: Record<string, number>;
  exploredBy?: string[];
}

export type HullSize = 'scout' | 'destroyer' | 'cruiser' | 'battleship' | 'dreadnought' | 'colonyShip' | 'transportShip';

export interface ShipHull {
  id: HullSize;
  name: string;
  cost: number;
  space: number;
  hp: number;
  defaultSlots: number;
  isCivilian?: boolean;
}

export type ComponentType = 'engine' | 'armor' | 'shield' | 'weapon' | 'computer';

export interface ShipComponent {
  id: string;
  name: string;
  type: ComponentType;
  space: number;
  cost: number;
  power: number;
  range?: number;
}

export interface ShipDesign {
  id: string;
  empireId: string;
  name: string;
  hull: HullSize;
  components: string[];
  attack: number;
  defense: number;
  hp: number;
  speed: number;
  cost: number;
}

export interface FleetShip {
  designId: string;
  count: number;
}

export interface Fleet {
  id: string;
  empireId: string;
  x: number;
  y: number;
  targetSystemId: string | null;
  originSystemId: string;
  progress: number;
  totalTurns: number;
  currentTurn: number;
  ships: FleetShip[];
}

export interface TradeRoute {
  id: string;
  empireId: string;
  partnerEmpireId: string;
  value: number; // BC per turn
}

export interface Empire {
  id: string;
  name: string;
  race: RaceId;
  leader: string;
  color: string;
  isPlayer: boolean;
  bc: number;
  researchPoints: number;
  currentTechId: string | null;
  researchedTechs: string[];
  techProgress: Record<string, number>;
  customDesigns: ShipDesign[];
  relations: Record<string, number>;
  status: Record<string, 'peace' | 'war' | 'alliance' | 'non-aggression'>;
  tradeRoutes: TradeRoute[];
}

export interface TacticalUnit {
  id: string;
  designId: string;
  name: string;
  empireId: string;
  x: number;
  y: number;
  hp: number;
  maxHp: number;
  attack: number;
  defense: number;
  range: number;
  speed: number;
  hasMoved: boolean;
  hasActed: boolean;
}

export interface CombatState {
  systemId: string;
  attackerEmpireId: string;
  defenderEmpireId: string;
  units: TacticalUnit[];
  log: string[];
  turn: number;
  isFinished: boolean;
  winner: string | null;
}

export interface InvasionState {
  systemId: string;
  planetId: string;
  attackerEmpireId: string;
  defenderEmpireId: string;
  attackerTroops: number;
  defenderTroops: number;
  log: string[];
  isFinished: boolean;
  success: boolean;
}

export interface SenateResolution {
  id: string;
  title: string;
  description: string;
  proposerId: string;
  votes: Record<string, 'yes' | 'no' | 'abstain'>;
  isPassed?: boolean;
}

export interface RandomEvent {
  id: string;
  title: string;
  description: string;
  effectType: 'bonus_bc' | 'tech_boost' | 'pirate_attack' | 'comet_discovery';
  effectValue: number;
  choices?: EventChoice[];
}

// Anomalies/events present a decision, not just a notification (Stellaris-style).
export interface EventChoice {
  id: string;
  label: string;
  effectType: 'bonus_bc' | 'tech_boost' | 'pirate_attack' | 'comet_discovery' | 'none';
  effectValue: number;
}

export interface GameSettings {
  galaxySize: 'small' | 'medium' | 'massive';
  difficulty: 'easy' | 'normal' | 'hard';
  aiCount: number;
  selectedAiRaces: RaceId[];
  randomEventsEnabled: boolean;
}

export interface GameState {
  status: GameStateStatus;
  turn: number;
  playerEmpireId: string;
  empires: Empire[];
  systems: StarSystem[];
  fleets: Fleet[];
  activeCombat: CombatState | null;
  activeInvasion: InvasionState | null;
  activeEvent: RandomEvent | null;
  senateResolution: SenateResolution | null;
  settings: GameSettings;
  victoryType?: 'conquest' | 'tech' | 'population' | 'diplomatic';
}
