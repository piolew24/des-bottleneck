import React from 'react';
import { Handle, Position, NodeProps } from '@xyflow/react';
import { Cpu, AlertTriangle, ShieldAlert, Loader2, PauseCircle, CheckCircle } from 'lucide-react';
import { ProcessNodeData } from '../../types/simulation';
import { useSimulation } from '../../context/SimulationContext';
import { NodeDeleteButton } from './NodeDeleteButton';

export const ServerNodeView: React.FC<NodeProps> = ({ id, data, selected }) => {
  const nodeData = data as unknown as ProcessNodeData;
  const { academicTheme } = useSimulation();
  const isLight = academicTheme === 'academic-light';

  const dist = nodeData.parameters?.distribution;
  const isBottleneck = nodeData.isBottleneck;
  const roserPct = nodeData.roserIndex ?? 0;
  const util = nodeData.utilization ?? 0;
  const blocked = nodeData.blockedRate ?? 0;
  const liveState = nodeData.liveState;
  const channels = nodeData.parameters?.channelCount ?? 1;

  // Visual cues based on liveState
  const isProcessing = liveState === 'PROCESSING';
  const isBlocked = liveState === 'BLOCKED';
  const isStarved = liveState === 'STARVED';

  // Status border and background
  let cardBg = isLight ? 'bg-white' : 'bg-slate-900';
  let cardBorder = isLight ? 'border-slate-300 hover:border-slate-400' : 'border-slate-700 hover:border-slate-500';

  if (isBottleneck) {
    cardBorder = 'academic-bottleneck-marker border-red-600';
    cardBg = isLight ? 'bg-red-50/40' : 'bg-red-950/20';
  } else if (isBlocked) {
    cardBorder = 'border-rose-500';
    cardBg = isLight ? 'bg-rose-50/60' : 'bg-rose-950/30';
  } else if (isProcessing) {
    cardBorder = 'border-emerald-600';
    cardBg = isLight ? 'bg-emerald-50/40' : 'bg-emerald-950/20';
  } else if (selected) {
    cardBorder = isLight ? 'border-blue-700 ring-1 ring-blue-700' : 'border-blue-500 ring-1 ring-blue-500';
  }

  const formatDistLabel = () => {
    if (!dist) return 'E[Ts]=1.00s';
    if (dist.type === 'CONSTANT') return `D(${dist.value ?? dist.mean ?? 1.0}s)`;
    if (dist.type === 'EXPONENTIAL') return `Exp(λ=${(1 / (dist.mean || 1)).toFixed(2)}, μ=${dist.mean}s)`;
    if (dist.type === 'ERLANG') return `Erlang(k=${dist.shape ?? 2}, T=${dist.mean ?? 2.0}s)`;
    if (dist.type === 'NORMAL') return `N(μ=${dist.mean}, σ=${dist.stdDev ?? 0.2})`;
    if (dist.type === 'TRIANGULAR') return `Triang(${dist.min ?? 1}-${dist.max ?? 3.5})`;
    if (dist.type === 'UNIFORM') return `U(${dist.min ?? 1}, ${dist.max ?? 3})`;
    return `${dist.type}`;
  };

  return (
    <div
      className={`group px-3.5 pt-3 pb-2.5 rounded-lg border shadow-sm transition-all min-w-[245px] relative select-none ${cardBg} ${cardBorder}`}
    >
      <Handle
        type="target"
        position={Position.Left}
      />

      {/* Bottleneck banner */}
      {isBottleneck && (
        <div className="absolute -top-3 left-1/2 -translate-x-1/2 -translate-y-1/2 bg-red-700 text-white text-[9px] font-mono font-bold px-2 py-0.5 rounded border border-red-800 flex items-center tracking-wider shadow-sm z-10 whitespace-nowrap">
          <span>Wąskie gardło {roserPct > 0 ? `(β=${roserPct.toFixed(1)}%)` : '(*)'}</span>
        </div>
      )}

      {/* Header: Symbol & label */}
      <div
        className={`flex items-center justify-between border-b pb-1.5 mb-2 ${
          isLight ? 'border-slate-200' : 'border-slate-800'
        }`}
      >
        <div className="flex items-center space-x-2">
          <span
            className={`font-mono font-bold text-xs px-1.5 py-0.5 rounded border ${
              isLight ? 'bg-blue-50 text-blue-900 border-blue-200' : 'bg-blue-950 text-blue-300 border-blue-800'
            }`}
          >
            {nodeData.formalSymbol || 'S'}
          </span>
          <div className="leading-tight">
            <h4
              className={`text-xs font-bold tracking-tight truncate max-w-[170px] ${
                isLight ? 'text-slate-900' : 'text-slate-100'
              }`}
            >
              {nodeData.label}
            </h4>
            <span className="text-[10px] text-slate-400 font-mono">
              c={channels} {channels > 1 ? 'kanały' : 'kanał'}
            </span>
          </div>
        </div>

        <div className="flex items-center space-x-1">
          <NodeDeleteButton nodeId={id} selected={selected} isLight={isLight} />
          <Cpu size={15} className={isLight ? 'text-slate-500' : 'text-slate-400'} />
        </div>
      </div>

      {/* State indicator */}
      {liveState && (
        <div className="mb-2">
          {isProcessing && (
            <div
              className={`flex items-center space-x-1 px-2 py-0.5 rounded border text-[10px] font-mono font-semibold ${
                isLight
                  ? 'bg-emerald-100/70 border-emerald-300 text-emerald-900'
                  : 'bg-emerald-950/70 border-emerald-700 text-emerald-300'
              }`}
            >
              <Loader2 size={10} className="animate-spin text-emerald-600" />
              <span>Stan: Obróbka</span>
            </div>
          )}
          {isBlocked && (
            <div
              className={`flex items-center space-x-1 px-2 py-0.5 rounded border text-[10px] font-mono font-bold animate-pulse ${
                isLight
                  ? 'bg-rose-100 border-rose-300 text-rose-900'
                  : 'bg-rose-950 border-rose-700 text-rose-300'
              }`}
            >
              <ShieldAlert size={10} className="text-rose-600" />
              <span>Stan: Blokada BAS</span>
            </div>
          )}
          {isStarved && (
            <div
              className={`flex items-center space-x-1 px-2 py-0.5 rounded border text-[10px] font-mono ${
                isLight
                  ? 'bg-slate-100 border-slate-300 text-slate-700'
                  : 'bg-slate-800 border-slate-700 text-slate-400'
              }`}
            >
              <PauseCircle size={10} />
              <span>Stan: Głodzenie</span>
            </div>
          )}
          {liveState === 'IDLE' && (
            <div
              className={`flex items-center space-x-1 px-2 py-0.5 rounded border text-[10px] font-mono ${
                isLight
                  ? 'bg-slate-100 border-slate-200 text-slate-600'
                  : 'bg-slate-800/60 border-slate-700 text-slate-400'
              }`}
            >
              <CheckCircle size={10} />
              <span>Stan: Bezczynny</span>
            </div>
          )}
        </div>
      )}

      {/* Utilization and Roser metrics */}
      <div className="text-[11px] font-mono space-y-1">
        <div className="flex justify-between items-center text-slate-500">
          <span>Rozkład Ts:</span>
          <span
            className={`font-semibold ${isLight ? 'text-slate-800' : 'text-slate-200'}`}
            title="Rozkład czasu obsługi stacji"
          >
            {formatDistLabel()}
          </span>
        </div>

        {nodeData.utilization !== undefined && (
          <div className="pt-1.5 border-t border-dashed border-slate-200 dark:border-slate-800 space-y-1">
            <div className="flex justify-between text-[10px]">
              <span className="text-slate-500">Utylizacja ρ:</span>
              <span className="font-bold text-blue-700 dark:text-blue-400">{util.toFixed(1)}%</span>
            </div>
            <div
              className={`w-full h-1.5 rounded overflow-hidden border ${
                isLight ? 'bg-slate-200 border-slate-300' : 'bg-slate-800 border-slate-700'
              }`}
            >
              <div
                className={`h-full ${
                  util > 85 ? 'bg-red-600' : util > 65 ? 'bg-amber-600' : 'bg-blue-600'
                }`}
                style={{ width: `${Math.min(100, util)}%` }}
              />
            </div>
          </div>
        )}

        {blocked > 3 && (
          <div className="flex justify-between text-[10px] text-rose-600 dark:text-rose-400 pt-0.5">
            <span>Blokada (BAS):</span>
            <span className="font-bold">{blocked.toFixed(1)}%</span>
          </div>
        )}
      </div>

      <Handle
        type="source"
        position={Position.Right}
      />
    </div>
  );
};
