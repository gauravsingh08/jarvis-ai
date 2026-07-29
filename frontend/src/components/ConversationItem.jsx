function formatRelativeTime(iso) {
  if (!iso) return '';
  const date = new Date(iso);
  const diffMs = Date.now() - date.getTime();
  const mins = Math.floor(diffMs / 60000);
  if (mins < 1) return 'Just now';
  if (mins < 60) return `${mins}m ago`;
  const hours = Math.floor(mins / 60);
  if (hours < 24) return `${hours}h ago`;
  const days = Math.floor(hours / 24);
  if (days < 7) return `${days}d ago`;
  return date.toLocaleDateString();
}

export default function ConversationItem({
  conversation,
  active,
  onSelect,
  onRename,
  onDelete,
  disabled,
}) {
  const handleRename = (e) => {
    e.stopPropagation();
    const next = window.prompt('Rename conversation', conversation.title);
    if (next && next.trim() && next.trim() !== conversation.title) {
      onRename(conversation.id, next.trim());
    }
  };

  const handleDelete = (e) => {
    e.stopPropagation();
    if (window.confirm(`Delete “${conversation.title}”?`)) {
      onDelete(conversation.id);
    }
  };

  return (
    <div
      role="button"
      tabIndex={0}
      onClick={() => !disabled && onSelect(conversation.id)}
      onKeyDown={(e) => {
        if (e.key === 'Enter' || e.key === ' ') {
          e.preventDefault();
          if (!disabled) onSelect(conversation.id);
        }
      }}
      className={`group animate-fade-in relative flex w-full cursor-pointer flex-col gap-0.5 rounded-xl px-3 py-2.5 text-left transition-colors ${
        active
          ? 'bg-[var(--accent)]/10 text-[var(--text)]'
          : 'text-[var(--text-muted)] hover:bg-[var(--surface)] hover:text-[var(--text)]'
      } ${disabled ? 'pointer-events-none opacity-50' : ''}`}
    >
      <div className="flex items-start justify-between gap-2">
        <span className="line-clamp-2 flex-1 text-sm font-medium leading-snug text-[var(--text)]">
          {conversation.title || 'New Chat'}
        </span>
        <div className="flex shrink-0 items-center gap-0.5 opacity-0 transition-opacity group-hover:opacity-100">
          <button
            type="button"
            title="Rename"
            aria-label="Rename conversation"
            onClick={handleRename}
            className="rounded-md p-1 text-[var(--text-muted)] hover:bg-[var(--border)] hover:text-[var(--text)]"
          >
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-3.5 w-3.5">
              <path d="M2.695 14.763l-1.262 3.154a.5.5 0 00.65.65l3.155-1.262a4 4 0 001.343-.885L17.5 5.5a2.121 2.121 0 00-3-3L3.58 13.42a4 4 0 00-.885 1.343z" />
            </svg>
          </button>
          <button
            type="button"
            title="Delete"
            aria-label="Delete conversation"
            onClick={handleDelete}
            className="rounded-md p-1 text-[var(--text-muted)] hover:bg-red-500/10 hover:text-red-500"
          >
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-3.5 w-3.5">
              <path fillRule="evenodd" d="M8.75 1A2.75 2.75 0 006 3.75v.443c-.795.077-1.584.176-2.365.298a.75.75 0 10.23 1.482l.149-.022.841 10.518A2.75 2.75 0 007.596 19h4.807a2.75 2.75 0 002.742-2.53l.841-10.52.149.023a.75.75 0 00.23-1.482A41.03 41.03 0 0014 4.193V3.75A2.75 2.75 0 0011.25 1h-2.5zM10 4c.784 0 1.569.047 2.35.138V3.75c0-.69-.56-1.25-1.25-1.25h-2.5c-.69 0-1.25.56-1.25 1.25v.388A41.3 41.3 0 0110 4zM8.58 7.72a.75.75 0 00-1.5.06l.3 7.5a.75.75 0 101.5-.06l-.3-7.5zm4.34.06a.75.75 0 10-1.5-.06l-.3 7.5a.75.75 0 101.5.06l.3-7.5z" clipRule="evenodd" />
            </svg>
          </button>
        </div>
      </div>
      <span className="text-[11px] text-[var(--text-muted)]">{formatRelativeTime(conversation.updatedAt)}</span>
    </div>
  );
}
