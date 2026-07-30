import { useEffect, useState } from 'react';
import { fetchModels } from '../services/modelApi';

export default function ModelSelector({ selectedModel, onChange, disabled }) {
  const [models, setModels] = useState([]);
  const [error, setError] = useState(false);

  useEffect(() => {
    let cancelled = false;

    fetchModels()
      .then((list) => {
        if (cancelled) return;
        setModels(list);
        if (list.length > 0 && !list.includes(selectedModel)) {
          const preferred = list.find((m) => m.toLowerCase().includes('llama3.2')) || list[0];
          onChange(preferred);
        }
      })
      .catch(() => {
        if (!cancelled) setError(true);
      });

    return () => {
      cancelled = true;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // If a restored conversation still has an embedding model selected, snap back to a chat model.
  useEffect(() => {
    if (models.length === 0) return;
    if (!selectedModel || !models.includes(selectedModel)) {
      onChange(models[0]);
    }
  }, [models, selectedModel, onChange]);

  if (error) {
    return (
      <span className="text-xs text-[var(--text-muted)]">Models unavailable</span>
    );
  }

  return (
    <label className="flex items-center gap-2 text-xs text-[var(--text-muted)]">
      <span className="hidden sm:inline">Model</span>
      <select
        value={models.includes(selectedModel) ? selectedModel : models[0] || ''}
        onChange={(e) => onChange(e.target.value)}
        disabled={disabled || models.length === 0}
        className="rounded-lg border border-[var(--border)] bg-[var(--surface)] px-2.5 py-1.5 text-xs font-medium text-[var(--text)] outline-none transition-colors hover:border-[var(--accent)] focus:border-[var(--accent)] disabled:cursor-not-allowed disabled:opacity-50"
      >
        {models.length === 0 && <option value="">Loading…</option>}
        {models.map((model) => (
          <option key={model} value={model}>
            {model}
          </option>
        ))}
      </select>
    </label>
  );
}
