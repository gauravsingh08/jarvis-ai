import { useCallback, useEffect, useState } from 'react';
import AppNav from '../components/AppNav';
import ThemeToggle from '../components/ThemeToggle';
import { useTheme } from '../hooks/useTheme';
import {
  deleteGeneratedImage,
  editImage,
  fetchImageHistory,
  fetchImageStatus,
  fetchPromptTemplates,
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

function DevRows({ developer }) {
  if (!developer) return null;
  const rows = [
    ['Model', developer.model],
    ['Provider', developer.provider],
    ['Prompt', developer.prompt],
    ['Generation time', developer.generationTimeMs != null ? `${developer.generationTimeMs} ms` : null],
    ['Dimensions', developer.width && developer.height ? `${developer.width}×${developer.height}` : null],
    ['Seed', developer.seed],
    ['Steps', developer.steps],
    ['CFG', developer.cfgScale],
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

export default function ImageStudioPage() {
  const { theme, toggleTheme } = useTheme();
  const [tab, setTab] = useState('generate');
  const [status, setStatus] = useState(null);
  const [templates, setTemplates] = useState([]);
  const [history, setHistory] = useState([]);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [selected, setSelected] = useState(null);

  const [prompt, setPrompt] = useState('');
  const [negativePrompt, setNegativePrompt] = useState('');
  const [templateId, setTemplateId] = useState('');
  const [width, setWidth] = useState(1024);
  const [height, setHeight] = useState(1024);
  const [steps, setSteps] = useState(4);
  const [cfgScale, setCfgScale] = useState(1);
  const [seed, setSeed] = useState('');
  const [model, setModel] = useState('FLUX.1-schnell');

  const [editFile, setEditFile] = useState(null);
  const [editPreview, setEditPreview] = useState('');
  const [editPreset, setEditPreset] = useState('');
  const [editPrompt, setEditPrompt] = useState('');

  const refresh = useCallback(async () => {
    try {
      const [s, t, h] = await Promise.all([
        fetchImageStatus(),
        fetchPromptTemplates(),
        fetchImageHistory(),
      ]);
      setStatus(s);
      setTemplates(Array.isArray(t) ? t : []);
      setHistory(Array.isArray(h) ? h : []);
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

  const handleGenerate = async () => {
    setBusy(true);
    setError('');
    try {
      const result = await generateImage({
        prompt,
        negativePrompt,
        model,
        width: Number(width),
        height: Number(height),
        steps: Number(steps),
        cfgScale: Number(cfgScale),
        seed: seed === '' ? null : Number(seed),
        templateId: templateId || null,
      });
      setSelected(result);
      await refresh();
    } catch (err) {
      setError(err.response?.data?.error || err.message || 'Generation failed');
    } finally {
      setBusy(false);
    }
  };

  const handleEdit = async () => {
    if (!editFile) {
      setError('Upload an image to edit');
      return;
    }
    setBusy(true);
    setError('');
    try {
      const result = await editImage(editFile, {
        prompt: editPrompt,
        negativePrompt,
        model,
        steps: Number(steps),
        cfgScale: Number(cfgScale),
        seed: seed === '' ? null : Number(seed),
        editPreset: editPreset || null,
      });
      setSelected(result);
      await refresh();
    } catch (err) {
      setError(err.response?.data?.error || err.message || 'Edit failed');
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async (id) => {
    await deleteGeneratedImage(id);
    if (selected?.id === id) setSelected(null);
    await refresh();
  };

  const comfyReady = Boolean(status?.comfyuiAvailable);
  const studioReady = comfyReady || status?.ready === true;

  return (
    <div className="min-h-screen bg-[var(--bg)] text-[var(--text)]">
      <header className="sticky top-0 z-20 border-b border-[var(--border)] bg-[var(--header-blur)] backdrop-blur-md">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <div>
            <p className="text-sm font-semibold tracking-wide">JARVIS Image Studio</p>
            <p className="text-xs text-[var(--text-muted)]">
              Local text-to-image & edits · provider {status?.activeProvider || '…'}
              {comfyReady ? ' (ComfyUI online)' : ' (ComfyUI offline)'}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <AppNav />
            <ThemeToggle theme={theme} onToggle={toggleTheme} />
          </div>
        </div>
      </header>

      <main className="mx-auto grid max-w-6xl gap-6 px-4 py-6 lg:grid-cols-[1fr_1fr]">
        {!comfyReady && (
          <div className="lg:col-span-2 rounded-xl border border-amber-500/40 bg-amber-500/10 px-4 py-3 text-sm text-amber-200">
            <p className="font-semibold">ComfyUI required for real image generation</p>
            <p className="mt-1 text-amber-100/90">
              {status?.setupHint
                || 'Start ComfyUI on port 8188 with a diffusion checkpoint. Placeholder painting is disabled.'}
            </p>
            <pre className="mt-2 overflow-x-auto rounded-lg bg-black/30 p-2 text-xs text-amber-50">{`# From the jarvis repo:
.\\scripts\\start-comfyui.ps1

# Checkpoint (CPU-friendly SD1.5 default in application.yml):
#   ComfyUI\\models\\checkpoints\\${status?.checkpoint || 'v1-5-pruned-emaonly.safetensors'}
# On a CUDA GPU you can switch to flux1-schnell-fp8.safetensors

# Docs: docs/phase9-multimodal.md`}</pre>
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
          <div className="flex gap-1 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-1">
            {['generate', 'edit'].map((id) => (
              <button
                key={id}
                type="button"
                onClick={() => setTab(id)}
                className={`flex-1 rounded-lg px-3 py-1.5 text-xs font-semibold capitalize ${
                  tab === id ? 'bg-[var(--accent)] text-white' : 'text-[var(--text-muted)]'
                }`}
              >
                {id === 'generate' ? 'Text → Image' : 'Image Edit'}
              </button>
            ))}
          </div>

          {tab === 'generate' ? (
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
            </>
          ) : (
            <>
              <div className="rounded-xl border border-dashed border-[var(--border)] bg-[var(--surface)] p-4 text-center">
                {editPreview ? (
                  <img src={editPreview} alt="" className="mx-auto max-h-48 rounded-lg object-contain" />
                ) : (
                  <p className="text-sm text-[var(--text-muted)]">Upload an image to edit</p>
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
            disabled={busy || !studioReady}
            onClick={tab === 'generate' ? handleGenerate : handleEdit}
            className="w-full rounded-lg bg-[var(--accent)] px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-50"
          >
            {busy ? 'Working…' : !studioReady ? 'ComfyUI required' : tab === 'generate' ? 'Generate image' : 'Apply edit'}
          </button>

          {error && (
            <p className="rounded-xl border border-red-500/30 bg-red-500/10 px-3 py-2 text-sm text-red-400">{error}</p>
          )}

          <DevRows developer={selected?.developer} />
        </section>

        <section className="space-y-4">
          {selected && (
            <div className="overflow-hidden rounded-2xl border border-[var(--border)] bg-[var(--surface)]">
              <img
                src={generatedImageUrl(selected.imageUrl || selected.id)}
                alt={selected.prompt}
                className="max-h-[420px] w-full object-contain bg-black/20"
              />
              <div className="border-t border-[var(--border)] p-3 text-xs text-[var(--text-muted)]">
                {selected.mode} · {selected.provider} · {selected.width}×{selected.height} · seed {selected.seed}
              </div>
            </div>
          )}

          <div>
            <p className="mb-2 text-xs font-semibold uppercase text-[var(--text-muted)]">History</p>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3">
              {history.map((item) => (
                <div key={item.id} className="overflow-hidden rounded-xl border border-[var(--border)] bg-[var(--surface)]">
                  <button type="button" className="block w-full" onClick={() => setSelected(item)}>
                    <img
                      src={generatedImageUrl(item.imageUrl || item.id)}
                      alt=""
                      className="h-28 w-full object-cover"
                    />
                  </button>
                  <div className="flex items-center justify-between gap-1 px-2 py-1.5">
                    <p className="truncate text-[10px] text-[var(--text-muted)]">{item.mode}</p>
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
              {!history.length && (
                <p className="col-span-full text-sm text-[var(--text-muted)]">No generated images yet.</p>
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
