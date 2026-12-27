import React from 'react';
import { Rocket, Volume2, VolumeX, Play, Shield, Cpu, Globe, Users, Award, BookOpen, FileText, Save } from 'lucide-react';
import { soundManager } from '../utils/audio';
import { GameState } from '../types/game';

interface NavbarProps {
  gameState: GameState;
  activeTab: 'starmap' | 'colonies' | 'tech' | 'shipyard' | 'fleets' | 'diplomacy';
  setActiveTab: (tab: 'starmap' | 'colonies' | 'tech' | 'shipyard' | 'fleets' | 'diplomacy') => void;
  onNextTurn: () => void;
  soundEnabled: boolean;
  setSoundEnabled: (enabled: boolean) => void;
  onOpenCodex: () => void;
  onOpenLog: () => void;
  onOpenSaveLoad: () => void;
  theme: string;
  setTheme: (t: string) => void;
}

export const Navbar: React.FC<NavbarProps> = ({
  gameState,
  activeTab,
  setActiveTab,
  onNextTurn,
  soundEnabled,
  setSoundEnabled,
  onOpenCodex,
  onOpenLog,
  onOpenSaveLoad,
  theme,
  setTheme
}) => {
  const playerEmpire = gameState.empires.find(e => e.id === gameState.playerEmpireId) || gameState.empires[0];

  return (
    <header className="flex items-center justify-between gap-6 px-6 py-3 bg-[#0B0F19] border-b border-slate-800 text-slate-100 select-none">
      {/* Zone 1: Brand */}
      <div className="flex items-center gap-3 shrink-0">
        <div className="w-9 h-9 rounded-xl bg-cyan-600 flex items-center justify-center text-white shadow-md shadow-cyan-500/20">
          <Rocket className="w-5 h-5" />
        </div>
        <div>
          <h1 className="text-base font-bold tracking-tight text-white whitespace-nowrap">Stellar Orion 4X</h1>
          <div className="flex items-center gap-2 text-xs font-mono text-slate-400">
            <span>Turn {gameState.turn}</span>
            <span>·</span>
            <span className="text-amber-400 font-medium tabular-nums">{playerEmpire.bc} BC</span>
          </div>
        </div>
      </div>

      {/* Zone 2: Navigation Links */}
      <nav className="hidden xl:flex items-center gap-1 bg-slate-900/60 p-1 rounded-xl border border-slate-800">
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('starmap'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'starmap' ? 'bg-cyan-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-800/50'
          }`}
        >
          <Globe className="w-3.5 h-3.5" /> Starmap
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('colonies'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'colonies' ? 'bg-cyan-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-800/50'
          }`}
        >
          <Users className="w-3.5 h-3.5" /> Colonies
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('tech'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'tech' ? 'bg-cyan-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-800/50'
          }`}
        >
          <Cpu className="w-3.5 h-3.5" /> Research
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('shipyard'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'shipyard' ? 'bg-cyan-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-800/50'
          }`}
        >
          <Shield className="w-3.5 h-3.5" /> Shipyard
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('fleets'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'fleets' ? 'bg-cyan-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-800/50'
          }`}
        >
          <Rocket className="w-3.5 h-3.5" /> Fleets
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('diplomacy'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'diplomacy' ? 'bg-cyan-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-800/50'
          }`}
        >
          <Award className="w-3.5 h-3.5" /> Diplomacy
        </button>
      </nav>

      {/* Zone 3: Actions */}
      <div className="flex items-center gap-2 shrink-0">
        <button
          onClick={() => { soundManager.playClick(); onOpenSaveLoad(); }}
          className="p-2 text-slate-400 hover:text-white bg-slate-900 hover:bg-slate-800 rounded-xl transition-colors border border-slate-800"
          title="Save & Load Menu"
        >
          <Save className="w-4 h-4 text-cyan-400" />
        </button>

        <button
          onClick={() => { soundManager.playClick(); onOpenCodex(); }}
          className="p-2 text-slate-400 hover:text-white bg-slate-900 hover:bg-slate-800 rounded-xl transition-colors border border-slate-800"
          title="Galactic Codex"
        >
          <BookOpen className="w-4 h-4 text-cyan-400" />
        </button>

        <button
          onClick={() => { soundManager.playClick(); onOpenLog(); }}
          className="p-2 text-slate-400 hover:text-white bg-slate-900 hover:bg-slate-800 rounded-xl transition-colors border border-slate-800"
          title="Event Log Archive"
        >
          <FileText className="w-4 h-4 text-cyan-400" />
        </button>

        <button
          onClick={() => {
            const res = soundManager.toggleSound();
            setSoundEnabled(res);
          }}
          className="p-2 text-slate-400 hover:text-white bg-slate-900 hover:bg-slate-800 rounded-xl transition-colors border border-slate-800"
          title={soundEnabled ? 'Mute Audio' : 'Enable Audio'}
        >
          {soundEnabled ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
        </button>

        <button
          onClick={onNextTurn}
          className="px-5 py-2 text-xs font-bold text-white bg-gradient-to-r from-cyan-600 to-indigo-600 hover:from-cyan-500 hover:to-indigo-500 rounded-xl shadow-lg shadow-cyan-600/30 transition-all flex items-center gap-2 border border-cyan-500/40 whitespace-nowrap shrink-0"
        >
          <Play className="w-3.5 h-3.5 fill-current" /> Next Turn
        </button>
      </div>
    </header>
  );
};
