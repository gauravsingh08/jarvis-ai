import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';

const markdownComponents = {
  p: ({ children }) => <p className="mb-3 last:mb-0">{children}</p>,
  strong: ({ children }) => <strong className="font-semibold text-[var(--text)]">{children}</strong>,
  em: ({ children }) => <em className="italic">{children}</em>,
  ul: ({ children }) => <ul className="mb-3 list-disc space-y-1.5 pl-5 last:mb-0">{children}</ul>,
  ol: ({ children }) => <ol className="mb-3 list-decimal space-y-1.5 pl-5 last:mb-0">{children}</ol>,
  li: ({ children }) => <li className="leading-relaxed">{children}</li>,
  h1: ({ children }) => <h1 className="mb-2 mt-1 text-lg font-semibold text-[var(--text)]">{children}</h1>,
  h2: ({ children }) => <h2 className="mb-2 mt-1 text-base font-semibold text-[var(--text)]">{children}</h2>,
  h3: ({ children }) => <h3 className="mb-2 mt-1 text-sm font-semibold text-[var(--text)]">{children}</h3>,
  code: ({ inline, children }) =>
    inline ? (
      <code className="rounded-md bg-[var(--surface)] px-1.5 py-0.5 font-mono text-[13px] text-[var(--accent)]">
        {children}
      </code>
    ) : (
      <code className="block overflow-x-auto rounded-xl bg-[var(--surface)] p-3 font-mono text-[13px] leading-relaxed text-[var(--text)]">
        {children}
      </code>
    ),
  pre: ({ children }) => <pre className="mb-3 last:mb-0">{children}</pre>,
  a: ({ href, children }) => (
    <a
      href={href}
      target="_blank"
      rel="noopener noreferrer"
      className="font-medium text-[var(--accent)] underline underline-offset-2 hover:opacity-80"
    >
      {children}
    </a>
  ),
  blockquote: ({ children }) => (
    <blockquote className="mb-3 border-l-4 border-[var(--accent)] pl-4 italic text-[var(--text-muted)] last:mb-0">
      {children}
    </blockquote>
  ),
  hr: () => <hr className="my-4 border-[var(--border)]" />,
};

export default function MessageContent({ content, isUser }) {
  if (isUser) {
    return <span className="whitespace-pre-wrap">{content}</span>;
  }

  return (
    <ReactMarkdown remarkPlugins={[remarkGfm]} components={markdownComponents}>
      {content}
    </ReactMarkdown>
  );
}
