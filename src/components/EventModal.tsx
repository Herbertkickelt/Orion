import React from 'react';
import { RandomEvent } from '../types/game';
import { soundManager } from '../utils/audio';
import { Zap, Award } from 'lucide-react';

interface EventModalProps {
  event: RandomEvent;
  onDismiss: () => void;
}

export const EventModal: React.FC<EventModalProps> = ({ event, onDismiss }) => {
  return (
    <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-6">
      <div className="bg-[#0B0F19] border border-cyan-500/40 rounded-3xl max-w-lg w-full p-8 text-center space-y-6 shadow-2xl text-slate-100">
        <div className="w-16 h-16 rounded-3xl bg-cyan-500/20 border border-cyan-500/40 text-cyan-400 flex items-center justify-center mx-auto shadow-xl">
          <Zap className="w-8 h-8 animate-bounce" />
        </div>

        <div className="space-y-2">
          <h2 className="text-xl font-extrabold text-white">{event.title}</h2>
          <p className="text-sm text-slate-300 leading-relaxed">{event.description}</p>
        </div>

        <button
          onClick={() => { soundManager.playClick(); onDismiss(); }}
          className="w-full py-3.5 text-xs font-bold text-white bg-cyan-600 hover:bg-cyan-500 rounded-xl transition-colors shadow-lg shadow-cyan-600/30 flex items-center justify-center gap-2"
        >
          <Award className="w-4 h-4" /> Acknowledge Event
        </button>
      </div>
    </div>
  );
};
