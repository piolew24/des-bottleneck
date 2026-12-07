import React from 'react';
import { Handle, Position, NodeProps } from '@xyflow/react';
import { GitFork } from 'lucide-react';
import { ProcessNodeData } from '../../types/simulation';
import { useSimulation } from '../../context/SimulationContext';
import { NodeDeleteButton } from './NodeDeleteButton';

export const RouterNodeView: React.FC<NodeProps> = ({ id, data, selected }) => {
  const nodeData = data as unknown as ProcessNodeData;
  const { academicTheme } = useSimulation();
  const isLight = academicTheme === 'academic-light';

  const policy = nodeData.parameters?.policy || 'PROBABILISTIC';
  const policyLabels: Record<string, string> = {
    PROBABILISTIC: 'Probabilistyczny',
    ROUND_ROBIN: 'Round-Robin',
    SHORTEST_QUEUE: 'Najkrótsza kolejka',
  };
  const policyLabel = policyLabels[policy] || policy;

  return (
    <div
      className={`group px-3.5 py-2.5 rounded-lg border shadow-sm transition-all min-w-[190px] relative select-none ${
        selected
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

      <div
        className={`flex items-center justify-between border-b pb-1.5 mb-2 ${
          isLight ? 'border-slate-200' : 'border-slate-800'
        }`}
      >
        <div className="flex items-center space-x-2">
          <span
            className={`font-mono font-bold text-xs px-1.5 py-0.5 rounded border ${
              isLight ? 'bg-purple-50 text-purple-900 border-purple-200' : 'bg-purple-950 text-purple-300 border-purple-800'
            }`}
          >
            {nodeData.formalSymbol || 'R'}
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
              Rozgałęzienie
            </span>
          </div>
        </div>

        <div className="flex items-center space-x-1">
          <NodeDeleteButton nodeId={id} selected={selected} isLight={isLight} />
          <GitFork size={15} className={isLight ? 'text-purple-700' : 'text-purple-400'} />
        </div>
      </div>

      <div className="text-[11px] font-mono space-y-1 text-slate-500">
        <div className="flex justify-between items-center">
          <span>Polityka P(e):</span>
          <span className={`font-semibold ${isLight ? 'text-purple-800' : 'text-purple-300'}`}>
            {policyLabel}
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
