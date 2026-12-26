import React from 'react';
import { Rocket, Volume2, VolumeX, Play, Shield, Cpu, Globe, Users, Award } from 'lucide-react';
import { soundManager } from '../utils/audio';
import { GameState } from '../types/game';

interface NavbarProps {
  gameState: GameState;
  activeTab: 'starmap' | 'colonies' | 'tech' | 'shipyard' | 'fleets' | 'diplomacy';
  setActiveTab: (tab: 'starmap' | 'colonies' | 'tech' | 'shipyard' | 'fleets' | 'diplomacy') => void;
  onNextTurn: () => void;
  soundEnabled: boolean;
  setSoundEnabled: (enabled: boolean) => void;
}

export const Navbar: React.FC<NavbarProps> = ({
  gameState,
  activeTab,
  setActiveTab,
  onNextTurn,
  soundEnabled,
  setSoundEnabled
}) => {
  const playerEmpire = gameState.empires.find(e => e.id === gameState.playerEmpireId) || gameState.empires[0];

  return (
    <header className="flex items-center justify-between gap-8 px-6 py-3 bg-slate-900 border-b border-slate-800 text-slate-100 select-none">
      {/* Zone 1: Brand Wordmark */}
      <div className="flex items-center gap-3 shrink-0">
        <div className="w-9 h-9 rounded-lg bg-blue-600 flex items-center justify-center text-white shadow-md shadow-blue-500/20">
          <Rocket className="w-5 h-5" />
        </div>
        <div>
          <h1 className="text-base font-bold tracking-tight text-white whitespace-nowrap">Stellar Orion</h1>
          <div className="flex items-center gap-2 text-xs text-slate-400">
            <span>Turn {gameState.turn}</span>
            <span>·</span>
            <span className="text-amber-400 font-medium tabular-nums">{playerEmpire.bc} BC</span>
          </div>
        </div>
      </div>

      {/* Zone 2: Navigation Links */}
      <nav className="hidden xl:flex items-center gap-1 bg-slate-800/60 p-1 rounded-xl border border-slate-700/50">
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('starmap'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'starmap' ? 'bg-blue-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-700/50'
          }`}
        >
          <Globe className="w-3.5 h-3.5" />
          Starmap
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('colonies'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'colonies' ? 'bg-blue-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-700/50'
          }`}
        >
          <Users className="w-3.5 h-3.5" />
          Colonies
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('tech'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'tech' ? 'bg-blue-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-700/50'
          }`}
        >
          <Cpu className="w-3.5 h-3.5" />
          Research
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('shipyard'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'shipyard' ? 'bg-blue-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-700/50'
          }`}
        >
          <Shield className="w-3.5 h-3.5" />
          Shipyard
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('fleets'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'fleets' ? 'bg-blue-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-700/50'
          }`}
        >
          <Rocket className="w-3.5 h-3.5" />
          Fleets
        </button>
        <button
          onClick={() => { soundManager.playClick(); setActiveTab('diplomacy'); }}
          className={`px-3.5 py-1.5 text-xs font-medium rounded-lg transition-all flex items-center gap-2 ${
            activeTab === 'diplomacy' ? 'bg-blue-600 text-white shadow-sm' : 'text-slate-300 hover:text-white hover:bg-slate-700/50'
          }`}
        >
          <Award className="w-3.5 h-3.5" />
          Diplomacy
        </button>
      </nav>

      {/* Zone 3: Primary Actions (Sound toggle & Next Turn) */}
      <div className="flex items-center gap-3 shrink-0">
        <button
          onClick={() => {
            const res = soundManager.toggleSound();
            setSoundEnabled(res);
          }}
          className="p-2 text-slate-400 hover:text-white bg-slate-800 hover:bg-slate-700 rounded-lg transition-colors border border-slate-700"
          title={soundEnabled ? 'Mute Audio' : 'Enable Audio'}
        >
          {soundEnabled ? <Volume2 className="w-4 h-4" /> : <VolumeX className="w-4 h-4" />}
        </button>

        <button
          onClick={onNextTurn}
          className="px-5 py-2 text-xs font-bold text-white bg-gradient-to-r from-blue-600 to-indigo-600 hover:from-blue-500 hover:to-indigo-500 rounded-lg shadow-lg shadow-blue-600/30 transition-all flex items-center gap-2 border border-blue-500/40 whitespace-nowrap shrink-0"
        >
          <Play className="w-3.5 h-3.5 fill-current" />
          Next Turn
        </button>
      </div>
    </header>
  );
};
