import React, { createContext, useContext, useState, useCallback, useEffect, useRef } from 'react';
import {
  Node,
  Edge,
  applyNodeChanges,
  applyEdgeChanges,
  addEdge,
  Connection,
  NodeChange,
  EdgeChange,
} from '@xyflow/react';
import {
  NodeType,
  ProcessNodeData,
  NodeParameters,
  SimulationResult,
  ProcessModelExport,
  SimulationStepFrame,
  SimulationTraceResult,
  AcademicTheme,
} from '../types/simulation';

export type SimulationMode = 'batch' | 'interactive';
export type PlaybackState = 'stopped' | 'playing' | 'paused';
export type PresetName = 'three-station' | 'mm1' | 'branching' | 'empty';

interface SimulationContextType {
  nodes: Node<ProcessNodeData>[];
  edges: Edge[];
  selectedNode: Node<ProcessNodeData> | null;
  simulationResult: SimulationResult | null;
  isRunning: boolean;
  horizonTime: number;
  seed: number | null;
  academicTheme: AcademicTheme;
  setHorizonTime: (time: number) => void;
  setSeed: (seed: number | null) => void;
  onNodesChange: (changes: NodeChange[]) => void;
  onEdgesChange: (changes: EdgeChange[]) => void;
  onConnect: (connection: Connection) => void;
  setSelectedNode: (node: Node<ProcessNodeData> | null) => void;
  addNode: (type: NodeType, position?: { x: number; y: number }) => void;
  registerSpawnPositionGetter: (getter: () => { x: number; y: number }) => void;
  removeNode: (nodeId: string) => void;
  removeEdge: (edgeId: string) => void;
  updateNodeParameters: (nodeId: string, params: Partial<NodeParameters>) => void;
  runBatchSimulation: () => Promise<void>;
  activePreset: PresetName;
  presetLoadCount: number;
  schemaNames: Record<PresetName, string>;
  renameSchema: (preset: PresetName, newName: string) => void;
  loadPreset: (preset: PresetName) => void;
  createNewSchema: () => void;
  exportModelJson: () => void;
  importModelJson: (file: File) => Promise<void>;
  generateLatexTable: () => string;
  exportResultsJson: () => void;
  exportTraceCsv: () => void;

  // Interactive / Step mode
  mode: SimulationMode;
  setMode: (mode: SimulationMode) => void;
  playbackState: PlaybackState;
  currentStepIndex: number;
  currentFrame: SimulationStepFrame | null;
  frames: SimulationStepFrame[];
  playbackSpeed: number;
  setPlaybackSpeed: (speed: number) => void;
  playInteractive: () => Promise<void>;
  pauseInteractive: () => void;
  togglePlayPause: () => Promise<void>;
  stepForward: () => Promise<void>;
  stepBackward: () => void;
  seekToStep: (index: number) => void;
  resetPlayback: () => void;
}

const SimulationContext = createContext<SimulationContextType | null>(null);

const DEFAULT_NODES: Node<ProcessNodeData>[] = [
  {
    id: 'src-1',
    type: 'source',
    position: { x: 60, y: 180 },
    data: {
      label: 'Wejście zleceń',
      formalSymbol: 'Src₁',
      nodeType: 'source',
      parameters: {
        distribution: { type: 'EXPONENTIAL', mean: 1.5 },
      },
    },
  },
  {
    id: 'q-1',
    type: 'queue',
    position: { x: 320, y: 180 },
    data: {
      label: 'Bufor wejściowy',
      formalSymbol: 'Q₁',
      nodeType: 'queue',
      parameters: { capacity: 10, discipline: 'FIFO' },
    },
  },
  {
    id: 'srv-1',
    type: 'server',
    position: { x: 615, y: 180 },
    data: {
      label: 'Obróbka wstępna',
      formalSymbol: 'S₁ (M₁)',
      nodeType: 'server',
      parameters: {
        channelCount: 1,
        distribution: { type: 'CONSTANT', value: 1.0 },
      },
    },
  },
  {
    id: 'q-2',
    type: 'queue',
    position: { x: 940, y: 180 },
    data: {
      label: 'Bufor międzyoperacyjny',
      formalSymbol: 'Q₂',
      nodeType: 'queue',
      parameters: { capacity: 3, discipline: 'FIFO' },
    },
  },
  {
    id: 'srv-2',
    type: 'server',
    position: { x: 1235, y: 180 },
    data: {
      label: 'Montaż główny (krytyczny)',
      formalSymbol: 'S₂ (M₂)',
      nodeType: 'server',
      parameters: {
        channelCount: 1,
        distribution: { type: 'CONSTANT', value: 2.8 },
      },
    },
  },
  {
    id: 'snk-1',
    type: 'sink',
    position: { x: 1560, y: 180 },
    data: {
      label: 'Wydanie wyrobów',
      formalSymbol: 'Snk₁',
      nodeType: 'sink',
      parameters: {},
    },
  },
];

const DEFAULT_EDGES: Edge[] = [
  { id: 'e-src-q1', source: 'src-1', target: 'q-1', animated: true },
  { id: 'e-q1-srv1', source: 'q-1', target: 'srv-1', animated: true },
  { id: 'e-srv1-q2', source: 'srv-1', target: 'q-2', animated: true },
  { id: 'e-q2-srv2', source: 'q-2', target: 'srv-2', animated: true },
  { id: 'e-srv2-snk', source: 'srv-2', target: 'snk-1', animated: true },
];

