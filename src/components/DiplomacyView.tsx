import React from 'react';
import { GameState } from '../types/game';
import { RACES } from '../data/gameData';
import { soundManager } from '../utils/audio';
import { Award, ShieldAlert, Handshake, DollarSign } from 'lucide-react';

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
            relations: { ...e.relations, [empireId]: 25 }
          };
        }
        if (e.id === empireId) {
          return {
            ...e,
            status: { ...e.status, [prev.playerEmpireId]: 'peace' as const },
            relations: { ...e.relations, [prev.playerEmpireId]: 25 }
          };
        }
        return e;
      });
      return { ...prev, empires: newEmpires };
    });
    alert('Peace treaty accepted.');
  };

  const handleSignTradeAgreement = (empireId: string) => {
    soundManager.playClick();
    setGameState(prev => {
      const newEmpires = prev.empires.map(e => {
        if (e.id === prev.playerEmpireId) {
          const hasRoute = e.tradeRoutes.some(tr => tr.partnerEmpireId === empireId);
          if (hasRoute) return e;
          return {
            ...e,
            bc: e.bc + 150,
            tradeRoutes: [...e.tradeRoutes, { id: 'tr_' + Math.random(), empireId: e.id, partnerEmpireId: empireId, value: 30 }]
          };
        }
        return e;
      });
      return { ...prev, empires: newEmpires };
    });
    alert('Interstellar Trade Agreement established! +30 BC per turn.');
  };

  return (
    <div className="p-6 h-[calc(100vh-65px)] bg-[#030712] text-slate-100 overflow-y-auto">
      <div className="max-w-5xl mx-auto space-y-6">
        <div className="bg-[#0B0F19] p-6 rounded-2xl border border-slate-800/80 shadow-xl">
          <h2 className="text-xl font-bold text-white flex items-center gap-2">
            <Award className="w-6 h-6 text-cyan-400" />
            Galactic Senate & Foreign Policy
          </h2>
          <p className="text-xs text-slate-400 mt-1">Negotiate trade treaties, establish non-aggression pacts, or declare war against rival civilizations.</p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          {rivalEmpires.map(rival => {
            const race = RACES[rival.race];
            const relation = playerEmpire.relations[rival.id] || 0;
            const status = playerEmpire.status[rival.id] || 'peace';
            const hasTrade = playerEmpire.tradeRoutes.some(tr => tr.partnerEmpireId === rival.id);

            return (
              <div key={rival.id} className="bg-[#0B0F19] p-6 rounded-2xl border border-slate-800/80 space-y-4 shadow-xl">
                <div className="flex items-center justify-between border-b border-slate-800 pb-4">
                  <div>
                    <h3 className="text-base font-bold text-white">{rival.name}</h3>
                    <p className="text-xs font-mono text-slate-400">Leader: {rival.leader} ({race.adjective})</p>
                  </div>
                  <span className={`px-3 py-1 text-xs font-semibold rounded-lg ${
                    status === 'war' ? 'bg-red-500/10 border border-red-500/30 text-red-400' : 'bg-emerald-500/10 border border-emerald-500/30 text-emerald-400'
                  }`}>
                    {status === 'war' ? 'At War' : 'Peaceful'}
                  </span>
                </div>

                <div className="space-y-2 text-xs font-mono">
                  <div>Relations: <span className={`font-bold tabular-nums ${relation < 0 ? 'text-red-400' : 'text-emerald-400'}`}>{relation} / 100</span></div>
                  <div>Treasury: <span className="text-amber-400 font-bold tabular-nums">{rival.bc} BC</span></div>
                  <div>Trade Status: <span className="text-cyan-400 font-medium">{hasTrade ? 'Active Trade Route (+30 BC/t)' : 'No Trade Agreement'}</span></div>
                </div>

                <div className="flex items-center gap-3 pt-2">
                  {!hasTrade && status !== 'war' && (
                    <button
                      onClick={() => handleSignTradeAgreement(rival.id)}
                      className="py-2 px-3 text-xs font-semibold bg-cyan-600 hover:bg-cyan-500 text-white rounded-xl transition-colors flex items-center gap-1 shadow-md"
                    >
                      <DollarSign className="w-3.5 h-3.5" /> Trade Treaty
                    </button>
                  )}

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
