import { useCallback, useEffect, useMemo, useState } from 'react';
import { useLocation } from 'react-router-dom';
import {
  deleteGeneratedImage,
  editImage,
  fetchImageHistory,
  fetchImageStatus,
  fetchLoras,
  fetchPromptTemplates,
  formatDuration,
  generateImage,
  generatedImageUrl,
} from '../services/imageApi';

const EDIT_PRESETS = [
  { id: '', label: 'Custom prompt' },
  { id: 'remove-background', label: 'Remove background' },
  { id: 'cartoon', label: 'Cartoon style' },
  { id: 'improve-quality', label: 'Improve quality' },
  { id: 'replace-background', label: 'Replace background' },
  { id: 'change-colors', label: 'Change colors' },
];

function EyeIcon({ open }) {
  if (open) {
    return (
      <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className="h-4 w-4">
        <path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12Z" />
        <circle cx="12" cy="12" r="3" />
      </svg>
    );
  }
  return (
    <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className="h-4 w-4">
      <path d="M3 3l18 18" />
      <path d="M10.6 10.6a2.5 2.5 0 003.5 3.5" />
      <path d="M9.9 5.1A10.4 10.4 0 0112 5c6.5 0 10 7 10 7a17.7 17.7 0 01-4.1 4.8" />
      <path d="M6.1 6.1C3.9 7.7 2 12 2 12s3.5 7 10 7c1.4 0 2.7-.3 3.9-.8" />
    </svg>
  );
}

function BlurHideImage({ src, alt = '', className = '', wrapClassName = '', onImageClick }) {
  const [hidden, setHidden] = useState(true);
  useEffect(() => {
    setHidden(true);
  }, [src]);
  return (
    <div className={`relative ${wrapClassName}`}>
      <img
        src={src}
        alt={alt}
        onClick={onImageClick}
        className={`${className} transition-[filter,transform] duration-200 ${hidden ? 'blur-xl scale-105' : ''} ${onImageClick ? 'cursor-pointer' : ''}`}
      />
      <button
        type="button"
        onClick={(e) => {
          e.stopPropagation();
          setHidden((v) => !v);
        }}
        aria-label={hidden ? 'Show image' : 'Hide image'}
        title={hidden ? 'Show image' : 'Hide image'}
        className="absolute right-2 top-2 z-10 flex h-8 w-8 items-center justify-center rounded-lg border border-white/20 bg-black/55 text-white backdrop-blur-sm hover:bg-black/75"
      >
        <EyeIcon open={!hidden} />
      </button>
    </div>
  );
}

function DevRows({ developer }) {
  if (!developer) return null;
  const rows = [
    ['Model', developer.model],
    ['Provider', developer.provider],
    ['Prompt', developer.prompt],
    ['API request time', developer.generationTimeMs != null ? formatDuration(developer.generationTimeMs) : null],
    ['Dimensions', developer.width && developer.height ? `${developer.width}×${developer.height}` : null],
    ['Seed', developer.seed],
    ['Steps', developer.steps],
    ['CFG', developer.cfgScale],
    ['Denoise', developer.denoise],
    ['LoRAs', Array.isArray(developer.loras)
      ? developer.loras.map((l) => `${l.name} @ ${l.strength}`).join(', ')
      : developer.loraName
        ? `${developer.loraName} @ ${developer.loraStrength}`
        : null],
    ['Heap used', developer.heapUsedMb != null ? `${developer.heapUsedMb} MB` : null],
    ['Heap max', developer.heapMaxMb != null && developer.heapMaxMb >= 0 ? `${developer.heapMaxMb} MB` : null],
  ];
  return (
    <div className="space-y-1 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-3 text-xs">
      <p className="mb-2 font-semibold uppercase tracking-wide text-[var(--text-muted)]">Developer Panel</p>
      {rows.map(([label, value]) => (
        <div key={label} className="flex justify-between gap-3 border-b border-[var(--border)] py-1">
          <span className="text-[var(--text-muted)]">{label}</span>
          <span className="max-w-[65%] text-right text-[var(--text)] break-words">{value ?? '—'}</span>
        </div>
      ))}
      {developer.note && <p className="pt-2 text-[var(--text-muted)]">{developer.note}</p>}
    </div>
  );
}