const clearNodeSimulationData = (data: ProcessNodeData): ProcessNodeData => ({
  ...data,
  liveState: undefined,
  liveQueueLength: undefined,
  liveCompletedCount: undefined,
  isRecentlyActive: false,
  isBottleneck: false,
  roserIndex: undefined,
  utilization: undefined,
  blockedRate: undefined,
  queueLength: undefined,
});

const CUSTOM_SCHEMA_STORAGE_KEY = 'des_custom_schema_v1';
const SCHEMA_NAMES_STORAGE_KEY = 'des_schema_names_v2';

const DEFAULT_SCHEMA_NAMES: Record<PresetName, string> = {
  'three-station': 'Układ 3-etapowy: blokowanie BAS i metoda Rosera',
  mm1: "Układ analityczny M/M/1: weryfikacja Prawa Little'a",
  branching: 'Układ rozgałęziony',
  empty: 'Własny schemat',
};

const loadSavedSchemaNames = (): Record<PresetName, string> => {
  try {
    const raw = localStorage.getItem(SCHEMA_NAMES_STORAGE_KEY);
    if (!raw) return DEFAULT_SCHEMA_NAMES;
    const parsed = JSON.parse(raw);
    return {
      'three-station': typeof parsed?.['three-station'] === 'string' && parsed['three-station'].trim() ? parsed['three-station'] : DEFAULT_SCHEMA_NAMES['three-station'],
      mm1: typeof parsed?.mm1 === 'string' && parsed.mm1.trim() ? parsed.mm1 : DEFAULT_SCHEMA_NAMES.mm1,
      branching: typeof parsed?.branching === 'string' && parsed.branching.trim() ? parsed.branching : DEFAULT_SCHEMA_NAMES.branching,
      empty: typeof parsed?.empty === 'string' && parsed.empty.trim() ? parsed.empty : DEFAULT_SCHEMA_NAMES.empty,
    };
  } catch {
    return DEFAULT_SCHEMA_NAMES;
  }
};

interface SavedSchema {
  nodes: Node<ProcessNodeData>[];
  edges: Edge[];
}

const buildProcessModelExport = (
  nds: Node<ProcessNodeData>[],
  eds: Edge[],
  name = 'Symulowany Proces'
): ProcessModelExport => ({
  id: 'process-model-' + Date.now(),
  name,
  nodes: nds.map((n) => ({
    id: n.id,
    type: n.data.nodeType.toUpperCase(),
    name: n.data.label,
    position: n.position,
    parameters: n.data.parameters as Record<string, unknown>,
  })),
  edges: eds.map((e) => ({
    id: e.id,
    source: e.source,
    target: e.target,
    probability: 1.0,
  })),
});

