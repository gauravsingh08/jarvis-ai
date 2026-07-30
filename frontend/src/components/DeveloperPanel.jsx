import { useState } from 'react';

function Row({ label, value }) {
  return (
    <div className="flex justify-between gap-4 border-b border-[var(--border)] py-1.5 text-xs">
      <span className="text-[var(--text-muted)]">{label}</span>
      <span className="text-right font-medium text-[var(--text)]">{value ?? '—'}</span>
    </div>
  );
}

export default function DeveloperPanel({ meta }) {
  const [open, setOpen] = useState(false);
  if (!meta) return null;

  const debug = meta.debug || meta;
  const chunks = debug.retrievedChunks || debug.chunks || meta.sources || [];

  return (
    <div className="mx-auto w-full max-w-3xl px-4 pb-4">
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        className="flex w-full items-center justify-between rounded-xl border border-[var(--border)] bg-[var(--surface)] px-3 py-2 text-left text-xs font-semibold uppercase tracking-wide text-[var(--text-muted)]"
      >
        Developer Panel
        <span>{open ? 'Hide' : 'Show'}</span>
      </button>
      {open && (
        <div className="mt-2 space-y-3 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-3">
          <div>
            <Row label="Model" value={debug.model || debug.embeddingModel} />
            <Row label="Top K" value={debug.topK} />
            <Row label="Image count" value={debug.imageCount} />
            <Row label="OCR enabled" value={debug.ocrEnabled != null ? String(debug.ocrEnabled) : null} />
            <Row label="OCR time" value={debug.ocrTimeMs != null ? `${debug.ocrTimeMs} ms` : null} />
            <Row label="Embedding time" value={debug.embeddingTimeMs != null ? `${debug.embeddingTimeMs} ms` : null} />
            <Row label="Retrieval time" value={debug.retrievalTimeMs != null ? `${debug.retrievalTimeMs} ms` : null} />
            <Row label="LLM time" value={debug.llmTimeMs != null ? `${debug.llmTimeMs} ms` : null} />
            <Row label="Total time" value={debug.totalTimeMs != null ? `${debug.totalTimeMs} ms` : null} />
            <Row label="Prompt tokens (est.)" value={debug.promptTokensEstimate} />
            <Row label="LLM tokens (est.)" value={debug.llmTokensEstimate} />
          </div>

          {debug.prompt && (
            <div>
              <p className="mb-1 text-[11px] font-semibold uppercase text-[var(--text-muted)]">Prompt</p>
              <pre className="max-h-40 overflow-auto rounded-lg bg-[var(--bg)] p-2 text-[11px] whitespace-pre-wrap text-[var(--text)]">
                {debug.prompt}
              </pre>
            </div>
          )}

          {debug.ocr?.text && (
            <div>
              <p className="mb-1 text-[11px] font-semibold uppercase text-[var(--text-muted)]">OCR</p>
              <pre className="max-h-32 overflow-auto rounded-lg bg-[var(--bg)] p-2 text-[11px] whitespace-pre-wrap text-[var(--text)]">
                {debug.ocr.text}
              </pre>
            </div>
          )}

          {debug.timeline && (
            <div>
              <p className="mb-1 text-[11px] font-semibold uppercase text-[var(--text-muted)]">Timeline</p>
              <pre className="overflow-x-auto rounded-lg bg-[var(--bg)] p-2 text-[11px] text-[var(--text)]">
                {typeof debug.timeline === 'string' ? debug.timeline : JSON.stringify(debug.timeline, null, 2)}
              </pre>
            </div>
          )}

          {debug.generatedPrompt && (
            <div>
              <p className="mb-1 text-[11px] font-semibold uppercase text-[var(--text-muted)]">Generated prompt</p>
              <pre className="max-h-48 overflow-auto rounded-lg bg-[var(--bg)] p-2 text-[11px] whitespace-pre-wrap text-[var(--text)]">
                {debug.generatedPrompt}
              </pre>
            </div>
          )}

          {debug.conversationMemory && (
            <div>
              <p className="mb-1 text-[11px] font-semibold uppercase text-[var(--text-muted)]">Conversation memory</p>
              <pre className="max-h-40 overflow-auto rounded-lg bg-[var(--bg)] p-2 text-[11px] whitespace-pre-wrap text-[var(--text)]">
                {typeof debug.conversationMemory === 'string'
                  ? debug.conversationMemory
                  : JSON.stringify(debug.conversationMemory, null, 2)}
              </pre>
            </div>
          )}

          {chunks.length > 0 && (
            <div>
              <p className="mb-1 text-[11px] font-semibold uppercase text-[var(--text-muted)]">Retrieved chunks</p>
              <div className="space-y-2">
                {chunks.map((chunk, i) => (
                  <div key={i} className="rounded-lg border border-[var(--border)] bg-[var(--bg)] p-2 text-[11px]">
                    <p className="text-[var(--text-muted)]">
                      ID {chunk.id || chunk.chunkId || '—'} · sim{' '}
                      {chunk.similarity != null ? Number(chunk.similarity).toFixed(4) : '—'}
                    </p>
                    <p className="mt-1 text-[var(--text)]">{chunk.content || chunk.text || ''}</p>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
