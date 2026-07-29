import { useEffect, useState } from 'react';
import AppNav from '../components/AppNav';
import ThemeToggle from '../components/ThemeToggle';
import { useTheme } from '../hooks/useTheme';
import { fetchEmbeddingModels } from '../services/embeddingApi';
import { getVectorStats, searchVectors } from '../services/vectorApi';

function Stat({ label, value }) {
  return (
    <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)] px-4 py-3">
      <p className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-muted)]">{label}</p>
      <p className="mt-1 text-sm font-semibold text-[var(--text)]">{value}</p>
    </div>
  );
}

function similarityBarColor(percent) {
  if (percent >= 80) return 'bg-emerald-500';
  if (percent >= 60) return 'bg-sky-500';
  if (percent >= 40) return 'bg-amber-500';
  return 'bg-slate-400';
}

export default function SemanticSearchPage() {
  const { theme, toggleTheme } = useTheme();
  const [models, setModels] = useState([]);
  const [selectedModel, setSelectedModel] = useState('');
  const [text, setText] = useState('Spring Boot');
  const [topK, setTopK] = useState(10);
  const [minSimilarity, setMinSimilarity] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [result, setResult] = useState(null);
  const [vectorCount, setVectorCount] = useState(null);

  useEffect(() => {
    fetchEmbeddingModels()
      .then((list) => {
        setModels(list);
        if (list.length > 0) setSelectedModel(list[0]);
      })
      .catch(() => setModels([]));

    getVectorStats()
      .then((stats) => setVectorCount(stats.count))
      .catch(() => setVectorCount(null));
  }, []);

  const handleSearch = async (event) => {
    event.preventDefault();
    setLoading(true);
    setError('');
    setResult(null);
    try {
      const data = await searchVectors({
        text,
        topK: Number(topK),
        minSimilarity: Number(minSimilarity),
        embeddingModel: selectedModel,
      });
      setResult(data);
      const stats = await getVectorStats().catch(() => null);
      if (stats) setVectorCount(stats.count);
    } catch (err) {
      setError(err.response?.data?.error || err.message || 'Search failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[var(--bg)] text-[var(--text)]">
      <header className="sticky top-0 z-20 border-b border-[var(--border)] bg-[var(--surface)]/90 backdrop-blur">
        <div className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-4 py-3">
          <div>
            <p className="text-xs font-semibold uppercase tracking-[0.2em] text-[var(--text-muted)]">JARVIS</p>
            <h1 className="text-lg font-semibold">Semantic Search</h1>
          </div>
          <div className="flex items-center gap-3">
            <AppNav />
            <ThemeToggle theme={theme} onToggle={toggleTheme} />
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-5xl space-y-6 px-4 py-8">
        <section className="rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-5">
          <p className="text-sm text-[var(--text-muted)]">
            Embed your query with Ollama, then search PostgreSQL + pgvector. No LLM generation — pure vector similarity.
          </p>
          <form onSubmit={handleSearch} className="mt-4 space-y-4">
            <div>
              <label className="mb-1 block text-xs font-medium text-[var(--text-muted)]">Query text</label>
              <textarea
                value={text}
                onChange={(e) => setText(e.target.value)}
                rows={3}
                className="w-full rounded-xl border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm outline-none focus:border-[var(--accent)]"
                placeholder="e.g. Kafka streaming, Spring Boot, embeddings..."
              />
            </div>

            <div className="grid gap-3 sm:grid-cols-3">
              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--text-muted)]">Embedding model</label>
                <select
                  value={selectedModel}
                  onChange={(e) => setSelectedModel(e.target.value)}
                  className="w-full rounded-xl border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm"
                >
                  {models.map((model) => (
                    <option key={model} value={model}>
                      {model}
                    </option>
                  ))}
                </select>
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--text-muted)]">Top K</label>
                <input
                  type="number"
                  min={1}
                  max={50}
                  value={topK}
                  onChange={(e) => setTopK(e.target.value)}
                  className="w-full rounded-xl border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-medium text-[var(--text-muted)]">Min similarity (0–1)</label>
                <input
                  type="number"
                  min={0}
                  max={1}
                  step={0.01}
                  value={minSimilarity}
                  onChange={(e) => setMinSimilarity(e.target.value)}
                  className="w-full rounded-xl border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={loading || !text.trim()}
              className="rounded-xl bg-[var(--accent)] px-4 py-2 text-sm font-semibold text-white disabled:opacity-50"
            >
              {loading ? 'Searching…' : 'Search'}
            </button>
          </form>
          {error && (
            <p className="mt-3 rounded-lg border border-red-500/30 bg-red-500/10 px-3 py-2 text-sm text-red-400">
              {error}
            </p>
          )}
        </section>

        {result && (
          <>
            <section className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5">
              <Stat label="Returned chunks" value={result.returnedChunks} />
              <Stat label="Embedding time" value={`${result.embeddingTimeMs} ms`} />
              <Stat label="DB search time" value={`${result.databaseSearchTimeMs} ms`} />
              <Stat label="Total time" value={`${result.totalRequestTimeMs ?? result.executionTimeMs} ms`} />
              <Stat label="Model" value={result.embeddingModel} />
            </section>

            {vectorCount != null && (
              <p className="text-xs text-[var(--text-muted)]">Vectors in store: {vectorCount}</p>
            )}

            <section className="space-y-3">
              <h2 className="text-sm font-semibold uppercase tracking-wide text-[var(--text-muted)]">
                Matching chunks
              </h2>
              {result.results?.length === 0 && (
                <p className="rounded-xl border border-[var(--border)] bg-[var(--surface)] px-4 py-6 text-sm text-[var(--text-muted)]">
                  No chunks above the similarity threshold.
                </p>
              )}
              {result.results?.map((hit) => (
                <article
                  key={hit.id}
                  className="rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-4"
                >
                  <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
                    <div className="text-xs text-[var(--text-muted)]">
                      <span className="font-medium text-[var(--text)]">{hit.documentId}</span>
                      <span className="mx-1">/</span>
                      <span>{hit.chunkId}</span>
                    </div>
                    <div className="text-sm font-semibold text-[var(--text)]">
                      {Number(hit.similarityPercent).toFixed(1)}%
                    </div>
                  </div>
                  <div className="mb-3 h-2 overflow-hidden rounded-full bg-[var(--bg)]">
                    <div
                      className={`h-full ${similarityBarColor(hit.similarityPercent)}`}
                      style={{ width: `${Math.max(0, Math.min(100, hit.similarityPercent))}%` }}
                    />
                  </div>
                  <p className="text-sm leading-relaxed text-[var(--text)]">{hit.content}</p>
                  <div className="mt-3 flex flex-wrap gap-2 text-[11px] text-[var(--text-muted)]">
                    <span className="rounded-md border border-[var(--border)] px-2 py-0.5">
                      similarity {Number(hit.similarity).toFixed(4)}
                    </span>
                    <span className="rounded-md border border-[var(--border)] px-2 py-0.5">
                      {hit.embeddingModel}
                    </span>
                    {hit.metadata &&
                      Object.entries(hit.metadata).map(([key, value]) => (
                        <span key={key} className="rounded-md border border-[var(--border)] px-2 py-0.5">
                          {key}: {String(value)}
                        </span>
                      ))}
                  </div>
                </article>
              ))}
            </section>
          </>
        )}
      </main>
    </div>
  );
}
