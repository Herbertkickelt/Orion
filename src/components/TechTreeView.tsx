import React from 'react';
import { GameState, TechCategory } from '../types/game';
import { TECHNOLOGIES } from '../data/gameData';
import { soundManager } from '../utils/audio';
import { computeResearchPerTurn } from '../utils/rules';
import { Cpu, CheckCircle, Lock, Play } from 'lucide-react';

interface TechTreeViewProps {
  gameState: GameState;
  setGameState: React.Dispatch<React.SetStateAction<GameState>>;
}

export const TechTreeView: React.FC<TechTreeViewProps> = ({ gameState, setGameState }) => {
  const playerEmpire = gameState.empires.find(e => e.id === gameState.playerEmpireId) || gameState.empires[0];

  const categories: { id: TechCategory; name: string; description: string }[] = [
    { id: 'computers', name: 'Computers & AI', description: 'Targeting computers, subspace scanners, quantum matrices' },
    { id: 'construction', name: 'Construction & Armor', description: 'Automated factories, titanium and neutronium plating' },
    { id: 'forceFields', name: 'Force Fields & Shields', description: 'Deflector energy barriers and planetary shield generators' },
    { id: 'planetology', name: 'Planetology & Life', description: 'Controlled atmosphere domes and soil enrichment' },
    { id: 'propulsion', name: 'Propulsion & Warp', description: 'Nuclear engines, subspace interdrivers, hyper-drives' },
    { id: 'weapons', name: 'Weapons & Artillery', description: 'Laser cannons, plasma torpedoes, death ray disruptors' },
    { id: 'megastructures', name: 'Megastructures', description: 'Galactic-scale engineering: Dyson spheres and ringworlds' }
  ];

  const handleSelectResearch = (techId: string) => {
    soundManager.playClick();
    setGameState(prev => {
      const newEmpires = prev.empires.map(e => {
        if (e.id === prev.playerEmpireId) {
          return { ...e, currentTechId: techId };
        }
        return e;
      });
      return { ...prev, empires: newEmpires };
    });
  };

  return (
    <div className="p-6 h-[calc(100vh-65px)] bg-slate-950 text-slate-100 overflow-y-auto">
      <div className="max-w-7xl mx-auto space-y-6">
        <div className="flex items-center justify-between bg-slate-900/80 p-6 rounded-2xl border border-slate-800 shadow-xl">
          <div>
            <h2 className="text-xl font-bold text-white flex items-center gap-2">
              <Cpu className="w-6 h-6 text-blue-500" />
              Galactic Technological Research
            </h2>
            <p className="text-xs text-slate-400 mt-1">Direct your empire scientists to research breakthrough technologies across 6 key scientific disciplines.</p>
          </div>
          <div className="text-right bg-slate-950 px-5 py-3 rounded-xl border border-slate-800">
            <div className="text-xs text-slate-400">Research Points / Turn</div>
            <div className="text-xl font-bold text-blue-400 tabular-nums">
              +{computeResearchPerTurn(playerEmpire, gameState.systems)} RP
            </div>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {categories.map(cat => {
            const techs = TECHNOLOGIES.filter(t => t.category === cat.id);
            return (
              <div key={cat.id} className="bg-slate-900/80 rounded-2xl border border-slate-800 p-5 flex flex-col justify-between shadow-xl">
                <div>
                  <h3 className="text-base font-bold text-white mb-1">{cat.name}</h3>
                  <p className="text-xs text-slate-400 mb-4">{cat.description}</p>

                  <div className="space-y-3">
                    {techs.map(tech => {
                      const isResearched = playerEmpire.researchedTechs.includes(tech.id);
                      const isCurrent = playerEmpire.currentTechId === tech.id;
                      const prereqsMet = tech.prereqs.every(p => playerEmpire.researchedTechs.includes(p));
                      const progress = playerEmpire.techProgress[tech.id] || 0;

                      return (
                        <div key={tech.id} className={`p-4 rounded-xl border transition-all ${
                          isResearched ? 'bg-emerald-500/10 border-emerald-500/30' :
                          isCurrent ? 'bg-blue-600/20 border-blue-500 shadow-md' :
                          prereqsMet ? 'bg-slate-950/60 border-slate-800 hover:border-slate-700' : 'bg-slate-950/30 border-slate-900 opacity-60'
                        }`}>
                          <div className="flex items-center justify-between mb-2">
                            <span className="font-semibold text-sm text-slate-200">{tech.name}</span>
                            <span className="text-xs font-medium text-slate-400 tabular-nums">{tech.cost} RP</span>
                          </div>
                          <p className="text-xs text-slate-400 mb-3">{tech.description}</p>

                          {isResearched ? (
                            <div className="flex items-center gap-1.5 text-xs text-emerald-400 font-medium">
                              <CheckCircle className="w-4 h-4" /> Researched
                            </div>
                          ) : isCurrent ? (
                            <div className="space-y-2">
                              <div className="flex items-center justify-between text-xs text-blue-400 font-medium">
                                <span>Researching...</span>
                                <span className="tabular-nums">{progress} / {tech.cost} RP</span>
                              </div>
                              <div className="w-full bg-slate-800 h-2 rounded-full overflow-hidden">
                                <div className="bg-blue-500 h-full" style={{ width: `${Math.min(100, (progress / tech.cost) * 100)}%` }} />
                              </div>
                            </div>
                          ) : prereqsMet ? (
                            <button
                              onClick={() => handleSelectResearch(tech.id)}
                              className="w-full py-1.5 text-xs font-semibold bg-blue-600 hover:bg-blue-500 text-white rounded-lg transition-colors flex items-center justify-center gap-1.5 shadow-md"
                            >
                              <Play className="w-3 h-3 fill-current" /> Research Tech
                            </button>
                          ) : (
                            <div className="flex items-center gap-1.5 text-xs text-slate-500">
                              <Lock className="w-3.5 h-3.5" /> Requires Prerequisite Tech
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
};
