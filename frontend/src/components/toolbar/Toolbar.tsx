// Szkielet komponentu wygenerowany przy wsparciu Gemini / Google Antigravity.
import React, { useRef, useState } from 'react';
import {
  Play,
  Pause,
  RotateCcw,
  Layers,
  Cpu,
  GitFork,
  CheckCircle2,
  BookmarkCheck,
  Hash,
  Network,
  FilePlus2,
  Download,
  Upload,
  Pencil,
  Check,
  X,
  LucideIcon,
} from 'lucide-react';
import { PresetName, useSimulation } from '../../context/SimulationContext';
import { NodeType } from '../../types/simulation';

const PALETTE_BLOCKS: {
  type: NodeType;
  label: string;
  title: string;
  icon: LucideIcon;
  iconClass: string;
  lightClass: string;
  darkClass: string;
}[] = [
  {
    type: 'source',
    label: 'Src (λ)',
    title: 'Źródło (generator nadejść) — kliknij lub przeciągnij na płótno',
    icon: Play,
    iconClass: 'text-emerald-500',
    lightClass: 'bg-white border-slate-200 text-emerald-800 hover:bg-emerald-50',
    darkClass: 'bg-slate-900 border-slate-800 text-emerald-400 hover:bg-slate-800',
  },
  {
    type: 'queue',
    label: 'Q (Bufor)',
    title: 'Kolejka / bufor pojemności K — kliknij lub przeciągnij na płótno',
    icon: Layers,
    iconClass: 'text-amber-500',
    lightClass: 'bg-white border-slate-200 text-amber-800 hover:bg-amber-50',
    darkClass: 'bg-slate-900 border-slate-800 text-amber-400 hover:bg-slate-800',
  },
  {
    type: 'server',
    label: 'S (Stanowisko)',
    title: 'Stanowisko obsługi (c kanałów, μ) — kliknij lub przeciągnij na płótno',
    icon: Cpu,
    iconClass: 'text-blue-500',
    lightClass: 'bg-white border-slate-200 text-blue-800 hover:bg-blue-50',
    darkClass: 'bg-slate-900 border-slate-800 text-blue-400 hover:bg-slate-800',
  },
  {
    type: 'router',
    label: 'R (Router)',
    title: 'Rozgałęzienie routingu — kliknij lub przeciągnij na płótno',
    icon: GitFork,
    iconClass: 'text-purple-500',
    lightClass: 'bg-white border-slate-200 text-purple-800 hover:bg-purple-50',
    darkClass: 'bg-slate-900 border-slate-800 text-purple-400 hover:bg-slate-800',
  },
  {
    type: 'sink',
    label: 'Snk (Ujście)',
    title: 'Ujście systemu — kliknij lub przeciągnij na płótno',
    icon: CheckCircle2,
    iconClass: 'text-rose-500',
    lightClass: 'bg-white border-slate-200 text-rose-800 hover:bg-rose-50',
    darkClass: 'bg-slate-900 border-slate-800 text-rose-400 hover:bg-slate-800',
  },
];

