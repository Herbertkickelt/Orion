import React, { useState } from 'react';
import { GameState, StarSystem, Planet, Fleet, Starbase } from '../types/game';
import { soundManager } from '../utils/audio';
import { colonyShipInOrbit, consumeColonyShip, fleetInOrbit, travelTurns, isExplored, mergeFleetsInOrbit } from '../utils/rules';
import { Globe, Rocket, Crosshair, Users, MapPin, ShieldAlert } from 'lucide-react';

interface StarmapProps {
  gameState: GameState;
  setGameState: React.Dispatch<React.SetStateAction<GameState>>;
  onTriggerCombat: (systemId: string, enemyEmpireId: string) => void;
  onTriggerInvasion: (systemId: string, planetId: string, enemyEmpireId: string) => void;
}

export const Starmap: React.FC<StarmapProps> = ({ gameState, setGameState, onTriggerCombat, onTriggerInvasion }) => {
  const [selectedSystem, setSelectedSystem] = useState<StarSystem | null>(gameState.systems[0] || null);
  const [selectedFleet, setSelectedFleet] = useState<Fleet | null>(null);

  const playerEmpire = gameState.empires.find(e => e.id === gameState.playerEmpireId) || gameState.empires[0];

  const handleSelectSystem = (system: StarSystem) => {
    soundManager.playClick();
    setSelectedSystem(system);
  };

  // The reported bug: colonization now requires a colony ship in orbit of the target system,
  // and the ship is consumed when the colony is established.
  const handleColonize = (planet: Planet) => {
    const state = gameState;
    const carrier = colonyShipInOrbit(state, state.playerEmpireId, planet.systemId);
    if (!carrier) return;
    soundManager.playClick();
    setGameState(prev => {
      const fleet = colonyShipInOrbit(prev, prev.playerEmpireId, planet.systemId);
      if (!fleet) return prev;
      const newSystems = prev.systems.map(sys => {
        if (sys.id === planet.systemId) {
          return {
            ...sys,
            planets: sys.planets.map(p => p.id === planet.id && !p.owner ? {
              ...p,
              owner: prev.playerEmpireId,
              pops: [
                { id: 'p_' + Math.random().toString(36).slice(2, 9), species: playerEmpire.race, job: 'worker' as const, happiness: 85 },
                { id: 'p_' + Math.random().toString(36).slice(2, 9), species: playerEmpire.race, job: 'scientist' as const, happiness: 85 }
              ]
            } : p)
          };
        }
        return sys;
      });
      const newFleets = consumeColonyShip(prev.fleets, fleet.id);
      return { ...prev, systems: newSystems, fleets: newFleets };
    });
  };

  const handleBuildStarbase = (systemId: string) => {
    soundManager.playClick();
    setGameState(prev => {
      const player = prev.empires.find(e => e.id === prev.playerEmpireId);
      if (!player || player.bc < 150) return prev;
      const newSystems = prev.systems.map(sys => {
        if (sys.id === systemId) {
          const newStarbase: Starbase = sys.starbase 
            ? { ...sys.starbase, level: Math.min(3, sys.starbase.level + 1) as any, shieldStrength: sys.starbase.shieldStrength + 100, weaponPower: sys.starbase.weaponPower + 50 }
            : { id: 'sb_' + Math.random().toString(36).substring(2, 9), systemId, name: `${sys.name} Starbase`, level: 1, shieldStrength: 100, weaponPower: 40, modules: [] };
          return { ...sys, starbase: newStarbase };
        }
        return sys;
      });
      return { ...prev, systems: newSystems, empires: prev.empires.map(e => e.id === player.id ? { ...e, bc: e.bc - 150 } : e) };
    });
  };

  const handleSendFleet = (targetSys: StarSystem) => {
    if (!selectedFleet) return;
    soundManager.playClick();
    setGameState(prev => {
      const newFleets = prev.fleets.map(f => {
        if (f.id === selectedFleet.id) {
          return {
            ...f,
            targetSystemId: targetSys.id,
            progress: 0,
            currentTurn: 0,
            totalTurns: travelTurns(f.x, f.y, targetSys.x, targetSys.y)
          };
        }
        return f;
      });
      return { ...prev, fleets: newFleets };
    });
    setSelectedFleet(null);
  };

  const playerFleets = gameState.fleets.filter(f => f.empireId === playerEmpire.id);
  const fleetsInOrbit = selectedSystem
    ? gameState.fleets.filter(f => f.empireId === playerEmpire.id && f.originSystemId === selectedSystem.id && !f.targetSystemId)
    : [];

  const handleMergeFleets = () => {
    if (!selectedSystem) return;
    soundManager.playClick();
    setGameState(prev => ({
      ...prev,
      fleets: mergeFleetsInOrbit(prev.fleets, prev.playerEmpireId, selectedSystem.id)
    }));
    setSelectedFleet(null);
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 p-6 h-[calc(100vh-65px)] bg-[#030712] text-slate-100 overflow-y-auto">
      {/* Galaxy Map Viewport */}
      <div className="lg:col-span-2 relative bg-[#0B0F19] rounded-2xl border border-slate-800/80 p-6 flex flex-col items-center justify-center min-h-[550px] overflow-hidden shadow-2xl">
        <img
          src="/src/assets/images/galactic_starmap_bg_1798364196651.jpg"
          alt="Galactic Starmap Background"
          className="absolute inset-0 w-full h-full object-cover opacity-65"
          referrerPolicy="no-referrer"
        />
        <div className="absolute inset-0 bg-black/40" />

        <div className="absolute top-4 left-4 text-xs font-semibold text-slate-400 uppercase tracking-widest flex items-center gap-2">
          <Globe className="w-4 h-4 text-cyan-400 animate-pulse" />
          Galactic Starmap // Sector Alpha (30+ Systems)
        </div>

        <svg className="absolute inset-0 w-full h-full pointer-events-none">
          {gameState.systems.map((sys, idx) => {
            if (idx === 0) return null;
            const prevSys = gameState.systems[idx - 1];
            // Hyperlanes are only charted between systems the player has explored.
            if (!isExplored(sys, playerEmpire.id) || !isExplored(prevSys, playerEmpire.id)) return null;
            return (
              <line
                key={`hyperlane_${sys.id}`}
                x1={`${prevSys.x}%`}
                y1={`${prevSys.y}%`}
                x2={`${sys.x}%`}
                y2={`${sys.y}%`}
                stroke="#06b6d425"
                strokeWidth="1.5"
                strokeDasharray="6 6"
              />
            );
          })}
        </svg>

        <div className="absolute inset-0">
          {gameState.systems.map(sys => {
            const isSelected = selectedSystem?.id === sys.id;
            const explored = isExplored(sys, playerEmpire.id);
            const hasPlayerColony = explored && sys.planets.some(p => p.owner === playerEmpire.id);
            const hasEnemyColony = explored && sys.planets.some(p => p.owner && p.owner !== playerEmpire.id);
            const empireColor = hasPlayerColony ? playerEmpire.color : hasEnemyColony ? '#ef4444' : explored ? '#64748b' : '#334155';

            return (
              <button
                key={sys.id}
                onClick={() => handleSelectSystem(sys)}
                style={{ left: `${sys.x}%`, top: `${sys.y}%` }}
                className="absolute -translate-x-1/2 -translate-y-1/2 group flex flex-col items-center transition-transform hover:scale-125 focus:outline-none"
              >
                <div
                  className={`w-9 h-9 rounded-full flex items-center justify-center border-2 shadow-xl transition-all ${
                    isSelected ? 'ring-4 ring-cyan-500/50 scale-110' : ''
                  } ${!explored ? 'border-dashed' : ''}`}
                  style={{ backgroundColor: empireColor + '33', borderColor: empireColor }}
                >
                  {explored
                    ? <div className="w-3 h-3 rounded-full animate-ping" style={{ backgroundColor: empireColor }} />
                    : <span className="text-[13px] font-mono font-bold text-slate-400">?</span>}
                </div>
                <span className="mt-1 px-2 py-0.5 rounded text-[10px] font-mono font-semibold bg-slate-900/90 border border-slate-700/80 text-slate-200 whitespace-nowrap shadow-md">
                  {explored ? sys.name : 'Unknown'}
                  {explored && sys.starbase && <span className="ml-1 text-cyan-400">★</span>}
                </span>
              </button>
            );
          })}

          {/* Fog of war: only the player's own fleets are visible. */}
          {gameState.fleets.filter(f => f.empireId === playerEmpire.id).map(fleet => (
            <div
              key={fleet.id}
              style={{ left: `${fleet.x}%`, top: `${fleet.y}%` }}
              className="absolute -translate-x-1/2 -translate-y-1/2 flex items-center justify-center pointer-events-none"
            >
              <div className="w-6 h-6 rounded-full bg-cyan-500/20 border border-cyan-400 flex items-center justify-center animate-bounce">
                <Rocket className="w-3.5 h-3.5 text-cyan-400" />
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* System Inspector */}
      <div className="bg-[#0B0F19] rounded-2xl border border-slate-800/80 p-6 flex flex-col justify-between shadow-2xl">
        {selectedSystem ? (
          <div>
            <div className="flex items-center justify-between border-b border-slate-800 pb-4 mb-4">
              <div>
                <h2 className="text-base font-bold text-white flex items-center gap-2">
                  <MapPin className="w-4 h-4 text-cyan-400" />
                  {isExplored(selectedSystem, playerEmpire.id) ? selectedSystem.name : 'Unknown System'}
                </h2>
                <p className="text-xs font-mono text-slate-400">Coordinates: [{selectedSystem.x}, {selectedSystem.y}]</p>
              </div>
              {isExplored(selectedSystem, playerEmpire.id) && selectedSystem.starbase && (
                <span className="px-2.5 py-1 text-[11px] font-mono font-bold bg-cyan-500/10 border border-cyan-500/30 text-cyan-400 rounded-lg">
                  Starbase Lvl {selectedSystem.starbase.level}
                </span>
              )}
            </div>

            {!isExplored(selectedSystem, playerEmpire.id) ? (
              <div className="mb-4 bg-slate-950/60 p-4 rounded-xl border border-dashed border-slate-700 text-center">
                <p className="text-xs text-slate-400">This system is uncharted. Dispatch a fleet here to survey it and reveal its planets.</p>
              </div>
            ) : (
            <div className="mb-4 bg-slate-950/60 p-3.5 rounded-xl border border-slate-800 flex items-center justify-between">
              <div>
                <div className="text-xs font-semibold text-slate-200">Orbital Defense Starbase</div>
                <div className="text-[11px] text-slate-400">
                  {selectedSystem.starbase ? `Shield: ${selectedSystem.starbase.shieldStrength} · Firepower: ${selectedSystem.starbase.weaponPower}` : 'No orbital starbase.'}
                </div>
              </div>
              <button
                onClick={() => handleBuildStarbase(selectedSystem.id)}
                disabled={playerEmpire.bc < 150}
                title={playerEmpire.bc < 150 ? 'Requires 150 BC' : 'Build or upgrade the orbital starbase (150 BC)'}
                className="px-3 py-1.5 text-xs font-semibold bg-cyan-600 hover:bg-cyan-500 disabled:bg-slate-800 disabled:text-slate-500 text-white rounded-lg transition-colors shadow-md"
              >
                {selectedSystem.starbase ? 'Upgrade (150 BC)' : 'Build (150 BC)'}
              </button>
            </div>
            )}

            {isExplored(selectedSystem, playerEmpire.id) && (
              <>
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-3">Planetary Orbits</h3>
            <div className="space-y-3">
              {selectedSystem.planets.map(planet => {
                const ownerEmpire = gameState.empires.find(e => e.id === planet.owner);
                const isPlayerColony = planet.owner === playerEmpire.id;
                const isUnclaimed = !planet.owner;
                const carrier = colonyShipInOrbit(gameState, playerEmpire.id, selectedSystem.id);
                const playerFleetHere = fleetInOrbit(gameState, playerEmpire.id, selectedSystem.id);
                const canInvade = !!playerFleetHere && playerFleetHere.ships.some(s => s.designId === 'transportShip' && s.count > 0);
                const canFight = !!playerFleetHere && playerFleetHere.ships.some(s => s.designId !== 'colonyShip' && s.designId !== 'transportShip' && s.count > 0);

                return (
                  <div key={planet.id} className="bg-slate-950/60 p-4 rounded-xl border border-slate-800 space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="font-semibold text-slate-200 text-sm">{planet.name} ({planet.type.toUpperCase()})</span>
                      <span className={`text-xs px-2 py-0.5 rounded font-medium ${
                        isPlayerColony ? 'bg-blue-500/10 text-blue-400 border border-blue-500/30' :
                        isUnclaimed ? 'bg-slate-800 text-slate-400' : 'bg-red-500/10 text-red-400 border border-red-500/30'
                      }`}>
                        {isPlayerColony ? 'Colony' : isUnclaimed ? 'Unclaimed' : ownerEmpire?.name}
                      </span>
                    </div>

                    <div className="grid grid-cols-2 gap-2 text-xs font-mono text-slate-400">
                      <div>Richness: <span className="text-slate-200 capitalize font-medium">{planet.mineralRichness}</span></div>
                      <div>Pops: <span className="text-slate-200 font-medium tabular-nums">{planet.pops.length} / {planet.maxPopulation}</span></div>
                    </div>

                    {isUnclaimed && carrier && (
                      <button
                        onClick={() => handleColonize(planet)}
                        className="w-full mt-2 py-1.5 text-xs font-semibold bg-cyan-600 hover:bg-cyan-500 text-white rounded-lg transition-colors flex items-center justify-center gap-1.5"
                      >
                        <Users className="w-3.5 h-3.5" />
                        Establish Colony (uses 1 Colony Ship)
                      </button>
                    )}
                    {isUnclaimed && !carrier && (
                      <p className="mt-2 text-[11px] text-slate-500 text-center">
                        Colony ship required in orbit to colonize.
                      </p>
                    )}

                    {!isPlayerColony && !isUnclaimed && (
                      <div className="grid grid-cols-2 gap-2 mt-2">
                        <button
                          onClick={() => {
                            if (planet.owner) onTriggerCombat(selectedSystem.id, planet.owner);
                          }}
                          disabled={!canFight}
                          title={canFight ? 'Engage orbital defenses' : 'Requires a warship fleet in orbit of this system'}
                          className="py-1.5 text-xs font-semibold bg-red-600 hover:bg-red-500 disabled:bg-slate-800 disabled:text-slate-500 text-white rounded-lg transition-colors flex items-center justify-center gap-1"
                        >
                          <Crosshair className="w-3.5 h-3.5" /> Orbit Combat
                        </button>
                        <button
                          onClick={() => {
                            if (planet.owner) onTriggerInvasion(selectedSystem.id, planet.id, planet.owner);
                          }}
                          disabled={!canInvade}
                          title={canInvade ? 'Land ground troops' : 'Requires troop transports in orbit of this system'}
                          className="py-1.5 text-xs font-semibold bg-indigo-600 hover:bg-indigo-500 disabled:bg-slate-800 disabled:text-slate-500 text-white rounded-lg transition-colors flex items-center justify-center gap-1"
                        >
                          <ShieldAlert className="w-3.5 h-3.5" /> Ground Invasion
                        </button>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
              </>
            )}

            <div className="mt-6 pt-4 border-t border-slate-800">
              <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-2">Fleet Dispatch</h3>
              {playerFleets.length > 0 ? (
                <div className="space-y-2">
                  <select
                    onChange={e => {
                      const f = playerFleets.find(fl => fl.id === e.target.value);
                      setSelectedFleet(f || null);
                    }}
                    className="w-full bg-slate-950 border border-slate-700 rounded-lg px-3 py-2 text-xs font-mono text-slate-200 focus:outline-none focus:border-cyan-500"
                  >
                    <option value="">Select Fleet...</option>
                    {playerFleets.map(f => (
                      <option key={f.id} value={f.id}>Fleet [{f.x}, {f.y}] ({f.ships.reduce((acc, s) => acc + s.count, 0)} ships)</option>
                    ))}
                  </select>

                  {selectedFleet && (
                    <button
                      onClick={() => handleSendFleet(selectedSystem)}
                      className="w-full py-2 text-xs font-semibold bg-cyan-600 hover:bg-cyan-500 text-white rounded-lg transition-colors flex items-center justify-center gap-1.5 shadow-md"
                    >
                      <Rocket className="w-3.5 h-3.5" />
                      Dispatch to {isExplored(selectedSystem, playerEmpire.id) ? selectedSystem.name : 'Unknown System'}
                    </button>
                  )}

                  {fleetsInOrbit.length >= 2 && (
                    <button
                      onClick={handleMergeFleets}
                      className="w-full py-2 text-xs font-semibold bg-indigo-600 hover:bg-indigo-500 text-white rounded-lg transition-colors flex items-center justify-center gap-1.5 shadow-md"
                    >
                      Merge {fleetsInOrbit.length} Fleets in Orbit
                    </button>
                  )}
                </div>
              ) : (
                <p className="text-xs text-slate-500">No fleets available.</p>
              )}
            </div>
          </div>
        ) : (
          <div className="flex flex-col items-center justify-center h-full text-slate-500 text-center">
            <Globe className="w-12 h-12 mb-3 opacity-40 text-cyan-500" />
            <p className="text-sm">Select a star system to inspect orbits.</p>
          </div>
        )}
      </div>
    </div>
  );
};
