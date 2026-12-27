import React, { useState } from 'react';
import { GameState } from '../types/game';
import { soundManager } from '../utils/audio';
import { Save, Download, Upload, X } from 'lucide-react';

interface SaveLoadModalProps {
  gameState: GameState;
  onLoadGame: (savedState: GameState) => void;
  onClose: () => void;
}

export const SaveLoadModal: React.FC<SaveLoadModalProps> = ({ gameState, onLoadGame, onClose }) => {
  const [slot, setSlot] = useState<number>(1);
  const [message, setMessage] = useState<string>('');

  const handleSave = (s: number) => {
    soundManager.playClick();
    try {
      const data = JSON.stringify(gameState);
      localStorage.setItem(`stellar_orion_save_${s}`, data);
      setMessage(`Game successfully saved to Slot ${s}!`);
    } catch {
      setMessage('Error saving game state.');
    }
  };

  const handleLoad = (s: number) => {
    soundManager.playClick();
    try {
      const data = localStorage.getItem(`stellar_orion_save_${s}`);
      if (data) {
        const parsed = JSON.parse(data) as GameState;
        onLoadGame(parsed);
        setMessage(`Game loaded from Slot ${s}!`);
      } else {
        setMessage(`No save found in Slot ${s}.`);
      }
    } catch {
      setMessage('Error loading game state.');
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-6">
      <div className="bg-[#0B0F19] border border-cyan-500/40 rounded-3xl max-w-lg w-full p-8 space-y-6 shadow-2xl text-slate-100 flex flex-col">
        <div className="flex items-center justify-between border-b border-slate-800 pb-4 shrink-0">
          <h2 className="text-xl font-bold flex items-center gap-2 text-cyan-400">
            <Save className="w-6 h-6" />
            Save & Load Campaign
          </h2>
          <button onClick={() => { soundManager.playClick(); onClose(); }} className="p-2 text-slate-400 hover:text-white rounded-lg">
            <X className="w-5 h-5" />
          </button>
        </div>

        {message && (
          <div className="p-3 bg-cyan-950/40 border border-cyan-500/30 text-cyan-300 text-xs rounded-xl font-mono text-center">
            {message}
          </div>
        )}

        <div className="space-y-4">
          {[1, 2, 3].map(s => (
            <div key={s} className="bg-slate-950 p-4 rounded-xl border border-slate-800 flex items-center justify-between">
              <div>
                <div className="font-bold text-sm text-white">Save Slot {s}</div>
                <div className="text-xs text-slate-400 font-mono">
                  {localStorage.getItem(`stellar_orion_save_${s}`) ? 'Saved campaign data available' : 'Empty slot'}
                </div>
              </div>
              <div className="flex items-center gap-2">
                <button
                  onClick={() => handleSave(s)}
                  className="px-3 py-1.5 text-xs font-semibold bg-cyan-600 hover:bg-cyan-500 text-white rounded-lg transition-colors flex items-center gap-1 shadow-md"
                >
                  <Save className="w-3.5 h-3.5" /> Save
                </button>
                <button
                  onClick={() => handleLoad(s)}
                  className="px-3 py-1.5 text-xs font-semibold bg-indigo-600 hover:bg-indigo-500 text-white rounded-lg transition-colors flex items-center gap-1 shadow-md"
                >
                  <Upload className="w-3.5 h-3.5" /> Load
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};