function truncate(text, n = 56) {
  const s = (text || '').trim();
  if (!s) return '—';
  return s.length > n ? `${s.slice(0, n)}…` : s;
}

function typeMeta(type) {
  if (type === 'generate') {
    return {
      title: 'Text to image',
      short: 'TXT→IMG',
      chip: 'bg-sky-500/15 text-sky-400 ring-sky-500/30',
      bar: 'from-sky-500/20 to-transparent',
    };
  }
  return {
    title: 'Image to image',
    short: 'IMG→IMG',
    chip: 'bg-violet-500/15 text-violet-400 ring-violet-500/30',
    bar: 'from-violet-500/20 to-transparent',
  };
}

function statusMeta(status) {
  if (status === 'running') return { label: 'Running', className: 'bg-sky-500/15 text-sky-400' };
  if (status === 'done') return { label: 'Done', className: 'bg-emerald-500/15 text-emerald-400' };
  if (status === 'error') return { label: 'Failed', className: 'bg-red-500/15 text-red-400' };
  return { label: 'Queued', className: 'bg-[var(--border)] text-[var(--text-muted)]' };
}

function SpecChip({ children }) {
  return (
    <span className="inline-flex items-center rounded-md bg-[var(--bg)] px-2 py-0.5 font-mono text-[10px] text-[var(--text-muted)] ring-1 ring-[var(--border)]">
      {children}
    </span>
  );
}

function JobQueue({ jobs, now, onView, onClearFinished }) {
  if (!jobs.length) return null;
  const running = jobs.filter((j) => j.status === 'running').length;

  return (
    <div className="overflow-hidden rounded-2xl border border-[var(--border)] bg-[var(--surface)] shadow-sm">
      <div className="flex items-center justify-between gap-3 border-b border-[var(--border)] bg-gradient-to-r from-[var(--accent)]/10 to-transparent px-4 py-3">
        <div>
          <p className="text-sm font-semibold text-[var(--text)]">Shared request queue</p>
          <p className="text-[11px] text-[var(--text-muted)]">
            {running > 0 ? `${running} running · ` : ''}
            {jobs.length} total · text-to-image and image-to-image share this queue
          </p>
        </div>
        <button
          type="button"
          onClick={onClearFinished}
          className="rounded-lg border border-[var(--border)] px-2.5 py-1 text-[10px] font-medium text-[var(--text-muted)] hover:text-[var(--text)]"
        >
          Clear finished
        </button>
      </div>

      <ul className="max-h-72 divide-y divide-[var(--border)] overflow-y-auto">
        {jobs.map((job) => {
          const type = typeMeta(job.type);
          const st = statusMeta(job.status);
          const elapsed = job.status === 'running' && job.startedAt
            ? now - job.startedAt
            : job.elapsedMs;
          return (
            <li key={job.id} className={`relative px-4 py-3 bg-gradient-to-r ${type.bar}`}>
              <div className="flex flex-wrap items-start justify-between gap-3">
                <div className="min-w-0 flex-1 space-y-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className={`rounded-full px-2.5 py-0.5 text-[10px] font-semibold ring-1 ${type.chip}`}>
                      {type.title}
                    </span>
                    <span className={`rounded-full px-2 py-0.5 text-[10px] font-semibold ${st.className}`}>
                      {st.label}
                    </span>
                  </div>
                  <p className="text-sm text-[var(--text)]">{truncate(job.label, 72)}</p>
                  <div className="flex flex-wrap gap-1.5">
                    <SpecChip>{job.width}×{job.height}</SpecChip>
                    <SpecChip>{job.steps} steps</SpecChip>
                    {job.cfgScale != null && <SpecChip>CFG {job.cfgScale}</SpecChip>}
                    {Array.isArray(job.loras) && job.loras.length > 0
                      ? job.loras.map((l) => (
                        <SpecChip key={l.name}>LoRA {truncate(l.name, 22)} · {l.strength}</SpecChip>
                      ))
                      : job.loraName
                        ? <SpecChip>LoRA {truncate(job.loraName, 28)} · {job.loraStrength ?? 0.8}</SpecChip>
                        : null}
                    {job.type === 'edit' && job.denoise != null && (
                      <SpecChip>denoise {job.denoise}</SpecChip>
                    )}
                  </div>
                  {job.error && <p className="text-xs text-red-400">{job.error}</p>}
                </div>
                <div className="shrink-0 text-right">
                  <p className="font-mono text-xs tabular-nums text-[var(--text-muted)]">
                    {elapsed != null ? formatDuration(elapsed) : '—'}
                  </p>
                  {job.status === 'done' && job.result && (
                    <button
                      type="button"
                      className="mt-2 text-xs font-semibold text-[var(--accent)] hover:underline"
                      onClick={() => onView(job.result)}
                    >
                      View result
                    </button>
                  )}
                </div>
              </div>
            </li>
          );
        })}
      </ul>
    </div>
  );
}

