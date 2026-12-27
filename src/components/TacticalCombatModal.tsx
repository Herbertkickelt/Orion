import React, { useState } from 'react';
import { CombatState, TacticalUnit } from '../types/game';
import { soundManager } from '../utils/audio';
import { Crosshair, Shield, Zap, Play, Award } from 'lucide-react';

interface TacticalCombatModalProps {
  combat: CombatState;
  onResolveCombat: (winner: string) => void;
}

export const TacticalCombatModal: React.FC<TacticalCombatModalProps> = ({ combat, onResolveCombat }) => {
  // Units come from the actual fleets engaged in this battle (built in App).
  const [units, setUnits] = useState<TacticalUnit[]>(combat.units);
  const [selectedUnitId, setSelectedUnitId] = useState<string | null>(combat.units.find(u => u.empireId === combat.attackerEmpireId)?.id ?? null);
  const [combatLog, setCombatLog] = useState<string[]>([
    'Tactical combat engagement initiated on tactical grid.',
    'Select a fleet unit and target enemy vessels to fire beam weapons.'
  ]);
  const [winner, setWinner] = useState<string | null>(null);
  const [turn, setTurn] = useState<number>(combat.turn);

  const damageRoll = (attacker: TacticalUnit, defender: TacticalUnit) =>
    Math.max(10, attacker.attack - Math.floor(defender.defense / 2));

  const handleUnitAction = (targetUnitId: string) => {
    if (!selectedUnitId) return;
    const attacker = units.find(u => u.id === selectedUnitId);
    const defender = units.find(u => u.id === targetUnitId);

    if (!attacker || !defender || attacker.empireId === defender.empireId || attacker.hasActed) return;

    soundManager.playLaser();
    soundManager.playExplosion();

    const damage = damageRoll(attacker, defender);
    const newHp = Math.max(0, defender.hp - damage);

    const updatedUnits = units.map(u => {
      if (u.id === targetUnitId) return { ...u, hp: newHp };
      if (u.id === selectedUnitId) return { ...u, hasActed: true };
      return u;
    }).filter(u => u.hp > 0);

    setUnits(updatedUnits);
    setCombatLog(prev => [
      ...prev,
      `Turn ${turn}: ${attacker.name} fires energy cannons at ${defender.name} for ${damage} damage! (${newHp}/${defender.maxHp} HP remaining)`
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

  // Ending the turn resets the attacker and lets the defenders return fire.
  const handleEndTurn = () => {
    soundManager.playClick();
    let nextUnits = units.map(u => ({ ...u, hasActed: false }));
    const log: string[] = [];

    const defenders = nextUnits.filter(u => u.empireId === combat.defenderEmpireId);
    const attackers = nextUnits.filter(u => u.empireId === combat.attackerEmpireId);
    if (defenders.length > 0 && attackers.length > 0) {
      soundManager.playLaser();
      defenders.forEach(defender => {
        const target = attackers[Math.floor(Math.random() * attackers.length)];
        const damage = damageRoll(defender, target);
        target.hp = Math.max(0, target.hp - damage);
        log.push(`Turn ${turn}: ${defender.name} returns fire at ${target.name} for ${damage} damage! (${target.hp}/${target.maxHp} HP remaining)`);
      });
      nextUnits = nextUnits.filter(u => u.hp > 0);

      const remainingAttackers = nextUnits.filter(u => u.empireId === combat.attackerEmpireId);
      const remainingDefenders = nextUnits.filter(u => u.empireId === combat.defenderEmpireId);
      if (remainingDefenders.length === 0) {
        setWinner(combat.attackerEmpireId);
        soundManager.playVictory();
      } else if (remainingAttackers.length === 0) {
        setWinner(combat.defenderEmpireId);
      }
    }

    setUnits(nextUnits);
    setCombatLog(prev => [...prev, 'Turn advanced.', ...log]);
    setTurn(prev => prev + 1);
    if (!winner) {
      setSelectedUnitId(nextUnits.find(u => u.empireId === combat.attackerEmpireId)?.id ?? null);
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
            Turn {turn}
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
                  } ${u.hasActed ? 'opacity-50' : ''}`}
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
              onClick={handleEndTurn}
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
