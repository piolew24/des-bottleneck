import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ReactFlow,
  ReactFlowProvider,
  Background,
  Controls,
  MiniMap,
  NodeTypes,
  Connection,
  Edge,
  useReactFlow,
  useStore,
  useStoreApi,
} from '@xyflow/react';
import '@xyflow/react/dist/style.css';

import { useSimulation } from '../../context/SimulationContext';
import { NodeType } from '../../types/simulation';
import { SourceNodeView } from '../nodes/SourceNodeView';
import { QueueNodeView } from '../nodes/QueueNodeView';
import { ServerNodeView } from '../nodes/ServerNodeView';
import { RouterNodeView } from '../nodes/RouterNodeView';
import { SinkNodeView } from '../nodes/SinkNodeView';

const DRAG_DATA_KEY = 'application/des-node-type';

const ProcessCanvasInner: React.FC = () => {
  const {
    nodes,
    edges,
    onNodesChange,
    onEdgesChange,
    onConnect,
    addNode,
    registerSpawnPositionGetter,
    removeEdge,
    setSelectedNode,
    presetLoadCount,
    academicTheme,
  } = useSimulation();

  const isLight = academicTheme === 'academic-light';
  const store = useStoreApi();
  const { screenToFlowPosition, fitView } = useReactFlow();
  const clickStartHandle = useStore((s) => s.connectionClickStartHandle);
  const containerRef = useRef<HTMLDivElement>(null);
  const [isDragOver, setIsDragOver] = useState(false);

  useEffect(() => {
    registerSpawnPositionGetter(() => {
      const rect = containerRef.current?.getBoundingClientRect();
      if (!rect) return { x: 250, y: 180 };
      return screenToFlowPosition({
        x: rect.left + rect.width / 2 - 110,
        y: rect.top + rect.height / 2 - 45,
      });
    });
  }, [registerSpawnPositionGetter, screenToFlowPosition]);

  useEffect(() => {
    if (presetLoadCount === 0) return;
    const timer = requestAnimationFrame(() => {
      fitView({ padding: 0.12, duration: 220 });
    });
    return () => cancelAnimationFrame(timer);
  }, [presetLoadCount, fitView]);

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && store.getState().connectionClickStartHandle) {
        store.setState({ connectionClickStartHandle: null });
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [store]);

  const nodeTypes: NodeTypes = useMemo(
    () => ({
      source: SourceNodeView,
      queue: QueueNodeView,
      server: ServerNodeView,
      router: RouterNodeView,
      sink: SinkNodeView,
    }),
    []
  );

  const isValidConnection = (connection: Edge | Connection) =>
    Boolean(connection.source && connection.target && connection.source !== connection.target);

  const handleDragOver = (event: React.DragEvent<HTMLDivElement>) => {
    if (!event.dataTransfer.types.includes(DRAG_DATA_KEY)) return;
    event.preventDefault();
    event.dataTransfer.dropEffect = 'copy';
    if (!isDragOver) setIsDragOver(true);
  };

  const handleDragLeave = (event: React.DragEvent<HTMLDivElement>) => {
    if (!event.currentTarget.contains(event.relatedTarget as Node)) {
      setIsDragOver(false);
    }
  };

  const handleDrop = (event: React.DragEvent<HTMLDivElement>) => {
    event.preventDefault();
    setIsDragOver(false);
    const nodeType = event.dataTransfer.getData(DRAG_DATA_KEY) as NodeType;
    if (!nodeType) return;

    const flowPosition = screenToFlowPosition({
      x: event.clientX,
      y: event.clientY,
    });
    addNode(nodeType, {
      x: flowPosition.x - 105,
      y: flowPosition.y - 40,
    });
  };

  return (
    <div
      ref={containerRef}
      onDragOver={handleDragOver}
      onDragLeave={handleDragLeave}
      onDrop={handleDrop}
      className={`flex-1 min-w-0 h-full relative transition-colors duration-200 ${
        isLight ? 'bg-slate-50' : 'bg-slate-950'
      } ${clickStartHandle ? 'is-click-connecting' : ''}`}
    >
      <ReactFlow
        nodes={nodes}
        edges={edges}
        nodeTypes={nodeTypes}
        onNodesChange={onNodesChange}
        onEdgesChange={onEdgesChange}
        onConnect={onConnect}
        onEdgeDoubleClick={(event, edge) => {
          event.stopPropagation();
          removeEdge(edge.id);
        }}
        onNodeClick={(_, node) => setSelectedNode(node as any)}
        onPaneClick={() => {
          setSelectedNode(null);
          if (store.getState().connectionClickStartHandle) {
            store.setState({ connectionClickStartHandle: null });
          }
        }}
        connectOnClick
        connectionDragThreshold={6}
        connectionRadius={24}
        zoomOnDoubleClick={false}
        deleteKeyCode={['Delete', 'Backspace']}
        defaultEdgeOptions={{ animated: true }}
        isValidConnection={isValidConnection}
        fitView
        fitViewOptions={{ padding: 0.12 }}
        className={isLight ? 'bg-slate-50' : 'bg-slate-950'}
      >
        <Background
          color={isLight ? '#cbd5e1' : '#334155'}
          gap={24}
          size={1.2}
        />
        <Controls
          className={
            isLight
              ? '!bg-white !border-slate-300 !text-slate-800 shadow-sm'
              : '!bg-slate-900 !border-slate-800 !text-slate-200'
          }
        />
        <MiniMap
          nodeColor={(n) => {
            if (n.type === 'source') return '#059669';
            if (n.type === 'queue') return '#d97706';
            if (n.type === 'server') return '#2563eb';
            if (n.type === 'router') return '#7c3aed';
            return '#e11d48';
          }}
          className={
            isLight
              ? '!bg-white !border-slate-300 !rounded-lg overflow-hidden shadow-sm !w-32 !h-20'
              : '!bg-slate-900 !border-slate-800 !rounded-lg overflow-hidden !w-32 !h-20'
          }
          maskColor={isLight ? 'rgba(241, 245, 249, 0.7)' : 'rgba(15, 23, 42, 0.7)'}
        />
      </ReactFlow>

      {/* Drag-and-Drop Overlay */}
      {isDragOver && (
        <div className="absolute inset-2 z-20 rounded-xl border-2 border-dashed border-blue-500 bg-blue-500/5 pointer-events-none flex items-center justify-center">
          <div
            className={`px-3.5 py-1.5 rounded-full border text-xs font-mono font-semibold shadow-sm ${
              isLight
                ? 'bg-white border-blue-300 text-blue-700'
                : 'bg-slate-900 border-blue-700 text-blue-300'
            }`}
          >
            Upuść tutaj, aby wstawić blok
          </div>
        </div>
      )}

      {/* Active Click-to-Connect Indicator */}
      {clickStartHandle && (
        <div
          className={`absolute top-3 left-1/2 -translate-x-1/2 z-20 px-3 py-1.5 rounded-full border text-xs font-medium shadow-md flex items-center space-x-2 pointer-events-none ${
            isLight
              ? 'bg-blue-50 border-blue-300 text-blue-900'
              : 'bg-blue-950/90 border-blue-700 text-blue-200'
          }`}
        >
          <span className="w-2 h-2 rounded-full bg-blue-500 animate-ping" />
          <span>Kliknij drugi port, aby utworzyć połączenie (ESC lub kliknięcie tła anuluje)</span>
        </div>
      )}

      {/* Canvas scale badge and interaction hints */}
      <div
        className={`absolute bottom-3 left-14 z-10 px-2.5 py-1 rounded border text-[10px] font-mono select-none hidden sm:flex items-center space-x-2 ${
          isLight
            ? 'bg-white/90 border-slate-300 text-slate-500 shadow-sm'
            : 'bg-slate-900/90 border-slate-800 text-slate-400'
        }`}
      >
        <span>Układ badawczy • Skala 1:1</span>
        <span className="opacity-40">|</span>
        <span>Połącz: przeciągnij lub kliknij 2 porty</span>
        <span className="opacity-40">|</span>
        <span>Usuń: 2× klik na linię lub Delete</span>
      </div>
    </div>
  );
};

export const ProcessCanvas: React.FC = () => (
  <ReactFlowProvider>
    <ProcessCanvasInner />
  </ReactFlowProvider>
);
