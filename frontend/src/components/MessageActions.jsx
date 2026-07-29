import { useState } from 'react';

function formatTimestamp(timestamp) {
  if (!timestamp) return '';
  return new Date(timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

export default function MessageActions({ content, timestamp, onRegenerate, disabled }) {
  const [copied, setCopied] = useState(false);

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(content);
      setCopied(true);
      setTimeout(() => setCopied(false), 1500);
    } catch {
      // Clipboard API unavailable — silently ignore, this is a non-critical convenience feature.
    }
  };

  return (
    <div className="mt-1.5 flex items-center gap-3 text-xs text-[var(--text-muted)]">
      <span>{formatTimestamp(timestamp)}</span>

      <button
        type="button"
        onClick={handleCopy}
        className="flex items-center gap-1 rounded-md px-1.5 py-1 transition-colors hover:bg-[var(--surface)] hover:text-[var(--text)]"
        aria-label="Copy message"
      >
        {copied ? (
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-3.5 w-3.5">
            <path fillRule="evenodd" d="M16.704 4.153a.75.75 0 01.143 1.052l-8 10.5a.75.75 0 01-1.127.075l-4.5-4.5a.75.75 0 011.06-1.06l3.894 3.893 7.48-9.817a.75.75 0 011.05-.143z" clipRule="evenodd" />
          </svg>
        ) : (
          <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-3.5 w-3.5">
            <path d="M7.5 3.375c0-1.036.84-1.875 1.875-1.875h.75c1.036 0 1.875.84 1.875 1.875v1.875H7.5V3.375z" />
            <path d="M3.75 6.75a1.875 1.875 0 011.875-1.875h1.5v1.875c0 1.036.84 1.875 1.875 1.875h1.5a1.875 1.875 0 001.875-1.875V4.875h1.5A1.875 1.875 0 0116.25 6.75v9.375a1.875 1.875 0 01-1.875 1.875h-8.75a1.875 1.875 0 01-1.875-1.875V6.75z" />
          </svg>
        )}
        {copied ? 'Copied' : 'Copy'}
      </button>

      <button
        type="button"
        onClick={onRegenerate}
        disabled={disabled}
        className="flex items-center gap-1 rounded-md px-1.5 py-1 transition-colors hover:bg-[var(--surface)] hover:text-[var(--text)] disabled:cursor-not-allowed disabled:opacity-40"
        aria-label="Regenerate response"
      >
        <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-3.5 w-3.5">
          <path fillRule="evenodd" d="M15.312 11.424a5.5 5.5 0 01-9.201 2.466l-.312-.311h2.433a.75.75 0 000-1.5H3.989a.75.75 0 00-.75.75v4.242a.75.75 0 001.5 0v-2.43l.31.31a7 7 0 0011.712-3.138.75.75 0 00-1.449-.39zm1.23-3.723a.75.75 0 00.219-.53V2.929a.75.75 0 00-1.5 0V5.36l-.31-.31A7 7 0 003.239 8.188a.75.75 0 101.448.389A5.5 5.5 0 0113.89 6.11l.311.31h-2.432a.75.75 0 000 1.5h4.243a.75.75 0 00.53-.219z" clipRule="evenodd" />
        </svg>
        Regenerate
      </button>
    </div>
  );
}