export default function ImageStudioPage() {
  const location = useLocation();
  const mode = location.pathname.includes('/edit') ? 'edit' : 'generate';

  const [status, setStatus] = useState(null);
  const [templates, setTemplates] = useState([]);
  const [history, setHistory] = useState([]);
  const [error, setError] = useState('');
  const [jobs, setJobs] = useState([]);
  const [selected, setSelected] = useState(null);
  const [now, setNow] = useState(Date.now());

  const [prompt, setPrompt] = useState('');
  const [negativePrompt, setNegativePrompt] = useState('blurry, low quality, deformed, watermark');
  const [templateId, setTemplateId] = useState('');
  const [width, setWidth] = useState(512);
  const [height, setHeight] = useState(512);
  const [steps, setSteps] = useState(20);
  const [cfgScale, setCfgScale] = useState(7);
  const [seed, setSeed] = useState('');
  const [model, setModel] = useState('SD-1.5');
  const [denoise, setDenoise] = useState(0.55);
  const [loras, setLoras] = useState([]);
  const [selectedLoras, setSelectedLoras] = useState([]); // [{ name, strength }]
  const [loraPick, setLoraPick] = useState('');

  const [editFile, setEditFile] = useState(null);
  const [editPreview, setEditPreview] = useState('');
  const [editPreset, setEditPreset] = useState('');
  const [editPrompt, setEditPrompt] = useState('');

  const refresh = useCallback(async () => {
    try {
      const [s, t, h, l] = await Promise.all([
        fetchImageStatus(),
        fetchPromptTemplates(),
        fetchImageHistory(),
        fetchLoras(),
      ]);
      setStatus(s);
      setTemplates(Array.isArray(t) ? t : []);
      setHistory(Array.isArray(h) ? h : []);
      setLoras(Array.isArray(l) ? l : []);
      if (s?.defaultModel) setModel(s.defaultModel);
      setError('');
    } catch (err) {
      setError(err.response?.data?.error || err.message || 'Failed to load Image Studio');
    }
  }, []);

  useEffect(() => {
    refresh();
  }, [refresh]);

  useEffect(() => {
    if (!editFile) {
      setEditPreview('');
      return;
    }
    const url = URL.createObjectURL(editFile);
    setEditPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [editFile]);

  const modeHistory = useMemo(() => {
    return history.filter((item) => {
      const m = String(item.mode || item.developer?.jarvisMode || '').toUpperCase();
      if (mode === 'generate') {
        return m === 'GENERATE' || m === 'TXT2IMG';
      }
      return m === 'EDIT' || m === 'IMG2IMG';
    });
  }, [history, mode]);

  useEffect(() => {
    setSelected(null);
  }, [mode]);

  const runningCount = useMemo(
    () => jobs.filter((j) => j.status === 'running').length,
    [jobs],
  );

  useEffect(() => {
    if (runningCount === 0) return undefined;
    const id = setInterval(() => setNow(Date.now()), 250);
    return () => clearInterval(id);
  }, [runningCount]);

  const patchJob = useCallback((id, patch) => {
    setJobs((prev) => prev.map((j) => (j.id === id ? { ...j, ...patch } : j)));
  }, []);

  const runJob = useCallback(async (job) => {
    const t0 = Date.now();
    patchJob(job.id, { status: 'running', startedAt: t0, error: '' });
    try {
      const result = job.type === 'generate'
        ? await generateImage(job.payload)
        : await editImage(job.file, job.payload);
      const finishedAt = Date.now();
      patchJob(job.id, {
        status: 'done',
        finishedAt,
        elapsedMs: result.generationTimeMs ?? finishedAt - t0,
        result,
      });
      if (result?.id) {
        setHistory((prev) => {
          if (prev.some((h) => h.id === result.id)) return prev;
          return [result, ...prev];
        });
        setSelected(result);
      }
      await refresh();
    } catch (err) {
      const finishedAt = Date.now();
      patchJob(job.id, {
        status: 'error',
        finishedAt,
        elapsedMs: finishedAt - t0,
        error: err.response?.data?.error || err.message || 'Job failed',
      });
    }
  }, [patchJob, refresh]);

  const applyTemplate = (id) => {
    setTemplateId(id);
    const t = templates.find((x) => x.id === id);
    if (!t) return;
    setPrompt(t.prompt || '');
    setNegativePrompt(t.negativePrompt || '');
    if (t.suggestedWidth) setWidth(t.suggestedWidth);
    if (t.suggestedHeight) setHeight(t.suggestedHeight);
    if (t.suggestedSteps != null) setSteps(t.suggestedSteps);
    if (t.suggestedCfg != null) setCfgScale(t.suggestedCfg);
  };

  const addLora = () => {
    if (!loraPick) return;
    if (selectedLoras.some((l) => l.name === loraPick)) {
      setLoraPick('');
      return;
    }
    if (selectedLoras.length >= 5) {
      setError('Maximum 5 LoRAs per job');
      return;
    }
    setSelectedLoras((prev) => [...prev, { name: loraPick, strength: 0.8 }]);
    setLoraPick('');
    setError('');
  };

  const updateLoraStrength = (name, strength) => {
    setSelectedLoras((prev) => prev.map((l) => (l.name === name ? { ...l, strength } : l)));
  };

  const removeLora = (name) => {
    setSelectedLoras((prev) => prev.filter((l) => l.name !== name));
  };

  const enqueueGenerate = () => {
    if (!prompt.trim()) {
      setError('Enter a prompt before queueing');
      return;
    }
    setError('');
    const w = Number(width);
    const h = Number(height);
    const s = Number(steps);
    const loraPayload = selectedLoras.map((l) => ({
      name: l.name,
      strength: Number(l.strength),
    }));
    const job = {
      id: crypto.randomUUID(),
      type: 'generate',
      label: truncate(prompt),
      width: w,
      height: h,
      steps: s,
      cfgScale: Number(cfgScale),
      denoise: null,
      loras: loraPayload,
      loraName: loraPayload[0]?.name || null,
      loraStrength: loraPayload[0]?.strength ?? null,
      status: 'queued',
      startedAt: null,
      finishedAt: null,
      elapsedMs: null,
      error: '',
      result: null,
      payload: {
        prompt,
        negativePrompt,
        model,
        width: w,
        height: h,
        steps: s,
        cfgScale: Number(cfgScale),
        seed: seed === '' ? null : Number(seed),
        templateId: templateId || null,
        loras: loraPayload,
      },
    };
    setJobs((prev) => [job, ...prev]);
    void runJob(job);
  };

  const enqueueEdit = () => {
    if (!editFile) {
      setError('Upload an image to edit');
      return;
    }
    setError('');
    const w = Number(width);
    const h = Number(height);
    const s = Number(steps);
    const job = {
      id: crypto.randomUUID(),
      type: 'edit',
      label: truncate(editPrompt || editPreset || editFile.name),
      width: w,
      height: h,
      steps: s,
      cfgScale: Number(cfgScale),
      denoise: Number(denoise),
      status: 'queued',
      startedAt: null,
      finishedAt: null,
      elapsedMs: null,
      error: '',
      result: null,
      file: editFile,
      payload: {
        prompt: editPrompt,
        negativePrompt,
        model,
        steps: s,
        cfgScale: Number(cfgScale),
        seed: seed === '' ? null : Number(seed),
        editPreset: editPreset || null,
        denoise: Number(denoise),
      },
    };
    setJobs((prev) => [job, ...prev]);
    void runJob(job);
  };

  const clearFinishedJobs = () => {
    setJobs((prev) => prev.filter((j) => j.status === 'running' || j.status === 'queued'));
  };

  const handleDelete = async (id) => {
    await deleteGeneratedImage(id);
    if (selected?.id === id) setSelected(null);
    await refresh();
  };

  const comfyReady = Boolean(status?.comfyuiAvailable);
  const studioReady = comfyReady || status?.ready === true;
  const modeLabel = mode === 'generate' ? 'Text to image' : 'Image to image';
  const galleryTitle = mode === 'generate' ? 'Generated gallery' : 'Edited gallery';

  return (
    <div className="h-full overflow-auto bg-[var(--bg)] text-[var(--text)]">
      <main className="mx-auto grid max-w-6xl gap-6 px-4 py-6 lg:grid-cols-[1fr_1fr]">
        {!comfyReady && (
          <div className="lg:col-span-2 rounded-xl border border-amber-500/40 bg-amber-500/10 px-4 py-3 text-sm text-amber-200">
            <p className="font-semibold">ComfyUI required for real image generation</p>
            <p className="mt-1 text-amber-100/90">
              {status?.setupHint
                || 'Start ComfyUI on port 8188 with a diffusion checkpoint. Placeholder painting is disabled.'}
            </p>
            <button
              type="button"
              onClick={refresh}
              className="mt-3 rounded-lg border border-amber-400/40 px-3 py-1.5 text-xs font-semibold text-amber-100"
            >
              Refresh status
            </button>
          </div>
        )}

        <section className="space-y-4">
          <div className={`overflow-hidden rounded-2xl border border-[var(--border)] bg-gradient-to-br ${
            mode === 'generate' ? 'from-sky-500/10 via-transparent to-transparent' : 'from-violet-500/10 via-transparent to-transparent'
          } p-4`}>
            <p className="text-[10px] font-semibold uppercase tracking-[0.14em] text-[var(--text-muted)]">
              Image Studio
            </p>
            <h2 className="mt-1 text-lg font-semibold tracking-tight">{modeLabel}</h2>
            <p className="mt-1 text-xs text-[var(--text-muted)]">
              {mode === 'generate'
                ? 'Queue text prompts. Results appear only in the Generated gallery.'
                : 'Queue edits from an uploaded image. Results appear only in the Edited gallery.'}
            </p>
          </div>

          {mode === 'generate' ? (
            <>
              <div>
                <p className="mb-2 text-xs font-semibold uppercase text-[var(--text-muted)]">Prompt templates</p>
                <div className="flex flex-wrap gap-2">
                  {templates.map((t) => (
                    <button
                      key={t.id}
                      type="button"
                      onClick={() => applyTemplate(t.id)}
                      className={`rounded-lg border px-3 py-1.5 text-xs ${
                        templateId === t.id
                          ? 'border-[var(--accent)] bg-[var(--accent)]/15 text-[var(--text)]'
                          : 'border-[var(--border)] text-[var(--text-muted)]'
                      }`}
                    >
                      {t.name}
                    </button>
                  ))}
                </div>
              </div>

              <label className="block text-xs text-[var(--text-muted)]">
                Prompt
                <textarea
                  value={prompt}
                  onChange={(e) => setPrompt(e.target.value)}
                  rows={4}
                  className="mt-1 w-full rounded-xl border border-[var(--border)] bg-[var(--input-bg)] px-3 py-2 text-sm text-[var(--text)]"
                  placeholder="Describe the image to generate"
                />
              </label>

              <div className="rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-4 space-y-3">
                <div>
                  <p className="text-xs font-semibold uppercase tracking-wide text-[var(--text-muted)]">LoRAs</p>
                  <p className="mt-1 text-[11px] text-[var(--text-muted)]">
                    Optional — stack up to 5 SD 1.5 LoRAs. Folder:{' '}
                    <span className="font-mono">D:\ProgramsOrToolsMemory\ComfyUI\models\loras</span>
                  </p>
                </div>
                <div className="flex gap-2">
                  <select
                    value={loraPick}
                    onChange={(e) => setLoraPick(e.target.value)}
                    className="min-w-0 flex-1 rounded-xl border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm text-[var(--text)]"
                  >
                    <option value="">Add a LoRA…</option>
                    {loras
                      .filter((name) => !selectedLoras.some((l) => l.name === name))
                      .map((name) => (
                        <option key={name} value={name}>{name}</option>
                      ))}
                  </select>
                  <button
                    type="button"
                    onClick={addLora}
                    disabled={!loraPick || selectedLoras.length >= 5}
                    className="shrink-0 rounded-xl border border-[var(--border)] px-3 py-2 text-xs font-semibold text-[var(--text)] disabled:opacity-40"
                  >
                    Add
                  </button>
                </div>
                {selectedLoras.length === 0 ? (
                  <p className="text-[11px] text-[var(--text-muted)]">None selected — base checkpoint only.</p>
                ) : (
                  <ul className="space-y-3">
                    {selectedLoras.map((l, idx) => (
                      <li key={l.name} className="rounded-xl border border-[var(--border)] bg-[var(--bg)] px-3 py-2">
                        <div className="flex items-start justify-between gap-2">
                          <div className="min-w-0">
                            <p className="truncate text-xs font-medium text-[var(--text)]">
                              #{idx + 1} {l.name}
                            </p>
                            <label className="mt-2 block text-[10px] text-[var(--text-muted)]">
                              Strength: {l.strength}
                              <input
                                type="range"
                                min="0"
                                max="1.5"
                                step="0.05"
                                value={l.strength}
                                onChange={(e) => updateLoraStrength(l.name, Number(e.target.value))}
                                className="mt-1 w-full"
                              />
                            </label>
                          </div>
                          <button
                            type="button"
                            onClick={() => removeLora(l.name)}
                            className="shrink-0 text-[10px] text-red-400"
                          >
                            Remove
                          </button>
                        </div>
                      </li>
                    ))}
                  </ul>
                )}
                {!loras.length && (
                  <p className="text-[11px] text-amber-500/90">
                    No LoRA files found yet. Add `.safetensors` to the folder above, then refresh.
                  </p>
                )}
              </div>
            </>
          ) : (
            <>
              <div className="rounded-xl border border-dashed border-[var(--border)] bg-[var(--surface)] p-4 text-center">
                {editPreview ? (
                  <BlurHideImage
                    src={editPreview}
                    wrapClassName="mx-auto inline-block max-w-full overflow-hidden rounded-lg"
                    className="mx-auto max-h-48 rounded-lg object-contain"
                  />
                ) : (
                  <p className="text-sm text-[var(--text-muted)]">Upload an image for image-to-image</p>
                )}
                <input
                  type="file"
                  accept="image/png,image/jpeg,image/jpg,image/webp"
                  className="mt-3 text-xs"
                  onChange={(e) => setEditFile(e.target.files?.[0] || null)}
                />
              </div>
              <label className="block text-xs text-[var(--text-muted)]">
                Edit preset
                <select
                  value={editPreset}
                  onChange={(e) => setEditPreset(e.target.value)}
                  className="mt-1 w-full rounded-xl border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm text-[var(--text)]"
                >
                  {EDIT_PRESETS.map((p) => (
                    <option key={p.id || 'custom'} value={p.id}>{p.label}</option>
                  ))}
                </select>
              </label>
              <label className="block text-xs text-[var(--text-muted)]">
                Extra prompt
                <textarea
                  value={editPrompt}
                  onChange={(e) => setEditPrompt(e.target.value)}
                  rows={3}
                  className="mt-1 w-full rounded-xl border border-[var(--border)] bg-[var(--input-bg)] px-3 py-2 text-sm text-[var(--text)]"
                />
              </label>
              <label className="block text-xs text-[var(--text-muted)]">
                Denoise (image-to-image strength): {denoise}
                <input
                  type="range"
                  min="0.2"
                  max="0.9"
                  step="0.05"
                  value={denoise}
                  onChange={(e) => setDenoise(Number(e.target.value))}
                  className="mt-2 w-full"
                />
                <span className="text-[10px] text-[var(--text-muted)]">Lower keeps the source; higher changes more</span>
              </label>
            </>
          )}

          <label className="block text-xs text-[var(--text-muted)]">
            Negative prompt
            <textarea
              value={negativePrompt}
              onChange={(e) => setNegativePrompt(e.target.value)}
              rows={2}
              className="mt-1 w-full rounded-xl border border-[var(--border)] bg-[var(--input-bg)] px-3 py-2 text-sm text-[var(--text)]"
            />
          </label>

          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
            <Field label="Width" value={width} onChange={setWidth} type="number" />
            <Field label="Height" value={height} onChange={setHeight} type="number" />
            <Field label="Steps" value={steps} onChange={setSteps} type="number" />
            <Field label="CFG scale" value={cfgScale} onChange={setCfgScale} type="number" step="0.1" />
            <Field label="Seed (optional)" value={seed} onChange={setSeed} placeholder="random" />
            <Field label="Model" value={model} onChange={setModel} />
          </div>

          <button
            type="button"
            disabled={!studioReady || (mode === 'edit' && !editFile)}
            onClick={mode === 'generate' ? enqueueGenerate : enqueueEdit}
            className="w-full rounded-xl bg-[var(--accent)] px-4 py-3 text-sm font-semibold text-white shadow-sm transition hover:opacity-95 disabled:opacity-50"
          >
            {!studioReady
              ? 'ComfyUI required'
              : mode === 'generate'
                ? runningCount > 0
                  ? 'Queue another text-to-image'
                  : 'Queue text-to-image'
                : runningCount > 0
                  ? 'Queue another image-to-image'
                  : 'Queue image-to-image'}
          </button>

          {error && (
            <p className="rounded-xl border border-red-500/30 bg-red-500/10 px-3 py-2 text-sm text-red-400">{error}</p>
          )}

          <JobQueue
            jobs={jobs}
            now={now}
            onView={setSelected}
            onClearFinished={clearFinishedJobs}
          />

          <DevRows developer={selected?.developer} />
        </section>

        <section className="space-y-4">
          {selected && (
            <div className="overflow-hidden rounded-2xl border border-[var(--border)] bg-[var(--surface)]">
              <BlurHideImage
                src={generatedImageUrl(selected.imageUrl || selected.id)}
                alt={selected.prompt}
                wrapClassName="overflow-hidden bg-black/20"
                className="max-h-[420px] w-full object-contain"
              />
              <div className="border-t border-[var(--border)] p-3 text-xs text-[var(--text-muted)]">
                {selected.mode} · {selected.provider} · {selected.width}×{selected.height} · seed {selected.seed}
                {selected.generationTimeMs != null && (
                  <> · API {formatDuration(selected.generationTimeMs)}</>
                )}
              </div>
            </div>
          )}

          <div>
            <div className="mb-2 flex items-end justify-between gap-2">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wide text-[var(--text-muted)]">{galleryTitle}</p>
                <p className="text-[11px] text-[var(--text-muted)]">
                  {mode === 'generate'
                    ? 'Only text-to-image outputs'
                    : 'Only image-to-image outputs'}
                </p>
              </div>
              <span className="rounded-full bg-[var(--surface)] px-2.5 py-1 text-[10px] font-medium text-[var(--text-muted)] ring-1 ring-[var(--border)]">
                {modeHistory.length}
              </span>
            </div>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
              {modeHistory.map((item) => (
                <div key={item.id} className="overflow-hidden rounded-xl border border-[var(--border)] bg-[var(--surface)]">
                  <BlurHideImage
                    src={generatedImageUrl(item.imageUrl || item.id)}
                    wrapClassName="w-full overflow-hidden"
                    className="h-28 w-full object-cover"
                    onImageClick={() => setSelected(item)}
                  />
                  <div className="flex items-center justify-between gap-1 px-2 py-1.5">
                    <p className="truncate text-[10px] text-[var(--text-muted)]">
                      {item.width}×{item.height}
                      {item.generationTimeMs != null ? ` · ${formatDuration(item.generationTimeMs)}` : ''}
                    </p>
                    <button
                      type="button"
                      onClick={() => handleDelete(item.id)}
                      className="text-[10px] text-red-400"
                    >
                      Delete
                    </button>
                  </div>
                </div>
              ))}
              {!modeHistory.length && (
                <p className="col-span-full rounded-xl border border-dashed border-[var(--border)] px-4 py-8 text-center text-sm text-[var(--text-muted)]">
                  No {mode === 'generate' ? 'generated' : 'edited'} images yet.
                </p>
              )}
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}

function Field({ label, value, onChange, type = 'text', step, placeholder }) {
  return (
    <label className="block text-xs text-[var(--text-muted)]">
      {label}
      <input
        type={type}
        step={step}
        placeholder={placeholder}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="mt-1 w-full rounded-lg border border-[var(--border)] bg-[var(--bg)] px-2 py-1.5 text-sm text-[var(--text)]"
      />
    </label>
  );
}
