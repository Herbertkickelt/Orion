import React, { useState } from 'react';
import { CombatState, TacticalUnit } from '../types/game';
import { soundManager } from '../utils/audio';
import { Crosshair, Shield, Zap, Play, Award } from 'lucide-react';

interface TacticalCombatModalProps {
  combat: CombatState;
  playerEmpireId: string;
  onResolveCombat: (winner: string) => void;
}

export const TacticalCombatModal: React.FC<TacticalCombatModalProps> = ({ combat, playerEmpireId, onResolveCombat }) => {
  // Units come from the actual fleets engaged in this battle (built in App).
  const enemyEmpireId = playerEmpireId === combat.attackerEmpireId
    ? combat.defenderEmpireId
    : combat.attackerEmpireId;
  const [units, setUnits] = useState<TacticalUnit[]>(combat.units);
  const [selectedUnitId, setSelectedUnitId] = useState<string | null>(combat.units.find(u => u.empireId === playerEmpireId)?.id ?? null);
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

    if (!attacker || !defender || attacker.empireId === defender.empireId) return;
    if (attacker.hasActed) {
      setCombatLog(prev => [...prev, `${attacker.name}: This ship has already fired this turn.`]);
      return;
    }

    const distance = Math.max(Math.abs(attacker.x - defender.x), Math.abs(attacker.y - defender.y));
    if (distance > attacker.range) {
      setCombatLog(prev => [...prev, `${attacker.name}: ${defender.name} is out of range (${distance}/${attacker.range}). Move closer.`]);
      return;
    }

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
    const remainingPlayers = updatedUnits.filter(u => u.empireId === playerEmpireId);
    const remainingEnemies = updatedUnits.filter(u => u.empireId === enemyEmpireId);

    if (remainingEnemies.length === 0) {
      setWinner(playerEmpireId);
      soundManager.playVictory();
    } else if (remainingPlayers.length === 0) {
      setWinner(enemyEmpireId);
    } else {
      setSelectedUnitId(updatedUnits.find(u => u.empireId === playerEmpireId && !u.hasActed)?.id ?? null);
    }
  };

  const handleMoveUnit = (targetX: number, targetY: number) => {
    if (!selectedUnitId) return;
    const unit = units.find(u => u.id === selectedUnitId);
    if (!unit) return;
    if (unit.hasMoved) {
      setCombatLog(prev => [...prev, `${unit.name}: Movement already used this turn.`]);
      return;
    }
    if (unit.speed <= 0) {
      setCombatLog(prev => [...prev, `${unit.name}: This unit cannot move.`]);
      return;
    }
    const distance = Math.max(Math.abs(targetX - unit.x), Math.abs(targetY - unit.y));
    if (distance === 0 || distance > unit.speed) {
      setCombatLog(prev => [...prev, `${unit.name}: Destination out of movement range (${distance}/${unit.speed}).`]);
      return;
    }
    if (units.some(u => u.x === targetX && u.y === targetY)) {
      setCombatLog(prev => [...prev, `${unit.name}: Destination is occupied.`]);
      return;
    }

    soundManager.playClick();
    setUnits(prev => prev.map(u =>
      u.id === unit.id ? { ...u, x: targetX, y: targetY, hasMoved: true } : u
    ));
    setCombatLog(prev => [...prev, `${unit.name} moved to (${targetX + 1}, ${targetY + 1}).`]);
  };

  // Ending the turn resets the player's units and lets the enemy respond.
  const handleEndTurn = () => {
    soundManager.playClick();
    let nextUnits = units.map(u => ({ ...u, hasActed: false, hasMoved: false }));
    const log: string[] = [];

    const enemyUnitIds = nextUnits.filter(u => u.empireId === enemyEmpireId).map(u => u.id);
    if (enemyUnitIds.length > 0 && nextUnits.some(u => u.empireId === playerEmpireId)) {
      soundManager.playLaser();
      enemyUnitIds.forEach(enemyUnitId => {
        let enemy = nextUnits.find(u => u.id === enemyUnitId);
        const targets = nextUnits.filter(u => u.empireId === playerEmpireId);
        if (!enemy || targets.length === 0) return;

        const startingEnemy = enemy;
        const distanceToEnemy = (unit: TacticalUnit) =>
          Math.max(Math.abs(unit.x - startingEnemy.x), Math.abs(unit.y - startingEnemy.y));
        let target = targets.reduce((nearest, candidate) =>
          distanceToEnemy(candidate) < distanceToEnemy(nearest) ? candidate : nearest
        );
        let distance = Math.max(Math.abs(target.x - enemy.x), Math.abs(target.y - enemy.y));

        if (distance > enemy.range && enemy.speed > 0) {
          let bestCell: { x: number; y: number; distance: number } | null = null;
          for (let x = 0; x < 10; x++) {
            for (let y = 0; y < 7; y++) {
              const travel = Math.max(Math.abs(x - enemy.x), Math.abs(y - enemy.y));
              const remaining = Math.max(Math.abs(x - target.x), Math.abs(y - target.y));
              if (travel === 0 || travel > enemy.speed || remaining >= distance) continue;
              if (nextUnits.some(u => u.id !== enemyUnitId && u.x === x && u.y === y)) continue;
              if (!bestCell || remaining < bestCell.distance) bestCell = { x, y, distance: remaining };
            }
          }
          if (bestCell) {
            const movedEnemy = { ...enemy, x: bestCell.x, y: bestCell.y };
            enemy = movedEnemy;
            nextUnits = nextUnits.map(u => u.id === enemyUnitId ? movedEnemy : u);
            distance = Math.max(Math.abs(target.x - enemy.x), Math.abs(target.y - enemy.y));
            log.push(`${enemy.name} maneuvers toward the fleet.`);
          }
        }

        if (distance > enemy.range) {
          log.push(`${enemy.name} cannot reach a player ship this turn.`);
          return;
        }

        target = nextUnits.find(u => u.id === target.id) ?? target;
        const damage = damageRoll(enemy, target);
        const newHp = Math.max(0, target.hp - damage);
        nextUnits = nextUnits
          .map(u => u.id === target.id ? { ...u, hp: newHp } : u)
          .filter(u => u.hp > 0);
        log.push(`Turn ${turn}: ${enemy.name} fires at ${target.name} for ${damage} damage! (${newHp}/${target.maxHp} HP remaining)`);
      });

      const remainingPlayers = nextUnits.filter(u => u.empireId === playerEmpireId);
      const remainingEnemies = nextUnits.filter(u => u.empireId === enemyEmpireId);
      if (remainingEnemies.length === 0) {
        setWinner(playerEmpireId);
        soundManager.playVictory();
      } else if (remainingPlayers.length === 0) {
        setWinner(enemyEmpireId);
      }
    }

    setUnits(nextUnits);
    setCombatLog(prev => [...prev, 'Turn advanced.', ...log]);
    setTurn(prev => prev + 1);
    if (!winner) {
      setSelectedUnitId(nextUnits.find(u => u.empireId === playerEmpireId)?.id ?? null);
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
        <div className="bg-slate-950 rounded-2xl border border-slate-800 p-3 h-72 relative overflow-hidden">
          <div className="absolute inset-0 bg-[radial-gradient(#1e293b_1px,transparent_1px)] bg-[size:24px_24px] opacity-40" />

          <div className="relative grid h-full w-full grid-cols-10 grid-rows-7 gap-1">
            {Array.from({ length: 70 }, (_, index) => {
              const x = index % 10;
              const y = Math.floor(index / 10);
              const unit = units.find(u => u.x === x && u.y === y);
              const selected = unit?.id === selectedUnitId;
              const selectedUnit = units.find(u => u.id === selectedUnitId);
              const distance = selectedUnit
                ? Math.max(Math.abs(x - selectedUnit.x), Math.abs(y - selectedUnit.y))
                : 0;
              const canMoveHere = !unit && selectedUnit?.empireId === playerEmpireId &&
                !selectedUnit.hasMoved && selectedUnit.speed > 0 &&
                distance > 0 && distance <= selectedUnit.speed;
              const isPlayerUnit = unit?.empireId === playerEmpireId;

              return (
                <button
                  key={`${x}-${y}`}
                  title={unit ? `${unit.name} · HP ${unit.hp}/${unit.maxHp}` : `Cell ${x + 1}, ${y + 1}`}
                  aria-label={unit ? `${unit.name} at ${x + 1}, ${y + 1}` : `Move to ${x + 1}, ${y + 1}`}
                  onClick={() => {
                    if (winner) return;
                    if (!unit) {
                      handleMoveUnit(x, y);
                    } else if (isPlayerUnit) {
                      soundManager.playClick();
                      setSelectedUnitId(unit.id);
                    } else {
                      handleUnitAction(unit.id);
                    }
                  }}
                  className={`min-w-0 rounded-md border transition-colors flex flex-col items-center justify-center overflow-hidden ${
                    selected ? 'ring-2 ring-cyan-300 border-cyan-300 bg-cyan-500/30' :
                    unit ? isPlayerUnit ? 'border-cyan-500/60 bg-cyan-950/80' : 'border-red-500/60 bg-red-950/80' :
                    canMoveHere ? 'border-cyan-400/50 bg-cyan-500/15 hover:bg-cyan-500/40' :
                    'border-slate-800/80 bg-slate-900/50 hover:bg-slate-800/80'
                  } ${unit && unit.hasActed ? 'opacity-50' : ''}`}
                >
                  {unit && (
                    <>
                      {isPlayerUnit
                        ? <Zap className="w-3 h-3 text-cyan-300 shrink-0" />
                        : <Shield className="w-3 h-3 text-red-300 shrink-0" />}
                      <span className="w-full truncate px-0.5 text-[8px] leading-tight text-slate-100">
                        {unit.name.split(' (')[0]}
                      </span>
                    </>
                  )}
                </button>
              );
            })}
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
            {selectedUnitId
              ? (() => {
                  const unit = units.find(u => u.id === selectedUnitId);
                  if (!unit) return 'Select an attacking ship.';
                  return `${unit.name}: ${unit.hasMoved ? 'MOVED' : `MOVE ${unit.speed}`} · ${unit.hasActed ? 'FIRED' : 'READY'} — click a highlighted cell to move or an enemy in range to fire.`;
                })()
              : 'Select an attacking ship.'}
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
