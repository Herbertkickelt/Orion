import React, { useState } from 'react';
import { GameState, RaceId, StarSystem, Empire, Fleet } from './types/game';
import { RACES, TECHNOLOGIES } from './data/gameData';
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
    settings: {
      galaxySize: 'massive',
      difficulty: 'normal',
      aiCount: 2
    }
  });

  const [activeTab, setActiveTab] = useState<'starmap' | 'colonies' | 'tech' | 'shipyard' | 'fleets' | 'diplomacy'>('starmap');
  const [soundEnabled, setSoundEnabled] = useState<boolean>(true);

  const handleStartGame = (raceId: RaceId, galaxySize: 'small' | 'medium' | 'massive', difficulty: 'easy' | 'normal' | 'hard') => {
    const playerRace = RACES[raceId];
    const playerEmpire: Empire = {
      id: 'emp_player',
      name: playerRace.name,
      race: raceId,
      leader: playerRace.leader,
      color: playerRace.color,
      isPlayer: true,
      bc: 800,
      researchPoints: 0,
      currentTechId: 'comp_1',
      researchedTechs: [],
      techProgress: {},
      customDesigns: [],
      relations: { emp_ai1: 50, emp_ai2: 30 },
      status: { emp_ai1: 'peace', emp_ai2: 'peace' }
    };

    const aiRaces = Object.values(RACES).filter(r => r.id !== raceId);
    const aiEmpires: Empire[] = [
      {
        id: 'emp_ai1',
        name: aiRaces[0].name,
        race: aiRaces[0].id,
        leader: aiRaces[0].leader,
        color: aiRaces[0].color,
        isPlayer: false,
        bc: 800,
        researchPoints: 0,
        currentTechId: null,
        researchedTechs: [],
        techProgress: {},
        customDesigns: [],
        relations: { emp_player: 50, emp_ai2: 0 },
        status: { emp_player: 'peace', emp_ai2: 'peace' }
      },
      {
        id: 'emp_ai2',
        name: aiRaces[1].name,
        race: aiRaces[1].id,
        leader: aiRaces[1].leader,
        color: aiRaces[1].color,
        isPlayer: false,
        bc: 750,
        researchPoints: 0,
        currentTechId: null,
        researchedTechs: [],
        techProgress: {},
        customDesigns: [],
        relations: { emp_player: 30, emp_ai1: 0 },
        status: { emp_player: 'peace', emp_ai1: 'peace' }
      }
    ];

    const systemCount = galaxySize === 'small' ? 12 : galaxySize === 'medium' ? 20 : 30;
    const systemNames = [
      'Sol', 'Vega', 'Altair', 'Sirius', 'Rigel', 'Orion', 'Centauri', 'Deneb', 'Antares', 'Capella',
      'Polaris', 'Canopus', 'Arcturus', 'Spica', 'Betelgeuse', 'Aldebaran', 'Procyon', 'Fomalhaut',
      'Regulus', 'Castor', 'Pollux', 'Bellatrix', 'Alnitak', 'Saiph', 'Mirfak', 'Achernar', 'Diphda', 'Hamal'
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
              { id: 'p1', species: raceId, job: 'worker', happiness: 85 },
              { id: 'p2', species: raceId, job: 'scientist', happiness: 90 },
              { id: 'p3', species: raceId, job: 'administrator', happiness: 80 }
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
      settings: { galaxySize, difficulty, aiCount: 2 }
    });
  };

  const handleNextTurn = () => {
    soundManager.playTurnEnd();

    setGameState(prev => {
      const updatedEmpires = prev.empires.map(emp => {
        if (emp.isPlayer && emp.currentTechId) {
          const tech = TECHNOLOGIES.find(t => t.id === emp.currentTechId);
          if (tech) {
            const curProg = (emp.techProgress[tech.id] || 0) + 40;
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

      const updatedSystems = prev.systems.map(sys => ({
        ...sys,
        planets: sys.planets.map(planet => {
          if (planet.owner === prev.playerEmpireId) {
            const popCount = planet.pops.length;
            const treasuryGain = popCount * 4;
            
            const playerEmp = updatedEmpires.find(e => e.id === prev.playerEmpireId);
            if (playerEmp) playerEmp.bc += treasuryGain;

            if (planet.currentBuild) {
              const newProgress = planet.currentBuild.progress + Math.max(2, popCount * 5);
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
        turn: prev.turn + 1,
        empires: aiResult.empires,
        systems: aiResult.systems,
        fleets: aiResult.fleets,
        status: newStatus,
        victoryType,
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

  const handleResolveCombat = (winner: string) => {
    soundManager.playClick();
    setGameState(prev => ({
      ...prev,
      activeCombat: null
    }));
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

      {gameState.status === 'PLAYING' && (
        <>
          <Navbar
            gameState={gameState}
            activeTab={activeTab}
            setActiveTab={setActiveTab}
            onNextTurn={handleNextTurn}
            soundEnabled={soundEnabled}
            setSoundEnabled={setSoundEnabled}
          />

          <main className="flex-1 overflow-hidden">
            {activeTab === 'starmap' && (
              <Starmap gameState={gameState} setGameState={setGameState} onTriggerCombat={handleTriggerCombat} />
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
