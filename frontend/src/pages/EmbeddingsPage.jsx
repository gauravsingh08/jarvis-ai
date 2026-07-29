import { useEffect, useState } from 'react';
import AppNav from '../components/AppNav';
import ThemeToggle from '../components/ThemeToggle';
import { useTheme } from '../hooks/useTheme';
import {
  compareSimilarity,
  fetchEmbeddingModels,
  generateEmbedding,
} from '../services/embeddingApi';

function Stat({ label, value }) {
  return (
    <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)] px-4 py-3">
      <p className="text-[11px] font-semibold uppercase tracking-wide text-[var(--text-muted)]">{label}</p>
      <p className="mt-1 text-sm font-semibold text-[var(--text)]">{value}</p>
    </div>
  );
}

function VectorTable({ vector, limit = 20 }) {
  const rows = (vector || []).slice(0, limit);
  return (
    <div className="overflow-hidden rounded-xl border border-[var(--border)]">
      <table className="w-full text-left text-sm">
        <thead className="bg-[var(--surface)] text-[var(--text-muted)]">
          <tr>
            <th className="px-4 py-2 font-medium">Dimension</th>
            <th className="px-4 py-2 font-medium">Value</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((value, index) => (
            <tr key={index} className="border-t border-[var(--border)]">
              <td className="px-4 py-2 text-[var(--text-muted)]">{index + 1}</td>
              <td className="px-4 py-2 font-mono text-[var(--text)]">{Number(value).toFixed(6)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {vector?.length > limit && (
        <p className="border-t border-[var(--border)] px-4 py-2 text-xs text-[var(--text-muted)]">
          Showing first {limit} of {vector.length} dimensions (full vector returned by API).
        </p>
      )}
    </div>
  );
}

export default function EmbeddingsPage() {
  const { theme, toggleTheme } = useTheme();
  const [models, setModels] = useState([]);
  const [selectedModel, setSelectedModel] = useState('');
  const [text, setText] = useState('Spring Boot is awesome');
  const [embedding, setEmbedding] = useState(null);
  const [embedError, setEmbedError] = useState('');
  const [embedLoading, setEmbedLoading] = useState(false);

  const [textA, setTextA] = useState('Java is awesome.');
  const [textB, setTextB] = useState('Spring Boot is a Java framework.');
  const [similarity, setSimilarity] = useState(null);
  const [simError, setSimError] = useState('');
  const [simLoading, setSimLoading] = useState(false);

  useEffect(() => {
    fetchEmbeddingModels()
      .then((list) => {
        setModels(list);
        if (list.length > 0) setSelectedModel(list[0]);
      })
      .catch(() => setModels([]));
  }, []);

  const handleEmbed = async () => {
    setEmbedLoading(true);
    setEmbedError('');
    setEmbedding(null);
    try {
      const result = await generateEmbedding(text, selectedModel);
      setEmbedding(result);
    } catch (err) {
      setEmbedError(err.response?.data?.error || err.message || 'Failed to generate embedding');
    } finally {
      setEmbedLoading(false);
    }
  };

  const handleCompare = async () => {
    setSimLoading(true);
    setSimError('');
    setSimilarity(null);
    try {
      const result = await compareSimilarity(textA, textB, selectedModel);
      setSimilarity(result);
    } catch (err) {
      setSimError(err.response?.data?.error || err.message || 'Failed to compare texts');
    } finally {
      setSimLoading(false);
    }
  };

  return (
    <div className="flex h-full w-full flex-col overflow-hidden">
      <header className="sticky top-0 z-10 flex w-full flex-wrap items-center justify-between gap-3 border-b border-[var(--border)] bg-[var(--header-blur)] px-4 py-3 backdrop-blur-xl md:px-8">
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[var(--accent)]">
            <span className="text-sm font-semibold text-white">J</span>
          </div>
          <div>
            <h1 className="text-base font-semibold tracking-tight text-[var(--text)]">Embeddings Playground</h1>
            <p className="text-xs text-[var(--text-muted)]">Meaning as numbers · Cosine similarity</p>
          </div>
        </div>
        <div className="flex flex-wrap items-center gap-3">
          <AppNav />
          <label className="flex items-center gap-2 text-xs text-[var(--text-muted)]">
            <span className="hidden sm:inline">Model</span>
            <select
              value={selectedModel}
              onChange={(e) => setSelectedModel(e.target.value)}
              disabled={models.length === 0}
              className="rounded-lg border border-[var(--border)] bg-[var(--surface)] px-2 py-1.5 text-xs text-[var(--text)]"
            >
              {models.length === 0 && <option value="">No embed models</option>}
              {models.map((m) => (
                <option key={m} value={m}>{m}</option>
              ))}
            </select>
          </label>
          <ThemeToggle theme={theme} onToggle={toggleTheme} />
        </div>
      </header>

      <main className="flex-1 overflow-y-auto">
        <div className="mx-auto flex w-full max-w-4xl flex-col gap-8 px-4 py-8 md:px-8">
          {/* Generate Embedding */}
          <section className="animate-fade-in">
            <h2 className="text-lg font-semibold text-[var(--text)]">Generate Embedding</h2>
            <p className="mt-1 text-sm text-[var(--text-muted)]">
              Turn text into a dense vector that captures semantic meaning — not keywords.
            </p>

            <textarea
              rows={4}
              value={text}
              onChange={(e) => setText(e.target.value)}
              className="mt-4 w-full rounded-2xl border border-[var(--border)] bg-[var(--input-bg)] px-4 py-3 text-sm text-[var(--text)] outline-none focus:border-[var(--accent)]"
              placeholder="Enter text to embed…"
            />

            <button
              type="button"
              onClick={handleEmbed}
              disabled={embedLoading || !text.trim()}
              className="mt-3 rounded-xl bg-[var(--accent)] px-4 py-2 text-sm font-medium text-white transition hover:bg-[var(--accent-hover)] disabled:opacity-40"
            >
              {embedLoading ? 'Generating…' : 'Generate Embedding'}
            </button>

            {embedError && <p className="mt-3 text-sm text-red-500">{embedError}</p>}

            {embedding && (
              <div className="mt-6 space-y-4">
                <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
                  <Stat label="Model Used" value={embedding.model} />
                  <Stat label="Dimensions" value={embedding.dimensions} />
                  <Stat label="Execution Time" value={`${embedding.executionTimeMs} ms`} />
                  <Stat label="Response Size" value={`${embedding.responseSizeBytes} B`} />
                </div>
                <div>
                  <h3 className="mb-2 text-sm font-semibold text-[var(--text)]">First 20 Values</h3>
                  <VectorTable vector={embedding.vector} limit={20} />
                </div>
              </div>
            )}
          </section>

          {/* Similarity Demo */}
          <section className="animate-fade-in border-t border-[var(--border)] pt-8">
            <h2 className="text-lg font-semibold text-[var(--text)]">Similarity Demo</h2>
            <p className="mt-1 text-sm text-[var(--text-muted)]">
              Embed two sentences and measure cosine similarity — how aligned their meanings are in vector space.
            </p>

            <div className="mt-4 grid gap-4 md:grid-cols-2">
              <div>
                <label className="text-xs font-medium text-[var(--text-muted)]">Sentence A</label>
                <textarea
                  rows={3}
                  value={textA}
                  onChange={(e) => setTextA(e.target.value)}
                  className="mt-1 w-full rounded-2xl border border-[var(--border)] bg-[var(--input-bg)] px-4 py-3 text-sm text-[var(--text)] outline-none focus:border-[var(--accent)]"
                />
              </div>
              <div>
                <label className="text-xs font-medium text-[var(--text-muted)]">Sentence B</label>
                <textarea
                  rows={3}
                  value={textB}
                  onChange={(e) => setTextB(e.target.value)}
                  className="mt-1 w-full rounded-2xl border border-[var(--border)] bg-[var(--input-bg)] px-4 py-3 text-sm text-[var(--text)] outline-none focus:border-[var(--accent)]"
                />
              </div>
            </div>

            <button
              type="button"
              onClick={handleCompare}
              disabled={simLoading || !textA.trim() || !textB.trim()}
              className="mt-3 rounded-xl bg-[var(--accent)] px-4 py-2 text-sm font-medium text-white transition hover:bg-[var(--accent-hover)] disabled:opacity-40"
            >
              {simLoading ? 'Comparing…' : 'Calculate Similarity'}
            </button>

            {simError && <p className="mt-3 text-sm text-red-500">{simError}</p>}

            {similarity && (
              <div className="mt-6 space-y-4">
                <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
                  <Stat label="Model Used" value={similarity.model} />
                  <Stat label="Dimensions" value={similarity.dimensions} />
                  <Stat label="Cosine" value={similarity.cosineSimilarity.toFixed(4)} />
                  <Stat label="Execution Time" value={`${similarity.executionTimeMs} ms`} />
                </div>
                <div className="rounded-2xl border border-[var(--border)] bg-[var(--surface)] px-6 py-8 text-center">
                  <p className="text-xs font-semibold uppercase tracking-wide text-[var(--text-muted)]">Similarity</p>
                  <p className="mt-2 text-4xl font-semibold text-[var(--accent)]">
                    {similarity.similarityPercent.toFixed(1)}%
                  </p>
                  <p className="mt-2 text-sm text-[var(--text-muted)]">
                    Higher % means closer semantic meaning in embedding space.
                  </p>
                </div>
              </div>
            )}
          </section>
        </div>
      </main>
    </div>
  );
}
