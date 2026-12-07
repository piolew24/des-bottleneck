// Szkielet komponentu wygenerowany przy wsparciu Gemini / Google Antigravity.
import React from 'react';
import {
  Play,
  Pause,
  RotateCcw,
  SkipForward,
  SkipBack,
  Clock,
  Gauge,
  Activity,
  FileSpreadsheet,
  AlertTriangle,
  Sliders,
  Terminal,
} from 'lucide-react';
import { useSimulation } from '../../context/SimulationContext';

export const SimulationPlayerBar: React.FC = () => {
  const {
    mode,
    playbackState,
    currentStepIndex,
    currentFrame,
    frames,
    playbackSpeed,
    setPlaybackSpeed,
    togglePlayPause,
    stepForward,
    stepBackward,
    seekToStep,
    resetPlayback,
    isRunning,
    academicTheme,
    exportTraceCsv,
  } = useSimulation();

  if (mode !== 'interactive') {
    return null;
  }

  const isLight = academicTheme === 'academic-light';
  const isPlaying = playbackState === 'playing';
  const totalFrames = frames.length;
  const currentTime = currentFrame ? currentFrame.currentTime.toFixed(3) : '0.000';
  const eventDesc = currentFrame?.lastEventDescription || 'Model zainicjalizowany w stanie t_0 = 0.000s. Oczekiwanie na uruchomienie symulacji FEL.';
  const isBlockedEvent = eventDesc.includes('ZABLOKOWANE') || eventDesc.includes('BAS');

  return (
    <div
      className={`border-b transition-colors duration-200 px-6 py-2 flex flex-col gap-2 z-10 select-none ${
        isLight
          ? 'bg-slate-50 border-slate-300 text-slate-800 shadow-sm'
          : 'bg-slate-900 border-slate-800 text-slate-200'
      }`}
    >
      <div className="flex flex-wrap items-center justify-between gap-3">
        {/* Left: Playback controls */}
        <div className="flex items-center space-x-1.5">
          {/* Reset */}
          <button
            onClick={resetPlayback}
            disabled={totalFrames === 0 || isRunning}
            className={`p-1.5 rounded border transition disabled:opacity-40 ${
              isLight
                ? 'bg-white border-slate-300 text-slate-700 hover:bg-slate-100'
                : 'bg-slate-800 border-slate-700 text-slate-300 hover:bg-slate-700'
            }`}
            title="Reset do stanu początkowego (t=0.000s)"
          >
            <RotateCcw size={14} />
          </button>

          {/* Step Back */}
          <button
            onClick={stepBackward}
            disabled={totalFrames === 0 || currentStepIndex === 0 || isRunning}
            className={`p-1.5 rounded border transition disabled:opacity-40 flex items-center space-x-1 text-xs font-mono ${
              isLight
                ? 'bg-white border-slate-300 text-slate-700 hover:bg-slate-100'
                : 'bg-slate-800 border-slate-700 text-slate-300 hover:bg-slate-700'
            }`}
            title="Krok wstecz: Δk = -1 zdarzenie"
          >
            <SkipBack size={13} />
            <span className="text-[10px]">k-1</span>
          </button>

          {/* Play / Pause Toggle */}
          <button
            onClick={togglePlayPause}
            disabled={isRunning}
            className={`px-3 py-1.5 rounded text-xs font-mono font-bold tracking-wider flex items-center space-x-1.5 transition border ${
              isPlaying
                ? isLight
                  ? 'bg-amber-600 text-white border-amber-700 hover:bg-amber-700'
                  : 'bg-amber-700 text-amber-100 border-amber-600 hover:bg-amber-600'
                : isLight
                ? 'bg-emerald-700 text-white border-emerald-800 hover:bg-emerald-800'
                : 'bg-emerald-800 text-emerald-100 border-emerald-700 hover:bg-emerald-700'
            }`}
            title={isPlaying ? 'Wstrzymaj taktowanie (Pauza)' : 'Uruchom taktowanie symulatora'}
          >
            {isPlaying ? (
              <>
                <Pause size={13} className="fill-current" />
                <span>Pauza</span>
              </>
            ) : (
              <>
                <Play size={13} className="fill-current" />
                <span>{totalFrames === 0 ? 'Start FEL' : 'Bieg ciągły'}</span>
              </>
            )}
          </button>

          {/* Step Forward */}
          <button
            onClick={stepForward}
            disabled={isRunning}
            className={`p-1.5 rounded border transition disabled:opacity-40 flex items-center space-x-1 text-xs font-mono ${
              isLight
                ? 'bg-white border-slate-300 text-slate-700 hover:bg-slate-100'
                : 'bg-slate-800 border-slate-700 text-slate-300 hover:bg-slate-700'
            }`}
            title="Krok w przód: wykonaj następne zdarzenie z kolejki FEL (Δk = +1)"
          >
            <span className="text-[10px]">k+1</span>
            <SkipForward size={13} />
          </button>

          {/* Digital Chronometer */}
          <div
            className={`flex items-center space-x-2 px-3 py-1 rounded border font-mono text-xs ${
              isLight
                ? 'bg-white border-slate-300 text-slate-900 shadow-inner'
                : 'bg-slate-950 border-slate-800 text-slate-100'
            }`}
            title="Bieżący czas symulacji zdarzeń dyskretnych"
          >
            <Clock size={13} className="text-slate-400" />
            <span className="text-[10px] text-slate-400 uppercase tracking-widest">t_sim =</span>
            <span className="font-bold text-sm tracking-tight text-blue-700 dark:text-blue-400">
              {currentTime}
            </span>
            <span className="text-[10px] text-slate-400">s</span>
          </div>

          {/* Discrete Step Counter */}
          <div
            className={`flex items-center space-x-1.5 px-2.5 py-1 rounded border font-mono text-xs ${
              isLight
                ? 'bg-white border-slate-200 text-slate-700'
                : 'bg-slate-950 border-slate-800 text-slate-300'
            }`}
            title="Licznik przetworzonych zdarzeń dyskretnych"
          >
            <Terminal size={12} className="text-slate-400" />
            <span className="text-[10px] text-slate-400 uppercase">Krok:</span>
            <span className="font-semibold">
              {totalFrames > 0 ? `${currentStepIndex + 1} / ${totalFrames}` : '0 / 0'}
            </span>
          </div>
        </div>

        {/* Center: Timeline scrubber */}
        <div className="flex-1 max-w-xl flex items-center space-x-2 px-2">
          <span className="text-[10px] font-mono text-slate-400">0s</span>
          <input
            type="range"
            min={0}
            max={Math.max(0, totalFrames - 1)}
            value={currentStepIndex}
            onChange={(e) => seekToStep(Number(e.target.value))}
            disabled={totalFrames === 0 || isRunning}
            className={`w-full h-1.5 rounded-lg appearance-none cursor-pointer transition ${
              isLight ? 'bg-slate-300 accent-blue-700' : 'bg-slate-700 accent-blue-500'
            }`}
            title="Oś czasu symulacji dyskretnej"
          />
          <span className="text-[10px] font-mono text-slate-400 font-semibold">
            {frames.length > 0 ? `${frames[frames.length - 1].currentTime.toFixed(1)}s` : 'T_max'}
          </span>
        </div>

        {/* Right: Clock Multipliers and Export CSV */}
        <div className="flex items-center space-x-2">
          {/* Playback Clock Frequency */}
          <div
            className={`flex items-center space-x-1 p-0.5 rounded border text-xs font-mono ${
              isLight ? 'bg-white border-slate-300' : 'bg-slate-950 border-slate-800'
            }`}
            title="Mnożnik taktowania zegara odtwarzania"
          >
            <Gauge size={12} className="ml-1.5 text-slate-400" />
            {[0.5, 1, 2, 5].map((spd) => (
              <button
                key={spd}
                onClick={() => setPlaybackSpeed(spd)}
                className={`px-2 py-0.5 rounded text-[11px] font-semibold transition ${
                  playbackSpeed === spd
                    ? isLight
                      ? 'bg-blue-800 text-white'
                      : 'bg-blue-600 text-white'
                    : 'text-slate-500 hover:text-slate-800 dark:hover:text-slate-300'
                }`}
              >
                {spd}x
              </button>
            ))}
          </div>

          {/* Export Trace CSV Button */}
          <button
            onClick={exportTraceCsv}
            disabled={totalFrames === 0}
            className={`px-2.5 py-1 rounded border text-xs font-mono font-medium flex items-center space-x-1.5 transition disabled:opacity-40 ${
              isLight
                ? 'bg-white border-slate-300 text-slate-700 hover:bg-slate-100 hover:text-slate-900 shadow-sm'
                : 'bg-slate-800 border-slate-700 text-slate-300 hover:bg-slate-700'
            }`}
            title="Eksportuj pełny rejestr śladu zdarzeń FEL do pliku CSV (do analizy w Pythonie / R / MATLAB)"
          >
            <FileSpreadsheet size={13} className="text-emerald-600 dark:text-emerald-400" />
            <span>Ślad CSV</span>
          </button>
        </div>
      </div>

      {/* Current FEL event ticker */}
      <div
        className={`px-3 py-1.5 rounded border text-xs font-mono flex items-center justify-between gap-4 transition ${
          isBlockedEvent
            ? isLight
              ? 'bg-rose-50 border-rose-300 text-rose-900'
              : 'bg-rose-950/40 border-rose-800/80 text-rose-300'
            : isLight
            ? 'bg-white border-slate-300 text-slate-700'
            : 'bg-slate-950/80 border-slate-800 text-slate-300'
        }`}
      >
        <div className="flex items-center space-x-2 truncate">
          <span
            className={`text-[9px] uppercase font-bold px-1.5 py-0.5 rounded border ${
              isBlockedEvent
                ? 'bg-rose-600 text-white border-rose-700'
                : isLight
                ? 'bg-slate-200 text-slate-700 border-slate-300'
                : 'bg-slate-800 text-slate-300 border-slate-700'
            }`}
          >
            {isBlockedEvent ? 'ALERT BAS' : 'ZDARZENIE FEL'}
          </span>
          <span className="truncate">{eventDesc}</span>
        </div>

        {currentFrame?.activeNodeId && (
          <div className="flex items-center space-x-2 text-[10px] text-slate-400 shrink-0">
            <span>
              Węzeł v: <strong className="text-slate-700 dark:text-slate-200">{currentFrame.activeNodeId}</strong>
            </span>
            {currentFrame.activeEdgeId && (
              <span>
                | Krawędź e: <strong className="text-slate-700 dark:text-slate-200">{currentFrame.activeEdgeId}</strong>
              </span>
            )}
          </div>
        )}
      </div>
    </div>
  );
};
