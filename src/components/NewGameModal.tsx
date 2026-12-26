import React, { useState } from 'react';
import { RaceId } from '../types/game';
import { RACES } from '../data/gameData';
import { soundManager } from '../utils/audio';
import { Rocket, Play } from 'lucide-react';

interface NewGameModalProps {
  onStartGame: (raceId: RaceId, galaxySize: 'small' | 'medium' | 'massive', difficulty: 'easy' | 'normal' | 'hard') => void;
}

export const NewGameModal: React.FC<NewGameModalProps> = ({ onStartGame }) => {
  const [selectedRace, setSelectedRace] = useState<RaceId>('terran');
  const [galaxySize, setGalaxySize] = useState<'small' | 'medium' | 'massive'>('medium');
  const [difficulty, setDifficulty] = useState<'easy' | 'normal' | 'hard'>('normal');

  const handleLaunch = () => {
    soundManager.playClick();
    soundManager.playVictory();
    onStartGame(selectedRace, galaxySize, difficulty);
  };

  return (
    <div className="fixed inset-0 z-50 bg-slate-950 flex items-center justify-center p-6 overflow-y-auto">
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_center,_var(--tw-gradient-stops))] from-blue-950/30 via-slate-950 to-black" />
      <div className="relative z-15 bg-slate-900/90 border border-slate-800 rounded-3xl max-w-4xl w-full p-8 space-y-8 shadow-2xl backdrop-blur-xl text-slate-100">
        <div className="text-center space-y-2">
          <div className="w-14 h-14 rounded-2xl bg-blue-600 flex items-center justify-center text-white mx-auto shadow-xl shadow-blue-500/30">
            <Rocket className="w-7 h-7" />
          </div>
          <h1 className="text-3xl font-extrabold tracking-tight text-white">Stellar Orion 4X Strategy</h1>
          <p className="text-sm text-slate-400 max-w-lg mx-auto">Lead your interstellar empire to galactic supremacy through colonization, technological research, and fleet domination.</p>
        </div>

        {/* Race Selection */}
        <div className="space-y-3">
          <h2 className="text-xs font-semibold text-slate-400 uppercase tracking-widest">Select Imperial Civilization</h2>
          <div className="grid grid-cols-1 md:grid-cols-3 lg:grid-cols-5 gap-4">
            {Object.values(RACES).map(race => {
              const isSelected = selectedRace === race.id;
              return (
                <button
                  key={race.id}
                  onClick={() => { soundManager.playClick(); setSelectedRace(race.id); }}
                  className={`p-4 rounded-2xl border text-left transition-all flex flex-col justify-between ${
                    isSelected ? 'bg-blue-600/20 border-blue-500 shadow-xl ring-2 ring-blue-500/50' : 'bg-slate-950/60 border-slate-800 hover:border-slate-700'
                  }`}
                >
                  <div className="space-y-2">
                    <div className="w-4 h-4 rounded-full" style={{ backgroundColor: race.color }} />
                    <div className="font-bold text-sm text-white">{race.name}</div>
                    <div className="text-[11px] text-slate-400 line-clamp-3">{race.description}</div>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {/* Game Settings */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
          <div className="space-y-2">
            <label className="block text-xs font-semibold text-slate-400 uppercase tracking-widest">Galaxy Scale</label>
            <div className="grid grid-cols-3 gap-3">
              {(['small', 'medium', 'massive'] as const).map(size => (
                <button
                  key={size}
                  onClick={() => { soundManager.playClick(); setGalaxySize(size); }}
                  className={`py-2.5 text-xs font-semibold rounded-xl border capitalize transition-all ${
                    galaxySize === size ? 'bg-blue-600 text-white border-blue-500 shadow-md' : 'bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700'
                  }`}
                >
                  {size}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-2">
            <label className="block text-xs font-semibold text-slate-400 uppercase tracking-widest">Difficulty Level</label>
            <div className="grid grid-cols-3 gap-3">
              {(['easy', 'normal', 'hard'] as const).map(diff => (
                <button
                  key={diff}
                  onClick={() => { soundManager.playClick(); setDifficulty(diff); }}
                  className={`py-2.5 text-xs font-semibold rounded-xl border capitalize transition-all ${
                    difficulty === diff ? 'bg-blue-600 text-white border-blue-500 shadow-md' : 'bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700'
                  }`}
                >
                  {diff}
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* Launch Button */}
        <button
          onClick={handleLaunch}
          className="w-full py-4 text-sm font-bold text-white bg-gradient-to-r from-blue-600 to-indigo-600 hover:from-blue-500 hover:to-indigo-500 rounded-2xl shadow-xl shadow-blue-600/30 transition-all flex items-center justify-center gap-2 border border-blue-400/40"
        >
          <Play className="w-5 h-5 fill-current" /> Launch Imperial Campaign
        </button>
      </div>
    </div>
  );
};
