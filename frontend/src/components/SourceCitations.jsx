export default function SourceCitations({ sources = [], onOpenSource }) {
  if (!sources.length) return null;

  return (
    <div className="mx-auto w-full max-w-3xl px-4 pb-2">
      <p className="mb-2 text-[11px] font-semibold uppercase tracking-wide text-[var(--text-muted)]">Sources</p>
      <div className="flex flex-col gap-2">
        {sources.map((source, index) => (
          <button
            key={`${source.documentId}-${source.chunkId}-${index}`}
            type="button"
            onClick={() => onOpenSource?.(source)}
            className="rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2 text-left transition-colors hover:border-[var(--accent)]"
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-sm font-medium text-[var(--text)]">
                {source.documentName || source.documentId || 'Document'}
              </span>
              <span className="text-xs font-semibold text-[var(--accent)]">
                {source.similarityPercent != null
                  ? `${Number(source.similarityPercent).toFixed(0)}%`
                  : source.similarity != null
                    ? `${(Number(source.similarity) * 100).toFixed(0)}%`
                    : ''}
              </span>
            </div>
            <p className="mt-1 text-[11px] text-[var(--text-muted)]">
              {source.pageNumber != null ? `Page ${source.pageNumber}` : 'Page —'}
              {source.chunkNumber != null ? ` · Chunk ${source.chunkNumber}` : ''}
            </p>
          </button>
        ))}
      </div>
    </div>
  );
}
