import React from 'react';
import { Trash2 } from 'lucide-react';
import { useSimulation } from '../../context/SimulationContext';

interface NodeDeleteButtonProps {
  nodeId: string;
  selected?: boolean;
  isLight: boolean;
}

/**
 * Compact delete action rendered in a node header, preventing drag/pan propagation.
 */
export const NodeDeleteButton: React.FC<NodeDeleteButtonProps> = ({ nodeId, selected, isLight }) => {
  const { removeNode } = useSimulation();

  return (
    <button
      type="button"
      onClick={(e) => {
        e.stopPropagation();
        removeNode(nodeId);
      }}
      className={`nodrag nopan p-1 rounded transition-opacity ${
        selected ? 'opacity-100' : 'opacity-0 group-hover:opacity-100 focus:opacity-100'
      } ${
        isLight
          ? 'text-slate-400 hover:text-rose-600 hover:bg-rose-50'
          : 'text-slate-500 hover:text-rose-400 hover:bg-rose-950/60'
      }`}
      title="Usuń blok"
      aria-label="Usuń blok"
    >
      <Trash2 size={13} />
    </button>
  );
};
