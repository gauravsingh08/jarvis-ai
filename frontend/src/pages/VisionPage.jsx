import { useEffect, useMemo, useRef, useState } from 'react';
import AppNav from '../components/AppNav';
import DeveloperPanel from '../components/DeveloperPanel';
import ThemeToggle from '../components/ThemeToggle';
import { useTheme } from '../hooks/useTheme';
import { fetchVisionStatus, runOcr, streamVisionChat } from '../services/visionApi';

const ACCEPT = 'image/png,image/jpeg,image/jpg,image/webp';

export default function VisionPage() {
  const { theme, toggleTheme } = useTheme();
  const [models, setModels] = useState([]);
  const [model, setModel] = useState('');
  const [visionReady, setVisionReady] = useState(false);
  const [setupHint, setSetupHint] = useState('');
  const [temperature, setTemperature] = useState(0.2);
  const [files, setFiles] = useState([]);
  const [previews, setPreviews] = useState([]);
  const [message, setMessage] = useState('');
  const [answer, setAnswer] = useState('');
  const [streaming, setStreaming] = useState(false);
  const [error, setError] = useState('');
  const [runOcrFlag, setRunOcrFlag] = useState(false);
  const [ocrOpen, setOcrOpen] = useState(true);
  const [ocrText, setOcrText] = useState('');
  const [ocrMeta, setOcrMeta] = useState(null);
  const [ocrBusy, setOcrBusy] = useState(false);
  const [meta, setMeta] = useState(null);
  const [dragOver, setDragOver] = useState(false);
  const inputRef = useRef(null);
  const abortRef = useRef(null);

  const loadStatus = async () => {
    try {
      const status = await fetchVisionStatus();
      const modelsList = Array.isArray(status.models) ? status.models : [];
      setModels(modelsList);
      setVisionReady(Boolean(status.ready));
      setSetupHint(status.setupHint || '');
      setModel(status.recommended || modelsList[0] || '');
      setError('');
    } catch (err) {
      setVisionReady(false);
      setError(err.response?.data?.error || err.message || 'Failed to load vision status');
    }
  };

  useEffect(() => {
    loadStatus();
  }, []);

  useEffect(() => {
    const urls = files.map((f) => URL.createObjectURL(f));
    setPreviews(urls);
    return () => urls.forEach((u) => URL.revokeObjectURL(u));
  }, [files]);

  const canSend = useMemo(
    () => visionReady && files.length > 0 && message.trim() && !streaming && Boolean(model),
    [visionReady, files, message, streaming, model],
  );

  const addFiles = (fileList) => {
    const next = Array.from(fileList || []).filter((f) =>
      /\.(png|jpe?g|webp)$/i.test(f.name),
    );
    if (!next.length) {
      setError('Use PNG, JPG, JPEG, or WEBP images.');
      return;
    }
    setFiles((prev) => [...prev, ...next].slice(0, 4));
    setError('');
    setAnswer('');
    setMeta(null);
    setOcrText('');
    setOcrMeta(null);
  };

  const removeFile = (idx) => {
    setFiles((prev) => prev.filter((_, i) => i !== idx));
  };

  const handleOcrOnly = async () => {
    if (!files.length) return;
    setOcrBusy(true);
    setError('');
    try {
      const result = await runOcr(files, model);
      setOcrText(result.text || '');
      setOcrMeta(result);
      setOcrOpen(true);
    } catch (err) {
      setError(err.response?.data?.error || err.message || 'OCR failed');
    } finally {
      setOcrBusy(false);
    }
  };

  const handleSend = async () => {
    if (!canSend) return;
    setStreaming(true);
    setAnswer('');
    setMeta(null);
    setError('');
    abortRef.current?.abort();
    const controller = new AbortController();
    abortRef.current = controller;

    await streamVisionChat(
      {
        message: message.trim(),
        files,
        model,
        temperature,
        runOcr: runOcrFlag,
      },
      {
        signal: controller.signal,
        onToken: (token) => setAnswer((prev) => prev + token),
        onMeta: (m) => {
          setMeta(m);
          const ocr = m?.debug?.ocr;
          if (ocr?.text) {
            setOcrText(ocr.text);
            setOcrMeta(ocr);
            setOcrOpen(true);
          }
        },
        onDone: () => setStreaming(false),
        onError: (err) => {
          setError(err.message || 'Vision chat failed');
          setStreaming(false);
        },
      },
    );
  };

  return (
    <div className="min-h-screen bg-[var(--bg)] text-[var(--text)]">
      <header className="sticky top-0 z-20 border-b border-[var(--border)] bg-[var(--header-blur)] backdrop-blur-md">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <div>
            <p className="text-sm font-semibold tracking-wide">JARVIS Vision</p>
            <p className="text-xs text-[var(--text-muted)]">Ask questions about images with a local vision model</p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <AppNav />
            <ThemeToggle theme={theme} onToggle={toggleTheme} />
          </div>
        </div>
      </header>

      <main className="mx-auto grid max-w-6xl gap-6 px-4 py-6 lg:grid-cols-[1.1fr_0.9fr]">
        {!visionReady && (
          <div className="lg:col-span-2 rounded-xl border border-amber-500/40 bg-amber-500/10 px-4 py-3 text-sm text-amber-200">
            <p className="font-semibold">Vision model required</p>
            <p className="mt-1 text-amber-100/90">{setupHint || 'Install a vision model with Ollama, then refresh.'}</p>
            <pre className="mt-2 overflow-x-auto rounded-lg bg-black/30 p-2 text-xs text-amber-50">ollama pull qwen2.5vl
# or smaller: ollama pull qwen2.5vl:3b
# or: ollama pull llava</pre>
            <button
              type="button"
              onClick={loadStatus}
              className="mt-3 rounded-lg border border-amber-400/40 px-3 py-1.5 text-xs font-semibold text-amber-100"
            >
              Refresh status
            </button>
          </div>
        )}

        <section className="space-y-4">
          <div
            onDragOver={(e) => {
              e.preventDefault();
              setDragOver(true);
            }}
            onDragLeave={() => setDragOver(false)}
            onDrop={(e) => {
              e.preventDefault();
              setDragOver(false);
              addFiles(e.dataTransfer.files);
            }}
            className={`rounded-2xl border border-dashed px-4 py-8 text-center transition-colors ${
              dragOver
                ? 'border-[var(--accent)] bg-[var(--accent)]/10'
                : 'border-[var(--border)] bg-[var(--surface)]'
            }`}
          >
            <p className="text-sm font-medium">Drop images here</p>
            <p className="mt-1 text-xs text-[var(--text-muted)]">PNG · JPG · JPEG · WEBP · up to 4</p>
            <button
              type="button"
              onClick={() => inputRef.current?.click()}
              className="mt-4 rounded-lg bg-[var(--accent)] px-4 py-2 text-xs font-semibold text-white"
            >
              Choose files
            </button>
            <input
              ref={inputRef}
              type="file"
              accept={ACCEPT}
              multiple
              className="hidden"
              onChange={(e) => addFiles(e.target.files)}
            />
          </div>

          {previews.length > 0 && (
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {previews.map((src, idx) => (
                <div key={src} className="relative overflow-hidden rounded-xl border border-[var(--border)] bg-[var(--surface)]">
                  <img src={src} alt="" className="h-28 w-full object-cover" />
                  <button
                    type="button"
                    onClick={() => removeFile(idx)}
                    className="absolute right-1 top-1 rounded-md bg-black/60 px-1.5 py-0.5 text-[10px] text-white"
                  >
                    Remove
                  </button>
                </div>
              ))}
            </div>
          )}

          <div className="flex flex-wrap items-center gap-3 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-3">
            <label className="text-xs text-[var(--text-muted)]">
              Model
              <select
                value={model}
                onChange={(e) => setModel(e.target.value)}
                className="ml-2 rounded-lg border border-[var(--border)] bg-[var(--bg)] px-2 py-1 text-[var(--text)]"
              >
                {models.map((m) => (
                  <option key={m} value={m}>{m}</option>
                ))}
                {!models.includes(model) && model && <option value={model}>{model}</option>}
              </select>
            </label>
            <label className="text-xs text-[var(--text-muted)]">
              Temp
              <input
                type="number"
                min={0}
                max={1}
                step={0.1}
                value={temperature}
                onChange={(e) => setTemperature(Number(e.target.value))}
                className="ml-2 w-16 rounded-lg border border-[var(--border)] bg-[var(--bg)] px-2 py-1 text-[var(--text)]"
              />
            </label>
            <label className="flex items-center gap-2 text-xs text-[var(--text)]">
              <input
                type="checkbox"
                checked={runOcrFlag}
                onChange={(e) => setRunOcrFlag(e.target.checked)}
              />
              Run OCR before ask
            </label>
            <button
              type="button"
              disabled={!files.length || ocrBusy || !visionReady}
              onClick={handleOcrOnly}
              className="rounded-lg border border-[var(--border)] px-3 py-1.5 text-xs font-medium disabled:opacity-50"
            >
              {ocrBusy ? 'Extracting…' : 'Extract text'}
            </button>
          </div>

          <textarea
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            rows={4}
            placeholder="Explain this architecture diagram… / Read the error message… / What objects do you see?"
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--input-bg)] px-3 py-3 text-sm outline-none focus:border-[var(--accent)]"
          />

          <div className="flex gap-2">
            <button
              type="button"
              disabled={!canSend}
              onClick={handleSend}
              className="rounded-lg bg-[var(--accent)] px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
            >
              {streaming ? 'Generating…' : 'Ask about image'}
            </button>
            {streaming && (
              <button
                type="button"
                onClick={() => abortRef.current?.abort()}
                className="rounded-lg border border-[var(--border)] px-4 py-2 text-sm"
              >
                Stop
              </button>
            )}
          </div>

          {error && (
            <p className="rounded-xl border border-red-500/30 bg-red-500/10 px-3 py-2 text-sm text-red-400">{error}</p>
          )}
        </section>

        <section className="space-y-4">
          {(ocrText || ocrMeta) && (
            <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)]">
              <button
                type="button"
                onClick={() => setOcrOpen((v) => !v)}
                className="flex w-full items-center justify-between px-3 py-2 text-left text-xs font-semibold uppercase tracking-wide text-[var(--text-muted)]"
              >
                OCR extracted text
                <span>{ocrOpen ? 'Hide' : 'Show'}</span>
              </button>
              {ocrOpen && (
                <div className="border-t border-[var(--border)] px-3 py-3">
                  <pre className="max-h-48 overflow-auto whitespace-pre-wrap text-xs text-[var(--text)]">{ocrText || '(no text found)'}</pre>
                  {ocrMeta?.durationMs != null && (
                    <p className="mt-2 text-[11px] text-[var(--text-muted)]">
                      {ocrMeta.engine} · {ocrMeta.durationMs} ms
                    </p>
                  )}
                </div>
              )}
            </div>
          )}

          <div className="min-h-[220px] rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4">
            <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-[var(--text-muted)]">Answer</p>
            <div className="whitespace-pre-wrap text-sm leading-relaxed">
              {answer || (streaming ? '…' : 'Upload an image and ask a question.')}
            </div>
          </div>

          <DeveloperPanel meta={meta} />
        </section>
      </main>
    </div>
  );
}
