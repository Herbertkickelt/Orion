import React from 'react';
import { soundManager } from '../utils/audio';
import { FileText, X } from 'lucide-react';

interface LogArchiveModalProps {
  logs: string[];
  onClose: () => void;
}

export const LogArchiveModal: React.FC<LogArchiveModalProps> = ({ logs, onClose }) => {
  return (
    <div className="fixed inset-0 z-50 bg-black/85 backdrop-blur-md flex items-center justify-center p-6">
      <div className="bg-[#0B0F19] border border-cyan-500/40 rounded-3xl max-w-2xl w-full p-8 space-y-6 shadow-2xl text-slate-100 max-h-[85vh] flex flex-col">
        <div className="flex items-center justify-between border-b border-slate-800 pb-4 shrink-0">
          <h2 className="text-xl font-bold flex items-center gap-2 text-cyan-400">
            <FileText className="w-6 h-6" />
            Imperial Event Log Archive
          </h2>
          <button onClick={() => { soundManager.playClick(); onClose(); }} className="p-2 text-slate-400 hover:text-white rounded-lg">
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="bg-slate-950 p-4 rounded-xl border border-slate-800 flex-1 overflow-y-auto space-y-2 font-mono text-xs text-slate-300">
          {logs.length > 0 ? (
            logs.map((log, idx) => (
              <div key={idx} className="flex items-start gap-2 border-b border-slate-900 pb-2">
                <span className="text-cyan-400">&gt;</span>
                <span>{log}</span>
              </div>
            ))
          ) : (
            <p className="text-slate-500 text-center py-8">No events recorded yet.</p>
          )}
        </div>
      </div>
    </div>
  );
};
