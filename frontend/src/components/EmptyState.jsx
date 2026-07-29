const suggestions = [
  'Explain Spring Boot in simple terms',
  'Write a Python function to reverse a string',
  'What are the benefits of local AI?',
  'Help me plan a weekend trip',
];

export default function EmptyState({ onSuggestionClick }) {
  return (
    <div className="flex h-full flex-col items-center justify-center px-6 py-12">
      <div className="mb-6 flex h-20 w-20 items-center justify-center rounded-3xl bg-gradient-to-br from-indigo-500 to-violet-600 shadow-2xl shadow-indigo-500/30">
        <span className="text-3xl font-bold text-white">J</span>
      </div>
      <h2 className="mb-2 text-2xl font-semibold text-[var(--text)]">How can I help you today?</h2>
      <p className="mb-10 max-w-md text-center text-[var(--text-muted)]">
        Your personal AI assistant powered by Llama 3 — fully offline, fully private.
      </p>
      <div className="grid w-full max-w-2xl grid-cols-1 gap-3 sm:grid-cols-2">
        {suggestions.map((text) => (
          <button
            key={text}
            type="button"
            onClick={() => onSuggestionClick(text)}
            className="rounded-2xl border border-[var(--border)] bg-[var(--surface)] px-4 py-3.5 text-left text-sm text-[var(--text)] shadow-sm transition-all hover:border-[var(--accent)] hover:shadow-[0_0_20px_var(--accent-glow)]"
          >
            {text}
          </button>
        ))}
      </div>
    </div>
  );
}
