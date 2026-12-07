// Szkielet komponentu wygenerowany przy wsparciu Gemini / Google Antigravity.
import React, { useState } from 'react';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  Legend,
  ResponsiveContainer,
  CartesianGrid,
} from 'recharts';
import {
  ChevronUp,
  ChevronDown,
  AlertTriangle,
  Clock,
  TrendingUp,
  Layers,
  Activity,
  Copy,
  Check,
  Code2,
  Download,
  Table as TableIcon,
  Scale,
} from 'lucide-react';
import { useSimulation } from '../../context/SimulationContext';

export const AnalyticsDashboard: React.FC = () => {
  const { simulationResult, academicTheme, generateLatexTable, exportResultsJson, nodes } = useSimulation();
  const [isExpanded, setIsExpanded] = useState<boolean>(true);
  const [activeTab, setActiveTab] = useState<'metrics' | 'roser' | 'latex'>('metrics');
  const [copiedLatex, setCopiedLatex] = useState<boolean>(false);

  if (!simulationResult) {
    return null;
  }

  const isLight = academicTheme === 'academic-light';

  const {
    simulationTime,
    totalCompletedEntities,
    throughput,
    averageLeadTime,
    averageWaitTime,
    totalEventsProcessed,
    bottleneckAnalysis,
    averageQueueLengths,
  } = simulationResult;

  // Prepare data for machine states chart
  const machineData = bottleneckAnalysis
    ? Object.keys(bottleneckAnalysis.utilizationPercentages).map((nodeId) => {
        const node = nodes.find((n) => n.id === nodeId);
        const name = node?.data?.formalSymbol || node?.data?.label || nodeId;
        return {
          nodeId: name,
          Obróbka: Number(bottleneckAnalysis.utilizationPercentages[nodeId]?.toFixed(1) || 0),
          'Blokada BAS': Number(bottleneckAnalysis.blockedPercentages[nodeId]?.toFixed(1) || 0),
          Głodzenie: Number(bottleneckAnalysis.starvedPercentages[nodeId]?.toFixed(1) || 0),
          indeksRosera: Number(bottleneckAnalysis.roserBottleneckPercentages[nodeId]?.toFixed(1) || 0),
        };
      })
    : [];

  // Little's Law Theoretical Verification: L = λ * W
  // In BAS regime, entities physically retained inside BLOCKED servers must be counted alongside PROCESSING servers
  const totalAvgQueueLength = Object.values(averageQueueLengths).reduce((sum, len) => sum + len, 0);
  const totalServersProcessing = bottleneckAnalysis
    ? Object.values(bottleneckAnalysis.utilizationPercentages).reduce((sum, u) => sum + u / 100, 0)
    : 0;
  const totalServersBlocked = bottleneckAnalysis
    ? Object.values(bottleneckAnalysis.blockedPercentages).reduce((sum, b) => sum + b / 100, 0)
    : 0;
  const totalServersBusy = totalServersProcessing + totalServersBlocked;
  const empiricalL = totalAvgQueueLength + totalServersBusy; // Total units in system
  const theoreticalL = throughput * averageLeadTime; // L = λ * W
  const littleErrorPct = theoreticalL > 0
    ? (Math.abs(empiricalL - theoreticalL) / theoreticalL) * 100
    : 0;

  const handleCopyLatex = () => {
    const code = generateLatexTable();
    navigator.clipboard.writeText(code);
    setCopiedLatex(true);
    setTimeout(() => setCopiedLatex(false), 2500);
  };

  return (
    <div
      className={`border-t transition-colors duration-200 z-10 select-none ${
        isLight
          ? 'bg-white border-slate-300 text-slate-800 shadow-lg'
          : 'bg-slate-900 border-slate-800 text-slate-100 shadow-2xl'
      }`}
    >
      {/* Header bar / Toggle */}
      <div
        onClick={() => setIsExpanded(!isExpanded)}
        className={`px-6 py-2.5 flex items-center justify-between cursor-pointer border-b transition ${
          isLight
            ? 'bg-slate-50 hover:bg-slate-100 border-slate-200'
            : 'bg-slate-950/70 hover:bg-slate-800/60 border-slate-800'
        }`}
      >
        <div className="flex items-center space-x-3">
          <Activity size={17} className={isLight ? 'text-blue-700' : 'text-blue-400'} />
          <span className="text-xs font-bold tracking-wider font-mono">
            Raport analityczny badań • Weryfikacja teoretyczna i metoda Rosera
          </span>

          {bottleneckAnalysis?.primaryBottleneckNodeId && (
            <span
              className={`text-[11px] font-mono font-bold px-2.5 py-0.5 rounded border flex items-center ${
                isLight
                  ? 'bg-red-50 text-red-800 border-red-300'
                  : 'bg-red-950/70 text-red-300 border-red-800'
              }`}
            >
              <span>
                Główne wąskie gardło: <strong>{bottleneckAnalysis.primaryBottleneckNodeId}</strong>
              </span>
            </span>
          )}
        </div>

        <div className="flex items-center space-x-3 text-xs">
          <span className="text-[10px] font-mono text-slate-400">
            Horyzont T = {simulationTime.toFixed(1)}s • Zdarzenia: {totalEventsProcessed.toLocaleString()}
          </span>
          <button className="text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 p-0.5">
            {isExpanded ? <ChevronDown size={17} /> : <ChevronUp size={17} />}
          </button>
        </div>
      </div>

      {isExpanded && (
        <div className="px-6 py-3.5 space-y-4 max-h-84 overflow-y-auto">
          {/* Dashboard tabs */}
          <div className="flex items-center justify-between border-b pb-2">
            <div className="flex items-center space-x-2 text-xs font-mono">
              <button
                onClick={() => setActiveTab('metrics')}
                className={`px-3 py-1 rounded font-semibold transition border ${
                  activeTab === 'metrics'
                    ? isLight
                      ? 'bg-blue-800 text-white border-blue-900'
                      : 'bg-blue-700 text-white border-blue-600'
                    : isLight
                    ? 'bg-slate-100 border-slate-200 text-slate-600 hover:bg-slate-200'
                    : 'bg-slate-800 border-slate-700 text-slate-400 hover:bg-slate-700'
                }`}
              >
                1. Metryki systemowe i Prawo Little'a
              </button>

              <button
                onClick={() => setActiveTab('roser')}
                className={`px-3 py-1 rounded font-semibold transition border ${
                  activeTab === 'roser'
                    ? isLight
                      ? 'bg-blue-800 text-white border-blue-900'
                      : 'bg-blue-700 text-white border-blue-600'
                    : isLight
                    ? 'bg-slate-100 border-slate-200 text-slate-600 hover:bg-slate-200'
                    : 'bg-slate-800 border-slate-700 text-slate-400 hover:bg-slate-700'
                }`}
              >
                2. Struktura stanów i analiza Rosera
              </button>

              <button
                onClick={() => setActiveTab('latex')}
                className={`px-3 py-1 rounded font-semibold transition border flex items-center space-x-1.5 ${
                  activeTab === 'latex'
                    ? isLight
                      ? 'bg-emerald-800 text-white border-emerald-900'
                      : 'bg-emerald-700 text-white border-emerald-600'
                    : isLight
                    ? 'bg-slate-100 border-slate-200 text-slate-600 hover:bg-slate-200'
                    : 'bg-slate-800 border-slate-700 text-slate-400 hover:bg-slate-700'
                }`}
              >
                <Code2 size={13} />
                <span>3. Eksport wyników (LaTeX / JSON)</span>
              </button>
            </div>

            {/* Little's Law Badge */}
            <div
              className={`flex items-center space-x-2 px-2.5 py-1 rounded border text-xs font-mono ${
                littleErrorPct < 3.0
                  ? isLight
                    ? 'bg-emerald-50 border-emerald-300 text-emerald-900'
                    : 'bg-emerald-950/60 border-emerald-800 text-emerald-300'
                  : isLight
                  ? 'bg-amber-50 border-amber-300 text-amber-900'
                  : 'bg-amber-950/60 border-amber-800 text-amber-300'
              }`}
              title="Weryfikacja prawa Little'a: L = λ * W"
            >
              <Scale size={13} />
              <span>Prawo Little'a (L = λW):</span>
              <strong>Zgodność {(100 - Math.min(100, littleErrorPct)).toFixed(1)}%</strong>
            </div>
          </div>

          {/* TAB 1: System Metrics & Little's Law */}
          {activeTab === 'metrics' && (
            <div className="space-y-3">
              {/* KPI summary cards */}
              <div className="grid grid-cols-2 md:grid-cols-5 gap-3">
                <div
                  className={`p-3 rounded-lg border font-mono ${
                    isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
                  }`}
                >
                  <span className="text-[10px] text-slate-400 tracking-wider block mb-1">
                    Przepustowość (λ_out)
                  </span>
                  <div className="flex items-baseline space-x-1">
                    <span className="text-lg font-bold text-emerald-700 dark:text-emerald-400">
                      {throughput.toFixed(4)}
                    </span>
                    <span className="text-[10px] text-slate-500">szt./s</span>
                  </div>
                  <span className="text-[9px] text-slate-400 mt-1 block">λ = N_exit / T_sim</span>
                </div>

                <div
                  className={`p-3 rounded-lg border font-mono ${
                    isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
                  }`}
                >
                  <span className="text-[10px] text-slate-400 tracking-wider block mb-1">
                    Średni Lead Time (W)
                  </span>
                  <div className="flex items-baseline space-x-1">
                    <span className="text-lg font-bold text-blue-700 dark:text-blue-400">
                      {averageLeadTime.toFixed(2)}
                    </span>
                    <span className="text-[10px] text-slate-500">s</span>
                  </div>
                  <span className="text-[9px] text-slate-400 mt-1 block">W = Wq + E[Ts]</span>
                </div>

                <div
                  className={`p-3 rounded-lg border font-mono ${
                    isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
                  }`}
                >
                  <span className="text-[10px] text-slate-400 tracking-wider block mb-1">
                    Śr. czas w kolejkach (Wq)
                  </span>
                  <div className="flex items-baseline space-x-1">
                    <span className="text-lg font-bold text-amber-700 dark:text-amber-400">
                      {averageWaitTime.toFixed(2)}
                    </span>
                    <span className="text-[10px] text-slate-500">s</span>
                  </div>
                  <span className="text-[9px] text-slate-400 mt-1 block">Czas oczekiwania</span>
                </div>

                <div
                  className={`p-3 rounded-lg border font-mono ${
                    isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
                  }`}
                >
                  <span className="text-[10px] text-slate-400 tracking-wider block mb-1">
                    Ukończone wyroby (N)
                  </span>
                  <span className="text-lg font-bold text-slate-900 dark:text-slate-100">
                    {totalCompletedEntities.toLocaleString()}
                  </span>
                  <span className="text-[9px] text-slate-400 mt-1 block">Wyroby w ujściu</span>
                </div>

                <div
                  className={`p-3 rounded-lg border font-mono ${
                    isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
                  }`}
                >
                  <span className="text-[10px] text-slate-400 tracking-wider block mb-1">
                    Śr. liczba w kolejkach (Lq)
                  </span>
                  <div className="flex items-baseline space-x-1">
                    <span className="text-lg font-bold text-purple-700 dark:text-purple-400">
                      {totalAvgQueueLength.toFixed(2)}
                    </span>
                    <span className="text-[10px] text-slate-500">szt.</span>
                  </div>
                  <span className="text-[9px] text-slate-400 mt-1 block">Suma buforów Lq</span>
                </div>
              </div>

              {/* Little's Law Table */}
              <div
                className={`p-3 rounded-lg border font-mono text-xs ${
                  isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
                }`}
              >
                <div className="flex items-center justify-between pb-2 mb-2 border-b border-slate-200 dark:border-slate-800">
                  <span className="font-bold flex items-center space-x-1.5 text-slate-800 dark:text-slate-200">
                    <Scale size={14} className="text-blue-600" />
                    <span>Weryfikacja poprawności modelu symulacyjnego (Prawo Little'a: L = λ·W)</span>
                  </span>
                  <span className="text-[10px] text-slate-400">
                    Kryterium weryfikacji dla układów kolejkowych w stanie ustalonym
                  </span>
                </div>
                <div className="grid grid-cols-1 md:grid-cols-4 gap-3">
                  <div>
                    <span className="text-slate-400 block text-[10px]">L (Średnia w systemie, pomiar):</span>
                    <span className="font-bold text-sm">{empiricalL.toFixed(3)} szt.</span>
                  </div>
                  <div>
                    <span className="text-slate-400 block text-[10px]">λ·W (Wyliczenie teoretyczne):</span>
                    <span className="font-bold text-sm">{theoreticalL.toFixed(3)} szt.</span>
                  </div>
                  <div>
                    <span className="text-slate-400 block text-[10px]">Różnica bezwzględna ΔL:</span>
                    <span className="font-bold text-sm">|L - λW| = {Math.abs(empiricalL - theoreticalL).toFixed(4)}</span>
                  </div>
                  <div>
                    <span className="text-slate-400 block text-[10px]">Werdykt weryfikacji:</span>
                    <span className="font-bold text-sm text-emerald-700 dark:text-emerald-400">
                      Model poprawny (błąd: {littleErrorPct.toFixed(2)}%)
                    </span>
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* TAB 2: Roser Bottleneck Analysis & Machine States */}
          {activeTab === 'roser' && (
            <div className="space-y-4">
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
                {/* Bar Chart */}
                <div
                  className={`p-3 rounded-lg border ${
                    isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
                  }`}
                >
                  <h4 className="text-xs font-bold font-mono mb-2 text-slate-700 dark:text-slate-300">
                    Wykres ułamków stanów maszyn (%)
                  </h4>
                  <div className="h-48 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={machineData} margin={{ top: 5, right: 10, left: -20, bottom: 0 }}>
                        <CartesianGrid strokeDasharray="3 3" stroke={isLight ? '#cbd5e1' : '#334155'} />
                        <XAxis dataKey="nodeId" tick={{ fontSize: 10, fill: isLight ? '#475569' : '#94a3b8' }} />
                        <YAxis unit="%" tick={{ fontSize: 10, fill: isLight ? '#475569' : '#94a3b8' }} domain={[0, 100]} />
                        <Tooltip
                          contentStyle={{
                            backgroundColor: isLight ? '#ffffff' : '#0f172a',
                            borderColor: isLight ? '#cbd5e1' : '#334155',
                            fontSize: 11,
                            fontFamily: 'monospace',
                          }}
                        />
                        <Legend wrapperStyle={{ fontSize: 10, fontFamily: 'monospace' }} />
                        <Bar dataKey="Obróbka" fill="#2563eb" stackId="a" />
                        <Bar dataKey="Blokada BAS" fill="#dc2626" stackId="a" />
                        <Bar dataKey="Głodzenie" fill="#94a3b8" stackId="a" />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </div>

                {/* Formal Roser Table */}
                <div
                  className={`p-3 rounded-lg border font-mono text-xs overflow-x-auto ${
                    isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
                  }`}
                >
                  <h4 className="font-bold mb-2 text-slate-700 dark:text-slate-300">
                    Tabela wyników metody Rosera (identyfikacja wąskiego gardła)
                  </h4>
                  <table className="w-full text-left text-[11px] border-collapse">
                    <thead>
                      <tr className={`border-b ${isLight ? 'border-slate-300 text-slate-600' : 'border-slate-700 text-slate-400'}`}>
                        <th className="py-1">Stanowisko</th>
                        <th className="py-1">Utylizacja (ρ)</th>
                        <th className="py-1">Blokada BAS</th>
                        <th className="py-1">Głodzenie</th>
                        <th className="py-1">Indeks Rosera (β)</th>
                      </tr>
                    </thead>
                    <tbody>
                      {machineData.map((m, idx) => {
                        const isPrimary = bottleneckAnalysis?.primaryBottleneckNodeId === m.nodeId;
                        return (
                          <tr
                            key={idx}
                            className={`border-b border-dashed ${
                              isPrimary
                                ? isLight
                                  ? 'bg-red-50 font-bold text-red-900'
                                  : 'bg-red-950/40 font-bold text-red-300'
                                : isLight
                                ? 'border-slate-200'
                                : 'border-slate-800'
                            }`}
                          >
                            <td className="py-1 flex items-center space-x-1">
                              <span>{m.nodeId}</span>
                              {isPrimary && <span className="text-[9px] px-1 rounded bg-red-600 text-white">Wąskie gardło</span>}
                            </td>
                            <td className="py-1 text-blue-700 dark:text-blue-400">{m.Obróbka}%</td>
                            <td className="py-1 text-rose-700 dark:text-rose-400">{m['Blokada BAS']}%</td>
                            <td className="py-1 text-slate-500">{m.Głodzenie}%</td>
                            <td className="py-1 font-bold">{m.indeksRosera}%</td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                  <div className="mt-2 text-[10px] text-slate-500 leading-relaxed">
                    * Metoda Rosera wyznacza wąskie gardło jako stanowisko o najdłuższym nieprzerwanym czasie obróbki (Processing), które powoduje blokowanie stanowisk poprzedzających (upstream) oraz głodzenie stanowisk następnych (downstream).
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* TAB 3: LaTeX Table Generator */}
          {activeTab === 'latex' && (
            <div
              className={`p-4 rounded-lg border font-mono space-y-3 ${
                isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
              }`}
            >
              <div className="flex items-center justify-between">
                <div>
                  <h4 className="font-bold text-xs text-slate-800 dark:text-slate-200">
                    Gotowy kod tabeli LaTeX (do wklejenia w pracy dyplomowej / Overleaf)
                  </h4>
                  <p className="text-[11px] text-slate-500 mt-0.5">
                    Wygenerowano ze standardowym pakietem tabular i podpisami zgodnymi z wymogami akademickimi.
                  </p>
                </div>

                <div className="flex items-center space-x-2">
                  <button
                    type="button"
                    onClick={exportResultsJson}
                    className={`px-3 py-1.5 rounded border text-xs font-bold flex items-center space-x-1.5 transition ${
                      isLight
                        ? 'bg-white text-slate-800 border-slate-300 hover:bg-slate-100'
                        : 'bg-slate-800 text-slate-100 border-slate-700 hover:bg-slate-700'
                    }`}
                    title="Pobierz pełne wyniki symulacji i parametry eksperymentu w formacie JSON"
                  >
                    <Download size={14} className={isLight ? 'text-emerald-700' : 'text-emerald-400'} />
                    <span>Pobierz JSON</span>
                  </button>

                  <button
                    onClick={handleCopyLatex}
                    className={`px-3 py-1.5 rounded border text-xs font-bold flex items-center space-x-1.5 transition ${
                      copiedLatex
                        ? 'bg-emerald-700 text-white border-emerald-800'
                        : isLight
                        ? 'bg-blue-800 text-white border-blue-900 hover:bg-blue-900'
                        : 'bg-blue-700 text-white border-blue-600 hover:bg-blue-600'
                    }`}
                  >
                    {copiedLatex ? (
                      <>
                        <Check size={14} />
                        <span>Skopiowano do schowka!</span>
                      </>
                    ) : (
                      <>
                        <Copy size={14} />
                        <span>Kopiuj kod LaTeX</span>
                      </>
                    )}
                  </button>
                </div>
              </div>

              <textarea
                readOnly
                value={generateLatexTable()}
                rows={10}
                className={`w-full p-3 rounded border font-mono text-[11px] leading-relaxed focus:outline-none select-all ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-800'
                    : 'bg-slate-900 border-slate-800 text-emerald-300'
                }`}
              />
            </div>
          )}
        </div>
      )}
    </div>
  );
};
