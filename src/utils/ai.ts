import { GameState, Empire, StarSystem, Fleet } from '../types/game';
import { TECHNOLOGIES, BUILDINGS, SHIP_HULLS } from '../data/gameData';

export function runAITurn(state: GameState): { empires: Empire[]; systems: StarSystem[]; fleets: Fleet[]; combatTriggered: boolean } {
  const updatedEmpires = [...state.empires];
  const updatedSystems = JSON.parse(JSON.stringify(state.systems)) as StarSystem[];
  const updatedFleets = JSON.parse(JSON.stringify(state.fleets)) as Fleet[];
  let combatTriggered = false;

  for (let i = 0; i < updatedEmpires.length; i++) {
    const empire = updatedEmpires[i];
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
        empire.techProgress[currentTech.id] = curProgress;
        if (curProgress >= currentTech.cost) {
          empire.researchedTechs.push(currentTech.id);
          empire.currentTechId = null;
        }
      }
    }

    // 2. Colony management for AI
    updatedSystems.forEach(sys => {
      sys.planets.forEach(planet => {
        if (planet.owner === empire.id) {
          if (planet.pops.length < planet.maxPopulation && Math.random() < 0.4) {
            planet.pops.push({ id: 'p_' + Math.random(), species: empire.race, job: 'worker', happiness: 85 });
          }
          empire.bc += Math.floor(planet.pops.length * 4);

          if (!planet.currentBuild) {
            const unbuilt = planet.buildings.length < 4 ? ['factory', 'orbitalShipyard', 'researchLab', 'hydroponicsFarm'].find(b => !planet.buildings.includes(b as any)) : null;
            if (unbuilt && BUILDINGS[unbuilt]) {
              planet.currentBuild = {
                type: 'building',
                itemId: unbuilt,
                progress: 0,
                cost: BUILDINGS[unbuilt].cost
              };
            } else {
              planet.currentBuild = {
                type: 'ship',
                itemId: 'destroyer',
                progress: 0,
                cost: SHIP_HULLS['destroyer'].cost
              };
            }
          } else {
            planet.currentBuild.progress += planet.pops.length * 4;
            if (planet.currentBuild.progress >= planet.currentBuild.cost) {
              if (planet.currentBuild.type === 'building') {
                planet.buildings.push(planet.currentBuild.itemId as any);
              } else {
                const existingFleet = updatedFleets.find(f => f.empireId === empire.id && f.x === sys.x && f.y === sys.y && !f.targetSystemId);
                if (existingFleet) {
                  const s = existingFleet.ships.find(sh => sh.designId === planet.currentBuild?.itemId);
                  if (s) s.count += 1;
                  else existingFleet.ships.push({ designId: planet.currentBuild.itemId, count: 1 });
                } else {
                  updatedFleets.push({
                    id: 'fleet_' + Math.random().toString(36).substring(2, 9),
                    empireId: empire.id,
                    x: sys.x,
                    y: sys.y,
                    originSystemId: sys.id,
                    targetSystemId: null,
                    progress: 100,
                    totalTurns: 1,
                    currentTurn: 1,
                    ships: [{ designId: planet.currentBuild.itemId, count: 1 }]
                  });
                }
              }
              planet.currentBuild = null;
            }
          }
        }
      });
    });

    // 3. Fleet movement
    updatedFleets.forEach(fleet => {
      if (fleet.empireId === empire.id && !fleet.targetSystemId) {
        const target = updatedSystems.find(s => s.x !== fleet.x || s.y !== fleet.y);
        if (target) {
          fleet.targetSystemId = target.id;
          fleet.progress = 0;
          fleet.totalTurns = 2;
          fleet.currentTurn = 0;
        }
      } else if (fleet.empireId === empire.id && fleet.targetSystemId) {
        fleet.currentTurn += 1;
        fleet.progress = Math.min(100, Math.floor((fleet.currentTurn / fleet.totalTurns) * 100));
        if (fleet.currentTurn >= fleet.totalTurns) {
          const targetSys = updatedSystems.find(s => s.id === fleet.targetSystemId);
          if (targetSys) {
            fleet.x = targetSys.x;
            fleet.y = targetSys.y;
            fleet.originSystemId = targetSys.id;
            fleet.targetSystemId = null;
            fleet.currentTurn = 0;

            const uncol = targetSys.planets.find(p => !p.owner);
            if (uncol) {
              uncol.owner = empire.id;
              uncol.pops = [{ id: 'p_' + Math.random(), species: empire.race, job: 'worker', happiness: 80 }];
            } else {
              const enemyPlanet = targetSys.planets.find(p => p.owner && p.owner !== empire.id);
              if (enemyPlanet) {
                combatTriggered = true;
              }
            }
          }
        }
      }
    });
  }

  return { empires: updatedEmpires, systems: updatedSystems, fleets: updatedFleets, combatTriggered };
}
