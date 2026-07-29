function Avatar() {
  return (
    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border border-[var(--border)] bg-[var(--surface)] text-xs font-bold text-[var(--accent)]">
      J
    </div>
  );
}

export default function LoadingIndicator() {
  return (
    <div className="animate-fade-in flex w-full gap-3 px-4 py-3 md:px-8">
      <Avatar />
      <div className="flex flex-col gap-1">
        <span className="text-xs font-medium text-[var(--text-muted)]">JARVIS</span>
        <div
          className="flex items-center gap-1.5 rounded-2xl rounded-tl-md border border-[var(--border)] px-5 py-4 shadow-sm"
          style={{ background: 'var(--assistant-bubble)' }}
        >
          <span className="typing-dot h-2 w-2 rounded-full bg-[var(--accent)]" />
          <span className="typing-dot h-2 w-2 rounded-full bg-[var(--accent)]" />
          <span className="typing-dot h-2 w-2 rounded-full bg-[var(--accent)]" />
        </div>
      </div>
    </div>
  );
}
