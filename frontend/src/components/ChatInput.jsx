import { useState } from 'react';

export default function ChatInput({ onSend, disabled }) {
  const [input, setInput] = useState('');

  const handleSubmit = (e) => {
    e.preventDefault();
    const trimmed = input.trim();
    if (!trimmed || disabled) return;
    onSend(trimmed);
    setInput('');
  };

  const handleKeyDown = (e) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault();
      handleSubmit(e);
    }
  };

  return (
    <div className="w-full border-t border-[var(--border)] bg-[var(--header-blur)] px-4 py-4 backdrop-blur-xl md:px-8">
      <form
        onSubmit={handleSubmit}
        className="mx-auto flex w-full max-w-5xl items-end gap-3"
      >
        <div className="relative flex-1">
          <textarea
            rows={1}
            value={input}
            onChange={(e) => setInput(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="Message JARVIS..."
            disabled={disabled}
            className="max-h-40 min-h-[52px] w-full resize-none rounded-2xl border border-[var(--border)] bg-[var(--input-bg)] px-5 py-3.5 pr-14 text-[15px] text-[var(--text)] shadow-sm outline-none transition-all placeholder:text-[var(--text-muted)] focus:border-[var(--accent)] focus:shadow-[0_0_0_3px_var(--accent-glow)] disabled:opacity-50"
          />
          <button
            type="submit"
            disabled={disabled || !input.trim()}
            aria-label="Send message"
            className="absolute bottom-2.5 right-2.5 flex h-9 w-9 items-center justify-center rounded-xl text-white transition-all disabled:cursor-not-allowed disabled:opacity-40"
            style={{ background: 'var(--user-bubble)' }}
          >
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor" className="h-4 w-4">
              <path d="M3.478 2.404a.75.75 0 00-.926.941l2.432 7.905H13.5a.75.75 0 010 1.5H4.984l-2.432 7.905a.75.75 0 00.926.94 60.519 60.519 0 0018.445-8.986.75.75 0 000-1.218A60.517 60.517 0 003.478 2.404z" />
            </svg>
          </button>
        </div>
      </form>
      <p className="mx-auto mt-2 max-w-5xl text-center text-xs text-[var(--text-muted)]">
        JARVIS runs locally on your machine — your data never leaves your laptop.
      </p>
    </div>
  );
}
