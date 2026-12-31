import React, { useState } from 'react';
import { GameState, RaceId, StarSystem, Empire, Fleet, GameSettings, CombatState, TacticalUnit, BuildingType, RandomEvent, PlanetType } from './types/game';
import { RACES, TECHNOLOGIES, BUILDINGS, SHIP_HULLS, RANDOM_EVENTS } from './data/gameData';
import { runAITurn } from './utils/ai';
import { soundManager } from './utils/audio';
import {
  advanceFleet,
  addShipToSystemFleet,
  computeResearchPerTurn,
  computeBuildSpeed,
  isWarship,
  isExplored,
  revealAroundColonies,
  SENSOR_RANGE,
  applyEventEffect
} from './utils/rules';

import { Navbar } from './components/Navbar';
import { Starmap } from './components/Starmap';
import { ColonyView } from './components/ColonyView';
import { TechTreeView } from './components/TechTreeView';
import { ShipDesignerView } from './components/ShipDesignerView';
import { FleetView } from './components/FleetView';
import { DiplomacyView } from './components/DiplomacyView';
import { TacticalCombatModal } from './components/TacticalCombatModal';
import { InvasionModal } from './components/InvasionModal';
import { EventModal } from './components/EventModal';
import { CodexModal } from './components/CodexModal';
import { LogArchiveModal } from './components/LogArchiveModal';
import { SaveLoadModal } from './components/SaveLoadModal';
import { NewGameModal } from './components/NewGameModal';
import { GameOverModal } from './components/GameOverModal';

// Max population by planet type; harsher worlds support fewer pops.
const MAX_POP_BY_TYPE: Record<PlanetType, number> = {
  terran: 14,
  ocean: 12,
  arid: 10,
  barren: 8,
  tundra: 9,
  volcanic: 8,
  gaia: 18
};

const SYSTEM_NAMES = [
  'Sol', 'Vega', 'Altair', 'Sirius', 'Rigel', 'Orion', 'Centauri', 'Deneb', 'Antares', 'Capella',
  'Polaris', 'Canopus', 'Arcturus', 'Spica', 'Betelgeuse', 'Aldebaran', 'Procyon', 'Fomalhaut',
  'Regulus', 'Castor', 'Pollux', 'Bellatrix', 'Alnitak', 'Saiph', 'Mirfak', 'Achernar',
  'Diphda', 'Hamal', 'Rastaban', 'Eltanin', 'Sadr', 'Alpheratz', 'Nunki', 'Shaula', 'Girtab', 'Enif'
];

const PLANET_TYPES = ['terran', 'ocean', 'arid', 'barren', 'tundra', 'volcanic', 'gaia'] as const;

