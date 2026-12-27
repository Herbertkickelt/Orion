import React from 'react';
import { GameState } from '../types/game';
import { isExplored } from '../utils/rules';
import { Rocket } from 'lucide-react';

interface FleetViewProps {
  gameState: GameState;
}

export const FleetView: React.FC<FleetViewProps> = ({ gameState }) => {
  const playerEmpire = gameState.empires.find(e => e.id === gameState.playerEmpireId) || gameState.empires[0];
  const playerFleets = gameState.fleets.filter(f => f.empireId === playerEmpire.id);

  return (
    <div className="p-6 h-[calc(100vh-65px)] bg-slate-950 text-slate-100 overflow-y-auto">
      <div className="max-w-5xl mx-auto space-y-6">
        <div className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 shadow-xl">
          <h2 className="text-xl font-bold text-white flex items-center gap-2">
            <Rocket className="w-6 h-6 text-blue-500" />
            Imperial Fleet Command
          </h2>
          <p className="text-xs text-slate-400 mt-1">Monitor all active starship armadas deployed across interstellar space.</p>
        </div>

        <div className="space-y-4">
          {playerFleets.length > 0 ? (
            playerFleets.map(fleet => {
              const targetSys = gameState.systems.find(s => s.id === fleet.targetSystemId);
              const totalShips = fleet.ships.reduce((acc, s) => acc + s.count, 0);

              return (
                <div key={fleet.id} className="bg-slate-900/80 p-5 rounded-2xl border border-slate-800 flex items-center justify-between shadow-xl">
                  <div className="space-y-1">
                    <div className="font-semibold text-white flex items-center gap-2">
                      <Rocket className="w-4 h-4 text-blue-400" />
                      Armada Fleet [{fleet.x}, {fleet.y}] ({totalShips} Starships)
                    </div>
                    <div className="text-xs text-slate-400">
                      {targetSys
                        ? `Moving to ${isExplored(targetSys, playerEmpire.id) ? targetSys.name : 'an uncharted system'} (${fleet.progress}% completed)`
                        : 'Stationary at star system'}
                    </div>
                  </div>

                  <div className="flex items-center gap-4">
                    <span className="px-3 py-1 text-xs font-medium rounded-lg bg-blue-500/10 border border-blue-500/30 text-blue-400">
                      Active
                    </span>
                  </div>
                </div>
              );
            })
          ) : (
            <div className="bg-slate-900/80 p-12 rounded-2xl border border-slate-800 text-center text-slate-500">
              <Rocket className="w-12 h-12 mx-auto mb-3 opacity-30" />
              <p className="text-sm">No active fleets currently in operation. Construct warships at your colonial shipyards.</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
