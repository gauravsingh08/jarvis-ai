import { useEffect, useMemo, useState } from 'react';
import {
  advancedEditorArtifactUrl,
  cancelAdvancedEditJob,
  createAdvancedEditJob,
  fetchAdvancedEditJob,
  fetchAdvancedEditJobs,
  fetchAdvancedEditorStatus,
  retryAdvancedEditJob,
} from '../services/advancedEditorApi';

const EXAMPLE_PROMPTS = [
  'Remove the hat.',
  'Replace the background with a beach.',
  'Turn this into sunset.',
  'Enhance the face.',
  'Upscale this image.',
];

function statusTone(status) {
  switch (status) {
    case 'SUCCEEDED':
      return 'text-emerald-600';
    case 'FAILED':
      return 'text-red-600';
    case 'CANCELLED':
      return 'text-[var(--text-muted)]';
    case 'RUNNING':
    case 'QUEUED':
      return 'text-amber-600';
    default:
      return 'text-[var(--text)]';
  }
}

export default function AdvancedAiEditorPage() {
  const [file, setFile] = useState(null);
  const [preview, setPreview] = useState('');
  const [prompt, setPrompt] = useState('Remove the hat.');
  const [steps, setSteps] = useState(40);
  const [guidance, setGuidance] = useState(7);
  const [maxEdge, setMaxEdge] = useState(1024);
  const [width, setWidth] = useState('');
  const [height, setHeight] = useState('');
  const [strength, setStrength] = useState(0.92);
  const [status, setStatus] = useState(null);
  const [jobs, setJobs] = useState([]);
  const [selectedId, setSelectedId] = useState(null);
  const [selected, setSelected] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const selectedJob = selected || jobs.find((j) => j.id === selectedId) || null;

  const previewUrl = useMemo(() => {
    if (selectedJob?.outputUrl) return advancedEditorArtifactUrl(selectedJob.outputUrl);
    if (preview) return preview;
    if (selectedJob?.inputUrl) return advancedEditorArtifactUrl(selectedJob.inputUrl);
    return '';
  }, [selectedJob, preview]);

  const refreshStatus = async () => {
    try {
      setStatus(await fetchAdvancedEditorStatus());
    } catch (err) {
      setStatus(null);
    }
  };

  const refreshJobs = async () => {
    const list = await fetchAdvancedEditJobs();
    setJobs(list);
    return list;
  };

  useEffect(() => {
    refreshStatus();
    refreshJobs().catch(() => setError('Could not load advanced editor jobs'));
  }, []);

  useEffect(() => {
    if (!file) {
      setPreview('');
      return undefined;
    }
    const url = URL.createObjectURL(file);
    setPreview(url);
    return () => URL.revokeObjectURL(url);
  }, [file]);

  useEffect(() => {
    const active = jobs.some((j) => j.status === 'QUEUED' || j.status === 'RUNNING');
    if (!active && !selectedId) return undefined;
    const timer = setInterval(async () => {
      try {
        const list = await refreshJobs();
        if (selectedId) {
          const fresh = await fetchAdvancedEditJob(selectedId);
          setSelected(fresh);
          setJobs((prev) => prev.map((j) => (j.id === fresh.id ? fresh : j)));
        } else if (list[0] && (list[0].status === 'QUEUED' || list[0].status === 'RUNNING')) {
          setSelectedId(list[0].id);
          setSelected(await fetchAdvancedEditJob(list[0].id));
        }
      } catch {
        /* ignore poll errors */
      }
    }, 1200);
    return () => clearInterval(timer);
  }, [jobs, selectedId]);

  const onSubmit = async () => {
    setError('');
    if (!file) {
      setError('Upload an image first');
      return;
    }
    if (!prompt.trim()) {
      setError('Describe the edit you want');
      return;
    }
    setBusy(true);
    try {
      const job = await createAdvancedEditJob(file, prompt.trim(), {
        steps,
        guidance,
        maxEdge,
        width: width === '' ? undefined : Number(width),
        height: height === '' ? undefined : Number(height),
        strength,
      });
      setSelectedId(job.id);
      setSelected(job);
      await refreshJobs();
      await refreshStatus();
    } catch (err) {
      setError(err?.response?.data?.message || err.message || 'Failed to start edit job');
    } finally {
      setBusy(false);
    }
  };

  const onSelectJob = async (id) => {
    setSelectedId(id);
    try {
      setSelected(await fetchAdvancedEditJob(id));
    } catch (err) {
      setError(err.message || 'Failed to load job');
    }
  };

  const onCancel = async () => {
    if (!selectedId) return;
    try {
      const job = await cancelAdvancedEditJob(selectedId);
      setSelected(job);
      await refreshJobs();
    } catch (err) {
      setError(err.message || 'Cancel failed');
    }
  };

  const onRetry = async () => {
    if (!selectedId) return;
    try {
      const job = await retryAdvancedEditJob(selectedId);
      setSelected(job);
      await refreshJobs();
    } catch (err) {
      setError(err?.response?.data?.message || err.message || 'Retry failed');
    }
  };

  return (
    <div className="mx-auto grid max-w-6xl gap-6 p-4 lg:grid-cols-[1fr_1fr]">
      <section className="space-y-4">
        <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4">
          <p className="text-sm text-[var(--text-muted)]">
            High-quality multi-stage editing. Independent from Quick Generator (SD 1.5).
            Jobs run asynchronously — progress updates as each pipeline stage finishes.
          </p>
          <div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-[var(--text-muted)]">
            <span>
              Worker:{' '}
              {status?.workerAvailable ? (
                <span className="text-emerald-600">online</span>
              ) : (
                <span className="text-amber-600">offline (stubs)</span>
              )}
            </span>
            <span>Active jobs: {status?.activeJobs ?? 0}</span>
            <button
              type="button"
              className="underline"
              onClick={() => {
                refreshStatus();
                refreshJobs();
              }}
            >
              Refresh status
            </button>
          </div>
        </div>

        <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4 space-y-3">
          <label className="block text-sm font-medium">Source image</label>
          <input
            type="file"
            accept="image/*"
            onChange={(e) => setFile(e.target.files?.[0] || null)}
            className="block w-full text-sm"
          />
          {preview && (
            <img src={preview} alt="Upload preview" className="mt-2 max-h-48 rounded-lg object-contain" />
          )}

          <label className="block text-sm font-medium pt-2">Edit prompt</label>
          <textarea
            value={prompt}
            onChange={(e) => setPrompt(e.target.value)}
            rows={3}
            className="w-full rounded-lg border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm"
            placeholder="e.g. Remove the sunglasses"
          />
          <div className="flex flex-wrap gap-2">
            {EXAMPLE_PROMPTS.map((p) => (
              <button
                key={p}
                type="button"
                className="rounded-full border border-[var(--border)] px-3 py-1 text-xs hover:bg-[var(--bg)]"
                onClick={() => setPrompt(p)}
              >
                {p}
              </button>
            ))}
          </div>

          <div className="rounded-lg border border-[var(--border)] bg-[var(--bg)] p-3 space-y-2">
            <div className="text-sm font-medium">SDXL settings</div>
            <p className="text-xs text-[var(--text-muted)]">
              Used for sunglasses / clothes / hair / generative edits. Leave width &amp; height empty to keep aspect
              via max edge.
            </p>
            <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
              <label className="text-xs space-y-1">
                <span>Steps (10–80)</span>
                <input
                  type="number"
                  min={10}
                  max={80}
                  value={steps}
                  onChange={(e) => setSteps(Number(e.target.value))}
                  className="w-full rounded border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-sm"
                />
              </label>
              <label className="text-xs space-y-1">
                <span>CFG / guidance (1–20)</span>
                <input
                  type="number"
                  min={1}
                  max={20}
                  step={0.5}
                  value={guidance}
                  onChange={(e) => setGuidance(Number(e.target.value))}
                  className="w-full rounded border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-sm"
                />
              </label>
              <label className="text-xs space-y-1">
                <span>Max edge</span>
                <input
                  type="number"
                  min={512}
                  max={1536}
                  step={64}
                  value={maxEdge}
                  onChange={(e) => setMaxEdge(Number(e.target.value))}
                  className="w-full rounded border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-sm"
                />
              </label>
              <label className="text-xs space-y-1">
                <span>Width (optional)</span>
                <input
                  type="number"
                  min={512}
                  max={1536}
                  step={8}
                  placeholder="auto"
                  value={width}
                  onChange={(e) => setWidth(e.target.value)}
                  className="w-full rounded border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-sm"
                />
              </label>
              <label className="text-xs space-y-1">
                <span>Height (optional)</span>
                <input
                  type="number"
                  min={512}
                  max={1536}
                  step={8}
                  placeholder="auto"
                  value={height}
                  onChange={(e) => setHeight(e.target.value)}
                  className="w-full rounded border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-sm"
                />
              </label>
              <label className="text-xs space-y-1">
                <span>Strength (0.35–1)</span>
                <input
                  type="number"
                  min={0.35}
                  max={1}
                  step={0.01}
                  value={strength}
                  onChange={(e) => setStrength(Number(e.target.value))}
                  className="w-full rounded border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-sm"
                />
              </label>
            </div>
          </div>

          {error && <p className="text-sm text-red-600">{error}</p>}

          <div className="flex flex-wrap gap-2 pt-1">
            <button
              type="button"
              disabled={busy}
              onClick={onSubmit}
              className="rounded-lg bg-[var(--accent)] px-4 py-2 text-sm font-medium text-white disabled:opacity-50"
            >
              {busy ? 'Starting…' : 'Start advanced edit'}
            </button>
            {selectedJob && (selectedJob.status === 'QUEUED' || selectedJob.status === 'RUNNING') && (
              <button
                type="button"
                onClick={onCancel}
                className="rounded-lg border border-[var(--border)] px-4 py-2 text-sm"
              >
                Cancel
              </button>
            )}
            {selectedJob && (selectedJob.status === 'FAILED' || selectedJob.status === 'QUEUED') && (
              <button
                type="button"
                onClick={onRetry}
                className="rounded-lg border border-[var(--border)] px-4 py-2 text-sm"
              >
                {selectedJob.status === 'QUEUED' ? 'Resume / re-run job' : 'Retry failed stage'}
              </button>
            )}
          </div>
        </div>

        <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4">
          <h3 className="text-sm font-semibold mb-3">Jobs</h3>
          <ul className="space-y-2 max-h-80 overflow-auto">
            {jobs.length === 0 && (
              <li className="text-sm text-[var(--text-muted)]">No advanced edit jobs yet.</li>
            )}
            {jobs.map((job) => (
              <li key={job.id}>
                <button
                  type="button"
                  onClick={() => onSelectJob(job.id)}
                  className={`w-full rounded-lg border px-3 py-2 text-left text-sm ${
                    selectedId === job.id ? 'border-[var(--accent)] bg-[var(--bg)]' : 'border-[var(--border)]'
                  }`}
                >
                  <div className="flex justify-between gap-2">
                    <span className="truncate">{job.prompt}</span>
                    <span className={statusTone(job.status)}>{job.status}</span>
                  </div>
                  <div className="mt-1 text-xs text-[var(--text-muted)]">
                    {job.intent} · {job.progressPercent}% · stage {job.currentStageIndex + 1}/{job.totalStages}
                    {job.sdxlOptions?.steps != null && (
                      <> · SDXL steps {job.sdxlOptions.steps}, CFG {job.sdxlOptions.guidance}</>
                    )}
                  </div>
                  <div className="mt-1 h-1.5 rounded bg-[var(--bg)] overflow-hidden">
                    <div
                      className="h-full bg-[var(--accent)] transition-all"
                      style={{ width: `${job.progressPercent || 0}%` }}
                    />
                  </div>
                </button>
              </li>
            ))}
          </ul>
        </div>
      </section>

      <section className="space-y-4">
        <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4 min-h-[280px]">
          <h3 className="text-sm font-semibold mb-3">Preview</h3>
          {previewUrl ? (
            <img src={previewUrl} alt="Result preview" className="max-h-[420px] w-full object-contain rounded-lg" />
          ) : (
            <p className="text-sm text-[var(--text-muted)]">Upload an image or select a job to preview.</p>
          )}
          {selectedJob?.errorMessage && (
            <p className="mt-3 text-sm text-red-600">{selectedJob.errorMessage}</p>
          )}
        </div>

        <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4">
          <h3 className="text-sm font-semibold mb-3">Pipeline stages</h3>
          {!selectedJob && (
            <p className="text-sm text-[var(--text-muted)]">Stage logs appear after you start a job.</p>
          )}
          {selectedJob && (
            <ol className="space-y-2">
              {(selectedJob.logs || []).map((log, idx) => (
                <li key={`${log.stageIndex}-${log.status}-${idx}`} className="rounded-lg border border-[var(--border)] px-3 py-2 text-sm">
                  <div className="flex justify-between gap-2">
                    <span>
                      {log.stageIndex + 1}. {log.label || log.stageKind}
                    </span>
                    <span className={statusTone(log.status)}>{log.status}</span>
                  </div>
                  {log.message && <p className="mt-1 text-xs text-[var(--text-muted)]">{log.message}</p>}
                  {log.artifactUrl && (
                    <a
                      href={advancedEditorArtifactUrl(log.artifactUrl)}
                      target="_blank"
                      rel="noreferrer"
                      className="mt-1 inline-block text-xs underline"
                    >
                      Intermediate image
                    </a>
                  )}
                </li>
              ))}
              {(selectedJob.logs || []).length === 0 && (
                <li className="text-sm text-[var(--text-muted)]">
                  {selectedJob.status === 'QUEUED' && (
                    <>Job is queued. Progress appears here once stages start. If it stays stuck, click <strong>Resume / re-run job</strong>.</>
                  )}
                  {selectedJob.status === 'RUNNING' && <>Running — waiting for the first stage log…</>}
                  {selectedJob.status === 'FAILED' && <>Job failed before any stage logged. Use Retry.</>}
                  {selectedJob.status === 'SUCCEEDED' && <>No stage logs stored for this job.</>}
                  {selectedJob.status === 'CANCELLED' && <>Job was cancelled.</>}
                </li>
              )}
            </ol>
          )}
        </div>
      </section>
    </div>
  );
}