const downloadJsonFile = (filename: string, data: unknown) => {
  const json = JSON.stringify(data, null, 2);
  const blob = new Blob([json], { type: 'application/json;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', filename);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
};

const VALID_NODE_TYPES: ReadonlySet<NodeType> = new Set(['source', 'queue', 'server', 'router', 'sink']);

const NODE_SYMBOL_PREFIX: Record<NodeType, string> = {
  source: 'Src',
  queue: 'Q',
  server: 'S',
  router: 'R',
  sink: 'Snk',
};

const normalizeImportedParameters = (rawParams: unknown): NodeParameters => {
  if (!rawParams || typeof rawParams !== 'object') {
    return {};
  }
  const params = { ...(rawParams as Record<string, unknown>) } as NodeParameters;
  if (params.distribution && typeof params.distribution === 'object') {
    const dist = { ...(params.distribution as unknown as Record<string, unknown>) };
    const distType = String(dist.type ?? 'EXPONENTIAL').toUpperCase();
    if (distType === 'EXPONENTIAL' && dist.mean == null) {
      const rateVal = dist.rate ?? dist.lambda;
      if (typeof rateVal === 'number' && Number.isFinite(rateVal) && rateVal > 0) {
        dist.mean = Number((1 / rateVal).toFixed(6));
      }
    }
    params.distribution = {
      ...dist,
      type: distType as NodeParameters['distribution'] extends infer D
        ? D extends { type: infer T }
          ? T
          : never
        : never,
    } as NodeParameters['distribution'];
  }
  return params;
};

const sanitizeSchemaForSave = (
  nds: Node<ProcessNodeData>[],
  eds: Edge[]
): SavedSchema => ({
  nodes: nds.map((n) => ({
    ...n,
    selected: false,
    data: clearNodeSimulationData(n.data),
  })),
  edges: eds.map((e) => ({
    ...e,
    selected: false,
    animated: true,
    style: undefined,
  })),
});

const loadSavedCustomSchema = (): SavedSchema => {
  try {
    const raw = localStorage.getItem(CUSTOM_SCHEMA_STORAGE_KEY);
    if (!raw) return { nodes: [], edges: [] };
    const parsed = JSON.parse(raw);
    if (Array.isArray(parsed?.nodes) && Array.isArray(parsed?.edges)) {
      return sanitizeSchemaForSave(parsed.nodes, parsed.edges);
    }
  } catch {
    // Ignore malformed storage
  }
  return { nodes: [], edges: [] };
};

export const SimulationProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [nodes, setNodes] = useState<Node<ProcessNodeData>[]>(DEFAULT_NODES);
  const [edges, setEdges] = useState<Edge[]>(DEFAULT_EDGES);
  const [selectedNode, setSelectedNode] = useState<Node<ProcessNodeData> | null>(null);
  const [simulationResult, setSimulationResult] = useState<SimulationResult | null>(null);
  const [isRunning, setIsRunning] = useState<boolean>(false);
  const [horizonTime, setHorizonTime] = useState<number>(2000);
  const [seed, setSeed] = useState<number | null>(42);
  const [activePreset, setActivePreset] = useState<PresetName>('three-station');
  const [presetLoadCount, setPresetLoadCount] = useState<number>(0);
  const [schemaNames, setSchemaNames] = useState<Record<PresetName, string>>(loadSavedSchemaNames);
  const nodeCounterRef = useRef<number>(10);
  const spawnPositionGetterRef = useRef<(() => { x: number; y: number }) | null>(null);
  const nodesRef = useRef<Node<ProcessNodeData>[]>(nodes);
  nodesRef.current = nodes;
  const edgesRef = useRef<Edge[]>(edges);
  edgesRef.current = edges;
  const activePresetRef = useRef<PresetName>(activePreset);
  activePresetRef.current = activePreset;
  const customSchemaRef = useRef<SavedSchema>(loadSavedCustomSchema());

  useEffect(() => {
    if (activePreset !== 'empty') return;
    const snapshot = sanitizeSchemaForSave(nodes, edges);
    customSchemaRef.current = snapshot;
    try {
      localStorage.setItem(CUSTOM_SCHEMA_STORAGE_KEY, JSON.stringify(snapshot));
    } catch {
      // Ignore storage quota errors
    }
  }, [nodes, edges, activePreset]);

  const academicTheme: AcademicTheme = 'academic-light';

  useEffect(() => {
    const root = document.documentElement;
    root.classList.remove('academic-dark');
    root.classList.add('academic-light');
    try {
      localStorage.removeItem('des_academic_theme');
    } catch {
      // Ignore storage errors
    }
  }, []);

  const [mode, setModeState] = useState<SimulationMode>('interactive');
  const [playbackState, setPlaybackState] = useState<PlaybackState>('stopped');
  const [currentStepIndex, setCurrentStepIndex] = useState<number>(0);
  const [frames, setFrames] = useState<SimulationStepFrame[]>([]);
  const [currentFrame, setCurrentFrame] = useState<SimulationStepFrame | null>(null);
  const [playbackSpeed, setPlaybackSpeed] = useState<number>(1);
  const traceResultRef = useRef<SimulationTraceResult | null>(null);

  const resetToInitialState = useCallback((clearResult = true) => {
    setPlaybackState('stopped');
    setCurrentStepIndex(0);
    setCurrentFrame(null);
    setFrames([]);
    traceResultRef.current = null;
    if (clearResult) {
      setSimulationResult(null);
    }
    setNodes((nds) =>
      nds.map((n) => ({
        ...n,
        data: clearNodeSimulationData(n.data),
      }))
    );
    setEdges((eds) =>
      eds.map((e) => ({
        ...e,
        animated: true,
        style: undefined,
      }))
    );
    setSelectedNode((prev) =>
      prev ? { ...prev, data: clearNodeSimulationData(prev.data) } : null
    );
  }, []);

  const setMode = useCallback((nextMode: SimulationMode) => {
    setModeState((prev) => {
      if (prev === nextMode) return prev;
      return nextMode;
    });
    if (nextMode !== mode) {
      resetToInitialState(true);
    }
  }, [mode, resetToInitialState]);

  const setHorizonTimeAndReset = useCallback((time: number) => {
    setHorizonTime(time);
    resetToInitialState(false);
  }, [resetToInitialState]);

  const setSeedAndReset = useCallback((newSeed: number | null) => {
    setSeed(newSeed);
    resetToInitialState(false);
  }, [resetToInitialState]);

  const applyFrame = useCallback((frame: SimulationStepFrame) => {
    setCurrentFrame(frame);

    setNodes((nds) =>
      nds.map((n) => {
        const liveState = frame.serverStates[n.id] as 'IDLE' | 'PROCESSING' | 'BLOCKED' | 'STARVED' | undefined;
        const liveQueueLen = frame.queueLengths[n.id];
        const isAct = n.id === frame.activeNodeId;
        return {
          ...n,
          data: {
            ...n.data,
            liveState,
            liveQueueLength: liveQueueLen,
            liveCompletedCount: n.data.nodeType === 'sink' ? frame.completedEntities : undefined,
            isRecentlyActive: isAct,
            isBottleneck: false,
            roserIndex: undefined,
            utilization: undefined,
            blockedRate: undefined,
            queueLength: undefined,
          },
        };
      })
    );

    setEdges((eds) =>
      eds.map((e) => {
        const isActive = e.id === frame.activeEdgeId;
        return {
          ...e,
          animated: true,
          style: isActive
            ? { stroke: '#38bdf8', strokeWidth: 4, filter: 'drop-shadow(0 0 8px #38bdf8)' }
            : { stroke: '#475569', strokeWidth: 2 },
        };
      })
    );
  }, []);

  const fetchTrace = useCallback(async (): Promise<SimulationStepFrame[]> => {
    resetToInitialState(true);
    setIsRunning(true);
    try {
      const payload: {
        model: ProcessModelExport;
        maxTime: number;
        seed: number | null;
      } = {
        model: buildProcessModelExport(nodes, edges),
        maxTime: Math.max(20, Math.min(horizonTime, 2000)),
        seed: seed,
      };

      let res: Response;
      try {
        res = await fetch('/api/simulation/trace', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payload),
        });
      } catch (networkErr) {
        throw new Error(
          'Błąd sieci: Brak połączenia z serwerem backendu na porcie 8080. Upewnij się, że uruchomiłeś backend poleceniem `mvn spring-boot:run` w katalogu /backend.'
        );
      }

      if (!res.ok) {
        const errorText = await res.text();
        if (res.status === 502 || res.status === 503 || res.status === 504 || (res.status === 500 && !errorText.trim().startsWith('{'))) {
          throw new Error(
            'Serwer backendu (port 8080) jest niedostępny lub wystąpił błąd proxy. Uruchom backend w terminalu: `cd backend && mvn spring-boot:run`.'
          );
        }
        throw new Error(`HTTP ${res.status}: ${errorText || res.statusText}`);
      }

      const data: SimulationTraceResult = await res.json();
      if (!data.success) {
        alert('Błąd symulacji: ' + (data.message || 'Nieznany błąd'));
        return [];
      }

      traceResultRef.current = data;
      setFrames(data.frames);
      setSimulationResult(data.finalResult);

      if (data.frames.length > 0) {
        setCurrentStepIndex(0);
        applyFrame(data.frames[0]);
      }
      return data.frames;
    } catch (err) {
      console.error('Failed to fetch simulation trace:', err);
      alert('Błąd pobierania trasy symulacji: ' + err);
      return [];
    } finally {
      setIsRunning(false);
    }
  }, [nodes, edges, seed, horizonTime, applyFrame, resetToInitialState]);

  // Animation Loop when playing
  useEffect(() => {
    if (playbackState !== 'playing' || frames.length === 0) {
      return;
    }

    const intervalTime = Math.max(35, Math.round(320 / playbackSpeed));
    const timer = setTimeout(() => {
      if (currentStepIndex < frames.length - 1) {
        const nextIdx = currentStepIndex + 1;
        setCurrentStepIndex(nextIdx);
        applyFrame(frames[nextIdx]);
      } else {
        setPlaybackState('paused');
      }
    }, intervalTime);

    return () => clearTimeout(timer);
  }, [playbackState, currentStepIndex, frames, playbackSpeed, applyFrame]);

  const playInteractive = useCallback(async () => {
    let availableFrames = frames;
    if (availableFrames.length === 0) {
      availableFrames = await fetchTrace();
      if (availableFrames.length === 0) return;
    }

    if (currentStepIndex >= availableFrames.length - 1) {
      setCurrentStepIndex(0);
      applyFrame(availableFrames[0]);
    }
    setPlaybackState('playing');
  }, [frames, currentStepIndex, fetchTrace, applyFrame]);

  const pauseInteractive = useCallback(() => {
    setPlaybackState('paused');
  }, []);

  const togglePlayPause = useCallback(async () => {
    if (playbackState === 'playing') {
      pauseInteractive();
    } else {
      await playInteractive();
    }
  }, [playbackState, pauseInteractive, playInteractive]);

  const stepForward = useCallback(async () => {
    let availableFrames = frames;
    if (availableFrames.length === 0) {
      availableFrames = await fetchTrace();
      if (availableFrames.length === 0) return;
      setCurrentStepIndex(0);
      applyFrame(availableFrames[0]);
      setPlaybackState('paused');
      return;
    }

    setPlaybackState('paused');
    if (currentStepIndex < availableFrames.length - 1) {
      const nextIdx = currentStepIndex + 1;
      setCurrentStepIndex(nextIdx);
      applyFrame(availableFrames[nextIdx]);
    }
  }, [frames, currentStepIndex, fetchTrace, applyFrame]);

  const stepBackward = useCallback(() => {
    if (frames.length === 0) return;
    setPlaybackState('paused');
    if (currentStepIndex > 0) {
      const prevIdx = currentStepIndex - 1;
      setCurrentStepIndex(prevIdx);
      applyFrame(frames[prevIdx]);
    }
  }, [frames, currentStepIndex, applyFrame]);

  const seekToStep = useCallback((index: number) => {
    if (frames.length === 0) return;
    const clamped = Math.max(0, Math.min(frames.length - 1, index));
    setCurrentStepIndex(clamped);
    applyFrame(frames[clamped]);
  }, [frames, applyFrame]);

  const resetPlayback = useCallback(() => {
    setPlaybackState('stopped');
    setCurrentStepIndex(0);
    if (frames.length > 0) {
      applyFrame(frames[0]);
    } else {
      resetToInitialState(false);
    }
  }, [frames, applyFrame, resetToInitialState]);

  const onNodesChange = useCallback((changes: NodeChange[]) => {
    setNodes((nds) => applyNodeChanges(changes, nds) as Node<ProcessNodeData>[]);
    const removedIds = changes
      .filter((c): c is { type: 'remove'; id: string } => c.type === 'remove')
      .map((c) => c.id);
    if (removedIds.length > 0) {
      setSelectedNode((prev) => (prev && removedIds.includes(prev.id) ? null : prev));
      resetToInitialState(false);
    }
  }, [resetToInitialState]);

  const onEdgesChange = useCallback((changes: EdgeChange[]) => {
    setEdges((eds) => applyEdgeChanges(changes, eds));
    if (changes.some((c) => c.type === 'remove')) {
      resetToInitialState(false);
    }
  }, [resetToInitialState]);

  const onConnect = useCallback((connection: Connection) => {
    if (!connection.source || !connection.target || connection.source === connection.target) {
      return;
    }
    setEdges((eds) => addEdge({ ...connection, animated: true }, eds));
    resetToInitialState(false);
  }, [resetToInitialState]);

  const removeNode = useCallback((nodeId: string) => {
    setNodes((nds) => nds.filter((n) => n.id !== nodeId));
    setEdges((eds) => eds.filter((e) => e.source !== nodeId && e.target !== nodeId));
    setSelectedNode((prev) => (prev?.id === nodeId ? null : prev));
    resetToInitialState(false);
  }, [resetToInitialState]);

  const removeEdge = useCallback((edgeId: string) => {
    setEdges((eds) => eds.filter((e) => e.id !== edgeId));
    resetToInitialState(false);
  }, [resetToInitialState]);

  const registerSpawnPositionGetter = useCallback((getter: () => { x: number; y: number }) => {
    spawnPositionGetterRef.current = getter;
  }, []);

  const addNode = useCallback((type: NodeType, position?: { x: number; y: number }) => {
    nodeCounterRef.current += 1;
    const seq = nodeCounterRef.current;
    const id = `${type}-${seq}`;
    const labels: Record<NodeType, string> = {
      source: 'Nowe źródło',
      queue: 'Nowy bufor',
      server: 'Nowe stanowisko',
      router: 'Nowy router',
      sink: 'Nowe ujście',
    };
    const symbols: Record<NodeType, string> = {
      source: 'Src',
      queue: 'Q',
      server: 'S',
      router: 'R',
      sink: 'Snk',
    };

    const currentNodes = nodesRef.current;
    const sameTypeCount = currentNodes.filter((n) => n.data.nodeType === type).length;
    let spawnPos = position ?? (spawnPositionGetterRef.current?.() ?? { x: 250, y: 150 });

    if (!position) {
      // Cascade offset if a block already occupies the viewport center
      for (let attempt = 0; attempt < 16; attempt++) {
        const overlaps = currentNodes.some(
          (n) => Math.abs(n.position.x - spawnPos.x) < 180 && Math.abs(n.position.y - spawnPos.y) < 90
        );
        if (!overlaps) break;
        spawnPos = { x: spawnPos.x + 48, y: spawnPos.y + 48 };
      }
    }

    const newNode: Node<ProcessNodeData> = {
      id,
      type,
      selected: true,
      position: spawnPos,
      data: {
        label: labels[type],
        formalSymbol: `${symbols[type]}${sameTypeCount + 1}`,
        nodeType: type,
        parameters: {
          distribution: { type: 'EXPONENTIAL', mean: 2.0 },
          capacity: type === 'queue' ? 5 : undefined,
          channelCount: type === 'server' ? 1 : undefined,
          policy: type === 'router' ? 'PROBABILISTIC' : undefined,
        },
      },
    };

    setNodes((nds) => [
      ...nds.map((n) => (n.selected ? { ...n, selected: false } : n)),
      newNode,
    ]);
    setSelectedNode(newNode);
    resetToInitialState(false);
  }, [resetToInitialState]);

  const updateNodeParameters = useCallback((nodeId: string, params: Partial<NodeParameters>) => {
    setNodes((nds) =>
      nds.map((node) => {
        if (node.id === nodeId) {
          const updatedParams = { ...node.data.parameters, ...params };
          const updatedNode = {
            ...node,
            data: clearNodeSimulationData({ ...node.data, parameters: updatedParams }),
          };
          if (selectedNode?.id === nodeId) {
            setSelectedNode(updatedNode);
          }
          return updatedNode;
        }
        return node;
      })
    );
    resetToInitialState(false);
  }, [selectedNode, resetToInitialState]);

  const runBatchSimulation = useCallback(async () => {
    resetToInitialState(true);
    setIsRunning(true);
    try {
      const payload: {
        model: ProcessModelExport;
        maxTime: number;
        seed: number | null;
      } = {
        model: buildProcessModelExport(nodesRef.current, edges),
        maxTime: horizonTime,
        seed: seed,
      };

      let res: Response;
      try {
        res = await fetch('/api/simulation/batch', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(payload),
        });
      } catch (networkErr) {
        throw new Error(
          'Błąd sieci: Brak połączenia z serwerem backendu na porcie 8080. Upewnij się, że uruchomiłeś backend poleceniem `mvn spring-boot:run` w katalogu /backend.'
        );
      }

      if (!res.ok) {
        const errorText = await res.text();
        if (res.status === 502 || res.status === 503 || res.status === 504 || (res.status === 500 && !errorText.trim().startsWith('{'))) {
          throw new Error(
            'Serwer backendu (port 8080) jest niedostępny lub wystąpił błąd proxy. Uruchom backend w terminalu: `cd backend && mvn spring-boot:run`.'
          );
        }
        throw new Error(`HTTP ${res.status}: ${errorText || res.statusText}`);
      }

      const result: SimulationResult = await res.json();
      if (!result.success) {
        alert('Błąd symulacji: ' + (result.message || 'Nieznany błąd walidacji modelu'));
        return;
      }
      setSimulationResult(result);

      // Decorate nodes with analytics results
      if (result.bottleneckAnalysis) {
        const primBottleneck = result.bottleneckAnalysis.primaryBottleneckNodeId;
        const roserMap = result.bottleneckAnalysis.roserBottleneckPercentages;
        const utilMap = result.bottleneckAnalysis.utilizationPercentages;
        const blockMap = result.bottleneckAnalysis.blockedPercentages;
        const qLengths = result.averageQueueLengths;

        setNodes((nds) =>
          nds.map((n) => {
            const isPrim = n.id === primBottleneck;
            return {
              ...n,
              data: {
                ...n.data,
                liveState: undefined,
                liveQueueLength: undefined,
                liveCompletedCount: undefined,
                isRecentlyActive: false,
                isBottleneck: isPrim,
                roserIndex: roserMap[n.id] ?? 0,
                utilization: utilMap[n.id] ?? undefined,
                blockedRate: blockMap[n.id] ?? undefined,
                queueLength: qLengths[n.id] ?? undefined,
              },
            };
          })
        );
      }
    } catch (err) {
      console.error('Simulation run failed:', err);
      alert('Błąd podczas uruchamiania symulacji: ' + err);
    } finally {
      setIsRunning(false);
    }
  }, [edges, horizonTime, seed, resetToInitialState]);

  const syncNodeCounterFromNodes = useCallback((nds: Node<ProcessNodeData>[]) => {
    let maxSuffix = nodeCounterRef.current;
    for (const n of nds) {
      const match = n.id.match(/-(\d+)$/);
      if (match) {
        const num = Number(match[1]);
        if (Number.isFinite(num) && num > maxSuffix) {
          maxSuffix = num;
        }
      }
    }
    nodeCounterRef.current = maxSuffix;
  }, []);

  const persistCurrentCustomSchema = useCallback(() => {
    if (activePresetRef.current !== 'empty') return;
    const snapshot = sanitizeSchemaForSave(nodesRef.current, edgesRef.current);
    customSchemaRef.current = snapshot;
    try {
      localStorage.setItem(CUSTOM_SCHEMA_STORAGE_KEY, JSON.stringify(snapshot));
    } catch {
      // Ignore storage quota errors
    }
  }, []);

  const loadPreset = useCallback((preset: PresetName) => {
    persistCurrentCustomSchema();
    setActivePreset(preset);
    setPresetLoadCount((c) => c + 1);
    setSelectedNode(null);
    setSimulationResult(null);
    setFrames([]);
    setCurrentFrame(null);
    setPlaybackState('stopped');
    setCurrentStepIndex(0);
    if (preset === 'empty') {
      const saved = customSchemaRef.current;
      syncNodeCounterFromNodes(saved.nodes);
      setNodes(saved.nodes.map((n) => ({ ...n, data: clearNodeSimulationData(n.data) })));
      setEdges(saved.edges.map((e) => ({ ...e, animated: true, style: undefined })));
    } else if (preset === 'three-station') {
      setNodes(DEFAULT_NODES);
      setEdges(DEFAULT_EDGES);
    } else if (preset === 'mm1') {
      const mm1Nodes: Node<ProcessNodeData>[] = [
        {
          id: 'src-mm1',
          type: 'source',
          position: { x: 100, y: 200 },
          data: {
            label: 'Źródło Poissona (λ=0.5)',
            nodeType: 'source',
            parameters: { distribution: { type: 'EXPONENTIAL', mean: 2.0 } },
          },
        },
        {
          id: 'q-mm1',
          type: 'queue',
          position: { x: 380, y: 200 },
          data: {
            label: 'Kolejka M/M/1',
            nodeType: 'queue',
            parameters: { capacity: 100000, discipline: 'FIFO' },
          },
        },
        {
          id: 'srv-mm1',
          type: 'server',
          position: { x: 650, y: 200 },
          data: {
            label: 'Stanowisko (μ=1.0)',
            nodeType: 'server',
            parameters: { channelCount: 1, distribution: { type: 'EXPONENTIAL', mean: 1.0 } },
          },
        },
        {
          id: 'snk-mm1',
          type: 'sink',
          position: { x: 920, y: 200 },
          data: {
            label: 'Ujście',
            nodeType: 'sink',
            parameters: {},
          },
        },
      ];
      const mm1Edges: Edge[] = [
        { id: 'e1', source: 'src-mm1', target: 'q-mm1', animated: true },
        { id: 'e2', source: 'q-mm1', target: 'srv-mm1', animated: true },
        { id: 'e3', source: 'srv-mm1', target: 'snk-mm1', animated: true },
      ];
      setNodes(mm1Nodes);
      setEdges(mm1Edges);
    }
  }, [persistCurrentCustomSchema, syncNodeCounterFromNodes]);

  const renameSchema = useCallback((preset: PresetName, newName: string) => {
    const trimmed = newName.trim();
    const finalName = trimmed || DEFAULT_SCHEMA_NAMES[preset];
    setSchemaNames((prev) => {
      const next = { ...prev, [preset]: finalName };
      try {
        localStorage.setItem(SCHEMA_NAMES_STORAGE_KEY, JSON.stringify(next));
      } catch {
        // Ignore storage quota errors
      }
      return next;
    });
  }, []);

  const createNewSchema = useCallback(() => {
    const emptySchema: SavedSchema = { nodes: [], edges: [] };
    customSchemaRef.current = emptySchema;
    try {
      localStorage.setItem(CUSTOM_SCHEMA_STORAGE_KEY, JSON.stringify(emptySchema));
    } catch {
      // Ignore storage quota errors
    }
    renameSchema('empty', DEFAULT_SCHEMA_NAMES.empty);
    setActivePreset('empty');
    setPresetLoadCount((c) => c + 1);
    setSelectedNode(null);
    setSimulationResult(null);
    setFrames([]);
    setCurrentFrame(null);
    setPlaybackState('stopped');
    setCurrentStepIndex(0);
    setNodes([]);
    setEdges([]);
  }, [renameSchema]);

  const exportModelJson = useCallback(() => {
    const modelName = schemaNames[activePreset] || DEFAULT_SCHEMA_NAMES[activePreset];
    const exported = buildProcessModelExport(nodesRef.current, edgesRef.current, modelName);
    downloadJsonFile(`schemat_des_${Date.now()}.json`, exported);
  }, [activePreset, schemaNames]);

  const importModelJson = useCallback(async (file: File) => {
    try {
      const rawText = await file.text();
      const parsed = JSON.parse(rawText) as Record<string, unknown>;
      const rawModel = (
        parsed?.model && typeof parsed.model === 'object' ? parsed.model : parsed
      ) as Record<string, unknown>;

      if (!Array.isArray(rawModel?.nodes) || !Array.isArray(rawModel?.edges)) {
        throw new Error('Plik JSON musi zawierać tablice "nodes" oraz "edges" (format ProcessModelDto).');
      }
      if (rawModel.nodes.length === 0) {
        throw new Error('Importowany schemat musi zawierać co najmniej jeden węzeł.');
      }

      const typeCounts: Record<NodeType, number> = {
        source: 0,
        queue: 0,
        server: 0,
        router: 0,
        sink: 0,
      };

      const importedNodes: Node<ProcessNodeData>[] = rawModel.nodes.map((entry, idx) => {
        if (!entry || typeof entry !== 'object') {
          throw new Error(`Nieprawidłowy obiekt węzła na pozycji ${idx}.`);
        }
        const raw = entry as Record<string, unknown>;
        const dataObj = (raw.data && typeof raw.data === 'object' ? raw.data : null) as Record<string, unknown> | null;
        const rawType = String(dataObj?.nodeType ?? raw.type ?? '').toLowerCase() as NodeType;
        if (!VALID_NODE_TYPES.has(rawType)) {
          throw new Error(`Nieobsługiwany typ węzła "${String(raw.type ?? '')}".`);
        }

        typeCounts[rawType] += 1;
        const nodeId = typeof raw.id === 'string' && raw.id.trim() ? raw.id.trim() : `${rawType}-${idx + 1}`;
        const label =
          typeof raw.name === 'string' && raw.name.trim()
            ? raw.name
            : typeof dataObj?.label === 'string' && dataObj.label.trim()
            ? dataObj.label
            : `${NODE_SYMBOL_PREFIX[rawType]}${typeCounts[rawType]}`;
        const formalSymbol =
          typeof dataObj?.formalSymbol === 'string' && dataObj.formalSymbol.trim()
            ? dataObj.formalSymbol
            : `${NODE_SYMBOL_PREFIX[rawType]}${typeCounts[rawType]}`;

        const posObj = (raw.position && typeof raw.position === 'object' ? raw.position : null) as Record<string, unknown> | null;
        const posX = typeof posObj?.x === 'number' && Number.isFinite(posObj.x) ? posObj.x : 120 + idx * 240;
        const posY = typeof posObj?.y === 'number' && Number.isFinite(posObj.y) ? posObj.y : 200;

        const params = normalizeImportedParameters(dataObj?.parameters ?? raw.parameters);

        return {
          id: nodeId,
          type: rawType,
          position: { x: posX, y: posY },
          data: clearNodeSimulationData({
            label,
            formalSymbol,
            nodeType: rawType,
            parameters: params,
          }),
        };
      });

      const nodeIds = new Set(importedNodes.map((n) => n.id));
      const importedEdges: Edge[] = rawModel.edges
        .filter((entry): entry is Record<string, unknown> => Boolean(entry && typeof entry === 'object'))
        .filter((e) => nodeIds.has(String(e.source ?? '')) && nodeIds.has(String(e.target ?? '')))
        .map((e, idx) => ({
          id: typeof e.id === 'string' && e.id.trim() ? e.id : `e-imp-${idx + 1}`,
          source: String(e.source),
          target: String(e.target),
          animated: true,
        }));

      const importedName = typeof rawModel.name === 'string' && rawModel.name.trim()
        ? rawModel.name.trim()
        : file.name.replace(/\.json$/i, '') || DEFAULT_SCHEMA_NAMES.empty;

      const snapshot = sanitizeSchemaForSave(importedNodes, importedEdges);
      customSchemaRef.current = snapshot;
      try {
        localStorage.setItem(CUSTOM_SCHEMA_STORAGE_KEY, JSON.stringify(snapshot));
      } catch {
        // Ignore storage quota errors
      }

      syncNodeCounterFromNodes(importedNodes);
      renameSchema('empty', importedName);
      setActivePreset('empty');
      setPresetLoadCount((c) => c + 1);
      setSelectedNode(null);
      setSimulationResult(null);
      setFrames([]);
      setCurrentFrame(null);
      setPlaybackState('stopped');
      setCurrentStepIndex(0);
      setNodes(importedNodes);
      setEdges(importedEdges);
    } catch (err) {
      const msg = err instanceof Error ? err.message : String(err);
      alert('Błąd importu pliku JSON: ' + msg);
    }
  }, [renameSchema, syncNodeCounterFromNodes]);

  const generateLatexTable = useCallback((): string => {
    if (!simulationResult) return '% [Wskazówka] Uruchom symulację, aby wygenerować tabelę LaTeX.';

    const { simulationTime, totalCompletedEntities, throughput, averageLeadTime, averageWaitTime, bottleneckAnalysis } = simulationResult;
    const servers = nodes.filter(n => n.data.nodeType === 'server');

    let table = `% =========================================================================\n`;
    table += `% Tabela z wynikami weryfikacji modelu symulacyjnego\n`;
    table += `% =========================================================================\n`;
    table += `\\begin{table}[htbp]\n`;
    table += `\\centering\n`;
    table += `\\caption{Zestawienie parametrów operacyjnych oraz wskaźników metody Rosera ($T_{\\text{sim}} = ${simulationTime.toFixed(0)}\\text{ s}$)}\n`;
    table += `\\label{tab:wyniki_symulacji_des}\n`;
    table += `\\small\n`;
    table += `\\begin{tabular}{|l|c|c|c|c|c|}\n`;
    table += `\\hline\n`;
    table += `\\textbf{Stanowisko ($S_i$)} & \\textbf{Obsługa $E[T_s]$} & \\textbf{Utylizacja $\\rho$} & \\textbf{Blokada BAS $b$} & \\textbf{Głód $s$} & \\textbf{Indeks Rosera $\\beta$} \\\\ \\hline\n`;

    servers.forEach(srv => {
      const id = srv.id;
      const label = srv.data.formalSymbol || srv.data.label;
      const mean = srv.data.parameters?.distribution?.mean ?? 1.0;
      const u = bottleneckAnalysis?.utilizationPercentages[id]?.toFixed(1) ?? '0.0';
      const b = bottleneckAnalysis?.blockedPercentages[id]?.toFixed(1) ?? '0.0';
      const s = bottleneckAnalysis?.starvedPercentages[id]?.toFixed(1) ?? '0.0';
      const r = bottleneckAnalysis?.roserBottleneckPercentages[id]?.toFixed(1) ?? '0.0';
      const isBn = bottleneckAnalysis?.primaryBottleneckNodeId === id;
      const mark = isBn ? ' \\textbf{(*)}' : '';
      table += `${label}${mark} & ${mean.toFixed(2)}\\text{ s} & ${u}\\% & ${b}\\% & ${s}\\% & ${r}\\% \\\\ \\hline\n`;
    });

    table += `\\end{tabular}\n`;
    table += `\\vspace{0.3cm}\n`;
    table += `\\begin{tabular}{ll}\n`;
    table += `\\small \\textbf{Przepustowość systemowa $\\lambda_{\\text{out}}$:} & \\small ${throughput.toFixed(4)}\\text{ szt./s} \\\\\n`;
    table += `\\small \\textbf{Średni czas w systemie $\\overline{W}$ (Lead Time):} & \\small ${averageLeadTime.toFixed(2)}\\text{ s} \\\\\n`;
    table += `\\small \\textbf{Średni czas oczekiwania w kolejkach $\\overline{W}_q$:} & \\small ${averageWaitTime.toFixed(2)}\\text{ s} \\\\\n`;
    table += `\\small \\textbf{Liczba ukończonych jednostek $N_{\\text{exit}}$:} & \\small ${totalCompletedEntities} \\\\\n`;
    table += `\\small \\textbf{Wąskie gardło (kryterium najdłuższego stanu aktywnego):} & \\small \\textbf{${bottleneckAnalysis?.primaryBottleneckNodeId ?? 'Brak'}} \\\\\n`;
    table += `\\end{tabular}\n`;
    table += `\\end{table}\n`;
    return table;
  }, [simulationResult, nodes]);

  const exportResultsJson = useCallback(() => {
    if (!simulationResult) {
      alert('Brak wyników symulacji do eksportu. Uruchom najpierw symulację.');
      return;
    }
    const modelName = schemaNames[activePreset] || DEFAULT_SCHEMA_NAMES[activePreset];
    const exportPayload = {
      exportedAt: new Date().toISOString(),
      schemaName: modelName,
      mode,
      horizonTime,
      seed,
      model: buildProcessModelExport(nodesRef.current, edgesRef.current, modelName),
      result: simulationResult,
      ...(frames.length > 0 ? { traceFrames: frames } : {}),
    };
    downloadJsonFile(`wyniki_symulacji_des_${Date.now()}.json`, exportPayload);
  }, [simulationResult, schemaNames, activePreset, mode, horizonTime, seed, frames]);

  const exportTraceCsv = useCallback(() => {
    if (frames.length === 0) {
      alert('Brak zarejestrowanego śladu zdarzeń. Uruchom najpierw tryb krokowy.');
      return;
    }
    let csv = 'Krok;Czas_Sim_s;Typ_Zdarzenia;Wezel;Aktywna_Krawedz;Ukonczone_Jednostki\n';
    frames.forEach(f => {
      const desc = (f.lastEventDescription || '').replace(/;/g, ',');
      csv += `${f.stepIndex};${f.currentTime.toFixed(4)};"${desc}";${f.activeNodeId || ''};${f.activeEdgeId || ''};${f.completedEntities}\n`;
    });
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `slad_symulacji_des_${Date.now()}.csv`);
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
  }, [frames]);

  return (
    <SimulationContext.Provider
      value={{
        nodes,
        edges,
        selectedNode,
        simulationResult,
        isRunning,
        horizonTime,
        seed,
        academicTheme,
        setHorizonTime: setHorizonTimeAndReset,
        setSeed: setSeedAndReset,
        onNodesChange,
        onEdgesChange,
        onConnect,
        setSelectedNode,
        addNode,
        registerSpawnPositionGetter,
        removeNode,
        removeEdge,
        updateNodeParameters,
        runBatchSimulation,
        activePreset,
        presetLoadCount,
        schemaNames,
        renameSchema,
        loadPreset,
        createNewSchema,
        exportModelJson,
        importModelJson,
        generateLatexTable,
        exportResultsJson,
        exportTraceCsv,

        mode,
        setMode,
        playbackState,
        currentStepIndex,
        currentFrame,
        frames,
        playbackSpeed,
        setPlaybackSpeed,
        playInteractive,
        pauseInteractive,
        togglePlayPause,
        stepForward,
        stepBackward,
        seekToStep,
        resetPlayback,
      }}
    >
      {children}
    </SimulationContext.Provider>
  );
};

export const useSimulation = () => {
  const context = useContext(SimulationContext);
  if (!context) {
    throw new Error('useSimulation must be used within SimulationProvider');
  }
  return context;
};
