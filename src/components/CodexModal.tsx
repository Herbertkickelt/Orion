import React from 'react';
import { RACES, TECHNOLOGIES, SHIP_HULLS } from '../data/gameData';
import { soundManager } from '../utils/audio';
import { BookOpen, X, Cpu, Shield, Users } from 'lucide-react';

interface CodexModalProps {
  onClose: () => void;
}

export const CodexModal: React.FC<CodexModalProps> = ({ onClose }) => {
  return (
    <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-6">
      <div className="bg-[#0B0F19] border border-cyan-500/40 rounded-3xl max-w-4xl w-full p-8 space-y-6 shadow-2xl text-slate-100 max-h-[85vh] flex flex-col">
        <div className="flex items-center justify-between border-b border-slate-800 pb-4 shrink-0">
          <h2 className="text-xl font-bold flex items-center gap-2 text-cyan-400">
            <BookOpen className="w-6 h-6" />
            Galactic Codex & Handbook
          </h2>
          <button onClick={() => { soundManager.playClick(); onClose(); }} className="p-2 text-slate-400 hover:text-white rounded-lg">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="space-y-6 overflow-y-auto pr-2">
          {/* RACES */}
          <div>
            <h3 className="text-sm font-bold uppercase tracking-wider text-cyan-400 mb-3 flex items-center gap-2">
              <Users className="w-4 h-4" /> Sovereign Civilizations ({Object.keys(RACES).length})
            </h3>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              {Object.values(RACES).map(race => (
                <div key={race.id} className="bg-slate-950 p-4 rounded-xl border border-slate-800 space-y-1">
                  <div className="font-bold text-white text-sm">{race.name}</div>
                  <div className="text-xs text-slate-400">Leader: {race.leader}</div>
                  <div className="text-xs text-slate-300 mt-2">{race.description}</div>
                </div>
              ))}
            </div>
          </div>

          {/* SHIP HULLS */}
          <div>
            <h3 className="text-sm font-bold uppercase tracking-wider text-cyan-400 mb-3 flex items-center gap-2">
              <Shield className="w-4 h-4" /> Warship Hulls & Classes
            </h3>
            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              {Object.values(SHIP_HULLS).map(hull => (
                <div key={hull.id} className="bg-slate-950 p-4 rounded-xl border border-slate-800 space-y-1">
                  <div className="font-bold text-white text-sm">{hull.name}</div>
                  <div className="text-xs font-mono text-slate-400">Cost: {hull.cost} · Space: {hull.space} · HP: {hull.hp}</div>
                </div>
              ))}
            </div>
          </div>

          {/* TECHNOLOGIES */}
          <div>
            <h3 className="text-sm font-bold uppercase tracking-wider text-cyan-400 mb-3 flex items-center gap-2">
              <Cpu className="w-4 h-4" /> Scientific Research Tree Overview
            </h3>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              {TECHNOLOGIES.slice(0, 6).map(tech => (
                <div key={tech.id} className="bg-slate-950 p-3 rounded-xl border border-slate-800">
                  <div className="font-semibold text-xs text-slate-200">{tech.name} ({tech.category})</div>
                  <div className="text-[11px] text-slate-400 mt-1">{tech.description}</div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
