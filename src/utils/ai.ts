import { GameState, Empire, StarSystem, Fleet } from '../types/game';
import { TECHNOLOGIES, BUILDINGS, SHIP_HULLS } from '../data/gameData';
import { advanceFleet, travelTurns, addShipToSystemFleet } from './rules';

export interface AIResult {
  empires: Empire[];
  systems: StarSystem[];
  fleets: Fleet[];
  combatTriggered: boolean;
  combatSystemId?: string;
  combatEnemyEmpireId?: string;
  logs: string[];
}

export function runAITurn(state: GameState): AIResult {
  let empires = state.empires.map(e => ({ ...e }));
  let systems = state.systems.map(sys => ({
    ...sys,
    planets: sys.planets.map(p => ({ ...p, pops: p.pops.map(pp => ({ ...pp})), buildings: [...p.buildings], currentBuild: p.currentBuild ? { ...p.currentBuild } : null }))
  }));
  let fleets = state.fleets.map(f => ({ ...f, ships: f.ships.map(s => ({ ...s })) }));
  const logs: string[] = [];
  let combatTriggered = false;
  let combatSystemId: string | undefined;
  let combatEnemyEmpireId: string | undefined;

  for (let i = 0; i < empires.length; i++) {
    const empire = empires[i];
    if (empire.isPlayer) continue;

    // 1. Research
    if (!empire.currentTechId) {
      const availableTechs = TECHNOLOGIES.filter(t =>
        !empire.researchedTechs.includes(t.id) &&
        t.prereqs.every(p => empire.researchedTechs.includes(p))
      );
      if (availableTechs.length > 0) {
        const picked = availableTechs[Math.floor(Math.random() * availableTechs.length)];
        empire.currentTechId = picked.id;
      }
    } else {
      const currentTech = TECHNOLOGIES.find(t => t.id === empire.currentTechId);
      if (currentTech) {
        const curProgress = (empire.techProgress[currentTech.id] || 0) + 25 + Math.floor(Math.random() * 15);
        empire.techProgress = { ...empire.techProgress, [currentTech.id]: curProgress };
        if (curProgress >= currentTech.cost) {
          empire.researchedTechs = [...empire.researchedTechs, currentTech.id];
          empire.currentTechId = null;
        }
      }
    }

    // 2. Colony management for AI
    const hasColonyShip = fleets.some(f => f.empireId === empire.id && f.ships.some(s => s.designId === 'colonyShip'));
    let colonyShipQueued = systems.some(sys =>
      sys.planets.some(p => p.owner === empire.id && p.currentBuild?.itemId === 'colonyShip')
    );

    systems.forEach(sys => {
      sys.planets.forEach(planet => {
        if (planet.owner !== empire.id) return;
        if (planet.pops.length < planet.maxPopulation && Math.random() < 0.4) {
          planet.pops.push({ id: 'p_' + Math.random().toString(36).slice(2, 9), species: empire.race, job: 'worker', happiness: 85 });
        }
        empire.bc += Math.floor(planet.pops.length * 4);

        if (!planet.currentBuild) {
          // Expand first: keep a colony ship in stock before building warships.
          if (!hasColonyShip && !colonyShipQueued) {
            planet.currentBuild = { type: 'ship', itemId: 'colonyShip', progress: 0, cost: SHIP_HULLS['colonyShip'].cost };
            colonyShipQueued = true;
          } else {
            const unbuilt = planet.buildings.length < 4
              ? ['factory', 'orbitalShipyard', 'researchLab', 'hydroponicsFarm'].find(b => !planet.buildings.includes(b as any))
              : null;
            if (unbuilt && BUILDINGS[unbuilt]) {
              planet.currentBuild = { type: 'building', itemId: unbuilt, progress: 0, cost: BUILDINGS[unbuilt].cost };
            } else {
              planet.currentBuild = { type: 'ship', itemId: 'destroyer', progress: 0, cost: SHIP_HULLS['destroyer'].cost };
            }
          }
        } else {
          planet.currentBuild.progress += planet.pops.length * 4;
          if (planet.currentBuild.progress >= planet.currentBuild.cost) {
            if (planet.currentBuild.type === 'building') {
              planet.buildings.push(planet.currentBuild.itemId as any);
            } else {
              fleets = addShipToSystemFleet(fleets, empire.id, sys, planet.currentBuild.itemId);
            }
            planet.currentBuild = null;
          }
        }
      });
    });

    // 3. Fleet movement and colonization (colony ships are consumed on use)
    // fleets are owned copies here, so in-place updates are safe.
    fleets.forEach(fleet => {
      if (fleet.empireId !== empire.id) return;
      if (!fleet.targetSystemId) {
        const current = systems.find(s => s.id === fleet.originSystemId);
        const candidates = systems.filter(s => !current || s.id !== current.id);
        // Prefer systems with unclaimed planets (colonization targets), else nearest system.
        const unclaimed = candidates.filter(s => s.planets.some(p => !p.owner));
        const target = (unclaimed.length > 0 ? unclaimed : candidates)
          .sort((a, b) => Math.hypot(a.x - fleet.x, a.y - fleet.y) - Math.hypot(b.x - fleet.x, b.y - fleet.y))[0];
        if (target) {
          fleet.targetSystemId = target.id;
          fleet.progress = 0;
          fleet.totalTurns = travelTurns(fleet.x, fleet.y, target.x, target.y);
          fleet.currentTurn = 0;
        }
      } else {
        const before = fleet.targetSystemId;
        const next = advanceFleet(fleet, systems);
        Object.assign(fleet, next);
        if (before !== null && fleet.targetSystemId === null) {
          const targetSys = systems.find(s => s.id === before);
          if (targetSys) {
            const colonyShipIdx = fleet.ships.findIndex(s => s.designId === 'colonyShip' && s.count > 0);
            const uncol = targetSys.planets.find(p => !p.owner);
            if (colonyShipIdx >= 0 && uncol) {
              uncol.owner = empire.id;
              uncol.pops = [{ id: 'p_' + Math.random().toString(36).slice(2, 9), species: empire.race, job: 'worker', happiness: 80 }];
              const colonyShips = fleet.ships[colonyShipIdx];
              colonyShips.count -= 1;
              fleet.ships = fleet.ships.filter(s => s.count > 0);
              logs.push(`Turn ${state.turn + 1}: ${empire.name} colonized ${uncol.name}.`);
            } else {
              const enemyPlanet = targetSys.planets.find(p => p.owner && p.owner !== empire.id);
              if (enemyPlanet) {
                combatTriggered = true;
                combatSystemId = targetSys.id;
                combatEnemyEmpireId = enemyPlanet.owner ?? undefined;
              }
            }
          }
        }
      }
    });
  }

  // Drop fleets that consumed their last ship.
  fleets = fleets.filter(f => f.ships.length > 0);

  return { empires, systems, fleets, combatTriggered, combatSystemId, combatEnemyEmpireId, logs };
}
