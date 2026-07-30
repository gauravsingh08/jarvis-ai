import { useMemo, useState } from 'react';
import ConversationItem from './ConversationItem';
import NewChatButton from './NewChatButton';

const WIDTH = 280;

export default function Sidebar({
  conversations,
  activeId,
  loading,
  error,
  onSelect,
  onNewChat,
  onRename,
  onDelete,
  onRefresh,
  disabled,
  open,
  onClose,
}) {
  const [search, setSearch] = useState('');

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return conversations;
    return conversations.filter((c) => (c.title || '').toLowerCase().includes(q));
  }, [conversations, search]);

  return (
    <>
      {open && (
        <button
          type="button"
          aria-label="Close conversations"
          className="absolute inset-0 z-20 bg-black/40 md:hidden"
          onClick={onClose}
        />
      )}

      {/* Desktop width spacer */}
      <div
        className={`hidden shrink-0 transition-[width] duration-200 md:block ${open ? 'w-[280px]' : 'w-0'}`}
        aria-hidden
      />

      <aside
        className={`absolute inset-y-0 left-0 z-30 flex w-[280px] flex-col border-r border-[var(--border)] bg-[var(--surface)] transition-transform duration-200 ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
        style={{ maxWidth: WIDTH }}
      >
        <div className="flex items-center justify-between gap-2 border-b border-[var(--border)] px-3 py-3">
          <NewChatButton onClick={onNewChat} disabled={disabled} />
          <button
            type="button"
            onClick={onRefresh}
            title="Refresh conversations"
            aria-label="Refresh conversations"
            className="flex h-9 w-9 items-center justify-center rounded-xl border border-[var(--border)] text-[var(--text-muted)] transition hover:border-[var(--accent)] hover:text-[var(--accent)]"
          >
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-4 w-4">
              <path fillRule="evenodd" d="M15.312 11.424a5.5 5.5 0 01-9.201 2.466l-.312-.311h2.433a.75.75 0 000-1.5H4.39a.75.75 0 00-.75.75v3.843a.75.75 0 001.5 0v-2.16l.31.31a7 7 0 0011.712-3.138.75.75 0 00-1.449-.36zm-10.624-2.85a5.5 5.5 0 019.201-2.466l.312.311H11.77a.75.75 0 000 1.5h3.843a.75.75 0 00.75-.75V3.326a.75.75 0 00-1.5 0V5.48l-.31-.31A7 7 0 002.84 8.313a.75.75 0 001.45.36z" clipRule="evenodd" />
            </svg>
          </button>
        </div>

        <div className="px-3 py-2">
          <input
            type="search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search conversations…"
            className="w-full rounded-xl border border-[var(--border)] bg-[var(--input-bg)] px-3 py-2 text-sm text-[var(--text)] outline-none placeholder:text-[var(--text-muted)] focus:border-[var(--accent)]"
          />
        </div>

        <div className="flex-1 overflow-y-auto px-2 pb-3">
          <p className="px-2 py-1 text-[11px] font-semibold uppercase tracking-wide text-[var(--text-muted)]">
            Recent
          </p>

          {loading && (
            <p className="px-3 py-4 text-xs text-[var(--text-muted)]">Loading conversations…</p>
          )}

          {error && (
            <p className="px-3 py-4 text-xs text-red-500">{error}</p>
          )}

          {!loading && !error && filtered.length === 0 && (
            <p className="px-3 py-4 text-xs text-[var(--text-muted)]">No conversations yet. Start a new chat.</p>
          )}

          <div className="flex flex-col gap-0.5">
            {filtered.map((c) => (
              <ConversationItem
                key={c.id}
                conversation={c}
                active={c.id === activeId}
                onSelect={onSelect}
                onRename={onRename}
                onDelete={onDelete}
                disabled={disabled}
              />
            ))}
          </div>
        </div>
      </aside>
    </>
  );
}
