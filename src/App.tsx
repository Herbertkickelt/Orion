import React, { useState } from 'react';
import { GameState, RaceId, StarSystem, Empire, Fleet, GameSettings } from './types/game';
import { RACES, TECHNOLOGIES, RANDOM_EVENTS } from './data/gameData';
import { runAITurn } from './utils/ai';
import { soundManager } from './utils/audio';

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
    const playerEmpire: Empire = {
      id: 'emp_player',
      name: playerRace.name,
      race: raceId,
      leader: playerRace.leader,
      color: playerRace.color,
      isPlayer: true,
      bc: settings.difficulty === 'easy' ? 1400 : settings.difficulty === 'hard' ? 700 : 1000,
      researchPoints: 0,
      currentTechId: 'comp_1',
      researchedTechs: [],
      techProgress: {},
      customDesigns: [],
      relations: { emp_ai1: 50, emp_ai2: 30 },
      status: { emp_ai1: 'peace', emp_ai2: 'peace' },
      tradeRoutes: []
    };

    const aiRacesPool = Object.keys(RACES).filter(r => r !== raceId);
    const aiEmpires: Empire[] = [
      {
        id: 'emp_ai1',
        name: RACES[aiRacesPool[0]].name,
        race: aiRacesPool[0] as RaceId,
        leader: RACES[aiRacesPool[0]].leader,
        color: RACES[aiRacesPool[0]].color,
        isPlayer: false,
        bc: 1000,
        researchPoints: 0,
        currentTechId: null,
        researchedTechs: [],
        techProgress: {},
        customDesigns: [],
        relations: { emp_player: 50, emp_ai2: 0 },
        status: { emp_player: 'peace', emp_ai2: 'peace' },
        tradeRoutes: []
      },
      {
        id: 'emp_ai2',
        name: RACES[aiRacesPool[1]].name,
        race: aiRacesPool[1] as RaceId,
        leader: RACES[aiRacesPool[1]].leader,
        color: RACES[aiRacesPool[1]].color,
        isPlayer: false,
        bc: 950,
        researchPoints: 0,
        currentTechId: null,
        researchedTechs: [],
        techProgress: {},
        customDesigns: [],
        relations: { emp_player: 30, emp_ai1: 0 },
        status: { emp_player: 'peace', emp_ai1: 'peace' },
        tradeRoutes: []
      }
    ];

    const systemCount = settings.galaxySize === 'small' ? 12 : settings.galaxySize === 'medium' ? 22 : 32;
    const systemNames = [
      'Sol', 'Vega', 'Altair', 'Sirius', 'Rigel', 'Orion', 'Centauri', 'Deneb', 'Antares', 'Capella',
      'Polaris', 'Canopus', 'Arcturus', 'Spica', 'Betelgeuse', 'Aldebaran', 'Procyon', 'Fomalhaut',
      'Regulus', 'Castor', 'Pollux', 'Bellatrix', 'Alnitak', 'Saiph', 'Mirfak', 'Achernar', 'Diphda', 'Hamal', 'Canopus', 'Vega'
    ];
    
    const systems: StarSystem[] = [];
    for (let i = 0; i < systemCount; i++) {
      systems.push({
        id: 'sys_' + i,
        name: systemNames[i] || `System ${i + 1}`,
        x: 10 + Math.floor(Math.random() * 80),
        y: 10 + Math.floor(Math.random() * 80),
        isOrion: systemNames[i] === 'Orion',
        nebula: i % 4 === 0,
        culturalInfluence: { [playerEmpire.id]: i === 0 ? 100 : 0 },
        planets: [
          {
            id: `planet_${i}_1`,
            systemId: 'sys_' + i,
            name: `${systemNames[i] || `Sys ${i + 1}`} Prime`,
            type: i === 0 ? 'terran' : 'ocean',
            maxPopulation: 14,
            mineralRichness: i === 0 ? 'rich' : 'moderate',
            pops: i === 0 ? [
              { id: 'p1', species: raceId, job: 'worker' as const, happiness: 85 },
              { id: 'p2', species: raceId, job: 'scientist' as const, happiness: 90 }
            ] : [],
            foodAlloc: 30,
            prodAlloc: 50,
            researchAlloc: 20,
            owner: i === 0 ? playerEmpire.id : i === 1 ? 'emp_ai1' : i === 2 ? 'emp_ai2' : null,
            cultureScore: i === 0 ? 50 : 10,
            buildings: i === 0 ? ['factory', 'culturalCenter'] : [],
            currentBuild: null
          }
        ]
      });
    }

    const initialFleets: Fleet[] = [
      {
        id: 'fleet_player_1',
        empireId: playerEmpire.id,
        x: systems[0].x,
        y: systems[0].y,
        originSystemId: systems[0].id,
        targetSystemId: null,
        progress: 100,
        totalTurns: 1,
        currentTurn: 1,
        ships: [{ designId: 'destroyer', count: 4 }]
      }
    ];

    setGameState({
      status: 'PLAYING',
      turn: 1,
      playerEmpireId: 'emp_player',
      empires: [playerEmpire, ...aiEmpires],
      systems,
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

    setGameState(prev => {
      const updatedEmpires = prev.empires.map(emp => {
        if (emp.isPlayer && emp.currentTechId) {
          const tech = TECHNOLOGIES.find(t => t.id === emp.currentTechId);
          if (tech) {
            const curProg = (emp.techProgress[tech.id] || 0) + 45;
            const updatedProg = { ...emp.techProgress, [tech.id]: curProg };
            if (curProg >= tech.cost) {
              return {
                ...emp,
                researchedTechs: [...emp.researchedTechs, tech.id],
                currentTechId: null,
                techProgress: updatedProg
              };
            }
            return { ...emp, techProgress: updatedProg };
          }
        }
        return emp;
      });

      updatedEmpires.forEach(emp => {
        const tradeIncome = emp.tradeRoutes.reduce((acc, tr) => acc + tr.value, 0);
        emp.bc += tradeIncome;
      });

      const updatedSystems = prev.systems.map(sys => ({
        ...sys,
        planets: sys.planets.map(planet => {
          if (planet.owner === prev.playerEmpireId) {
            const popCount = planet.pops.length;
            const treasuryGain = popCount * 5;
            
            const playerEmp = updatedEmpires.find(e => e.id === prev.playerEmpireId);
            if (playerEmp) playerEmp.bc += treasuryGain;

            if (planet.currentBuild) {
              const newProgress = planet.currentBuild.progress + Math.max(3, popCount * 6);
              if (newProgress >= planet.currentBuild.cost) {
                if (planet.currentBuild.type === 'building') {
                  return {
                    ...planet,
                    buildings: [...planet.buildings, planet.currentBuild.itemId as any],
                    currentBuild: null
                  };
                } else {
                  return {
                    ...planet,
                    currentBuild: null
                  };
                }
              }
              return {
                ...planet,
                currentBuild: { ...planet.currentBuild, progress: newProgress }
              };
            }
            return planet;
          }
          return planet;
        })
      }));

      const aiResult = runAITurn({
        ...prev,
        empires: updatedEmpires,
        systems: updatedSystems
      });

      let triggeredEvent = null;
      if (prev.settings.randomEventsEnabled && Math.random() < 0.18) {
        triggeredEvent = RANDOM_EVENTS[Math.floor(Math.random() * RANDOM_EVENTS.length)];
        if (triggeredEvent.effectType === 'bonus_bc') {
          const playerEmp = aiResult.empires.find(e => e.isPlayer);
          if (playerEmp) playerEmp.bc += triggeredEvent.effectValue;
        }
      }

      const nextTurnNum = prev.turn + 1;
      setHistoryLogs(h => [
        `Turn ${nextTurnNum}: Economic cycle complete. Fleet movements active.`,
        ...(triggeredEvent ? [`[EVENT] ${triggeredEvent.title}: ${triggeredEvent.description}`] : []),
        ...h
      ]);

      const playerPlanetsCount = updatedSystems.reduce((acc, sys) => acc + sys.planets.filter(p => p.owner === prev.playerEmpireId).length, 0);
      const totalPlanetsCount = updatedSystems.reduce((acc, sys) => acc + sys.planets.length, 0);

      let newStatus = prev.status;
      let victoryType = prev.victoryType;

      if (playerPlanetsCount >= Math.ceil(totalPlanetsCount * 0.7)) {
        newStatus = 'VICTORY';
        victoryType = 'conquest';
      }

      return {
        ...prev,
        turn: nextTurnNum,
        empires: aiResult.empires,
        systems: aiResult.systems,
        fleets: aiResult.fleets,
        status: newStatus,
        victoryType,
        activeEvent: triggeredEvent,
        activeCombat: aiResult.combatTriggered ? {
          systemId: aiResult.systems[0].id,
          attackerEmpireId: prev.playerEmpireId,
          defenderEmpireId: 'emp_ai1',
          units: [],
          log: ['Tactical engagement triggered!'],
          turn: 1,
          isFinished: false,
          winner: null
        } : null
      };
    });
  };

  const handleTriggerCombat = (systemId: string, enemyEmpireId: string) => {
    soundManager.playClick();
    setGameState(prev => ({
      ...prev,
      activeCombat: {
        systemId,
        attackerEmpireId: prev.playerEmpireId,
        defenderEmpireId: enemyEmpireId,
        units: [],
        log: ['Tactical battle commenced.'],
        turn: 1,
        isFinished: false,
        winner: null
      }
    }));
  };

  const handleTriggerInvasion = (systemId: string, planetId: string, enemyEmpireId: string) => {
    soundManager.playClick();
    setGameState(prev => ({
      ...prev,
      activeInvasion: {
        systemId,
        planetId,
        attackerEmpireId: prev.playerEmpireId,
        defenderEmpireId: enemyEmpireId,
        attackerTroops: 14,
        defenderTroops: 12,
        log: ['Troop transports deployed.'],
        isFinished: false,
        success: false
      }
    }));
  };

  const handleResolveCombat = (winner: string) => {
    soundManager.playClick();
    setGameState(prev => ({
      ...prev,
      activeCombat: null
    }));
  };

  const handleResolveInvasion = (success: boolean) => {
    soundManager.playClick();
    setGameState(prev => {
      const inv = prev.activeInvasion;
      if (!inv) return { ...prev, activeInvasion: null };

      if (success) {
        const newSystems = prev.systems.map(sys => {
          if (sys.id === inv.systemId) {
            return {
              ...sys,
              planets: sys.planets.map(p => {
                if (p.id === inv.planetId) {
                  return { ...p, owner: prev.playerEmpireId };
                }
                return p;
              })
            };
          }
          return sys;
        });
        setHistoryLogs(h => [`Turn ${prev.turn}: Successfully conquered enemy colony via ground invasion!`, ...h]);
        return { ...prev, systems: newSystems, activeInvasion: null };
      }
      return { ...prev, activeInvasion: null };
    });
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
        <TacticalCombatModal combat={gameState.activeCombat} onResolveCombat={handleResolveCombat} />
      )}

      {gameState.activeInvasion && (
        <InvasionModal invasion={gameState.activeInvasion} onResolveInvasion={handleResolveInvasion} />
      )}

      {gameState.activeEvent && (
        <EventModal event={gameState.activeEvent} onDismiss={() => setGameState(prev => ({ ...prev, activeEvent: null }))} />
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
