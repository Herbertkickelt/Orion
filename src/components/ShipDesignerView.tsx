import React, { useState } from 'react';
import { GameState, HullSize, ShipDesign } from '../types/game';
import { SHIP_HULLS, SHIP_COMPONENTS, TECHNOLOGIES } from '../data/gameData';
import { soundManager } from '../utils/audio';
import { componentRequiresTech, isTechAvailable } from '../utils/rules';
import { Shield, Plus, Trash2, Rocket } from 'lucide-react';

interface ShipDesignerViewProps {
  gameState: GameState;
  setGameState: React.Dispatch<React.SetStateAction<GameState>>;
}

export const ShipDesignerView: React.FC<ShipDesignerViewProps> = ({ gameState, setGameState }) => {
  const playerEmpire = gameState.empires.find(e => e.id === gameState.playerEmpireId) || gameState.empires[0];

  const [designName, setDesignName] = useState<string>('Vanguard Mk II');
  const [selectedHull, setSelectedHull] = useState<HullSize>('battleship');
  // Only components the empire has actually researched start equipped.
  const [components, setComponents] = useState<string[]>(
    ['engine_nuclear', 'armor_titanium', 'shield_deflector', 'weapon_laser', 'comp_basic']
      .filter(id => isTechAvailable(playerEmpire, componentRequiresTech(id)))
  );

  const hullDef = SHIP_HULLS[selectedHull];

  const totalSpaceUsed = components.reduce((acc, compId) => {
    const c = SHIP_COMPONENTS.find(item => item.id === compId);
    return acc + (c ? c.space : 0);
  }, 0);

  const totalCost = hullDef.cost + components.reduce((acc, compId) => {
    const c = SHIP_COMPONENTS.find(item => item.id === compId);
    return acc + (c ? c.cost : 0);
  }, 0);

  const totalAttack = components.reduce((acc, compId) => {
    const c = SHIP_COMPONENTS.find(item => item.id === compId);
    return acc + (c?.type === 'weapon' ? c.power : 0);
  }, 20);

  const totalDefense = components.reduce((acc, compId) => {
    const c = SHIP_COMPONENTS.find(item => item.id === compId);
    return acc + (c?.type === 'shield' || c?.type === 'armor' ? c.power : 0);
  }, 20);

  const handleAddComponent = (compId: string) => {
    const c = SHIP_COMPONENTS.find(item => item.id === compId);
    if (!c) return;
    if (totalSpaceUsed + c.space > hullDef.space) {
      alert('Exceeds hull maximum space capacity!');
      return;
    }
    soundManager.playClick();
    setComponents([...components, compId]);
  };

  const handleRemoveComponent = (index: number) => {
    soundManager.playClick();
    const newComps = [...components];
    newComps.splice(index, 1);
    setComponents(newComps);
  };

  const handleSaveDesign = () => {
    soundManager.playClick();
    const newDesign: ShipDesign = {
      id: 'design_' + Math.random().toString(36).substring(2, 9),
      empireId: playerEmpire.id,
      name: designName,
      hull: selectedHull,
      components,
      attack: totalAttack,
      defense: totalDefense,
      hp: hullDef.hp,
      speed: 3,
      cost: totalCost
    };

    setGameState(prev => {
      const newEmpires = prev.empires.map(e => {
        if (e.id === prev.playerEmpireId) {
          return { ...e, customDesigns: [...e.customDesigns, newDesign] };
        }
        return e;
      });
      return { ...prev, empires: newEmpires };
    });
    alert(`Successfully engineered ${designName}!`);
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 p-6 h-[calc(100vh-65px)] bg-[#030712] text-slate-100 overflow-y-auto">
      {/* Design Configuration */}
      <div className="bg-[#0B0F19] rounded-2xl border border-slate-800/80 p-6 flex flex-col justify-between shadow-2xl space-y-6">
        <div className="space-y-4">
          <div className="flex items-center gap-2 border-b border-slate-800 pb-4">
            <Shield className="w-5 h-5 text-cyan-400" />
            <h2 className="text-lg font-bold text-white">Modular Ship Design Studio</h2>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-400 uppercase tracking-wider mb-2">Design Hull Designation</label>
            <input
              type="text"
              value={designName}
              onChange={e => setDesignName(e.target.value)}
              className="w-full bg-slate-950 border border-slate-700 rounded-xl px-4 py-2.5 text-sm text-white focus:outline-none focus:border-cyan-500"
            />
          </div>

          {/* Ship Blueprint Preview Banner */}
          <div className="relative rounded-xl overflow-hidden border border-slate-800 h-32 flex items-end p-3">
            <img
              src="/src/assets/images/warship_dreadnought_1798364196759.jpg"
              alt="Warship Blueprint"
              className="absolute inset-0 w-full h-full object-cover opacity-75"
              referrerPolicy="no-referrer"
            />
            <div className="absolute inset-0 bg-gradient-to-t from-black/90 via-transparent to-transparent" />
            <div className="relative z-10">
              <span className="text-[10px] font-mono text-cyan-300 bg-cyan-500/20 px-2 py-0.5 rounded border border-cyan-500/30">
                Class {selectedHull.toUpperCase()} Blueprint
              </span>
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-slate-400 uppercase tracking-wider mb-2">Hull Class</label>
            <div className="grid grid-cols-2 gap-2">
              {Object.values(SHIP_HULLS).map(hull => (
                <button
                  key={hull.id}
                  onClick={() => { soundManager.playClick(); setSelectedHull(hull.id); }}
                  className={`p-3 rounded-xl border text-left transition-all ${
                    selectedHull === hull.id ? 'bg-cyan-600/20 border-cyan-500 text-white shadow-md' : 'bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700'
                  }`}
                >
                  <div className="font-semibold text-xs text-slate-200">{hull.name}</div>
                  <div className="text-[11px] font-mono text-slate-400 mt-0.5">{hull.space} Space · {hull.cost} BC</div>
                </button>
              ))}
            </div>
          </div>

          <div className="bg-slate-950/70 p-4 rounded-xl border border-slate-800 space-y-3">
            <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider">Warship Specifications</h3>
            <div className="grid grid-cols-2 gap-3 text-xs font-mono">
              <div>Total Cost: <span className="text-amber-400 font-bold tabular-nums">{totalCost} BC</span></div>
              <div>Space: <span className={`font-bold tabular-nums ${totalSpaceUsed > hullDef.space ? 'text-red-400' : 'text-cyan-400'}`}>{totalSpaceUsed} / {hullDef.space}</span></div>
              <div>Attack Power: <span className="text-emerald-400 font-bold tabular-nums">+{totalAttack}</span></div>
              <div>Defense Rating: <span className="text-indigo-400 font-bold tabular-nums">+{totalDefense}</span></div>
            </div>
          </div>
        </div>

        <button
          onClick={handleSaveDesign}
          disabled={totalSpaceUsed > hullDef.space}
          className="w-full py-3 text-xs font-bold text-white bg-cyan-600 hover:bg-cyan-500 disabled:bg-slate-800 disabled:text-slate-500 rounded-xl transition-colors shadow-lg shadow-cyan-600/30 flex items-center justify-center gap-2"
        >
          <Rocket className="w-4 h-4" /> Save Warship Blueprint
        </button>
      </div>

      {/* Component Slots */}
      <div className="lg:col-span-2 grid grid-cols-1 md:grid-cols-2 gap-6">
        <div className="bg-[#0B0F19] rounded-2xl border border-slate-800/80 p-6 flex flex-col shadow-2xl">
          <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-4">Equipped Modules ({components.length})</h3>
          <div className="space-y-3 overflow-y-auto">
            {components.map((compId, idx) => {
              const comp = SHIP_COMPONENTS.find(c => c.id === compId);
              if (!comp) return null;
              return (
                <div key={idx} className="bg-slate-950/60 p-3.5 rounded-xl border border-slate-800 flex items-center justify-between">
                  <div>
                    <div className="font-semibold text-sm text-slate-200">{comp.name}</div>
                    <div className="text-xs font-mono text-slate-400 capitalize">Type: {comp.type} · Space: {comp.space} · Cost: {comp.cost}</div>
                  </div>
                  <button
                    onClick={() => handleRemoveComponent(idx)}
                    className="p-2 text-red-400 hover:bg-red-500/10 rounded-lg transition-colors"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              );
            })}
          </div>
        </div>

        <div className="bg-[#0B0F19] rounded-2xl border border-slate-800/80 p-6 flex flex-col shadow-2xl">
          <h3 className="text-xs font-semibold text-slate-400 uppercase tracking-wider mb-4">Available Ship Components</h3>
          <div className="space-y-3 overflow-y-auto">
            {SHIP_COMPONENTS.map(comp => {
              const techId = componentRequiresTech(comp.id);
              const techOk = isTechAvailable(playerEmpire, techId);
              return (
                <div key={comp.id} className="bg-slate-950/60 p-3.5 rounded-xl border border-slate-800 flex items-center justify-between">
                  <div>
                    <div className="font-semibold text-sm text-slate-200">{comp.name}</div>
                    <div className="text-xs font-mono text-slate-400 capitalize">{comp.type} · Space: {comp.space} · Power: +{comp.power}</div>
                    {!techOk && (
                      <div className="text-[11px] text-amber-500/80 mt-0.5">Requires research: {TECHNOLOGIES.find(t => t.id === techId)?.name}</div>
                    )}
                  </div>
                  <button
                    onClick={() => handleAddComponent(comp.id)}
                    disabled={!techOk}
                    className="px-3 py-1.5 text-xs font-semibold bg-cyan-600 hover:bg-cyan-500 disabled:bg-slate-800 disabled:text-slate-500 text-white rounded-lg transition-colors flex items-center gap-1 shadow-md"
                  >
                    <Plus className="w-3 h-3" /> Equip
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
};
