import React, { useState } from 'react';
import { InvasionState } from '../types/game';
import { soundManager } from '../utils/audio';
import { ShieldAlert, Crosshair, Award } from 'lucide-react';

interface InvasionModalProps {
  invasion: InvasionState;
  onResolveInvasion: (success: boolean) => void;
}

export const InvasionModal: React.FC<InvasionModalProps> = ({ invasion, onResolveInvasion }) => {
  const [attackerTroops, setAttackerTroops] = useState<number>(invasion.attackerTroops);
  const [defenderTroops, setDefenderTroops] = useState<number>(invasion.defenderTroops);
  const [log, setLog] = useState<string[]>([
    'Planetary ground invasion commenced!',
    'Troop transport vessels landing imperial divisions on hostile surface.'
  ]);
  const [isFinished, setIsFinished] = useState<boolean>(false);
  const [success, setSuccess] = useState<boolean>(false);

  const handleInvasionRound = () => {
    soundManager.playLaser();
    soundManager.playExplosion();

    // Losses scale with the opposing force: bigger armies deal more damage.
    const attackLoss = 1 + Math.floor(Math.random() * 3) + Math.floor(defenderTroops / 8);
    const defendLoss = 1 + Math.floor(Math.random() * 3) + Math.floor(attackerTroops / 8);

    const newAttacker = Math.max(0, attackerTroops - attackLoss);
    const newDefender = Math.max(0, defenderTroops - defendLoss);

    setAttackerTroops(newAttacker);
    setDefenderTroops(newDefender);

    const newLog = [
      ...log,
      `Assault wave: Imperial forces neutralize ${defendLoss} garrison units, sustaining ${attackLoss} casualties.`
    ];
    setLog(newLog);

    if (newDefender === 0) {
      setIsFinished(true);
      setSuccess(true);
      soundManager.playVictory();
    } else if (newAttacker === 0) {
      setIsFinished(true);
      setSuccess(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-6">
      <div className="bg-[#0B0F19] border border-red-500/40 rounded-3xl max-w-xl w-full p-8 space-y-6 shadow-2xl text-slate-100">
        <div className="flex items-center justify-between border-b border-slate-800 pb-4">
          <h2 className="text-xl font-bold flex items-center gap-2 text-red-400">
            <ShieldAlert className="w-6 h-6 animate-pulse" />
            Planetary Ground Invasion
          </h2>
          <span className="text-xs font-mono font-bold px-3 py-1 bg-red-500/10 border border-red-500/30 text-red-400 rounded-lg">
            Surface Assault
          </span>
        </div>

        <div className="grid grid-cols-2 gap-4 text-center">
          <div className="bg-slate-950 p-4 rounded-xl border border-slate-800">
            <div className="text-xs font-mono text-cyan-400 uppercase">Attacking Divisions</div>
            <div className="text-2xl font-bold font-mono text-white mt-1 tabular-nums">{attackerTroops}</div>
          </div>
          <div className="bg-slate-950 p-4 rounded-xl border border-slate-800">
            <div className="text-xs font-mono text-red-400 uppercase">Planetary Garrison</div>
            <div className="text-2xl font-bold font-mono text-white mt-1 tabular-nums">{defenderTroops}</div>
          </div>
        </div>

        <div className="bg-slate-950 p-4 rounded-xl border border-slate-800 h-36 overflow-y-auto space-y-1 font-mono text-xs text-slate-300">
          {log.map((line, idx) => (
            <div key={idx} className="flex items-center gap-2">
              <span className="text-red-400">&gt;</span>
              <span>{line}</span>
            </div>
          ))}
        </div>

        <div className="flex items-center justify-end pt-2">
          {!isFinished ? (
            <button
              onClick={handleInvasionRound}
              className="px-6 py-2.5 text-xs font-bold text-white bg-red-600 hover:bg-red-500 rounded-xl transition-colors shadow-lg shadow-red-600/30 flex items-center gap-2"
            >
              <Crosshair className="w-4 h-4" /> Execute Ground Assault Phase
            </button>
          ) : (
            <button
              onClick={() => onResolveInvasion(success)}
              className={`px-6 py-2.5 text-xs font-bold text-white rounded-xl transition-colors shadow-lg flex items-center gap-2 ${
                success ? 'bg-emerald-600 hover:bg-emerald-500 shadow-emerald-600/30' : 'bg-slate-800 text-slate-400'
              }`}
            >
              <Award className="w-4 h-4" /> {success ? 'Colony Conquered!' : 'Invasion Repelled'}
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
