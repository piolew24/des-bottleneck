import React from 'react';
import { Handle, Position, NodeProps } from '@xyflow/react';
import { Layers, AlertCircle, Database } from 'lucide-react';
import { ProcessNodeData } from '../../types/simulation';
import { useSimulation } from '../../context/SimulationContext';
import { NodeDeleteButton } from './NodeDeleteButton';

export const QueueNodeView: React.FC<NodeProps> = ({ id, data, selected }) => {
  const nodeData = data as unknown as ProcessNodeData;
  const { academicTheme } = useSimulation();
  const isLight = academicTheme === 'academic-light';

  const cap = nodeData.parameters?.capacity;
  const discipline = nodeData.parameters?.discipline || 'FIFO';
  const isInfinite = !cap || cap >= 100000;

  // Use live queue length during playback, fallback to static/final queueLength
  const currentLength = nodeData.liveQueueLength !== undefined 
    ? nodeData.liveQueueLength 
    : (nodeData.queueLength !== undefined ? Math.round(nodeData.queueLength) : 0);

  const pct = isInfinite ? 0 : Math.min(100, Math.round((currentLength / (cap || 1)) * 100));
  const isFull = !isInfinite && currentLength >= (cap || 1);

  // Buffer slots representation (max 10 visualized slots)
  const maxVisualSlots = Math.min(cap || 10, 10);
  const slots = Array.from({ length: maxVisualSlots }, (_, i) => {
    // If capacity > 10, scale proportionally
    const threshold = (cap && cap > 10) ? Math.ceil((currentLength / cap) * 10) : currentLength;
    return i < threshold;
  });

  return (
    <div
      className={`group px-3.5 py-2.5 rounded-lg border shadow-sm transition-all min-w-[215px] relative select-none ${
        isFull
          ? isLight
            ? 'bg-amber-50/70 border-amber-500'
            : 'bg-amber-950/20 border-amber-600'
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

      {/* Header: Symbol & label */}
      <div
        className={`flex items-center justify-between border-b pb-1.5 mb-2 ${
          isLight ? 'border-slate-200' : 'border-slate-800'
        }`}
      >
        <div className="flex items-center space-x-2">
          <span
            className={`font-mono font-bold text-xs px-1.5 py-0.5 rounded border ${
              isLight ? 'bg-amber-50 text-amber-900 border-amber-200' : 'bg-amber-950 text-amber-300 border-amber-800'
            }`}
          >
            {nodeData.formalSymbol || 'Q'}
          </span>
          <div className="leading-tight">
            <h4
              className={`text-xs font-bold tracking-tight truncate max-w-[140px] ${
                isLight ? 'text-slate-900' : 'text-slate-100'
              }`}
            >
              {nodeData.label}
            </h4>
            <span className="text-[10px] text-slate-400 font-mono">
              Bufor ({discipline})
            </span>
          </div>
        </div>

        <div className="flex items-center space-x-1">
          <NodeDeleteButton nodeId={id} selected={selected} isLight={isLight} />
          <Database size={15} className={isLight ? 'text-amber-700' : 'text-amber-400'} />
        </div>
      </div>

      {/* Parameters & Live Occupancy */}
      <div className="text-[11px] font-mono space-y-1.5">
        <div className="flex justify-between items-center text-slate-500">
          <span>Pojemność K:</span>
          <span className={`font-semibold ${isLight ? 'text-slate-800' : 'text-slate-200'}`}>
            {isInfinite ? 'K = ∞' : `K = ${cap}`}
          </span>
        </div>

        <div className="flex justify-between items-center text-slate-500">
          <span>{nodeData.liveQueueLength !== undefined ? 'Zajętość n(t):' : 'Śr. dł. Lq:'}</span>
          <span
            className={`font-bold ${
              isFull
                ? 'text-rose-600 dark:text-rose-400'
                : 'text-amber-700 dark:text-amber-400'
            }`}
          >
            {nodeData.liveQueueLength !== undefined
              ? `${currentLength} / ${isInfinite ? '∞' : cap}`
              : nodeData.queueLength !== undefined
              ? nodeData.queueLength.toFixed(2)
              : '0'}
          </span>
        </div>

        {/* Buffer capacity slots */}
        {!isInfinite && (
          <div className="pt-1 border-t border-dashed border-slate-200 dark:border-slate-800 space-y-1">
            <div className="flex items-center space-x-1">
              {slots.map((isOccupied, idx) => (
                <div
                  key={idx}
                  className={`flex-1 h-2 rounded-sm border transition-colors ${
                    isOccupied
                      ? isFull
                        ? 'bg-rose-600 border-rose-700'
                        : 'bg-amber-600 border-amber-700'
                      : isLight
                      ? 'bg-slate-100 border-slate-300'
                      : 'bg-slate-800 border-slate-700'
                  }`}
                  title={`Slot bufora #${idx + 1}`}
                />
              ))}
            </div>

            {isFull && (
              <div className="flex items-center space-x-1 text-[9px] font-bold text-rose-600 dark:text-rose-400">
                <AlertCircle size={9} />
                <span>Blokada BAS: bufor pełny (100%)</span>
              </div>
            )}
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
