import MessageActions from './MessageActions';
import MessageContent from './MessageContent';

function Avatar({ role }) {
  const isUser = role === 'user';

  return (
    <div
      className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg text-xs font-semibold ${
        isUser
          ? 'bg-[var(--accent)] text-white'
          : 'border border-[var(--border)] bg-[var(--surface)] text-[var(--text)]'
      }`}
    >
      {isUser ? 'You' : 'J'}
    </div>
  );
}

export default function ChatBubble({ role, content, streaming, timestamp, onRegenerate, actionsDisabled }) {
  const isUser = role === 'user';

  return (
    <div
      className={`animate-fade-in flex w-full gap-3 px-4 py-2.5 md:px-8 ${
        isUser ? 'flex-row-reverse' : 'flex-row'
      }`}
    >
      <Avatar role={role} />
      <div className={`flex max-w-[85%] flex-col gap-1 md:max-w-[75%] ${isUser ? 'items-end' : 'items-start'}`}>
        <span className="text-xs font-medium text-[var(--text-muted)]">
          {isUser ? 'You' : 'JARVIS'}
        </span>
        <div
          className={`rounded-2xl px-4 py-3 text-[15px] leading-relaxed ${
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
          {streaming && (
            <span
              className="typing-cursor ml-0.5 inline-block h-4 w-[2px] translate-y-0.5 bg-[var(--accent)]"
              aria-hidden="true"
            />
          )}
        </div>

        {!isUser && !streaming && content && (
          <MessageActions
            content={content}
            timestamp={timestamp}
            onRegenerate={onRegenerate}
            disabled={actionsDisabled}
          />
        )}
      </div>
    </div>
  );
}
