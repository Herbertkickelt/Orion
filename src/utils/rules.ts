import { GameState, Empire, StarSystem, Fleet, BuildingType, HullSize } from '../types/game';
import { TECHNOLOGIES, SHIP_HULLS, RACES } from '../data/gameData';

// Fleet movement: advances one turn along the route, snapping to the target on arrival.
export function advanceFleet(fleet: Fleet, systems: StarSystem[]): Fleet {
  if (!fleet.targetSystemId) return fleet;
  const target = systems.find(s => s.id === fleet.targetSystemId);
  if (!target) return { ...fleet, targetSystemId: null };
  const nextTurn = fleet.currentTurn + 1;
  if (nextTurn >= fleet.totalTurns) {
    return {
      ...fleet,
      x: target.x,
      y: target.y,
      originSystemId: target.id,
      targetSystemId: null,
      progress: 100,
      currentTurn: 0
    };
  }
  return {
    ...fleet,
    currentTurn: nextTurn,
    progress: Math.min(100, Math.floor((nextTurn / fleet.totalTurns) * 100))
  };
}

// Travel time between two points on the starmap (coords 10..90).
export function travelTurns(x1: number, y1: number, x2: number, y2: number): number {
  const dist = Math.hypot(x2 - x1, y2 - y1);
  return Math.max(1, Math.ceil(dist / 12));
}

// A fleet of the empire stationed at the system (not in transit).
export function fleetInOrbit(state: GameState, empireId: string, systemId: string): Fleet | undefined {
  return state.fleets.find(
    f => f.empireId === empireId && f.originSystemId === systemId && f.targetSystemId === null
  );
}

// The reported bug: colonization requires a colony ship in orbit of the target system.
export function colonyShipInOrbit(state: GameState, empireId: string, systemId: string): Fleet | undefined {
  return state.fleets.find(
    f =>
      f.empireId === empireId &&
      f.originSystemId === systemId &&
      f.targetSystemId === null &&
      f.ships.some(s => s.designId === 'colonyShip' && s.count > 0)
  );
}

// Consumes one colony ship from the fleet; drops the fleet when it runs empty.
export function consumeColonyShip(fleets: Fleet[], fleetId: string): Fleet[] {
  return fleets
    .map(f => {
      if (f.id !== fleetId) return f;
      const ships = f.ships
        .map(s => (s.designId === 'colonyShip' ? { ...s, count: s.count - 1 } : s))
        .filter(s => s.count > 0);
      return { ...f, ships };
    })
    .filter(f => f.ships.length > 0);
}

// Pure helper: adds a completed ship to the empire's fleet stationed at the system.
export function addShipToSystemFleet(fleets: Fleet[], empireId: string, sys: StarSystem, designId: string): Fleet[] {
  const existing = fleets.find(
    f => f.empireId === empireId && f.originSystemId === sys.id && f.targetSystemId === null
  );
  if (existing) {
    return fleets.map(f => {
      if (f.id !== existing.id) return f;
      const s = f.ships.find(sh => sh.designId === designId);
      if (s) return { ...f, ships: f.ships.map(sh => (sh.designId === designId ? { ...sh, count: sh.count + 1 } : sh)) };
      return { ...f, ships: [...f.ships, { designId, count: 1 }] };
    });
  }
  return [
    ...fleets,
    {
      id: 'fleet_' + Math.random().toString(36).substring(2, 9),
      empireId,
      x: sys.x,
      y: sys.y,
      originSystemId: sys.id,
      targetSystemId: null,
      progress: 100,
      totalTurns: 1,
      currentTurn: 1,
      ships: [{ designId, count: 1 }]
    }
  ];
}

// Research output per turn: base 45, +10 per research lab, +1 per 4% research allocation,
// scaled by the empire's racial research bonus.
export function computeResearchPerTurn(empire: Empire, systems: StarSystem[]): number {
  let labs = 0;
  let researchAllocSum = 0;
  systems.forEach(sys => {
    sys.planets.forEach(p => {
      if (p.owner === empire.id) {
        labs += p.buildings.filter(b => b === 'researchLab').length;
        researchAllocSum += p.researchAlloc;
      }
    });
  });
  const raceResearch = RACES[empire.race]?.bonuses?.research ?? 0;
  return Math.round((45 + labs * 10 + Math.floor(researchAllocSum / 4)) * (1 + raceResearch));
}

// Build speed per turn: pops with production allocation and racial production bonus.
export function computeBuildSpeed(popCount: number, prodAlloc: number, raceProduction: number): number {
  return Math.max(3, Math.floor(popCount * 6 * (prodAlloc / 50) * (1 + raceProduction)));
}

// Constructions gated behind research, derived from the tech tree.
export function buildingRequiresTech(buildingId: BuildingType): string | null {
  const tech = TECHNOLOGIES.find(t => t.unlocks?.building === buildingId);
  return tech ? tech.id : null;
}

export function componentRequiresTech(componentId: string): string | null {
  const tech = TECHNOLOGIES.find(t => t.unlocks?.shipComponent === componentId);
  return tech ? tech.id : null;
}

export function hullRequiresTech(hullId: HullSize): string | null {
  const tech = TECHNOLOGIES.find(t => t.unlocks?.hull === hullId);
  return tech ? tech.id : null;
}

export function isTechAvailable(empire: Empire, techId: string | null): boolean {
  if (techId === null) return true;
  return empire.researchedTechs.includes(techId);
}

// Civilian hulls (colony/transport) carry no weapons; custom designs are warships by definition.
export function isWarship(designId: string): boolean {
  const hull = SHIP_HULLS[designId];
  if (hull) return !hull.isCivilian;
  return true;
}

export function countShips(fleet: Fleet): number {
  return fleet.ships.reduce((acc, s) => acc + s.count, 0);
}
