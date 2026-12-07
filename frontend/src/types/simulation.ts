export type NodeType = 'source' | 'queue' | 'server' | 'router' | 'sink';

export type DistributionType = 'CONSTANT' | 'EXPONENTIAL' | 'ERLANG' | 'NORMAL' | 'TRIANGULAR' | 'UNIFORM';

export type AcademicTheme = 'academic-light' | 'academic-dark';

export interface DistributionConfig {
  type: DistributionType;
  mean?: number;
  rate?: number;
  shape?: number;
  stdDev?: number;
  min?: number;
  mode?: number;
  max?: number;
  value?: number;
}

export interface NodeParameters {
  distribution?: DistributionConfig;
  capacity?: number;
  discipline?: 'FIFO' | 'LIFO' | 'PRIORITY';
  channelCount?: number;
  policy?: 'PROBABILISTIC' | 'SHORTEST_QUEUE' | 'ROUND_ROBIN';
  maxEntities?: number;
}

export interface ProcessNodeData extends Record<string, unknown> {
  label: string;
  formalSymbol?: string; // np. S₁, Q₁, Src₁, Snk₁
  nodeType: NodeType;
  parameters: NodeParameters;
  isBottleneck?: boolean;
  roserIndex?: number;
  utilization?: number;
  blockedRate?: number;
  starvedRate?: number;
  queueLength?: number;
  liveState?: 'IDLE' | 'PROCESSING' | 'BLOCKED' | 'STARVED';
  liveQueueLength?: number;
  liveCompletedCount?: number;
  isRecentlyActive?: boolean;
}

export interface SimulationStepFrame {
  stepIndex: number;
  currentTime: number;
  completedEntities: number;
  eventsProcessed: number;
  serverStates: Record<string, 'IDLE' | 'PROCESSING' | 'BLOCKED' | 'STARVED'>;
  queueLengths: Record<string, number>;
  queueCapacities: Record<string, number>;
  lastEventDescription: string;
  activeEdgeId: string | null;
  activeNodeId: string | null;
}

export interface SimulationTraceResult {
  frames: SimulationStepFrame[];
  finalResult: SimulationResult;
  success: boolean;
  message: string;
}

export interface BottleneckAnalysis {
  primaryBottleneckNodeId: string | null;
  primaryBottleneckPercentage: number;
  roserBottleneckPercentages: Record<string, number>;
  utilizationPercentages: Record<string, number>;
  blockedPercentages: Record<string, number>;
  starvedPercentages: Record<string, number>;
  analysisSummary: string;
}

export interface SimulationResult {
  simulationTime: number;
  totalCompletedEntities: number;
  throughput: number;
  averageLeadTime: number;
  averageWaitTime: number;
  totalEventsProcessed: number;
  averageQueueLengths: Record<string, number>;
  averageWaitTimesByQueue: Record<string, number>;
  bottleneckAnalysis: BottleneckAnalysis | null;
  success: boolean;
  message: string;
}

export interface ProcessModelExport {
  id: string;
  name: string;
  nodes: Array<{
    id: string;
    type: string;
    name: string;
    position: { x: number; y: number };
    parameters: Record<string, unknown>;
  }>;
  edges: Array<{
    id: string;
    source: string;
    target: string;
    probability: number;
  }>;
}
