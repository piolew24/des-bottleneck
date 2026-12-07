import React from 'react';
import { Sliders, X, Cpu, Layers, PlayCircle, GitFork, CheckCircle2, BookOpen, Sigma, Trash2 } from 'lucide-react';
import { useSimulation } from '../../context/SimulationContext';
import { DistributionType } from '../../types/simulation';

export const NodeInspector: React.FC = () => {
  const { selectedNode, setSelectedNode, updateNodeParameters, removeNode, academicTheme } = useSimulation();

  if (!selectedNode) {
    return null;
  }

  const isLight = academicTheme === 'academic-light';
  const { id, data } = selectedNode;
  const { nodeType, parameters } = data;
  const dist = parameters.distribution || { type: 'EXPONENTIAL', mean: 2.0 };

  const handleDistTypeChange = (type: DistributionType) => {
    updateNodeParameters(id, {
      distribution: {
        ...dist,
        type,
        ...(type === 'ERLANG' ? { shape: dist.shape ?? 2, mean: dist.mean ?? dist.value ?? 2.0 } : {}),
        ...(type === 'NORMAL' ? { mean: dist.mean ?? dist.value ?? 2.0, stdDev: dist.stdDev ?? 0.3 } : {}),
        ...(type === 'TRIANGULAR' ? { min: dist.min ?? 1.0, mode: dist.mode ?? 2.0, max: dist.max ?? 3.5 } : {}),
        ...(type === 'UNIFORM' ? { min: dist.min ?? 1.0, max: dist.max ?? 3.0 } : {}),
      },
    });
  };

  const handleParamChange = (field: string, val: number | string) => {
    if (field === 'capacity') {
      updateNodeParameters(id, { capacity: Number(val) });
    } else if (field === 'channelCount') {
      updateNodeParameters(id, { channelCount: Number(val) });
    } else if (field === 'discipline') {
      updateNodeParameters(id, { discipline: val as any });
    } else if (field === 'policy') {
      updateNodeParameters(id, { policy: val as any });
    } else if (field === 'shape') {
      const parsed = Math.max(1, Math.trunc(Number(val) || 1));
      updateNodeParameters(id, {
        distribution: { ...dist, shape: parsed },
      });
    } else {
      updateNodeParameters(id, {
        distribution: { ...dist, [field]: Number(val) },
      });
    }
  };

  return (
    <aside
      className={`w-80 shrink-0 border-l transition-colors duration-200 p-5 flex flex-col h-full overflow-y-auto z-10 select-none ${
        isLight
          ? 'bg-white border-slate-300 text-slate-800 shadow-lg'
          : 'bg-slate-900 border-slate-800 text-slate-100 shadow-xl'
      }`}
    >
      {/* Inspector Header */}
      <div
        className={`flex items-center justify-between pb-3 border-b mb-4 ${
          isLight ? 'border-slate-200' : 'border-slate-800'
        }`}
      >
        <div className="flex items-center space-x-2">
          <Sliders size={16} className={isLight ? 'text-blue-700' : 'text-blue-400'} />
          <div>
            <h3 className="text-xs font-bold tracking-wider">
              Inspektor parametrów węzła
            </h3>
            <span className="text-[10px] text-slate-400 font-mono">
              v_i ∈ V • Notacja formalna
            </span>
          </div>
        </div>
        <button
          onClick={() => setSelectedNode(null)}
          className={`p-1 rounded transition ${
            isLight
              ? 'text-slate-400 hover:text-slate-800 hover:bg-slate-100'
              : 'text-slate-400 hover:text-slate-100 hover:bg-slate-800'
          }`}
          title="Zamknij panel parametrów"
        >
          <X size={15} />
        </button>
      </div>

      <div className="space-y-4 text-xs font-sans">
        {/* Node ID and symbol */}
        <div
          className={`p-3 rounded-lg border font-mono ${
            isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
          }`}
        >
          <div className="flex justify-between items-center mb-1">
            <span className="text-[10px] uppercase text-slate-400 font-semibold">Identyfikator:</span>
            <span className="text-[11px] font-bold text-blue-700 dark:text-blue-400">{id}</span>
          </div>
          <div className="flex justify-between items-center">
            <span className="text-[10px] uppercase text-slate-400 font-semibold">Symbol formalny:</span>
            <span className="text-xs font-bold">{data.formalSymbol || data.label}</span>
          </div>
        </div>

        {/* Node Name Field */}
        <div>
          <label className="text-slate-500 font-semibold text-[11px] block mb-1">
            Nazwa stanowiska / węzła:
          </label>
          <input
            type="text"
            value={data.label}
            onChange={(e) => {
              // Updates label locally in data
              selectedNode.data.label = e.target.value;
              updateNodeParameters(id, {});
            }}
            className={`w-full p-2 rounded border text-xs font-medium focus:outline-none transition ${
              isLight
                ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-700'
                : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
            }`}
          />
        </div>

        {/* Queue specific parameters */}
        {nodeType === 'queue' && (
          <div
            className={`space-y-3 p-3.5 rounded-lg border ${
              isLight ? 'bg-amber-50/40 border-amber-200' : 'bg-amber-950/20 border-amber-800/60'
            }`}
          >
            <h4 className="text-amber-700 dark:text-amber-400 font-bold flex items-center space-x-1.5 text-xs">
              <Layers size={13} />
              <span>Parametry kolejki (Q)</span>
            </h4>

            <div>
              <label className="text-slate-500 block mb-1 font-mono text-[11px]">
                Pojemność bufora (K):
              </label>
              <input
                type="number"
                value={parameters.capacity ?? 10}
                onChange={(e) => handleParamChange('capacity', e.target.value)}
                className={`w-full p-2 rounded border font-mono text-xs focus:outline-none transition ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-900 focus:border-amber-600'
                    : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-amber-500'
                }`}
                min={1}
                max={500}
              />
              <span className="text-[10px] text-slate-500 mt-1 block font-mono">
                Uwaga: K &lt; ∞ wywołuje blokowanie maszyny poprzedzającej w mechanizmie BAS (Blocking-After-Service).
              </span>
            </div>

            <div>
              <label className="text-slate-500 block mb-1 font-mono text-[11px]">
                Dyscyplina kolejkowania:
              </label>
              <select
                value={parameters.discipline ?? 'FIFO'}
                onChange={(e) => handleParamChange('discipline', e.target.value)}
                className={`w-full p-2 rounded border text-xs focus:outline-none transition ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-900 focus:border-amber-600'
                    : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-amber-500'
                }`}
              >
                <option value="FIFO">FIFO (First In, First Out)</option>
                <option value="LIFO">LIFO (Last In, First Out)</option>
              </select>
            </div>
          </div>
        )}

        {/* Server specific parameters */}
        {nodeType === 'server' && (
          <div
            className={`space-y-3 p-3.5 rounded-lg border ${
              isLight ? 'bg-blue-50/40 border-blue-200' : 'bg-blue-950/20 border-blue-800/60'
            }`}
          >
            <h4 className="text-blue-700 dark:text-blue-400 font-bold flex items-center space-x-1.5 text-xs">
              <Cpu size={13} />
              <span>Parametry stanowiska (S)</span>
            </h4>

            <div>
              <label className="text-slate-500 block mb-1 font-mono text-[11px]">
                Liczba równoległych kanałów (c):
              </label>
              <input
                type="number"
                value={parameters.channelCount ?? 1}
                onChange={(e) => handleParamChange('channelCount', e.target.value)}
                className={`w-full p-2 rounded border font-mono text-xs focus:outline-none transition ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                    : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                }`}
                min={1}
                max={16}
              />
              <span className="text-[10px] text-slate-500 mt-1 block font-mono">
                Modelowanie wielokanałowego systemu obsługi Kendalla (M/M/c).
              </span>
            </div>
          </div>
        )}

        {/* Router specific parameters */}
        {nodeType === 'router' && (
          <div
            className={`space-y-3 p-3.5 rounded-lg border ${
              isLight ? 'bg-purple-50/40 border-purple-200' : 'bg-purple-950/20 border-purple-800/60'
            }`}
          >
            <h4 className="text-purple-700 dark:text-purple-400 font-bold flex items-center space-x-1.5 text-xs">
              <GitFork size={13} />
              <span>Parametry routera (R)</span>
            </h4>

            <div>
              <label className="text-slate-500 block mb-1 font-mono text-[11px]">
                Polityka routingu P(e):
              </label>
              <select
                value={parameters.policy ?? 'PROBABILISTIC'}
                onChange={(e) => handleParamChange('policy', e.target.value)}
                className={`w-full p-2 rounded border text-xs focus:outline-none transition ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-900 focus:border-purple-600'
                    : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-purple-500'
                }`}
              >
                <option value="PROBABILISTIC">Probabilistyczny (losowanie ważone)</option>
                <option value="ROUND_ROBIN">Round-Robin (cykliczny)</option>
                <option value="SHORTEST_QUEUE">Najkrótsza kolejka (JSQ)</option>
              </select>
            </div>

            <div
              className={`p-2.5 rounded border font-mono text-[11px] leading-relaxed ${
                isLight ? 'bg-white border-purple-200 text-slate-700' : 'bg-slate-900 border-purple-900/60 text-slate-300'
              }`}
            >
              {(parameters.policy ?? 'PROBABILISTIC') === 'PROBABILISTIC' && (
                <>
                  <div className="font-semibold text-purple-700 dark:text-purple-400">Rozdział probabilistyczny</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">
                    Losuje dostępną gałąź wyjściową proporcjonalnie do wag krawędzi (domyślnie po równo między wolne gałęzie).
                  </div>
                </>
              )}
              {parameters.policy === 'ROUND_ROBIN' && (
                <>
                  <div className="font-semibold text-purple-700 dark:text-purple-400">Rozdział cykliczny (Round-Robin)</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">
                    Kieruje kolejne zlecenia naprzemiennie do następnej dostępnej gałęzi wyjściowej, pomijając pełne bufory.
                  </div>
                </>
              )}
              {parameters.policy === 'SHORTEST_QUEUE' && (
                <>
                  <div className="font-semibold text-purple-700 dark:text-purple-400">Join-the-Shortest-Queue (JSQ)</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">
                    Wybiera gałąź o najmniejszym obciążeniu efektywnym (długość kolejki + zajętość podpiętego stanowiska).
                  </div>
                </>
              )}
            </div>
          </div>
        )}

        {/* Probability distribution settings */}
        {(nodeType === 'server' || nodeType === 'source') && (
          <div
            className={`space-y-3 p-3.5 rounded-lg border ${
              isLight ? 'bg-slate-50 border-slate-200' : 'bg-slate-950 border-slate-800'
            }`}
          >
            <h4 className="font-bold text-xs flex items-center space-x-1.5 text-slate-700 dark:text-slate-300">
              <Sigma size={14} className="text-blue-600" />
              <span>Rozkład prawdopodobieństwa czasu</span>
            </h4>

            <div>
              <label className="text-slate-500 block mb-1 text-[11px]">
                Typ rozkładu dyskretno-ciągłego:
              </label>
              <select
                value={dist.type}
                onChange={(e) => handleDistTypeChange(e.target.value as DistributionType)}
                className={`w-full p-2 rounded border text-xs focus:outline-none transition font-mono ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                    : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                }`}
              >
                <option value="EXPONENTIAL">Wykładniczy (Exponential - Poisson)</option>
                <option value="ERLANG">Erlanga (Erlang / E_k(T))</option>
                <option value="CONSTANT">Deterministyczny (Constant / D)</option>
                <option value="NORMAL">Normalny (Gauss / N(μ, σ²))</option>
                <option value="TRIANGULAR">Trójkątny (Triangular)</option>
                <option value="UNIFORM">Jednostajny (Uniform U(a, b))</option>
              </select>
            </div>

            {/* LaTeX Mathematical Formula Info Box */}
            <div
              className={`p-2.5 rounded border font-mono text-[11px] leading-relaxed ${
                isLight ? 'bg-white border-slate-300 text-slate-700' : 'bg-slate-900 border-slate-800 text-slate-300'
              }`}
            >
              {dist.type === 'EXPONENTIAL' && (
                <>
                  <div className="font-semibold text-blue-700 dark:text-blue-400">Gęstość: f(t) = λ·e^(-λt)</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">Własność braku pamięci (markowowska). E[T] = 1/λ, Var[T] = 1/λ²</div>
                </>
              )}
              {dist.type === 'ERLANG' && (
                <>
                  <div className="font-semibold text-blue-700 dark:text-blue-400">Gęstość: f(t) = (k/T)^k · t^(k-1) · e^(-kt/T) / (k-1)!</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">Suma k niezależnych faz wykładniczych. E[T] = T, Var[T] = T²/k, CV² = 1/k</div>
                </>
              )}
              {dist.type === 'CONSTANT' && (
                <>
                  <div className="font-semibold text-blue-700 dark:text-blue-400">Czas deterministyczny: T = const</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">Var[T] = 0. Zastosowanie w zautomatyzowanych liniach transferowych.</div>
                </>
              )}
              {dist.type === 'NORMAL' && (
                <>
                  <div className="font-semibold text-blue-700 dark:text-blue-400">Gęstość Gaussa: N(μ, σ²)</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">E[T] = μ, odchylenie standardowe = σ (z odcięciem T &gt; 0).</div>
                </>
              )}
              {dist.type === 'TRIANGULAR' && (
                <>
                  <div className="font-semibold text-blue-700 dark:text-blue-400">Rozkład trójkątny: Triang(a, m, b)</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">Parametry eksperckie: a (min), m (moda), b (max).</div>
                </>
              )}
              {dist.type === 'UNIFORM' && (
                <>
                  <div className="font-semibold text-blue-700 dark:text-blue-400">Jednostajny: f(t) = 1 / (b - a)</div>
                  <div className="text-[10px] text-slate-500 mt-0.5">Stałe prawdopodobieństwo w przedziale [a, b].</div>
                </>
              )}
            </div>

            {/* Parameter Fields */}
            {(dist.type === 'EXPONENTIAL' || dist.type === 'ERLANG' || dist.type === 'CONSTANT' || dist.type === 'NORMAL') && (
              <div>
                <label className="text-slate-500 block mb-1 font-mono text-[11px]">
                  {dist.type === 'CONSTANT' ? 'Wartość stała (s):' : 'Wartość oczekiwana E[T] (s):'}
                </label>
                <input
                  type="number"
                  value={dist.mean ?? dist.value ?? 1.5}
                  onChange={(e) => handleParamChange('mean', e.target.value)}
                  className={`w-full p-2 rounded border font-mono text-xs focus:outline-none transition ${
                    isLight
                      ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                      : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                  }`}
                  step={0.1}
                  min={0.05}
                />
              </div>
            )}

            {dist.type === 'ERLANG' && (
              <div>
                <label className="text-slate-500 block mb-1 font-mono text-[11px]">
                  Stopień Erlanga k (liczba faz ≥ 1):
                </label>
                <input
                  type="number"
                  value={dist.shape ?? 2}
                  onChange={(e) => handleParamChange('shape', e.target.value)}
                  className={`w-full p-2 rounded border font-mono text-xs focus:outline-none transition ${
                    isLight
                      ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                      : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                  }`}
                  step={1}
                  min={1}
                />
              </div>
            )}

            {dist.type === 'NORMAL' && (
              <div>
                <label className="text-slate-500 block mb-1 font-mono text-[11px]">
                  Odchylenie standardowe σ (s):
                </label>
                <input
                  type="number"
                  value={dist.stdDev ?? 0.3}
                  onChange={(e) => handleParamChange('stdDev', e.target.value)}
                  className={`w-full p-2 rounded border font-mono text-xs focus:outline-none transition ${
                    isLight
                      ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                      : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                  }`}
                  step={0.05}
                  min={0.01}
                />
              </div>
            )}

            {dist.type === 'TRIANGULAR' && (
              <div className="grid grid-cols-3 gap-2">
                <div>
                  <label className="text-[10px] text-slate-400 block font-mono">Min (a):</label>
                  <input
                    type="number"
                    value={dist.min ?? 1.0}
                    onChange={(e) => handleParamChange('min', e.target.value)}
                    className={`w-full p-1.5 rounded border font-mono text-xs focus:outline-none transition ${
                      isLight
                        ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                        : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                    }`}
                    step={0.1}
                    min={0}
                  />
                </div>
                <div>
                  <label className="text-[10px] text-slate-400 block font-mono">Moda (m):</label>
                  <input
                    type="number"
                    value={dist.mode ?? 2.0}
                    onChange={(e) => handleParamChange('mode', e.target.value)}
                    className={`w-full p-1.5 rounded border font-mono text-xs focus:outline-none transition ${
                      isLight
                        ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                        : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                    }`}
                    step={0.1}
                    min={0}
                  />
                </div>
                <div>
                  <label className="text-[10px] text-slate-400 block font-mono">Max (b):</label>
                  <input
                    type="number"
                    value={dist.max ?? 3.5}
                    onChange={(e) => handleParamChange('max', e.target.value)}
                    className={`w-full p-1.5 rounded border font-mono text-xs focus:outline-none transition ${
                      isLight
                        ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                        : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                    }`}
                    step={0.1}
                    min={0.05}
                  />
                </div>
              </div>
            )}

            {dist.type === 'UNIFORM' && (
              <div className="space-y-1.5">
                <div className="grid grid-cols-2 gap-2">
                  <div>
                    <label className="text-slate-500 block mb-1 font-mono text-[11px]">Min a (s):</label>
                    <input
                      type="number"
                      value={dist.min ?? 1.0}
                      onChange={(e) => handleParamChange('min', e.target.value)}
                      className={`w-full p-2 rounded border font-mono text-xs focus:outline-none transition ${
                        isLight
                          ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                          : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                      }`}
                      step={0.1}
                      min={0}
                    />
                  </div>
                  <div>
                    <label className="text-slate-500 block mb-1 font-mono text-[11px]">Max b (s):</label>
                    <input
                      type="number"
                      value={dist.max ?? 3.0}
                      onChange={(e) => handleParamChange('max', e.target.value)}
                      className={`w-full p-2 rounded border font-mono text-xs focus:outline-none transition ${
                        isLight
                          ? 'bg-white border-slate-300 text-slate-900 focus:border-blue-600'
                          : 'bg-slate-800 border-slate-700 text-slate-100 focus:border-blue-500'
                      }`}
                      step={0.1}
                      min={0.05}
                    />
                  </div>
                </div>
                {((dist.min ?? 1.0) < 0 || (dist.max ?? 3.0) <= (dist.min ?? 1.0)) && (
                  <p className="text-[10px] font-mono text-rose-600 dark:text-rose-400">
                    Wymagane: 0 ≤ a &lt; b (inaczej symulacja zgłosi błąd parametrów).
                  </p>
                )}
              </div>
            )}
          </div>
        )}

        {/* Distribution formula note */}
        <div
          className={`p-3 rounded-lg border text-[11px] leading-relaxed ${
            isLight ? 'bg-slate-100/70 border-slate-200 text-slate-600' : 'bg-slate-950 border-slate-800 text-slate-400'
          }`}
        >
          <div className="font-semibold text-slate-800 dark:text-slate-200 flex items-center space-x-1 mb-1">
            <BookOpen size={13} className="text-blue-600" />
            <span>Zastosowanie teoretyczne:</span>
          </div>
          <p>
            Wartości parametrów są bezpośrednio mapowane na generator zmiennych losowych silnika DES i uwzględniane w analizie wąskich gardeł według metody Rosera.
          </p>
        </div>

        {/* Delete Node Action */}
        <button
          type="button"
          onClick={() => removeNode(id)}
          className={`w-full py-2 px-3 rounded-lg border font-semibold text-xs flex items-center justify-center space-x-2 transition ${
            isLight
              ? 'bg-rose-50 hover:bg-rose-100 border-rose-200 text-rose-700'
              : 'bg-rose-950/40 hover:bg-rose-900/50 border-rose-800/70 text-rose-300'
          }`}
          title="Usuń ten blok oraz wszystkie jego połączenia"
        >
          <Trash2 size={14} />
          <span>Usuń blok ze schematu</span>
        </button>
      </div>
    </aside>
  );
};
