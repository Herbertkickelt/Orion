import React from 'react';
import { GameState } from '../types/game';
import { soundManager } from '../utils/audio';
import { Trophy, RotateCcw } from 'lucide-react';

interface GameOverModalProps {
  gameState: GameState;
  onRestart: () => void;
}

export const GameOverModal: React.FC<GameOverModalProps> = ({ gameState, onRestart }) => {
  const isVictory = gameState.status === 'VICTORY';

  return (
    <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-6">
      <div className="bg-slate-900 border border-slate-800 rounded-3xl max-w-lg w-full p-8 text-center space-y-6 shadow-2xl text-slate-100">
        <div className={`w-16 h-16 rounded-3xl flex items-center justify-center mx-auto shadow-xl ${
          isVictory ? 'bg-amber-500/20 border border-amber-500/40 text-amber-400' : 'bg-red-500/20 border border-red-500/40 text-red-400'
        }`}>
          <Trophy className="w-8 h-8" />
        </div>

        <div className="space-y-2">
          <h1 className="text-2xl font-extrabold text-white">
            {isVictory ? 'Galactic Supremacy Achieved!' : 'Empire Fallen'}
          </h1>
          <p className="text-sm text-slate-400">
            {isVictory 
              ? 'Your civilization successfully united or conquered the galaxy, securing ultimate dominance across the stars.' 
              : 'Your colonies and fleets have been defeated. The galaxy falls into darkness.'}
          </p>
        </div>

        <div className="bg-slate-950 p-4 rounded-xl border border-slate-800 text-xs space-y-2">
          <div className="flex justify-between">
            <span className="text-slate-400">Total Turns Survived:</span>
            <span className="font-bold text-white tabular-nums">{gameState.turn}</span>
          </div>
          <div className="flex justify-between">
            <span className="text-slate-400">Victory Type:</span>
            <span className="font-bold text-amber-400 uppercase">{gameState.victoryType || 'Conquest'}</span>
          </div>
        </div>

        <button
          onClick={() => { soundManager.playClick(); onRestart(); }}
          className="w-full py-3.5 text-xs font-bold text-white bg-blue-600 hover:bg-blue-500 rounded-xl transition-colors shadow-lg shadow-blue-600/30 flex items-center justify-center gap-2"
        >
          <RotateCcw className="w-4 h-4" /> Start New Campaign
        </button>
      </div>
    </div>
  );
};
