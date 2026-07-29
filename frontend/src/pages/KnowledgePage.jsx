import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import AppNav from '../components/AppNav';
import ThemeToggle from '../components/ThemeToggle';
import { useTheme } from '../hooks/useTheme';
import {
  deleteKnowledgeDocument,
  fetchKnowledgeDocument,
  fetchKnowledgeDocuments,
  fetchKnowledgeStats,
  knowledgeDownloadUrl,
  reindexKnowledgeDocument,
  uploadKnowledgeDocument,
} from '../services/knowledgeApi';

const STAGES = ['UPLOADING', 'READING', 'EXTRACTING', 'CHUNKING', 'EMBEDDING', 'SAVING', 'COMPLETED'];

function Stat({ label, value }) {
  return (
    <div className="rounded-xl border border-[var(--border)] bg-[var(--bg)] px-4 py-3">
      <p className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-muted)]">{label}</p>
      <p className="mt-1 text-sm font-semibold text-[var(--text)] break-all">{value}</p>
    </div>
  );
}

function formatBytes(bytes) {
  if (bytes == null) return '—';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function statusColor(status) {
  if (status === 'INDEXED') return 'text-emerald-500';
  if (status === 'FAILED') return 'text-red-400';
  if (status === 'PROCESSING' || status === 'UPLOADING') return 'text-sky-400';
  return 'text-[var(--text-muted)]';
}

export default function KnowledgePage() {
  const { theme, toggleTheme } = useTheme();
  const [stats, setStats] = useState(null);
  const [docs, setDocs] = useState([]);
  const [query, setQuery] = useState('');
  const [error, setError] = useState('');
  const [uploading, setUploading] = useState(false);
  const [uploadPct, setUploadPct] = useState(0);
  const [activeId, setActiveId] = useState(null);
  const [preview, setPreview] = useState(null);
  const [dragOver, setDragOver] = useState(false);
  const inputRef = useRef(null);
  const pollRef = useRef(null);

  const refresh = useCallback(async () => {
    try {
      const [s, d] = await Promise.all([
        fetchKnowledgeStats(),
        fetchKnowledgeDocuments(query.trim() || undefined),
      ]);
      setStats(s);
      setDocs(Array.isArray(d) ? d : d?.documents || d || []);
      setError('');
    } catch (err) {
      setError(err.response?.data?.error || err.message || 'Failed to load knowledge base');
    }
  }, [query]);

  useEffect(() => {
    refresh();
  }, [refresh]);

  useEffect(() => {
    const busy = docs.some((d) => d.status === 'PROCESSING' || d.status === 'UPLOADING');
    if (!busy) {
      if (pollRef.current) clearInterval(pollRef.current);
      pollRef.current = null;
      return;
    }
    pollRef.current = setInterval(refresh, 1200);
    return () => {
      if (pollRef.current) clearInterval(pollRef.current);
    };
  }, [docs, refresh]);

  const handleFiles = async (fileList) => {
    const file = fileList?.[0];
    if (!file) return;
    setUploading(true);
    setUploadPct(0);
    setError('');
    try {
      const result = await uploadKnowledgeDocument(file, (e) => {
        if (e.total) setUploadPct(Math.round((e.loaded / e.total) * 100));
      });
      setActiveId(result.id || result.documentId);
      await refresh();
    } catch (err) {
      setError(err.response?.data?.error || err.message || 'Upload failed');
    } finally {
      setUploading(false);
      setUploadPct(0);
      if (inputRef.current) inputRef.current.value = '';
    }
  };

  const onDrop = (e) => {
    e.preventDefault();
    setDragOver(false);
    handleFiles(e.dataTransfer.files);
  };

  const activeDoc = useMemo(
    () => docs.find((d) => d.id === activeId) || docs.find((d) => d.status === 'PROCESSING'),
    [docs, activeId],
  );

  const stageIndex = STAGES.indexOf(activeDoc?.stage || 'UPLOADING');

  return (
    <div className="min-h-screen bg-[var(--bg)] text-[var(--text)]">
      <header className="sticky top-0 z-20 border-b border-[var(--border)] bg-[var(--surface)]/90 backdrop-blur">
        <div className="mx-auto flex max-w-7xl items-center justify-between gap-4 px-4 py-3">
          <div>
            <p className="text-xs font-semibold uppercase tracking-[0.2em] text-[var(--text-muted)]">JARVIS</p>
            <h1 className="text-lg font-semibold">Knowledge Base</h1>
          </div>
          <div className="flex items-center gap-3">
            <AppNav />
            <ThemeToggle theme={theme} onToggle={toggleTheme} />
          </div>
        </div>
      </header>

      <main className="mx-auto grid max-w-7xl gap-6 px-4 py-8 lg:grid-cols-[280px_1fr]">
        <aside className="space-y-3 lg:sticky lg:top-24 lg:self-start">
          <h2 className="text-xs font-semibold uppercase tracking-wide text-[var(--text-muted)]">Statistics</h2>
          <Stat label="Total documents" value={stats?.totalDocuments ?? '—'} />
          <Stat label="Total chunks" value={stats?.totalChunks ?? '—'} />
          <Stat label="Total embeddings" value={stats?.totalEmbeddings ?? '—'} />
          <Stat label="Avg chunk size" value={stats?.averageChunkSize != null ? `${Math.round(stats.averageChunkSize)} chars` : '—'} />
          <Stat label="Embedding model" value={stats?.embeddingModel ?? '—'} />
          <Stat label="Vector database" value={stats?.vectorDatabase ?? 'PostgreSQL + pgvector'} />
          <Stat label="Last indexed" value={stats?.lastIndexedAt ? new Date(stats.lastIndexedAt).toLocaleString() : '—'} />
        </aside>

        <section className="space-y-6">
          <div
            onDragOver={(e) => {
              e.preventDefault();
              setDragOver(true);
            }}
            onDragLeave={() => setDragOver(false)}
            onDrop={onDrop}
            className={`rounded-2xl border border-dashed px-6 py-10 text-center transition-colors ${
              dragOver
                ? 'border-[var(--accent)] bg-[var(--accent)]/5'
                : 'border-[var(--border)] bg-[var(--surface)]'
            }`}
          >
            <p className="text-sm font-medium">Upload enterprise documents</p>
            <p className="mt-1 text-xs text-[var(--text-muted)]">PDF, DOCX, TXT, Markdown, HTML — max 25 MB</p>
            <button
              type="button"
              disabled={uploading}
              onClick={() => inputRef.current?.click()}
              className="mt-4 rounded-xl bg-[var(--accent)] px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
            >
              {uploading ? `Uploading ${uploadPct}%…` : 'Select file'}
            </button>
            <input
              ref={inputRef}
              type="file"
              className="hidden"
              accept=".pdf,.docx,.txt,.md,.markdown,.html,.htm"
              onChange={(e) => handleFiles(e.target.files)}
            />
          </div>

          {error && (
            <p className="rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-sm text-red-400">{error}</p>
          )}

          {activeDoc && (activeDoc.status === 'PROCESSING' || activeDoc.status === 'UPLOADING') && (
            <div className="rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-4">
              <div className="mb-2 flex items-center justify-between text-sm">
                <span className="font-medium">{activeDoc.originalFilename}</span>
                <span className="text-[var(--text-muted)]">{activeDoc.progressPct ?? 0}%</span>
              </div>
              <div className="mb-3 h-2 overflow-hidden rounded-full bg-[var(--bg)]">
                <div
                  className="h-full bg-[var(--accent)] transition-all"
                  style={{ width: `${activeDoc.progressPct ?? 0}%` }}
                />
              </div>
              <div className="flex flex-wrap gap-2">
                {STAGES.map((stage, i) => (
                  <span
                    key={stage}
                    className={`rounded-md border px-2 py-0.5 text-[11px] ${
                      i <= stageIndex
                        ? 'border-[var(--accent)]/40 text-[var(--accent)]'
                        : 'border-[var(--border)] text-[var(--text-muted)]'
                    }`}
                  >
                    {stage}
                  </span>
                ))}
              </div>
            </div>
          )}

          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-sm font-semibold uppercase tracking-wide text-[var(--text-muted)]">Documents</h2>
            <input
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Search documents…"
              className="w-full max-w-xs rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2 text-sm outline-none focus:border-[var(--accent)]"
            />
          </div>

          <div className="overflow-hidden rounded-2xl border border-[var(--border)]">
            <table className="w-full text-left text-sm">
              <thead className="bg-[var(--surface)] text-[var(--text-muted)]">
                <tr>
                  <th className="px-3 py-2 font-medium">Name</th>
                  <th className="px-3 py-2 font-medium">Type</th>
                  <th className="px-3 py-2 font-medium">Size</th>
                  <th className="px-3 py-2 font-medium">Chunks</th>
                  <th className="px-3 py-2 font-medium">Status</th>
                  <th className="px-3 py-2 font-medium">Actions</th>
                </tr>
              </thead>
              <tbody>
                {docs.length === 0 && (
                  <tr>
                    <td colSpan={6} className="px-3 py-8 text-center text-[var(--text-muted)]">
                      No documents yet. Upload a file to start indexing.
                    </td>
                  </tr>
                )}
                {docs.map((doc) => (
                  <tr key={doc.id} className="border-t border-[var(--border)]">
                    <td className="px-3 py-2 font-medium">{doc.originalFilename}</td>
                    <td className="px-3 py-2 uppercase text-[var(--text-muted)]">{doc.extension}</td>
                    <td className="px-3 py-2 text-[var(--text-muted)]">{formatBytes(doc.sizeBytes)}</td>
                    <td className="px-3 py-2 text-[var(--text-muted)]">{doc.chunkCount ?? 0}</td>
                    <td className={`px-3 py-2 font-medium ${statusColor(doc.status)}`}>{doc.status}</td>
                    <td className="px-3 py-2">
                      <div className="flex flex-wrap gap-1">
                        <button
                          type="button"
                          className="rounded-lg border border-[var(--border)] px-2 py-1 text-xs hover:border-[var(--accent)]"
                          onClick={async () => {
                            try {
                              setPreview(await fetchKnowledgeDocument(doc.id));
                            } catch (err) {
                              setError(err.response?.data?.error || err.message);
                            }
                          }}
                        >
                          View
                        </button>
                        <a
                          href={knowledgeDownloadUrl(doc.id)}
                          className="rounded-lg border border-[var(--border)] px-2 py-1 text-xs hover:border-[var(--accent)]"
                        >
                          Download
                        </a>
                        <button
                          type="button"
                          className="rounded-lg border border-[var(--border)] px-2 py-1 text-xs hover:border-[var(--accent)]"
                          onClick={async () => {
                            try {
                              await reindexKnowledgeDocument(doc.id);
                              setActiveId(doc.id);
                              await refresh();
                            } catch (err) {
                              setError(err.response?.data?.error || err.message);
                            }
                          }}
                        >
                          Re-index
                        </button>
                        <button
                          type="button"
                          className="rounded-lg border border-red-500/30 px-2 py-1 text-xs text-red-400"
                          onClick={async () => {
                            if (!window.confirm(`Delete ${doc.originalFilename}?`)) return;
                            try {
                              await deleteKnowledgeDocument(doc.id);
                              await refresh();
                            } catch (err) {
                              setError(err.response?.data?.error || err.message);
                            }
                          }}
                        >
                          Delete
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>
      </main>

      {preview && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4" onClick={() => setPreview(null)}>
          <div
            className="max-h-[80vh] w-full max-w-lg overflow-auto rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-5"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-lg font-semibold">{preview.originalFilename}</h3>
            <dl className="mt-3 space-y-2 text-sm text-[var(--text-muted)]">
              <div className="flex justify-between gap-4"><dt>Status</dt><dd className="text-[var(--text)]">{preview.status}</dd></div>
              <div className="flex justify-between gap-4"><dt>Pages</dt><dd className="text-[var(--text)]">{preview.pageCount ?? '—'}</dd></div>
              <div className="flex justify-between gap-4"><dt>Chunks</dt><dd className="text-[var(--text)]">{preview.chunkCount ?? 0}</dd></div>
              <div className="flex justify-between gap-4"><dt>Embeddings</dt><dd className="text-[var(--text)]">{preview.embeddingCount ?? 0}</dd></div>
              <div className="flex justify-between gap-4"><dt>Model</dt><dd className="text-[var(--text)]">{preview.embeddingModel ?? '—'}</dd></div>
              <div className="flex justify-between gap-4"><dt>Uploaded</dt><dd className="text-[var(--text)]">{preview.createdAt ? new Date(preview.createdAt).toLocaleString() : '—'}</dd></div>
              {preview.errorMessage && (
                <div className="rounded-lg border border-red-500/30 bg-red-500/10 p-2 text-red-400">{preview.errorMessage}</div>
              )}
            </dl>
            <button
              type="button"
              className="mt-4 rounded-xl border border-[var(--border)] px-3 py-1.5 text-sm"
              onClick={() => setPreview(null)}
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
