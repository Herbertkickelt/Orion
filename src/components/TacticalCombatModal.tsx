import React, { useState } from 'react';
import { CombatState, TacticalUnit } from '../types/game';
import { soundManager } from '../utils/audio';
import { Crosshair, Shield, Zap, Play, Award } from 'lucide-react';

interface TacticalCombatModalProps {
  combat: CombatState;
  onResolveCombat: (winner: string) => void;
}

export const TacticalCombatModal: React.FC<TacticalCombatModalProps> = ({ combat, onResolveCombat }) => {
  const [units, setUnits] = useState<TacticalUnit[]>([
    { id: 'u1', designId: 'dest_1', name: 'Vanguard Alpha', empireId: combat.attackerEmpireId, x: 2, y: 3, hp: 100, maxHp: 100, attack: 35, defense: 20, range: 3, hasActed: false },
    { id: 'u2', designId: 'dest_2', name: 'Vanguard Beta', empireId: combat.attackerEmpireId, x: 2, y: 5, hp: 100, maxHp: 100, attack: 35, defense: 20, range: 3, hasActed: false },
    { id: 'u3', designId: 'def_1', name: 'Orbital Battery 1', empireId: combat.defenderEmpireId, x: 8, y: 3, hp: 120, maxHp: 120, attack: 40, defense: 30, range: 4, hasActed: false },
    { id: 'u4', designId: 'def_2', name: 'Orbital Battery 2', empireId: combat.defenderEmpireId, x: 8, y: 5, hp: 120, maxHp: 120, attack: 40, defense: 30, range: 4, hasActed: false }
  ]);
  const [selectedUnitId, setSelectedUnitId] = useState<string | null>('u1');
  const [combatLog, setCombatLog] = useState<string[]>([
    'Tactical combat engagement initiated on tactical grid.',
    'Select a fleet unit and target enemy vessels to fire beam weapons.'
  ]);
  const [winner, setWinner] = useState<string | null>(null);

  const handleUnitAction = (targetUnitId: string) => {
    if (!selectedUnitId) return;
    const attacker = units.find(u => u.id === selectedUnitId);
    const defender = units.find(u => u.id === targetUnitId);

    if (!attacker || !defender || attacker.empireId === defender.empireId || attacker.hasActed) return;

    soundManager.playLaser();
    soundManager.playExplosion();

    const damage = Math.max(10, attacker.attack - Math.floor(defender.defense / 2));
    const newHp = Math.max(0, defender.hp - damage);

    const updatedUnits = units.map(u => {
      if (u.id === targetUnitId) return { ...u, hp: newHp };
      if (u.id === selectedUnitId) return { ...u, hasActed: true };
      return u;
    }).filter(u => u.hp > 0);

    setUnits(updatedUnits);
    setCombatLog(prev => [
      ...prev,
      `Turn ${combat.turn}: ${attacker.name} fires energy cannons at ${defender.name} for ${damage} damage! (${newHp}/${defender.maxHp} HP remaining)`
    ]);

    // Check win condition
    const remainingAttackers = updatedUnits.filter(u => u.empireId === combat.attackerEmpireId);
    const remainingDefenders = updatedUnits.filter(u => u.empireId === combat.defenderEmpireId);

    if (remainingDefenders.length === 0) {
      setWinner(combat.attackerEmpireId);
      soundManager.playVictory();
    } else if (remainingAttackers.length === 0) {
      setWinner(combat.defenderEmpireId);
    } else {
      setSelectedUnitId(null);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-6">
      <div className="bg-[#0B0F19] border border-slate-800 rounded-3xl max-w-4xl w-full p-8 space-y-6 shadow-2xl text-slate-100">
        <div className="flex items-center justify-between border-b border-slate-800 pb-4">
          <h2 className="text-xl font-bold flex items-center gap-2 text-cyan-400">
            <Crosshair className="w-6 h-6 animate-pulse" />
            Tactical Hex-Grid Space Combat
          </h2>
          <span className="text-xs font-mono font-bold px-3 py-1 bg-cyan-500/10 border border-cyan-500/30 text-cyan-400 rounded-lg">
            Turn {combat.turn}
          </span>
        </div>

        {/* Tactical Grid Visualizer */}
        <div className="bg-slate-950 rounded-2xl border border-slate-800 p-6 h-72 relative flex items-center justify-between overflow-hidden">
          <div className="absolute inset-0 bg-[radial-gradient(#1e293b_1px,transparent_1px)] bg-[size:24px_24px] opacity-40" />

          {/* Grid units */}
          <div className="absolute inset-0 flex items-center justify-around px-12">
            {/* Attacker side */}
            <div className="space-y-4">
              <div className="text-xs font-mono text-cyan-400 uppercase tracking-widest mb-2">Attacking Armada</div>
              {units.filter(u => u.empireId === combat.attackerEmpireId).map(u => (
                <button
                  key={u.id}
                  onClick={() => { soundManager.playClick(); setSelectedUnitId(u.id); }}
                  className={`p-3 rounded-xl border text-left transition-all flex items-center gap-3 ${
                    selectedUnitId === u.id ? 'bg-cyan-600/30 border-cyan-500 ring-2 ring-cyan-500/50' : 'bg-slate-900 border-slate-800'
                  }`}
                >
                  <Zap className="w-5 h-5 text-cyan-400" />
                  <div>
                    <div className="font-bold text-xs text-white">{u.name}</div>
                    <div className="text-[10px] font-mono text-slate-400">HP: {u.hp} / {u.maxHp} · ATK: {u.attack}</div>
                  </div>
                </button>
              ))}
            </div>

            {/* VS divider */}
            <div className="text-slate-600 font-mono text-sm font-bold tracking-widest">VS</div>

            {/* Defender side */}
            <div className="space-y-4">
              <div className="text-xs font-mono text-red-400 uppercase tracking-widest mb-2">System Defenses</div>
              {units.filter(u => u.empireId === combat.defenderEmpireId).map(u => (
                <button
                  key={u.id}
                  onClick={() => handleUnitAction(u.id)}
                  className="p-3 rounded-xl border border-red-500/40 bg-red-950/20 text-left transition-all flex items-center gap-3 hover:bg-red-900/30"
                >
                  <Shield className="w-5 h-5 text-red-400" />
                  <div>
                    <div className="font-bold text-xs text-white">{u.name}</div>
                    <div className="text-[10px] font-mono text-slate-400">HP: {u.hp} / {u.maxHp} · DEF: {u.defense}</div>
                  </div>
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* Combat Log */}
        <div className="bg-slate-950 p-4 rounded-xl border border-slate-800 h-32 overflow-y-auto space-y-1 font-mono text-xs text-slate-300">
          {combatLog.map((line, idx) => (
            <div key={idx} className="flex items-center gap-2">
              <span className="text-cyan-400">&gt;</span>
              <span>{line}</span>
            </div>
          ))}
        </div>

        {/* Action Controls */}
        <div className="flex items-center justify-between pt-2">
          <div className="text-xs font-mono text-slate-400">
            {selectedUnitId ? 'Unit selected. Click enemy unit on right to attack.' : 'Select an attacking unit.'}
          </div>

          {winner ? (
            <button
              onClick={() => onResolveCombat(winner)}
              className="px-6 py-2.5 text-xs font-bold text-white bg-emerald-600 hover:bg-emerald-500 rounded-xl transition-colors shadow-lg shadow-emerald-600/30 flex items-center gap-2"
            >
              <Award className="w-4 h-4" /> Conclude Tactical Victory
            </button>
          ) : (
            <button
              onClick={() => {
                setUnits(units.map(u => ({ ...u, hasActed: false })));
                setCombatLog(prev => [...prev, `Turn advanced.`]);
              }}
              className="px-6 py-2.5 text-xs font-bold text-white bg-cyan-600 hover:bg-cyan-500 rounded-xl transition-colors shadow-lg shadow-cyan-600/30 flex items-center gap-2"
            >
              <Play className="w-4 h-4 fill-current" /> End Tactical Turn
            </button>
          )}
        </div>
      </div>
    </div>
  );
};
