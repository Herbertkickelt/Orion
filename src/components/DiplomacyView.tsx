import React from 'react';
import { GameState } from '../types/game';
import { RACES } from '../data/gameData';
import { soundManager } from '../utils/audio';
import { Award, ShieldAlert, CheckCircle, Handshake } from 'lucide-react';

interface DiplomacyViewProps {
  gameState: GameState;
  setGameState: React.Dispatch<React.SetStateAction<GameState>>;
}

export const DiplomacyView: React.FC<DiplomacyViewProps> = ({ gameState, setGameState }) => {
  const playerEmpire = gameState.empires.find(e => e.id === gameState.playerEmpireId) || gameState.empires[0];
  const rivalEmpires = gameState.empires.filter(e => !e.isPlayer);

  const handleDeclareWar = (empireId: string) => {
    soundManager.playClick();
    setGameState(prev => {
      const newEmpires = prev.empires.map(e => {
        if (e.id === prev.playerEmpireId) {
          return {
            ...e,
            status: { ...e.status, [empireId]: 'war' as const },
            relations: { ...e.relations, [empireId]: -100 }
          };
        }
        if (e.id === empireId) {
          return {
            ...e,
            status: { ...e.status, [prev.playerEmpireId]: 'war' as const },
            relations: { ...e.relations, [prev.playerEmpireId]: -100 }
          };
        }
        return e;
      });
      return { ...prev, empires: newEmpires };
    });
    alert('War declared!');
  };

  const handleProposePeace = (empireId: string) => {
    soundManager.playClick();
    setGameState(prev => {
      const newEmpires = prev.empires.map(e => {
        if (e.id === prev.playerEmpireId) {
          return {
            ...e,
            status: { ...e.status, [empireId]: 'peace' as const },
            relations: { ...e.relations, [empireId]: 20 }
          };
        }
        if (e.id === empireId) {
          return {
            ...e,
            status: { ...e.status, [prev.playerEmpireId]: 'peace' as const },
            relations: { ...e.relations, [prev.playerEmpireId]: 20 }
          };
        }
        return e;
      });
      return { ...prev, empires: newEmpires };
    });
    alert('Peace treaty proposed and accepted.');
  };

  return (
    <div className="p-6 h-[calc(100vh-65px)] bg-slate-950 text-slate-100 overflow-y-auto">
      <div className="max-w-5xl mx-auto space-y-6">
        <div className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 shadow-xl">
          <h2 className="text-xl font-bold text-white flex items-center gap-2">
            <Award className="w-6 h-6 text-blue-500" />
            Galactic Senate & Foreign Relations
          </h2>
          <p className="text-xs text-slate-400 mt-1">Communicate with rival galactic civilizations, negotiate peace treaties, or declare war.</p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {rivalEmpires.map(rival => {
            const race = RACES[rival.race];
            const relation = playerEmpire.relations[rival.id] || 0;
            const status = playerEmpire.status[rival.id] || 'peace';

            return (
              <div key={rival.id} className="bg-slate-900/80 p-6 rounded-2xl border border-slate-800 space-y-4 shadow-xl">
                <div className="flex items-center justify-between border-b border-slate-800 pb-4">
                  <div>
                    <h3 className="text-base font-bold text-white">{rival.name}</h3>
                    <p className="text-xs text-slate-400">Leader: {rival.leader} ({race.adjective})</p>
                  </div>
                  <span className={`px-3 py-1 text-xs font-semibold rounded-lg ${
                    status === 'war' ? 'bg-red-500/10 border border-red-500/30 text-red-400' : 'bg-emerald-500/10 border border-emerald-500/30 text-emerald-400'
                  }`}>
                    {status === 'war' ? 'At War' : 'Peaceful'}
                  </span>
                </div>

                <div className="space-y-2 text-xs">
                  <div>Relations: <span className={`font-bold tabular-nums ${relation < 0 ? 'text-red-400' : 'text-emerald-400'}`}>{relation} / 100</span></div>
                  <div>Treasury: <span className="text-amber-400 font-bold tabular-nums">{rival.bc} BC</span></div>
                  <div>Research Tier: <span className="text-blue-400 font-bold tabular-nums">{rival.researchedTechs.length} Techs</span></div>
                </div>

                <div className="flex items-center gap-3 pt-2">
                  {status === 'war' ? (
                    <button
                      onClick={() => handleProposePeace(rival.id)}
                      className="flex-1 py-2 text-xs font-semibold bg-emerald-600 hover:bg-emerald-500 text-white rounded-xl transition-colors flex items-center justify-center gap-1.5 shadow-md"
                    >
                      <Handshake className="w-4 h-4" /> Propose Peace
                    </button>
                  ) : (
                    <button
                      onClick={() => handleDeclareWar(rival.id)}
                      className="flex-1 py-2 text-xs font-semibold bg-red-600 hover:bg-red-500 text-white rounded-xl transition-colors flex items-center justify-center gap-1.5 shadow-md"
                    >
                      <ShieldAlert className="w-4 h-4" /> Declare War
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
};
