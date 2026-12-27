import React, { useState } from 'react';
import { RaceId, GameSettings } from '../types/game';
import { RACES } from '../data/gameData';
import { soundManager } from '../utils/audio';
import { Rocket, Play, Settings } from 'lucide-react';

interface NewGameModalProps {
  onStartGame: (raceId: RaceId, settings: GameSettings) => void;
}

export const NewGameModal: React.FC<NewGameModalProps> = ({ onStartGame }) => {
  const [selectedRace, setSelectedRace] = useState<RaceId>('terran');
  const [galaxySize, setGalaxySize] = useState<'small' | 'medium' | 'massive'>('massive');
  const [difficulty, setDifficulty] = useState<'easy' | 'normal' | 'hard'>('normal');
  const [aiCount, setAiCount] = useState<number>(2);
  const [randomEventsEnabled, setRandomEventsEnabled] = useState<boolean>(true);
  const [selectedAiRaces, setSelectedAiRaces] = useState<RaceId[]>(['mechanoid', 'psilon']);

  const handleLaunch = () => {
    soundManager.playClick();
    soundManager.playVictory();
    onStartGame(selectedRace, {
      galaxySize,
      difficulty,
      aiCount,
      selectedAiRaces,
      randomEventsEnabled
    });
  };

  return (
    <div className="fixed inset-0 z-50 bg-[#030712] flex items-center justify-center p-6 overflow-y-auto">
      <div className="absolute inset-0 bg-[radial-gradient(ellipse_at_center,_var(--tw-gradient-stops))] from-blue-950/40 via-[#030712] to-black" />
      <div className="relative z-15 bg-[#0B0F19] border border-slate-800 rounded-3xl max-w-5xl w-full p-8 space-y-8 shadow-2xl backdrop-blur-xl text-slate-100">
        <div className="text-center space-y-2">
          <div className="w-14 h-14 rounded-2xl bg-cyan-600 flex items-center justify-center text-white mx-auto shadow-xl shadow-cyan-500/30">
            <Rocket className="w-7 h-7" />
          </div>
          <h1 className="text-3xl font-extrabold tracking-tight text-white">Stellar Orion 4X Strategy</h1>
          <p className="text-sm text-slate-400 max-w-lg mx-auto">Configure your custom campaign settings, civilizational traits, and opponent empires for galactic domination.</p>
        </div>

        {/* Race Selection */}
        <div className="space-y-3">
          <h2 className="text-xs font-semibold text-slate-400 uppercase tracking-widest">Select Playable Civilization</h2>
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {Object.values(RACES).map(race => {
              const isSelected = selectedRace === race.id;
              const portraitImg = race.id === 'terran' ? '/src/assets/images/race_terran_portrait_1798364196593.jpg' : race.id === 'mechanoid' ? '/src/assets/images/race_mechanoid_portrait_1798364196017.jpg' : null;
              return (
                <button
                  key={race.id}
                  onClick={() => { soundManager.playClick(); setSelectedRace(race.id); }}
                  className={`p-4 rounded-2xl border text-left transition-all flex flex-col justify-between ${
                    isSelected ? 'bg-cyan-600/20 border-cyan-500 shadow-xl ring-2 ring-cyan-500/50' : 'bg-slate-950/60 border-slate-800 hover:border-slate-700'
                  }`}
                >
                  <div className="space-y-2">
                    {portraitImg && (
                      <div className="w-full h-24 rounded-xl overflow-hidden mb-2 border border-slate-700">
                        <img src={portraitImg} alt={race.name} className="w-full h-full object-cover" referrerPolicy="no-referrer" />
                      </div>
                    )}
                    <div className="w-4 h-4 rounded-full" style={{ backgroundColor: race.color }} />
                    <div className="font-bold text-sm text-white">{race.name}</div>
                    <div className="text-[11px] text-slate-400 line-clamp-3">{race.description}</div>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {/* Advanced Game Settings */}
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-6">
          <div className="space-y-2">
            <label className="block text-xs font-semibold text-slate-400 uppercase tracking-widest">Galaxy Scale</label>
            <div className="grid grid-cols-3 gap-2">
              {(['small', 'medium', 'massive'] as const).map(size => (
                <button
                  key={size}
                  onClick={() => { soundManager.playClick(); setGalaxySize(size); }}
                  className={`py-2 text-xs font-semibold rounded-xl border capitalize transition-all ${
                    galaxySize === size ? 'bg-cyan-600 text-white border-cyan-500 shadow-md' : 'bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700'
                  }`}
                >
                  {size}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-2">
            <label className="block text-xs font-semibold text-slate-400 uppercase tracking-widest">Difficulty Level</label>
            <div className="grid grid-cols-3 gap-2">
              {(['easy', 'normal', 'hard'] as const).map(diff => (
                <button
                  key={diff}
                  onClick={() => { soundManager.playClick(); setDifficulty(diff); }}
                  className={`py-2 text-xs font-semibold rounded-xl border capitalize transition-all ${
                    difficulty === diff ? 'bg-cyan-600 text-white border-cyan-500 shadow-md' : 'bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700'
                  }`}
                >
                  {diff}
                </button>
              ))}
            </div>
          </div>

          <div className="space-y-2">
            <label className="block text-xs font-semibold text-slate-400 uppercase tracking-widest">Random Events</label>
            <button
              onClick={() => { soundManager.playClick(); setRandomEventsEnabled(!randomEventsEnabled); }}
              className={`w-full py-2.5 text-xs font-semibold rounded-xl border transition-all ${
                randomEventsEnabled ? 'bg-emerald-600/20 border-emerald-500 text-emerald-300 shadow-md' : 'bg-slate-950/60 border-slate-800 text-slate-400'
              }`}
            >
              {randomEventsEnabled ? 'Events Enabled (Active)' : 'Events Disabled'}
            </button>
          </div>

          <div className="space-y-2">
            <label className="block text-xs font-semibold text-slate-400 uppercase tracking-widest">AI Opponents</label>
            <div className="grid grid-cols-4 gap-2">
              {[1, 2, 3, 4].map(n => (
                <button
                  key={n}
                  onClick={() => { soundManager.playClick(); setAiCount(n); }}
                  className={`py-2 text-xs font-semibold rounded-xl border transition-all ${
                    aiCount === n ? 'bg-cyan-600 text-white border-cyan-500 shadow-md' : 'bg-slate-950/60 border-slate-800 text-slate-400 hover:border-slate-700'
                  }`}
                >
                  {n}
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* Launch Button */}
        <button
          onClick={handleLaunch}
          className="w-full py-4 text-sm font-bold text-white bg-gradient-to-r from-cyan-600 to-indigo-600 hover:from-cyan-500 hover:to-indigo-500 rounded-2xl shadow-xl shadow-cyan-600/30 transition-all flex items-center justify-center gap-2 border border-cyan-400/40"
        >
          <Play className="w-5 h-5 fill-current" /> Launch Custom Campaign
        </button>
      </div>
    </div>
  );
};
