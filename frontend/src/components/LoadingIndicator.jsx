function Avatar() {
  return (
    <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-[var(--border)] bg-[var(--surface)] text-xs font-semibold text-[var(--text)]">
      J
    </div>
  );
}

export default function LoadingIndicator() {
  return (
    <div className="animate-fade-in flex w-full gap-3 px-4 py-2.5 md:px-8">
      <Avatar />
      <div className="flex flex-col gap-1">
        <span className="text-xs font-medium text-[var(--text-muted)]">JARVIS</span>
        <div
          className="flex items-center gap-2 rounded-2xl rounded-tl-md border border-[var(--border)] px-4 py-3 text-sm text-[var(--text-muted)]"
          style={{ background: 'var(--assistant-bubble)' }}
        >
          <span>Thinking</span>
          <span className="flex items-center gap-1">
            <span className="typing-dot h-1.5 w-1.5 rounded-full bg-[var(--text-muted)]" />
            <span className="typing-dot h-1.5 w-1.5 rounded-full bg-[var(--text-muted)]" />
            <span className="typing-dot h-1.5 w-1.5 rounded-full bg-[var(--text-muted)]" />
          </span>
        </div>
      </div>
    </div>
  );
}
