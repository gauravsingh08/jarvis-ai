import MessageContent from './MessageContent';

function Avatar({ role }) {
  const isUser = role === 'user';

  return (
    <div
      className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl text-xs font-bold ${
        isUser
          ? 'bg-gradient-to-br from-indigo-500 to-violet-600 text-white shadow-lg shadow-indigo-500/25'
          : 'border border-[var(--border)] bg-[var(--surface)] text-[var(--accent)]'
      }`}
    >
      {isUser ? 'You' : 'J'}
    </div>
  );
}

export default function ChatBubble({ role, content }) {
  const isUser = role === 'user';

  return (
    <div
      className={`animate-fade-in flex w-full gap-3 px-4 py-3 md:px-8 ${
        isUser ? 'flex-row-reverse' : 'flex-row'
      }`}
    >
      <Avatar role={role} />
      <div className={`flex max-w-[85%] flex-col gap-1 md:max-w-[75%] ${isUser ? 'items-end' : 'items-start'}`}>
        <span className="text-xs font-medium text-[var(--text-muted)]">
          {isUser ? 'You' : 'JARVIS'}
        </span>
        <div
          className={`rounded-2xl px-4 py-3 text-[15px] leading-relaxed shadow-sm ${
            isUser
              ? 'rounded-tr-md text-white'
              : 'rounded-tl-md border border-[var(--border)] text-[var(--assistant-text)]'
          }`}
          style={
            isUser
              ? { background: 'var(--user-bubble)' }
              : { background: 'var(--assistant-bubble)' }
          }
        >
          <MessageContent content={content} isUser={isUser} />
        </div>
      </div>
    </div>
  );
}