export const Toolbar: React.FC = () => {
  const {
    nodes,
    edges,
    addNode,
    runBatchSimulation,
    isRunning,
    horizonTime,
    setHorizonTime,
    seed,
    setSeed,
    activePreset,
    schemaNames,
    renameSchema,
    loadPreset,
    createNewSchema,
    exportModelJson,
    importModelJson,
    mode,
    setMode,
    playbackState,
    togglePlayPause,
    frames,
    academicTheme,
  } = useSimulation();

  const [isRenamingSchema, setIsRenamingSchema] = useState(false);
  const [schemaNameDraft, setSchemaNameDraft] = useState('');
  const jsonFileInputRef = useRef<HTMLInputElement | null>(null);

  const handleAdd = (type: NodeType) => {
    addNode(type);
  };

  const startRenaming = () => {
    setSchemaNameDraft(schemaNames[activePreset]);
    setIsRenamingSchema(true);
  };

  const commitRename = () => {
    renameSchema(activePreset, schemaNameDraft);
    setIsRenamingSchema(false);
  };

  const cancelRename = () => {
    setIsRenamingSchema(false);
  };

  const isLight = academicTheme === 'academic-light';
  const isInteractive = mode === 'interactive';
  const isPlaying = playbackState === 'playing';

  const serverCount = nodes.filter((n) => n.data.nodeType === 'server').length;
  const queueCount = nodes.filter((n) => n.data.nodeType === 'queue').length;

  return (
    <header
      className={`border-b transition-colors duration-200 px-6 py-2.5 flex flex-wrap items-center justify-between gap-4 select-none z-20 ${
        isLight
          ? 'bg-white border-slate-300 text-slate-800 shadow-sm'
          : 'bg-slate-900 border-slate-800 text-slate-100 shadow-md'
      }`}
    >
      {/* 1. App header */}
      <div className="flex items-center space-x-3.5">
        <div
          className={`p-2 rounded-lg border font-mono font-bold text-xs flex items-center justify-center ${
            isLight
              ? 'bg-slate-100 border-slate-300 text-slate-800 shadow-inner'
              : 'bg-slate-950 border-slate-700 text-slate-200'
          }`}
          title="Formalny deskryptor grafu systemu: G = (V, E)"
        >
          <Network size={18} className={isLight ? 'text-blue-700' : 'text-blue-400'} />
        </div>

        <div>
          <h1 className="text-sm font-bold tracking-tight flex items-center space-x-2">
            <span>Stanowisko badawcze symulacji zdarzeń dyskretnych</span>
            <span className="text-xs font-normal text-slate-500 font-serif italic">
              (modelowanie i metoda Rosera)
            </span>
          </h1>
        </div>
      </div>

      {/* 2. Graph statistics */}
      <div
        className={`hidden xl:flex items-center space-x-3 px-3 py-1 rounded-lg border text-xs font-mono ${
          isLight
            ? 'bg-slate-50 border-slate-200 text-slate-600'
            : 'bg-slate-950 border-slate-800 text-slate-400'
        }`}
      >
        <span title="Struktura grafu procesowego">
          <strong className={isLight ? 'text-slate-900' : 'text-slate-200'}>G=(V,E):</strong> |V|={nodes.length}, |E|={edges.length}
        </span>
        <span className="text-slate-300 dark:text-slate-700">|</span>
        <span title="Liczba stanowisk i buforów">
          S={serverCount}, Q={queueCount}
        </span>
        <span className="text-slate-300 dark:text-slate-700">|</span>
        <span className="flex items-center space-x-1" title="Ziarno generatora pseudolosowego PRNG">
          <Hash size={12} />
          <span>Seed: {seed ?? 'RND'}</span>
        </span>
      </div>

      {/* 3. Simulation mode switcher (Step / Batch) */}
      <div
        className={`flex items-center p-1 rounded-lg border text-xs font-medium ${
          isLight ? 'bg-slate-100 border-slate-300' : 'bg-slate-950 border-slate-800'
        }`}
      >
        <button
          onClick={() => setMode('interactive')}
          className={`px-3 py-1.5 rounded-md flex items-center transition ${
            isInteractive
              ? isLight
                ? 'bg-white text-blue-900 shadow-sm font-bold border border-slate-200'
                : 'bg-slate-800 text-emerald-400 font-bold border border-slate-700 shadow-sm'
              : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
          }`}
          title="Tryb krokowy: precyzyjna inspekcja zdarzeń dyskretnych z kolejki FEL"
        >
          <span>Tryb badawczy (krokowy / FEL)</span>
        </button>

        <button
          onClick={() => setMode('batch')}
          className={`px-3 py-1.5 rounded-md flex items-center transition ${
            !isInteractive
              ? isLight
                ? 'bg-white text-blue-900 shadow-sm font-bold border border-slate-200'
                : 'bg-slate-800 text-blue-400 font-bold border border-slate-700 shadow-sm'
              : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-200'
          }`}
          title="Tryb wsadowy: symulacja statystyczna Monte Carlo o długim horyzoncie czasowym"
        >
          <span>Tryb analityczny (wsadowy)</span>
        </button>
      </div>

      {/* 4. Node palette */}
      <div
        className={`flex flex-wrap items-center gap-1 p-1 rounded-lg border text-xs ${
          isLight ? 'bg-slate-100 border-slate-300' : 'bg-slate-950 border-slate-800'
        }`}
      >
        <span className="text-[10px] font-mono uppercase px-1.5 font-bold text-slate-400">
          Dodaj blok:
        </span>

        {PALETTE_BLOCKS.map((block) => {
          const Icon = block.icon;
          return (
            <button
              key={block.type}
              type="button"
              draggable
              onDragStart={(e) => {
                e.dataTransfer.setData('application/des-node-type', block.type);
                e.dataTransfer.effectAllowed = 'copy';
              }}
              onClick={() => handleAdd(block.type)}
              className={`px-2 py-1 rounded text-xs font-mono font-medium border transition active:scale-95 cursor-grab active:cursor-grabbing flex items-center space-x-1 ${
                isLight ? block.lightClass : block.darkClass
              }`}
              title={block.title}
            >
              <Icon size={12} className={block.iconClass} />
              <span>{block.label}</span>
            </button>
          );
        })}
      </div>

      {/* 5. Experiment Preset, Horizon & Execution Controls */}
      <div className="flex flex-wrap items-center gap-2.5">
        {/* New Blank Schema Button */}
        <button
          type="button"
          onClick={createNewSchema}
          className={`px-2.5 py-1 rounded-md border text-xs font-medium flex items-center space-x-1.5 transition active:scale-95 ${
            activePreset === 'empty'
              ? isLight
                ? 'bg-blue-50 border-blue-300 text-blue-800 font-semibold'
                : 'bg-blue-950/60 border-blue-700 text-blue-300 font-semibold'
              : isLight
              ? 'bg-white border-slate-300 text-slate-700 hover:bg-slate-100'
              : 'bg-slate-800 border-slate-700 text-slate-200 hover:bg-slate-700'
          }`}
          title="Wyczyść i utwórz nowy, pusty schemat procesu"
        >
          <FilePlus2 size={14} className={isLight ? 'text-blue-700' : 'text-blue-400'} />
          <span>Nowy schemat</span>
        </button>

        {/* JSON Schema Export / Import */}
        <div className="flex items-center space-x-1">
          <button
            type="button"
            onClick={exportModelJson}
            className={`px-2 py-1 rounded-md border text-xs font-medium flex items-center space-x-1 transition active:scale-95 ${
              isLight
                ? 'bg-white border-slate-300 text-slate-700 hover:bg-slate-100'
                : 'bg-slate-800 border-slate-700 text-slate-200 hover:bg-slate-700'
            }`}
            title="Eksportuj aktualny schemat grafu procesu do pliku JSON"
          >
            <Download size={13} className={isLight ? 'text-blue-700' : 'text-blue-400'} />
            <span>Eksport JSON</span>
          </button>

          <button
            type="button"
            onClick={() => jsonFileInputRef.current?.click()}
            className={`px-2 py-1 rounded-md border text-xs font-medium flex items-center space-x-1 transition active:scale-95 ${
              isLight
                ? 'bg-white border-slate-300 text-slate-700 hover:bg-slate-100'
                : 'bg-slate-800 border-slate-700 text-slate-200 hover:bg-slate-700'
            }`}
            title="Importuj schemat grafu procesu z pliku JSON"
          >
            <Upload size={13} className={isLight ? 'text-emerald-700' : 'text-emerald-400'} />
            <span>Import JSON</span>
          </button>

          <input
            ref={jsonFileInputRef}
            type="file"
            accept=".json,application/json"
            className="hidden"
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (file) {
                void importModelJson(file);
              }
              e.target.value = '';
            }}
          />
        </div>

        {/* Preset Selector & Rename */}
        <div className="flex items-center space-x-1 text-xs">
          <BookmarkCheck size={14} className="text-slate-400" />
          {isRenamingSchema ? (
            <div className="flex items-center space-x-1">
              <input
                type="text"
                value={schemaNameDraft}
                onChange={(e) => setSchemaNameDraft(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') commitRename();
                  if (e.key === 'Escape') cancelRename();
                }}
                autoFocus
                onFocus={(e) => e.currentTarget.select()}
                className={`text-xs rounded-md px-2 py-1 border font-sans w-56 focus:outline-none transition ${
                  isLight
                    ? 'bg-white border-blue-500 text-slate-900'
                    : 'bg-slate-800 border-blue-500 text-slate-100'
                }`}
                placeholder="Nazwa schematu..."
                aria-label="Nowa nazwa schematu"
              />
              <button
                type="button"
                onClick={commitRename}
                className={`p-1 rounded-md border transition ${
                  isLight
                    ? 'bg-emerald-50 border-emerald-300 text-emerald-700 hover:bg-emerald-100'
                    : 'bg-emerald-950/60 border-emerald-700 text-emerald-300 hover:bg-emerald-900/60'
                }`}
                title="Zapisz nazwę schematu (Enter)"
                aria-label="Zapisz nazwę schematu"
              >
                <Check size={13} />
              </button>
              <button
                type="button"
                onClick={cancelRename}
                className={`p-1 rounded-md border transition ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-500 hover:bg-slate-100'
                    : 'bg-slate-800 border-slate-700 text-slate-400 hover:bg-slate-700'
                }`}
                title="Anuluj (Escape)"
                aria-label="Anuluj zmianę nazwy"
              >
                <X size={13} />
              </button>
            </div>
          ) : (
            <>
              <select
                value={activePreset}
                onChange={(e) => loadPreset(e.target.value as PresetName)}
                className={`text-xs rounded-md px-2 py-1 border font-sans focus:outline-none transition ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-800'
                    : 'bg-slate-800 border-slate-700 text-slate-200'
                }`}
                title="Wybierz predefiniowany model badawczy lub zapisany własny schemat"
              >
                <option value="three-station">{schemaNames['three-station']}</option>
                <option value="mm1">{schemaNames.mm1}</option>
                <option value="empty">{schemaNames.empty}</option>
              </select>
              <button
                type="button"
                onClick={startRenaming}
                className={`p-1 rounded-md border transition ${
                  isLight
                    ? 'bg-white border-slate-300 text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                    : 'bg-slate-800 border-slate-700 text-slate-400 hover:bg-slate-700 hover:text-slate-100'
                }`}
                title="Zmień nazwę wybranego schematu"
                aria-label="Zmień nazwę wybranego schematu"
              >
                <Pencil size={13} />
              </button>
            </>
          )}
        </div>

        {/* Time Horizon T_max */}
        <div className="flex items-center space-x-1.5 text-xs">
          <span className="font-mono text-slate-500" title="Horyzont czasowy symulacji">
            T_sim:
          </span>
          <input
            type="number"
            value={horizonTime}
            onChange={(e) => setHorizonTime(Number(e.target.value))}
            className={`w-20 px-2 py-1 rounded-md border font-mono text-xs focus:outline-none transition ${
              isLight
                ? 'bg-white border-slate-300 text-slate-900 font-semibold'
                : 'bg-slate-800 border-slate-700 text-slate-100 font-semibold'
            }`}
            min={50}
            step={isInteractive ? 50 : 500}
            title="Horyzont czasowy symulacji w sekundach"
          />
        </div>

        {/* PRNG Seed */}
        <div className="flex items-center space-x-1.5 text-xs">
          <span className="font-mono text-slate-500" title="Ziarno generatora liczb pseudolosowych PRNG (puste = losowe)">
            Seed:
          </span>
          <input
            type="number"
            value={seed ?? ''}
            onChange={(e) => {
              const raw = e.target.value.trim();
              if (raw === '') {
                setSeed(null);
                return;
              }
              const parsed = Number(raw);
              if (Number.isFinite(parsed)) {
                setSeed(Math.trunc(parsed));
              }
            }}
            placeholder="RND"
            step={1}
            className={`w-20 px-2 py-1 rounded-md border font-mono text-xs focus:outline-none transition ${
              isLight
                ? 'bg-white border-slate-300 text-slate-900 font-semibold'
                : 'bg-slate-800 border-slate-700 text-slate-100 font-semibold'
            }`}
            title="Ziarno PRNG (liczba całkowita dla powtarzalności lub puste pole dla losowego przebiegu)"
            aria-label="Ziarno generatora PRNG"
          />
        </div>

        {/* Main Simulation Action Button */}
        {isInteractive ? (
          <button
            onClick={togglePlayPause}
            disabled={isRunning}
            className={`px-4 py-1.5 rounded-md text-xs font-mono font-bold tracking-wider flex items-center space-x-2 transition border ${
              isPlaying
                ? isLight
                  ? 'bg-amber-600 text-white border-amber-700 hover:bg-amber-700'
                  : 'bg-amber-700 text-amber-100 border-amber-600 hover:bg-amber-600'
                : isLight
                ? 'bg-emerald-700 text-white border-emerald-800 hover:bg-emerald-800 shadow-sm'
                : 'bg-emerald-800 text-emerald-100 border-emerald-700 hover:bg-emerald-700 shadow-sm'
            }`}
          >
            {isPlaying ? (
              <>
                <Pause size={13} className="fill-current" />
                <span>Pauza</span>
              </>
            ) : (
              <>
                <Play size={13} className="fill-current" />
                <span>{frames.length > 0 ? 'Wznów' : 'Uruchom'}</span>
              </>
            )}
          </button>
        ) : (
          <button
            onClick={runBatchSimulation}
            disabled={isRunning}
            className={`px-4 py-1.5 rounded-md text-xs font-mono font-bold tracking-wider flex items-center space-x-2 transition border ${
              isRunning
                ? 'bg-slate-300 text-slate-600 border-slate-400 cursor-not-allowed dark:bg-slate-800 dark:text-slate-500'
                : isLight
                ? 'bg-blue-800 text-white border-blue-900 hover:bg-blue-900 shadow-sm'
                : 'bg-blue-700 text-blue-50 border-blue-600 hover:bg-blue-600 shadow-sm'
            }`}
          >
            {isRunning ? (
              <>
                <RotateCcw size={13} className="animate-spin text-current" />
                <span>Obliczanie...</span>
              </>
            ) : (
              <>
                <Play size={13} className="fill-current" />
                <span>Symulacja wsadowa</span>
              </>
            )}
          </button>
        )}
      </div>
    </header>
  );
};
