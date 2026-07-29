import { useEffect, useRef, useState } from 'react';
import ChatBubble from '../components/ChatBubble';
import ChatInput from '../components/ChatInput';
import EmptyState from '../components/EmptyState';
import LoadingIndicator from '../components/LoadingIndicator';
import ModelSelector from '../components/ModelSelector';
import TemperatureSlider from '../components/TemperatureSlider';
import ThemeToggle from '../components/ThemeToggle';
import { useTheme } from '../hooks/useTheme';
import { streamMessage } from '../services/chatApi';

const FALLBACK_ERROR_TEXT = 'Sorry, I could not reach the AI service. Is the backend and Ollama running?';

function createMessage(role, content, extra = {}) {
  return { id: crypto.randomUUID(), role, content, timestamp: Date.now(), ...extra };
}

export default function ChatPage() {
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [streaming, setStreaming] = useState(false);
  const [selectedModel, setSelectedModel] = useState('');
  const [temperature, setTemperature] = useState(0.7);
  const { theme, toggleTheme } = useTheme();
  const messagesEndRef = useRef(null);
  const scrollContainerRef = useRef(null);
  const abortControllerRef = useRef(null);
  // Auto-scroll follows new content only while the user is near the bottom.
  // Scrolling up manually (e.g. to re-read something) pauses it until they
  // scroll back down or send a new message.
  const shouldAutoScrollRef = useRef(true);

  useEffect(() => {
    if (shouldAutoScrollRef.current) {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, loading]);

  const handleScroll = () => {
    const el = scrollContainerRef.current;
    if (!el) return;
    const distanceFromBottom = el.scrollHeight - el.scrollTop - el.clientHeight;
    shouldAutoScrollRef.current = distanceFromBottom < 120;
  };

  // Streams a reply for promptText into the assistant message identified by
  // assistantId. When assistantId is omitted, a brand-new message is created
  // as soon as the first chunk arrives (until then, LoadingIndicator shows).
  // Using a stable id (rather than array index) lets regenerate safely target
  // any message regardless of how the conversation has grown since.
  const runAssistantStream = async (promptText, assistantId = null) => {
    setLoading(true);
    setStreaming(true);
    shouldAutoScrollRef.current = true;

    const isRegenerate = assistantId !== null;
    const id = assistantId ?? crypto.randomUUID();
    let firstChunkReceived = false;

    if (isRegenerate) {
      setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: '', streaming: true } : m)));
    }

    const controller = new AbortController();
    abortControllerRef.current = controller;

    await streamMessage(promptText, { model: selectedModel, temperature }, {
      signal: controller.signal,
      onChunk: (chunk) => {
        if (!firstChunkReceived) {
          firstChunkReceived = true;
          setLoading(false);
          if (isRegenerate) {
            setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: chunk } : m)));
          } else {
            setMessages((prev) => [...prev, createMessage('assistant', chunk, { id, streaming: true })]);
          }
        } else {
          setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: m.content + chunk } : m)));
        }
      },
      onDone: () => {
        setLoading(false);
        setStreaming(false);
        abortControllerRef.current = null;
        if (firstChunkReceived) {
          setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, streaming: false } : m)));
        }
      },
      onError: () => {
        setLoading(false);
        setStreaming(false);
        abortControllerRef.current = null;
        if (firstChunkReceived) {
          // Connection dropped mid-stream — keep whatever was received so far.
          setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, streaming: false } : m)));
        } else if (isRegenerate) {
          setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: FALLBACK_ERROR_TEXT, streaming: false } : m)));
        } else {
          setMessages((prev) => [...prev, createMessage('assistant', FALLBACK_ERROR_TEXT, { id })]);
        }
      },
    });
  };

  const handleSend = async (text) => {
    setMessages((prev) => [...prev, createMessage('user', text)]);
    await runAssistantStream(text);
  };

  const handleRegenerate = (assistantId) => {
    const index = messages.findIndex((m) => m.id === assistantId);
    const userMessage = messages[index - 1];
    if (!userMessage || userMessage.role !== 'user') return;
    runAssistantStream(userMessage.content, assistantId);
  };

  const handleStop = () => {
    abortControllerRef.current?.abort();
  };

  return (
    <div className="flex h-full w-full flex-col">
      <header className="sticky top-0 z-10 flex w-full flex-wrap items-center justify-between gap-3 border-b border-[var(--border)] bg-[var(--header-blur)] px-4 py-3 backdrop-blur-xl md:px-8">
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[var(--accent)]">
            <span className="text-sm font-semibold text-white">J</span>
          </div>
          <div>
            <h1 className="text-base font-semibold tracking-tight text-[var(--text)]">JARVIS AI</h1>
            <p className="text-xs text-[var(--text-muted)]">Local · Private</p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          <ModelSelector selectedModel={selectedModel} onChange={setSelectedModel} disabled={streaming} />
          <TemperatureSlider temperature={temperature} onChange={setTemperature} disabled={streaming} />
          <ThemeToggle theme={theme} onToggle={toggleTheme} />
        </div>
      </header>

      <main className="flex min-h-0 flex-1 flex-col">
        <div ref={scrollContainerRef} onScroll={handleScroll} className="scroll-smooth-y flex-1 overflow-y-auto">
          {messages.length === 0 && !loading ? (
            <EmptyState onSuggestionClick={handleSend} />
          ) : (
            <div className="mx-auto w-full max-w-3xl py-6">
              {messages.map((msg) => (
                <ChatBubble
                  key={msg.id}
                  role={msg.role}
                  content={msg.content}
                  streaming={msg.streaming}
                  timestamp={msg.timestamp}
                  onRegenerate={() => handleRegenerate(msg.id)}
                  actionsDisabled={streaming}
                />
              ))}
              {loading && <LoadingIndicator />}
              <div ref={messagesEndRef} />
            </div>
          )}
        </div>

        <ChatInput onSend={handleSend} onStop={handleStop} isStreaming={streaming} />
      </main>
    </div>
  );
}
