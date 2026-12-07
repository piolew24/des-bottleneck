import React from 'react';
import { SimulationProvider, useSimulation } from './context/SimulationContext';
import { Toolbar } from './components/toolbar/Toolbar';
import { ProcessCanvas } from './components/canvas/ProcessCanvas';
import { NodeInspector } from './components/inspector/NodeInspector';
import { AnalyticsDashboard } from './components/dashboard/AnalyticsDashboard';
import { SimulationPlayerBar } from './components/player/SimulationPlayerBar';

const AppLayout: React.FC = () => {
  const { academicTheme } = useSimulation();
  const isLight = academicTheme === 'academic-light';

  return (
    <div
      className={`flex flex-col h-screen w-screen overflow-hidden font-sans select-none transition-colors duration-200 ${
        isLight ? 'bg-slate-100 text-slate-900' : 'bg-slate-950 text-slate-100'
      }`}
    >
      <Toolbar />
      <SimulationPlayerBar />
      <div className="flex-1 flex overflow-hidden relative">
        <ProcessCanvas />
        <NodeInspector />
      </div>
      <AnalyticsDashboard />
    </div>
  );
};

export const App: React.FC = () => {
  return (
    <SimulationProvider>
      <AppLayout />
    </SimulationProvider>
  );
};

export default App;