function buildCombatState(state: GameState, systemId: string, attackerId: string, defenderId: string): CombatState {
  const atkEmp = state.empires.find(e => e.id === attackerId);
  const defEmp = state.empires.find(e => e.id === defenderId);
  const atkCombatBonus = RACES[atkEmp?.race ?? '']?.bonuses?.combat ?? 0;
  const defCombatBonus = RACES[defEmp?.race ?? '']?.bonuses?.combat ?? 0;
  const atkFleet = state.fleets.find(f => f.empireId === attackerId && f.originSystemId === systemId && !f.targetSystemId)
    || state.fleets.find(f => f.empireId === attackerId);
  const defFleet = state.fleets.find(f => f.empireId === defenderId && f.originSystemId === systemId && !f.targetSystemId);
  const sys = state.systems.find(s => s.id === systemId);
  const starbase = sys?.starbase;

  const units: TacticalUnit[] = [];
  const atkShips = (atkFleet?.ships || []).filter(s => isWarship(s.designId)).slice(0, 4);
  atkShips.forEach((fs, idx) => {
    const design = atkEmp?.customDesigns.find(d => d.id === fs.designId);
    const hullDef = SHIP_HULLS[fs.designId];
    const hp = design?.hp ?? hullDef?.hp ?? 50;
    const attack = Math.round((design?.attack ?? (hullDef ? hullDef.defaultSlots * 6 : 30)) * (1 + atkCombatBonus));
    const defense = Math.round((design?.defense ?? (hullDef ? hullDef.defaultSlots * 4 : 20)) * (1 + atkCombatBonus));
    units.push({
      id: `atk_${idx + 1}`,
      designId: fs.designId,
      name: `${design?.name ?? hullDef?.name ?? fs.designId} (${fs.count}x)`,
      empireId: attackerId,
      x: 2,
      y: 2 + idx,
      hp,
      maxHp: hp,
      attack,
      defense,
      range: 3,
      speed: Math.max(1, design?.speed ?? (hullDef?.id === 'scout' || hullDef?.id === 'destroyer' ? 3 : 2)),
      hasMoved: false,
      hasActed: false
    });
  });

  const defShips = (defFleet?.ships || []).filter(s => isWarship(s.designId)).slice(0, 4);
  if (defShips.length > 0) {
    defShips.forEach((fs, idx) => {
      const design = defEmp?.customDesigns.find(d => d.id === fs.designId);
      const hullDef = SHIP_HULLS[fs.designId];
      const hp = design?.hp ?? hullDef?.hp ?? 50;
      const attack = Math.round((design?.attack ?? (hullDef ? hullDef.defaultSlots * 6 : 30)) * (1 + defCombatBonus));
      const defense = Math.round((design?.defense ?? (hullDef ? hullDef.defaultSlots * 4 : 20)) * (1 + defCombatBonus));
      units.push({
        id: `def_${idx + 1}`,
        designId: fs.designId,
        name: `${design?.name ?? hullDef?.name ?? fs.designId} (${fs.count}x)`,
        empireId: defenderId,
        x: 8,
        y: 2 + idx,
        hp,
        maxHp: hp,
        attack,
        defense,
        range: 3,
        speed: Math.max(1, design?.speed ?? (hullDef?.id === 'scout' || hullDef?.id === 'destroyer' ? 3 : 2)),
        hasMoved: false,
        hasActed: false
      });
    });
  } else {
    // Planetary defenses: starbase batteries or a default garrison.
    const sbAttack = starbase ? starbase.weaponPower : 40;
    const sbDefense = starbase ? Math.floor(starbase.shieldStrength / 4) : 30;
    const batteryCount = starbase ? Math.min(4, starbase.level + 1) : 2;
    for (let i = 0; i < batteryCount; i++) {
      units.push({
        id: `def_${i + 1}`,
        designId: 'orbital_battery',
        name: starbase ? `${starbase.name} Battery ${i + 1}` : `Orbital Battery ${i + 1}`,
        empireId: defenderId,
        x: 8,
        y: 2 + i,
        hp: 120,
        maxHp: 120,
        attack: sbAttack,
        defense: sbDefense,
        range: 4,
        speed: 0,
        hasMoved: false,
        hasActed: false
      });
    }
  }

  return {
    systemId,
    attackerEmpireId: attackerId,
    defenderEmpireId: defenderId,
    units,
    log: [`Tactical battle commenced at ${sys?.name ?? systemId}.`],
    turn: 1,
    isFinished: false,
    winner: null
  };
}

