import React from 'react';
import { Handle, Position, NodeProps } from '@xyflow/react';
import { PlayCircle, ArrowRightCircle } from 'lucide-react';
import { ProcessNodeData } from '../../types/simulation';
import { useSimulation } from '../../context/SimulationContext';
import { NodeDeleteButton } from './NodeDeleteButton';

export const SourceNodeView: React.FC<NodeProps> = ({ id, data, selected }) => {
  const nodeData = data as unknown as ProcessNodeData;
  const { academicTheme } = useSimulation();
  const isLight = academicTheme === 'academic-light';

  const dist = nodeData.parameters?.distribution;
  const isRecentlyActive = nodeData.isRecentlyActive;
  const mean = dist?.mean ?? dist?.value ?? 1.5;
  const rateLambda = mean > 0 ? (1 / mean).toFixed(3) : '1.000';

  const formatStreamLabel = () => {
    if (!dist || dist.type === 'EXPONENTIAL') return `Poisson (λ=${rateLambda})`;
    if (dist.type === 'ERLANG') return `Erlang (k=${dist.shape ?? 2})`;
    if (dist.type === 'CONSTANT') return `D(${mean.toFixed(2)}s)`;
    if (dist.type === 'NORMAL') return `N(μ=${mean.toFixed(2)}, σ=${dist.stdDev ?? 0.3})`;
    if (dist.type === 'TRIANGULAR') return `Triang(${dist.min ?? 1}-${dist.max ?? 3.5})`;
    if (dist.type === 'UNIFORM') return `U(${dist.min ?? 1}, ${dist.max ?? 3})`;
    return dist.type;
  };

  return (
    <div
      className={`group px-3.5 py-2.5 rounded-lg border shadow-sm transition-all min-w-[190px] relative select-none ${
        isRecentlyActive
          ? isLight
            ? 'bg-emerald-50 border-emerald-600 ring-2 ring-emerald-500/20'
            : 'bg-emerald-950/40 border-emerald-500 ring-2 ring-emerald-500/20'
          : selected
          ? isLight
            ? 'bg-white border-blue-700 ring-1 ring-blue-700'
            : 'bg-slate-900 border-blue-500 ring-1 ring-blue-500'
          : isLight
          ? 'bg-white border-slate-300 hover:border-slate-400'
          : 'bg-slate-900 border-slate-700 hover:border-slate-500'
      }`}
    >
      {/* Header */}
      <div
        className={`flex items-center justify-between border-b pb-1.5 mb-2 ${
          isLight ? 'border-slate-200' : 'border-slate-800'
        }`}
      >
        <div className="flex items-center space-x-2">
          <span
            className={`font-mono font-bold text-xs px-1.5 py-0.5 rounded border ${
              isLight ? 'bg-emerald-50 text-emerald-900 border-emerald-200' : 'bg-emerald-950 text-emerald-300 border-emerald-800'
            }`}
          >
            {nodeData.formalSymbol || 'Src'}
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
              Generator wejść
            </span>
          </div>
        </div>

        <div className="flex items-center space-x-1">
          <NodeDeleteButton nodeId={id} selected={selected} isLight={isLight} />
          <PlayCircle size={15} className={isLight ? 'text-emerald-700' : 'text-emerald-400'} />
        </div>
      </div>

      {/* Arrival metrics */}
      <div className="text-[11px] font-mono space-y-1 text-slate-500">
        <div className="flex justify-between items-center">
          <span>Strumień:</span>
          <span className={`font-semibold ${isLight ? 'text-slate-800' : 'text-slate-200'}`}>
            {formatStreamLabel()}
          </span>
        </div>
        <div className="flex justify-between items-center">
          <span>Śr. odstęp E[Ta]:</span>
          <span className="font-bold text-emerald-700 dark:text-emerald-400">
            {mean.toFixed(2)} s
          </span>
        </div>
      </div>

      <Handle
        type="source"
        position={Position.Right}
      />
    </div>
  );
};
