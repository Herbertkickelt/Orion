import React, { useState } from 'react';
import { CombatState } from '../types/game';
import { soundManager } from '../utils/audio';
import { Crosshair, Shield, Zap, Play } from 'lucide-react';

interface CombatModalProps {
  combat: CombatState;
  onResolveCombat: (winner: string) => void;
}

export const CombatModal: React.FC<CombatModalProps> = ({ combat, onResolveCombat }) => {
  const [log, setLog] = useState<string[]>([
    `Tactical engagement initiated at star system ${combat.systemId}.`,
    `Attacking Armada versus Orbital Defense Grid.`
  ]);
  const [isResolved, setIsResolved] = useState<boolean>(false);
  const [winnerId, setWinnerId] = useState<string | null>(null);

  const handleNextCombatStep = () => {
    soundManager.playLaser();
    soundManager.playExplosion();

    const newLog = [
      ...log,
      `Turn ${log.length}: Warships exchange heavy laser fire and plasma torpedoes! Shield absorption at 74%.`,
      `Enemy defense battery sustains structural hull breach.`
    ];
    setLog(newLog);

    if (newLog.length > 5) {
      setIsResolved(true);
      const winner = combat.attackerEmpireId;
      setWinnerId(winner);
      soundManager.playVictory();
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-md flex items-center justify-center p-6">
      <div className="bg-slate-900 border border-slate-800 rounded-2xl max-w-2xl w-full p-6 space-y-6 shadow-2xl text-slate-100">
        <div className="flex items-center justify-between border-b border-slate-800 pb-4">
          <h2 className="text-xl font-bold flex items-center gap-2 text-red-400">
            <Crosshair className="w-6 h-6" />
            Tactical Fleet Engagement
          </h2>
          <span className="text-xs font-semibold px-3 py-1 bg-red-500/10 border border-red-500/30 text-red-400 rounded-lg">
            Combat Active
          </span>
        </div>

        {/* Combat Grid visual simulation */}
        <div className="bg-slate-950/80 rounded-xl border border-slate-800 p-6 h-48 flex items-center justify-between relative overflow-hidden">
          <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_center,_var(--tw-gradient-stops))] from-blue-950/20 via-slate-950 to-black" />
          
          <div className="relative z-10 flex flex-col items-center space-y-2">
            <div className="w-14 h-14 rounded-full bg-blue-600/20 border-2 border-blue-500 flex items-center justify-center shadow-lg">
              <Zap className="w-7 h-7 text-blue-400 animate-pulse" />
            </div>
            <span className="text-xs font-semibold text-slate-200">Attacker Armada</span>
          </div>

          <div className="relative z-10 flex items-center gap-2">
            <div className="w-3 h-3 bg-red-500 rounded-full animate-ping" />
            <div className="w-8 h-0.5 bg-gradient-to-r from-blue-500 to-red-500 animate-pulse" />
            <div className="w-3 h-3 bg-blue-500 rounded-full animate-ping" />
          </div>

          <div className="relative z-10 flex flex-col items-center space-y-2">
            <div className="w-14 h-14 rounded-full bg-red-600/20 border-2 border-red-500 flex items-center justify-center shadow-lg">
              <Shield className="w-7 h-7 text-red-400 animate-pulse" />
            </div>
            <span className="text-xs font-semibold text-slate-200">Defender System</span>
          </div>
        </div>

        {/* Combat Log */}
        <div className="bg-slate-950 p-4 rounded-xl border border-slate-800 h-36 overflow-y-auto space-y-1.5 font-mono text-xs text-slate-300">
          {log.map((line, idx) => (
            <div key={idx} className="flex items-center gap-2">
              <span className="text-blue-500">&gt;</span>
              <span>{line}</span>
            </div>
          ))}
        </div>

        {/* Action Button */}
        <div className="flex items-center justify-end gap-4 pt-2">
          {!isResolved ? (
            <button
              onClick={handleNextCombatStep}
              className="px-6 py-2.5 text-xs font-bold text-white bg-blue-600 hover:bg-blue-500 rounded-xl transition-colors flex items-center gap-2 shadow-lg shadow-blue-600/30"
            >
              <Play className="w-4 h-4 fill-current" /> Execute Combat Phase
            </button>
          ) : (
            <button
              onClick={() => onResolveCombat(winnerId || combat.attackerEmpireId)}
              className="px-6 py-2.5 text-xs font-bold text-white bg-emerald-600 hover:bg-emerald-500 rounded-xl transition-colors flex items-center gap-2 shadow-lg shadow-emerald-600/30"
            >
              Conclude Battle & Return to Starmap
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
