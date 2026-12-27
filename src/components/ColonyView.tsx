import React, { useState } from 'react';
import { GameState, Planet } from '../types/game';
import { BUILDINGS, SHIP_HULLS } from '../data/gameData';
import { soundManager } from '../utils/audio';
import { Users, Wrench, Shield, Plus, CheckCircle, Sliders } from 'lucide-react';

interface ColonyViewProps {
  gameState: GameState;
  setGameState: React.Dispatch<React.SetStateAction<GameState>>;
}

export const ColonyView: React.FC<ColonyViewProps> = ({ gameState, setGameState }) => {
  const playerEmpire = gameState.empires.find(e => e.id === gameState.playerEmpireId) || gameState.empires[0];

  const colonies: { systemName: string; planet: Planet }[] = [];
  gameState.systems.forEach(sys => {
    sys.planets.forEach(p => {
      if (p.owner === playerEmpire.id) {
        colonies.push({ systemName: sys.name, planet: p });
      }
    });
  });

  const [activePlanetId, setActivePlanetId] = useState<string>(colonies[0]?.planet.id || '');
  const activeColony = colonies.find(c => c.planet.id === activePlanetId);

  const handleUpdateSliders = (food: number, prod: number, research: number) => {
    soundManager.playClick();
    setGameState(prev => {
      const newSystems = prev.systems.map(sys => {
        if (sys.id === activeColony?.planet.systemId) {
          return {
            ...sys,
            planets: sys.planets.map(p => {
              if (p.id === activeColony?.planet.id) {
                return { ...p, foodAlloc: food, prodAlloc: prod, researchAlloc: research };
              }
              return p;
            })
          };
        }
        return sys;
      });
      return { ...prev, systems: newSystems };
    });
  };

  const handleQueueBuilding = (buildingId: string) => {
    if (!activeColony) return;
    soundManager.playClick();
    const bDef = BUILDINGS[buildingId];
    if (!bDef) return;

    setGameState(prev => {
      const newSystems = prev.systems.map(sys => {
        if (sys.id === activeColony.planet.systemId) {
          return {
            ...sys,
            planets: sys.planets.map(p => {
              if (p.id === activeColony.planet.id) {
                return {
                  ...p,
                  currentBuild: {
                    type: 'building' as const,
                    itemId: buildingId,
                    progress: 0,
                    cost: bDef.cost
                  }
                };
              }
              return p;
            })
          };
        }
        return sys;
      });
      return { ...prev, systems: newSystems };
    });
  };

  const handleQueueShip = (hullId: string) => {
    if (!activeColony) return;
    soundManager.playClick();
    const hDef = SHIP_HULLS[hullId];
    if (!hDef) return;

    setGameState(prev => {
      const newSystems = prev.systems.map(sys => {
        if (sys.id === activeColony.planet.systemId) {
          return {
            ...sys,
            planets: sys.planets.map(p => {
              if (p.id === activeColony.planet.id) {
                return {
                  ...p,
                  currentBuild: {
                    type: 'ship' as const,
                    itemId: hullId,
                    progress: 0,
                    cost: hDef.cost
                  }
                };
              }
              return p;
            })
          };
        }
        return sys;
      });
      return { ...prev, systems: newSystems };
    });
  };

  if (colonies.length === 0) {
    return (
      <div className="flex flex-col items-center justify-center h-[calc(100vh-65px)] bg-[#030712] text-slate-400 p-6 text-center">
        <Users className="w-12 h-12 mb-3 opacity-40 text-cyan-500" />
        <h2 className="text-lg font-bold text-white mb-1">No Active Colonies</h2>
        <p className="text-sm">Colonize unowned worlds on the starmap to establish your planetary empire.</p>
      </div>
    );
  }

  const currentPlanet = activeColony ? activeColony.planet : colonies[0].planet;
  const popCount = currentPlanet.pops.length;

  return (
    <div className="grid grid-cols-1 lg:grid-cols-4 gap-6 p-6 h-[calc(100vh-65px)] bg-[#030712] text-slate-100 overflow-y-auto">
      {/* Colonies Sidebar */}
      <div className="bg-[#0B0F19] rounded-2xl border border-slate-800/80 p-5 flex flex-col shadow-xl">
        <h2 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-4">Colonial Empire ({colonies.length})</h2>
        <div className="space-y-2.5 overflow-y-auto">
          {colonies.map(({ systemName, planet }) => {
            const isSelected = planet.id === currentPlanet.id;
            return (
              <button
                key={planet.id}
                onClick={() => { soundManager.playClick(); setActivePlanetId(planet.id); }}
                className={`w-full text-left p-3.5 rounded-xl border transition-all ${
                  isSelected ? 'bg-cyan-600/20 border-cyan-500 text-white shadow-md' : 'bg-slate-950/60 border-slate-800 text-slate-300 hover:border-slate-700'
                }`}
              >
                <div className="font-semibold text-sm">{planet.name}</div>
                <div className="text-xs font-mono text-slate-400 mt-0.5">{systemName} System · Pops {planet.pops.length}</div>
              </button>
            );
          })}
        </div>
      </div>

      {/* Main Colony Management Panel */}
      <div className="lg:col-span-3 bg-[#0B0F19] rounded-2xl border border-slate-800/80 p-6 flex flex-col justify-between shadow-2xl space-y-6">
        <div>
          <div className="flex items-center justify-between border-b border-slate-800 pb-4 mb-6">
            <div>
              <h2 className="text-xl font-bold text-white">{currentPlanet.name} Planetary Hub</h2>
              <p className="text-xs font-mono text-slate-400">Class {currentPlanet.type.toUpperCase()} World · Richness: <span className="capitalize text-slate-200 font-medium">{currentPlanet.mineralRichness}</span></p>
            </div>
            <div className="flex items-center gap-6">
              <div className="text-right">
                <div className="text-xs text-slate-400">Population (Pops)</div>
                <div className="text-lg font-bold font-mono text-cyan-400 tabular-nums">{popCount} / {currentPlanet.maxPopulation}</div>
              </div>
              <div className="text-right">
                <div className="text-xs text-slate-400">Tax Revenue</div>
                <div className="text-lg font-bold font-mono text-amber-400 tabular-nums">+{popCount * 4} BC/t</div>
              </div>
            </div>
          </div>

          {/* Planetary Visual Banner */}
          <div className="relative rounded-2xl overflow-hidden mb-6 border border-slate-800 h-40 flex items-end p-4 shadow-xl">
            <img
              src="/src/assets/images/planet_terran_surface_1798364196040.jpg"
              alt="Planet Surface"
              className="absolute inset-0 w-full h-full object-cover opacity-80"
              referrerPolicy="no-referrer"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-black/90 via-black/30 to-transparent" />
            <div className="relative z-10 flex items-center justify-between w-full">
              <div>
                <span className="text-[11px] font-mono font-bold px-2 py-0.5 rounded bg-cyan-500/20 text-cyan-300 border border-cyan-500/30">
                  Planetary Orbital View
                </span>
                <h3 className="text-sm font-bold text-white mt-1">Class {currentPlanet.type.toUpperCase()} Habitable World</h3>
              </div>
              <div className="text-right text-xs font-mono text-slate-300">
                Richness: <span className="text-amber-400 capitalize font-bold">{currentPlanet.mineralRichness}</span>
              </div>
            </div>
          </div>

          {/* Planetary Sliders */}
          <div className="bg-slate-950/70 p-5 rounded-2xl border border-slate-800 mb-6 space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider flex items-center gap-2">
                <Sliders className="w-4 h-4 text-cyan-400" />
                Economic Allocation Sliders
              </h3>
              <span className="text-xs font-mono text-cyan-400">Total: 100%</span>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4 text-xs">
              <div className="space-y-1">
                <div className="flex justify-between"><span>Food (Farming):</span><span className="font-mono text-emerald-400">{currentPlanet.foodAlloc}%</span></div>
                <input
                  type="range"
                  min="0"
                  max="100"
                  value={currentPlanet.foodAlloc}
                  onChange={e => handleUpdateSliders(parseInt(e.target.value), currentPlanet.prodAlloc, currentPlanet.researchAlloc)}
                  className="w-full accent-emerald-500"
                />
              </div>
              <div className="space-y-1">
                <div className="flex justify-between"><span>Production (Industry):</span><span className="font-mono text-amber-400">{currentPlanet.prodAlloc}%</span></div>
                <input
                  type="range"
                  min="0"
                  max="100"
                  value={currentPlanet.prodAlloc}
                  onChange={e => handleUpdateSliders(currentPlanet.foodAlloc, parseInt(e.target.value), currentPlanet.researchAlloc)}
                  className="w-full accent-amber-500"
                />
              </div>
              <div className="space-y-1">
                <div className="flex justify-between"><span>Research (Science):</span><span className="font-mono text-cyan-400">{currentPlanet.researchAlloc}%</span></div>
                <input
                  type="range"
                  min="0"
                  max="100"
                  value={currentPlanet.researchAlloc}
                  onChange={e => handleUpdateSliders(currentPlanet.foodAlloc, currentPlanet.prodAlloc, parseInt(e.target.value))}
                  className="w-full accent-cyan-500"
                />
              </div>
            </div>
          </div>

          {/* Current Construction */}
          <div className="bg-slate-950/70 p-5 rounded-2xl border border-slate-800 mb-6">
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3">Construction Queue</h3>
            {currentPlanet.currentBuild ? (
              <div className="space-y-3">
                <div className="flex items-center justify-between text-sm">
                  <span className="font-semibold text-white capitalize">
                    {currentPlanet.currentBuild.type === 'building' 
                      ? BUILDINGS[currentPlanet.currentBuild.itemId]?.name 
                      : SHIP_HULLS[currentPlanet.currentBuild.itemId]?.name}
                  </span>
                  <span className="text-xs font-mono text-slate-400 tabular-nums">
                    {currentPlanet.currentBuild.progress} / {currentPlanet.currentBuild.cost} RP
                  </span>
                </div>
                <div className="w-full bg-slate-800 h-2.5 rounded-full overflow-hidden">
                  <div
                    className="bg-gradient-to-r from-cyan-600 to-indigo-500 h-full transition-all duration-300"
                    style={{ width: `${Math.min(100, (currentPlanet.currentBuild.progress / currentPlanet.currentBuild.cost) * 100)}%` }}
                  />
                </div>
              </div>
            ) : (
              <p className="text-xs text-slate-500">No project currently queued.</p>
            )}
          </div>

          {/* Buildings & Shipyard Options */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            <div>
              <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3 flex items-center gap-2">
                <Wrench className="w-3.5 h-3.5 text-cyan-400" />
                Colonial Infrastructure
              </h3>
              <div className="space-y-3">
                {Object.values(BUILDINGS).map(b => {
                  const isBuilt = currentPlanet.buildings.includes(b.id);
                  return (
                    <div key={b.id} className="bg-slate-950/50 p-3.5 rounded-xl border border-slate-800 flex items-center justify-between">
                      <div>
                        <div className="font-semibold text-sm text-slate-200">{b.name}</div>
                        <div className="text-xs text-slate-400">Cost: {b.cost} Prod · {b.description}</div>
                      </div>
                      {isBuilt ? (
                        <span className="flex items-center gap-1 text-xs text-emerald-400 font-medium px-2.5 py-1 bg-emerald-500/10 border border-emerald-500/30 rounded-lg">
                          <CheckCircle className="w-3.5 h-3.5" /> Built
                        </span>
                      ) : (
                        <button
                          onClick={() => handleQueueBuilding(b.id)}
                          className="px-3 py-1.5 text-xs font-semibold bg-cyan-600 hover:bg-cyan-500 text-white rounded-lg transition-colors flex items-center gap-1 shadow-md"
                        >
                          <Plus className="w-3 h-3" /> Build
                        </button>
                      )}
                    </div>
                  );
                })}
              </div>
            </div>

            <div>
              <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3 flex items-center gap-2">
                <Shield className="w-3.5 h-3.5 text-cyan-400" />
                Shipyard Construction
              </h3>
              <div className="space-y-3">
                {Object.values(SHIP_HULLS).map(ship => (
                  <div key={ship.id} className="bg-slate-950/50 p-3.5 rounded-xl border border-slate-800 flex items-center justify-between">
                    <div>
                      <div className="font-semibold text-sm text-slate-200">{ship.name}</div>
                      <div className="text-xs font-mono text-slate-400">Cost: {ship.cost} · HP: {ship.hp} · Space: {ship.space}</div>
                    </div>
                    <button
                      onClick={() => handleQueueShip(ship.id)}
                      className="px-3 py-1.5 text-xs font-semibold bg-indigo-600 hover:bg-indigo-500 text-white rounded-lg transition-colors flex items-center gap-1 shadow-md"
                    >
                      <Plus className="w-3 h-3" /> Construct
                    </button>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