export default function App() {
  const [gameState, setGameState] = useState<GameState>({
    status: 'TITLE',
    turn: 1,
    playerEmpireId: 'emp_player',
    empires: [],
    systems: [],
    fleets: [],
    activeCombat: null,
    activeInvasion: null,
    activeEvent: null,
    senateResolution: null,
    settings: {
      galaxySize: 'massive',
      difficulty: 'normal',
      aiCount: 2,
      selectedAiRaces: ['mechanoid', 'psilon'],
      randomEventsEnabled: true
    }
  });

  const [activeTab, setActiveTab] = useState<'starmap' | 'colonies' | 'tech' | 'shipyard' | 'fleets' | 'diplomacy'>('starmap');
  const [soundEnabled, setSoundEnabled] = useState<boolean>(true);
  const [isCodexOpen, setIsCodexOpen] = useState<boolean>(false);
  const [isLogOpen, setIsLogOpen] = useState<boolean>(false);
  const [isSaveLoadOpen, setIsSaveLoadOpen] = useState<boolean>(false);
  const [historyLogs, setHistoryLogs] = useState<string[]>([
    'Campaign initialized. Sector exploration underway.'
  ]);
  const [theme, setTheme] = useState<string>('cyan');

  const handleStartGame = (raceId: RaceId, settings: GameSettings) => {
    const playerRace = RACES[raceId];
    const aiCount = Math.max(1, Math.min(4, settings.aiCount));
    const startBc = settings.difficulty === 'easy' ? 1400 : settings.difficulty === 'hard' ? 700 : 1000;

    const playerEmpire: Empire = {
      id: 'emp_player',
      name: playerRace.name,
      race: raceId,
      leader: playerRace.leader,
      color: playerRace.color,
      isPlayer: true,
      bc: startBc,
      researchPoints: 0,
      currentTechId: 'comp_1',
      researchedTechs: [],
      techProgress: {},
      customDesigns: [],
      relations: {},
      status: {},
      tradeRoutes: []
    };

    const aiRacesPool = Object.keys(RACES).filter(r => r !== raceId);
    const aiEmpires: Empire[] = Array.from({ length: aiCount }, (_, i) => {
      const aiRace = RACES[aiRacesPool[i]];
      const aiId = `emp_ai${i + 1}`;
      return {
        id: aiId,
        name: aiRace.name,
        race: aiRacesPool[i] as RaceId,
        leader: aiRace.leader,
        color: aiRace.color,
        isPlayer: false,
        bc: 950,
        researchPoints: 0,
        currentTechId: null,
        researchedTechs: [],
        techProgress: {},
        customDesigns: [],
        relations: {},
        status: {},
        tradeRoutes: []
      };
    });

    const rawEmpires = [playerEmpire, ...aiEmpires];
    const allEmpires = rawEmpires.map(emp => {
      const relations: Record<string, number> = {};
      const status: Record<string, 'peace' | 'war' | 'alliance' | 'non-aggression'> = {};
      rawEmpires.forEach(other => {
        if (other.id === emp.id) return;
        relations[other.id] = 50;
        status[other.id] = 'peace';
      });
      return { ...emp, relations, status };
    });

    const systemCount = settings.galaxySize === 'small' ? 12 : settings.galaxySize === 'medium' ? 22 : 32;

    const systems: StarSystem[] = [];
    for (let i = 0; i < systemCount; i++) {
      const name = SYSTEM_NAMES[i] || `System ${i + 1}`;
      const planetType: PlanetType = i === 0 ? 'terran' : PLANET_TYPES[Math.floor(Math.random() * PLANET_TYPES.length)];
      const maxPop = i === 0 ? 14 : MAX_POP_BY_TYPE[planetType] + Math.floor(Math.random() * 3);
      systems.push({
        id: 'sys_' + i,
        name,
        x: 10 + Math.floor(Math.random() * 80),
        y: 10 + Math.floor(Math.random() * 80),
        isOrion: name === 'Orion',
        nebula: i % 4 === 0,
        culturalInfluence: { [playerEmpire.id]: i === 0 ? 100 : 0 },
        planets: [
          {
            id: `planet_${i}_1`,
            systemId: 'sys_' + i,
            name: `${name} Prime`,
            type: planetType,
            maxPopulation: maxPop,
            mineralRichness: i === 0 ? 'rich' : 'moderate',
            pops: i === 0 ? [
              { id: 'p1', species: raceId, job: 'worker' as const, happiness: 85 },
              { id: 'p2', species: raceId, job: 'scientist' as const, happiness: 90 }
            ] : [],
            foodAlloc: 30,
            prodAlloc: 50,
            researchAlloc: 20,
            owner: i === 0 ? playerEmpire.id : (i <= aiCount ? `emp_ai${i}` : null),
            cultureScore: i === 0 ? 50 : 10,
            buildings: i === 0 ? ['factory', 'culturalCenter'] as BuildingType[] : [],
            currentBuild: null
          }
        ]
      });
    }

    // Fog of war: each empire starts knowing its homeworld and the systems
    // within its homeworld sensor sphere.
    const exploredSystems = systems.map(sys => {
      const exploredBy: string[] = [];
      allEmpires.forEach(emp => {
        const home = systems.find(s => s.planets.some(p => p.owner === emp.id));
        if (!home) return;
        const d = Math.hypot(sys.x - home.x, sys.y - home.y);
        if (sys.id === home.id || d <= SENSOR_RANGE) exploredBy.push(emp.id);
      });
      return { ...sys, exploredBy };
    });

    const startFleet = (empireId: string, systemIdx: number, ships: { designId: string; count: number }[]): Fleet => ({
      id: `fleet_${empireId}_1`,
      empireId,
      x: systems[systemIdx].x,
      y: systems[systemIdx].y,
      originSystemId: systems[systemIdx].id,
      targetSystemId: null,
      progress: 100,
      totalTurns: 1,
      currentTurn: 1,
      ships
    });

    const initialFleets: Fleet[] = [
      startFleet(playerEmpire.id, 0, [
        { designId: 'destroyer', count: 3 },
        { designId: 'scout', count: 1 },
        { designId: 'colonyShip', count: 1 }
      ]),
      ...aiEmpires.map((emp, i) => startFleet(emp.id, i + 1, [
        { designId: 'destroyer', count: 2 },
        { designId: 'colonyShip', count: 1 }
      ]))
    ];

    setGameState({
      status: 'PLAYING',
      turn: 1,
      playerEmpireId: 'emp_player',
      empires: allEmpires,
      systems: exploredSystems,
      fleets: initialFleets,
      activeCombat: null,
      activeInvasion: null,
      activeEvent: null,
      senateResolution: null,
      settings
    });
    setHistoryLogs([`Turn 1: ${playerEmpire.name} launched campaign into Sector Alpha.`]);
  };

  const handleNextTurn = () => {
    soundManager.playTurnEnd();
    const state = gameState;
    const player = state.empires.find(e => e.id === state.playerEmpireId) || state.empires[0];
    const race = RACES[player.race];
    const raceProd = race?.bonuses?.production ?? 0;
    const nextTurnNum = state.turn + 1;
    const turnLogs: string[] = [];

    // 1. Player colony economy: income, upkeep, pop growth, construction.
    let bcDelta = 0;
    const completedShips: { systemId: string; designId: string }[] = [];
    const systems = state.systems.map(sys => ({
      ...sys,
      planets: sys.planets.map(planet => {
        if (planet.owner !== player.id) return planet;

        const popCount = planet.pops.length;
        bcDelta += popCount * 5;
        bcDelta -= planet.buildings.reduce((acc, b) => acc + (BUILDINGS[b]?.maintenance ?? 0), 0);

        let pops = planet.pops;
        const growthChance = 0.12 + planet.foodAlloc / 500 + (race?.bonuses?.growth ?? 0);
        if (popCount < planet.maxPopulation && Math.random() < growthChance) {
          pops = [...pops, { id: 'p_' + Math.random().toString(36).slice(2, 9), species: player.race, job: 'worker' as const, happiness: 85 }];
        }

        if (!planet.currentBuild) return { ...planet, pops };

        const speed = computeBuildSpeed(popCount, planet.prodAlloc, raceProd);
        const progress = planet.currentBuild.progress + speed;
        if (progress < planet.currentBuild.cost) {
          return { ...planet, pops, currentBuild: { ...planet.currentBuild, progress } };
        }
        if (planet.currentBuild.type === 'building') {
          const buildings = [...planet.buildings, planet.currentBuild.itemId as BuildingType];
          turnLogs.push(`Turn ${nextTurnNum}: ${sys.name} completed ${BUILDINGS[planet.currentBuild.itemId]?.name ?? planet.currentBuild.itemId}.`);
          return { ...planet, pops, buildings, currentBuild: null };
        }
        completedShips.push({ systemId: sys.id, designId: planet.currentBuild.itemId });
        turnLogs.push(`Turn ${nextTurnNum}: ${sys.name} commissioned a new ${SHIP_HULLS[planet.currentBuild.itemId]?.name ?? planet.currentBuild.itemId}.`);
        return { ...planet, pops, currentBuild: null };
      })
    }));

    // 2. Treasury and research for the player.
    let empires = state.empires.map(e => {
      if (e.id !== player.id) return e;
      const nextEmp = { ...e, bc: e.bc + bcDelta };
      if (!nextEmp.currentTechId) return nextEmp;
      const tech = TECHNOLOGIES.find(t => t.id === nextEmp.currentTechId);
      if (!tech) return nextEmp;
      const rp = computeResearchPerTurn(nextEmp, systems);
      const cur = (nextEmp.techProgress[tech.id] || 0) + rp;
      const techProgress = { ...nextEmp.techProgress, [tech.id]: cur };
      if (cur >= tech.cost) {
        turnLogs.push(`Turn ${nextTurnNum}: Research complete - ${tech.name}!`);
        return { ...nextEmp, researchedTechs: [...nextEmp.researchedTechs, tech.id], currentTechId: null, techProgress };
      }
      return { ...nextEmp, techProgress };
    });

    // 3. Trade income for every empire.
    empires = empires.map(e => ({
      ...e,
      bc: e.bc + e.tradeRoutes.reduce((acc, tr) => acc + tr.value, 0)
    }));

    // 4. Commission completed ships into fleets stationed at their system.
    let fleets = state.fleets;
    completedShips.forEach(({ systemId, designId }) => {
      const sys = systems.find(s => s.id === systemId);
      if (sys) fleets = addShipToSystemFleet(fleets, player.id, sys, designId);
    });

    // 5. Player fleet movement (fleets in transit advance one turn).
    //    Arriving fleets survey the target system (fog of war).
    const arrivedSystemIds: string[] = [];
    fleets = fleets.map(f => {
      if (f.empireId !== player.id || !f.targetSystemId) return f;
      const target = systems.find(s => s.id === f.targetSystemId);
      const next = advanceFleet(f, systems);
      if (next.targetSystemId === null && target) {
        turnLogs.push(`Turn ${nextTurnNum}: Fleet arrived at ${target.name}.`);
        arrivedSystemIds.push(target.id);
      }
      return next;
    });
    let exploredSystems = arrivedSystemIds.length > 0
      ? systems.map(sys =>
          arrivedSystemIds.includes(sys.id) && !isExplored(sys, player.id)
            ? { ...sys, exploredBy: [...(sys.exploredBy ?? []), player.id] }
            : sys
        )
      : systems;
    // Passive reveal: systems within sensor range of player colonies.
    exploredSystems = revealAroundColonies(exploredSystems, player.id);

    // 6. AI turn.
    const aiResult = runAITurn({ ...state, empires, systems: exploredSystems, fleets });
    turnLogs.push(...aiResult.logs);

    // 7. Random events: presented with a decision; the effect applies on choice.
    let triggeredEvent: RandomEvent | null = null;
    if (state.settings.randomEventsEnabled && Math.random() < 0.18) {
      triggeredEvent = RANDOM_EVENTS[Math.floor(Math.random() * RANDOM_EVENTS.length)];
      turnLogs.push(`[EVENT] ${triggeredEvent.title}: ${triggeredEvent.description}`);
    }

    // 8. Victory and defeat checks: conquest, full tech tree, or population majority.
    const playerPlanetsCount = aiResult.systems.reduce(
      (acc, sys) => acc + sys.planets.filter(p => p.owner === player.id).length, 0
    );
    const totalPlanetsCount = aiResult.systems.reduce((acc, sys) => acc + sys.planets.length, 0);
    const playerAfter = aiResult.empires.find(e => e.id === player.id);
    const allTechsResearched = !!playerAfter && TECHNOLOGIES.every(t => playerAfter.researchedTechs.includes(t.id));
    const playerPops = aiResult.systems.reduce(
      (acc, sys) => acc + sys.planets.filter(p => p.owner === player.id).reduce((a, p) => a + p.pops.length, 0), 0
    );
    const totalPops = aiResult.systems.reduce(
      (acc, sys) => acc + sys.planets.reduce((a, p) => a + p.pops.length, 0), 0
    );

    let newStatus = state.status;
    let victoryType = state.victoryType;
    if (playerPlanetsCount >= Math.ceil(totalPlanetsCount * 0.7)) {
      newStatus = 'VICTORY';
      victoryType = 'conquest';
    } else if (allTechsResearched) {
      newStatus = 'VICTORY';
      victoryType = 'tech';
    } else if (totalPops > 0 && playerPops >= Math.ceil(totalPops * 0.6)) {
      newStatus = 'VICTORY';
      victoryType = 'population';
    } else if (playerPlanetsCount === 0) {
      newStatus = 'DEFEAT';
    }

    // 9. AI-initiated combat uses the actual enemy empire and real fleet units.
    const activeCombat = aiResult.combatTriggered && aiResult.combatSystemId && aiResult.combatEnemyEmpireId
      ? buildCombatState(
          { ...state, empires: aiResult.empires, systems: aiResult.systems, fleets: aiResult.fleets },
          aiResult.combatSystemId,
          player.id,
          aiResult.combatEnemyEmpireId
        )
      : null;
    if (activeCombat) {
      turnLogs.push(`Turn ${nextTurnNum}: Hostile fleet engagement at ${activeCombat.systemId}!`);
    }

    setHistoryLogs(h => [
      `Turn ${nextTurnNum}: Economic cycle complete. Fleet movements active.`,
      ...turnLogs,
      ...h
    ]);

    setGameState({
      ...state,
      turn: nextTurnNum,
      empires: aiResult.empires,
      systems: aiResult.systems,
      fleets: aiResult.fleets,
      status: newStatus,
      victoryType,
      activeEvent: triggeredEvent,
      activeCombat,
      activeInvasion: null
    });
  };

  // Event choices (Stellaris-style anomalies): the effect applies when the player decides.
  const handleEventChoice = (choiceId: string) => {
    const state = gameState;
    const event = state.activeEvent;
    if (!event) return;
    soundManager.playClick();
    const choice = event.choices?.find(c => c.id === choiceId);
    const empires = choice ? applyEventEffect(state.empires, choice) : state.empires;
    if (choice) {
      setHistoryLogs(h => [`[EVENT] ${event.title}: chose "${choice.label}".`, ...h]);
    }
    setGameState({ ...state, empires, activeEvent: null });
  };

  const handleTriggerCombat = (systemId: string, enemyEmpireId: string) => {
    soundManager.playClick();
    setGameState(prev => ({
      ...prev,
      activeCombat: buildCombatState(prev, systemId, prev.playerEmpireId, enemyEmpireId)
    }));
  };

  const handleTriggerInvasion = (systemId: string, planetId: string, enemyEmpireId: string) => {
    soundManager.playClick();
    const state = gameState;
    // Invasion requires troop transports in orbit of the target system.
    const transportFleet = state.fleets.find(
      f => f.empireId === state.playerEmpireId && f.originSystemId === systemId && !f.targetSystemId &&
        f.ships.some(s => s.designId === 'transportShip' && s.count > 0)
    );
    if (!transportFleet) return;
    const planet = state.systems.find(s => s.id === systemId)?.planets.find(p => p.id === planetId);
    const transports = transportFleet.ships.find(s => s.designId === 'transportShip')?.count ?? 0;
    const defenderTroops = 8 + (planet?.pops.length ?? 2) * 2;
    setGameState(prev => ({
      ...prev,
      activeInvasion: {
        systemId,
        planetId,
        attackerEmpireId: prev.playerEmpireId,
        defenderEmpireId: enemyEmpireId,
        attackerTroops: transports * 8,
        defenderTroops,
        log: [`Troop transports deployed: ${transports} transport(s), ${transports * 8} divisions.`],
        isFinished: false,
        success: false
      }
    }));
  };

  const handleResolveCombat = (winner: string) => {
    soundManager.playClick();
    const state = gameState;
    const combat = state.activeCombat;
    if (!combat) {
      setGameState(prev => ({ ...prev, activeCombat: null }));
      return;
    }
    const loserId = winner === combat.attackerEmpireId ? combat.defenderEmpireId : combat.attackerEmpireId;
    const sysName = state.systems.find(s => s.id === combat.systemId)?.name ?? combat.systemId;
    // The losing side loses the fleet it had stationed at the battle system.
    const fleets = state.fleets.filter(
      f => !(f.empireId === loserId && f.originSystemId === combat.systemId && !f.targetSystemId)
    );
    setHistoryLogs(h => [
      `Turn ${state.turn}: ${state.empires.find(e => e.id === winner)?.name ?? winner} won the battle of ${sysName}.`,
      ...h
    ]);
    setGameState({ ...state, fleets, activeCombat: null });
  };

  const handleResolveInvasion = (success: boolean) => {
    soundManager.playClick();
    const state = gameState;
    const inv = state.activeInvasion;
    if (!inv) {
      setGameState(prev => ({ ...prev, activeInvasion: null }));
      return;
    }
    if (success) {
      const player = state.empires.find(e => e.id === state.playerEmpireId) || state.empires[0];
      const sysName = state.systems.find(s => s.id === inv.systemId)?.name ?? inv.systemId;
      const systems = state.systems.map(sys => {
        if (sys.id !== inv.systemId) return sys;
        return {
          ...sys,
          planets: sys.planets.map(p => {
            if (p.id !== inv.planetId) return p;
            return {
              ...p,
              owner: state.playerEmpireId,
              pops: [
                { id: 'p_' + Math.random().toString(36).slice(2, 9), species: player.race, job: 'worker' as const, happiness: 75 },
                { id: 'p_' + Math.random().toString(36).slice(2, 9), species: player.race, job: 'worker' as const, happiness: 75 }
              ],
              currentBuild: null
            };
          })
        };
      });
      setHistoryLogs(h => [
        `Turn ${state.turn}: Successfully conquered a colony in the ${sysName} system via ground invasion!`,
        ...h
      ]);
      setGameState({ ...state, systems, activeInvasion: null });
      return;
    }
    setHistoryLogs(h => [`Turn ${state.turn}: Ground invasion repelled in the ${inv.systemId} system.`, ...h]);
    setGameState({ ...state, activeInvasion: null });
  };

  return (
    <div className="min-h-screen bg-[#030712] text-slate-100 flex flex-col font-sans select-none">
      {gameState.status === 'TITLE' && (
        <NewGameModal onStartGame={handleStartGame} />
      )}

      {(gameState.status === 'VICTORY' || gameState.status === 'DEFEAT') && (
        <GameOverModal gameState={gameState} onRestart={() => setGameState(prev => ({ ...prev, status: 'TITLE' }))} />
      )}

      {gameState.activeCombat && (
        <TacticalCombatModal
          combat={gameState.activeCombat}
          playerEmpireId={gameState.playerEmpireId}
          onResolveCombat={handleResolveCombat}
        />
      )}

      {gameState.activeInvasion && (
        <InvasionModal invasion={gameState.activeInvasion} onResolveInvasion={handleResolveInvasion} />
      )}

      {gameState.activeEvent && (
        <EventModal event={gameState.activeEvent} onChoose={handleEventChoice} onDismiss={() => setGameState(prev => ({ ...prev, activeEvent: null }))} />
      )}

      {isCodexOpen && (
        <CodexModal onClose={() => setIsCodexOpen(false)} />
      )}

      {isLogOpen && (
        <LogArchiveModal logs={historyLogs} onClose={() => setIsLogOpen(false)} />
      )}

      {isSaveLoadOpen && (
        <SaveLoadModal
          gameState={gameState}
          onLoadGame={loaded => {
            setGameState(loaded);
            setIsSaveLoadOpen(false);
          }}
          onClose={() => setIsSaveLoadOpen(false)}
        />
      )}

      {gameState.status === 'PLAYING' && (
        <>
          <Navbar
            gameState={gameState}
            activeTab={activeTab}
            setActiveTab={setActiveTab}
            onNextTurn={handleNextTurn}
            soundEnabled={soundEnabled}
            setSoundEnabled={setSoundEnabled}
            onOpenCodex={() => setIsCodexOpen(true)}
            onOpenLog={() => setIsLogOpen(true)}
            onOpenSaveLoad={() => setIsSaveLoadOpen(true)}
            theme={theme}
            setTheme={setTheme}
          />

          <main className="flex-1 overflow-hidden">
            {activeTab === 'starmap' && (
              <Starmap gameState={gameState} setGameState={setGameState} onTriggerCombat={handleTriggerCombat} onTriggerInvasion={handleTriggerInvasion} />
            )}
            {activeTab === 'colonies' && (
              <ColonyView gameState={gameState} setGameState={setGameState} />
            )}
            {activeTab === 'tech' && (
              <TechTreeView gameState={gameState} setGameState={setGameState} />
            )}
            {activeTab === 'shipyard' && (
              <ShipDesignerView gameState={gameState} setGameState={setGameState} />
            )}
            {activeTab === 'fleets' && (
              <FleetView gameState={gameState} />
            )}
            {activeTab === 'diplomacy' && (
              <DiplomacyView gameState={gameState} setGameState={setGameState} />
            )}
          </main>
        </>
      )}
    </div>
  );
}
