import React from 'react';
import { Handle, Position, NodeProps } from '@xyflow/react';
import { CheckCircle2, Award, LogOut } from 'lucide-react';
import { ProcessNodeData } from '../../types/simulation';
import { useSimulation } from '../../context/SimulationContext';
import { NodeDeleteButton } from './NodeDeleteButton';

export const SinkNodeView: React.FC<NodeProps> = ({ id, data, selected }) => {
  const nodeData = data as unknown as ProcessNodeData;
  const { academicTheme } = useSimulation();
  const isLight = academicTheme === 'academic-light';

  const liveCount = nodeData.liveCompletedCount;
  const isRecentlyActive = nodeData.isRecentlyActive;

  return (
    <div
      className={`group px-3.5 py-2.5 rounded-lg border shadow-sm transition-all min-w-[190px] relative select-none ${
        isRecentlyActive
          ? isLight
            ? 'bg-rose-50 border-rose-600 ring-2 ring-rose-500/20'
            : 'bg-rose-950/40 border-rose-500 ring-2 ring-rose-500/20'
          : selected
          ? isLight
            ? 'bg-white border-blue-700 ring-1 ring-blue-700'
            : 'bg-slate-900 border-blue-500 ring-1 ring-blue-500'
          : isLight
          ? 'bg-white border-slate-300 hover:border-slate-400'
          : 'bg-slate-900 border-slate-700 hover:border-slate-500'
      }`}
    >
      <Handle
        type="target"
        position={Position.Left}
      />

      {/* Header */}
      <div
        className={`flex items-center justify-between border-b pb-1.5 mb-2 ${
          isLight ? 'border-slate-200' : 'border-slate-800'
        }`}
      >
        <div className="flex items-center space-x-2">
          <span
            className={`font-mono font-bold text-xs px-1.5 py-0.5 rounded border ${
              isLight ? 'bg-rose-50 text-rose-900 border-rose-200' : 'bg-rose-950 text-rose-300 border-rose-800'
            }`}
          >
            {nodeData.formalSymbol || 'Snk'}
          </span>
          <div className="leading-tight">
            <h4
              className={`text-xs font-bold tracking-tight truncate max-w-[120px] ${
                isLight ? 'text-slate-900' : 'text-slate-100'
              }`}
            >
              {nodeData.label}
            </h4>
            <span className="text-[10px] text-slate-400 font-mono">
              Ujście systemu
            </span>
          </div>
        </div>

        <div className="flex items-center space-x-1">
          <NodeDeleteButton nodeId={id} selected={selected} isLight={isLight} />
          <LogOut size={15} className={isLight ? 'text-rose-700' : 'text-rose-400'} />
        </div>
      </div>

      {/* Metrics */}
      <div className="text-[11px] font-mono space-y-1 text-slate-500">
        <div className="flex justify-between items-center">
          <span>Obsłużone N_exit:</span>
          <span className="font-bold text-rose-700 dark:text-rose-400">
            {liveCount !== undefined ? `${liveCount} szt.` : 'Rejestr'}
          </span>
        </div>
      </div>
    </div>
  );
};
