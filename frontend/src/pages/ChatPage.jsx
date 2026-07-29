import { useCallback, useEffect, useRef, useState } from 'react';
import AppNav from '../components/AppNav';
import ChatBubble from '../components/ChatBubble';
import ChatInput from '../components/ChatInput';
import EmptyState from '../components/EmptyState';
import LoadingIndicator from '../components/LoadingIndicator';
import ModelSelector from '../components/ModelSelector';
import Sidebar from '../components/Sidebar';
import TemperatureSlider from '../components/TemperatureSlider';
import ThemeToggle from '../components/ThemeToggle';
import { useTheme } from '../hooks/useTheme';
import { streamMessage } from '../services/chatApi';
import {
  deleteConversation,
  fetchConversation,
  fetchConversations,
  renameConversation,
} from '../services/conversationApi';

const FALLBACK_ERROR_TEXT = 'Sorry, I could not reach the AI service. Is the backend and Ollama running?';
const LAST_CONV_KEY = 'jarvis-last-conversation-id';

function createMessage(role, content, extra = {}) {
  return { id: crypto.randomUUID(), role, content, timestamp: Date.now(), ...extra };
}

function mapServerMessages(messages = []) {
  return messages.map((m) => ({
    id: m.id,
    role: m.role,
    content: m.content,
    timestamp: m.createdAt ? new Date(m.createdAt).getTime() : Date.now(),
  }));
}

export default function ChatPage() {
  const [conversationId, setConversationId] = useState(() => crypto.randomUUID());
  const [conversations, setConversations] = useState([]);
  const [sidebarLoading, setSidebarLoading] = useState(true);
  const [sidebarError, setSidebarError] = useState('');
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [streaming, setStreaming] = useState(false);
  const [selectedModel, setSelectedModel] = useState('');
  const [temperature, setTemperature] = useState(0.7);
  const { theme, toggleTheme } = useTheme();
  const messagesEndRef = useRef(null);
  const scrollContainerRef = useRef(null);
  const abortControllerRef = useRef(null);
  const conversationIdRef = useRef(conversationId);
  const shouldAutoScrollRef = useRef(true);

  useEffect(() => {
    conversationIdRef.current = conversationId;
    localStorage.setItem(LAST_CONV_KEY, conversationId);
  }, [conversationId]);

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

  const refreshSidebar = useCallback(async () => {
    try {
      setSidebarError('');
      const list = await fetchConversations();
      setConversations(list);
      return list;
    } catch {
      setSidebarError('Could not load conversations. Is MySQL and the backend running?');
      return [];
    } finally {
      setSidebarLoading(false);
    }
  }, []);

  const openConversation = useCallback(async (id) => {
    abortControllerRef.current?.abort();
    setLoading(true);
    setStreaming(false);
    try {
      const detail = await fetchConversation(id);
      setConversationId(detail.id);
      conversationIdRef.current = detail.id;
      setMessages(mapServerMessages(detail.messages));
      if (detail.selectedModel) setSelectedModel(detail.selectedModel);
      if (typeof detail.temperature === 'number') setTemperature(detail.temperature);
      setSidebarOpen(false);
    } catch {
      setSidebarError('Conversation not found or database unavailable.');
    } finally {
      setLoading(false);
    }
  }, []);

  // Initial load: sidebar + restore last conversation when possible
  useEffect(() => {
    let cancelled = false;
    (async () => {
      const list = await refreshSidebar();
      if (cancelled) return;

      const lastId = localStorage.getItem(LAST_CONV_KEY);
      const match = list.find((c) => c.id === lastId) || list[0];
      if (match) {
        await openConversation(match.id);
      } else {
        const fresh = crypto.randomUUID();
        setConversationId(fresh);
        conversationIdRef.current = fresh;
        setMessages([]);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [refreshSidebar, openConversation]);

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

    await streamMessage(
      promptText,
      {
        conversationId: conversationIdRef.current,
        model: selectedModel,
        temperature,
        regenerate: isRegenerate,
      },
      {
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
          refreshSidebar();
        },
        onError: () => {
          setLoading(false);
          setStreaming(false);
          abortControllerRef.current = null;
          if (firstChunkReceived) {
            setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, streaming: false } : m)));
          } else if (isRegenerate) {
            setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: FALLBACK_ERROR_TEXT, streaming: false } : m)));
          } else {
            setMessages((prev) => [...prev, createMessage('assistant', FALLBACK_ERROR_TEXT, { id })]);
          }
        },
      },
    );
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

  const handleNewChat = () => {
    abortControllerRef.current?.abort();
    const nextId = crypto.randomUUID();
    setConversationId(nextId);
    conversationIdRef.current = nextId;
    setMessages([]);
    setLoading(false);
    setStreaming(false);
    shouldAutoScrollRef.current = true;
    setSidebarOpen(false);
  };

  const handleRename = async (id, title) => {
    try {
      await renameConversation(id, title);
      await refreshSidebar();
    } catch {
      setSidebarError('Could not rename conversation.');
    }
  };

  const handleDelete = async (id) => {
    try {
      await deleteConversation(id);
      const list = await refreshSidebar();
      if (id === conversationIdRef.current) {
        if (list[0]) {
          await openConversation(list[0].id);
        } else {
          handleNewChat();
        }
      }
    } catch {
      setSidebarError('Could not delete conversation.');
    }
  };

  return (
    <div className="flex h-full w-full overflow-hidden">
      <Sidebar
        conversations={conversations}
        activeId={conversationId}
        loading={sidebarLoading}
        error={sidebarError}
        onSelect={openConversation}
        onNewChat={handleNewChat}
        onRename={handleRename}
        onDelete={handleDelete}
        onRefresh={refreshSidebar}
        disabled={streaming}
        open={sidebarOpen}
        onClose={() => setSidebarOpen(false)}
      />

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-10 flex w-full flex-wrap items-center justify-between gap-3 border-b border-[var(--border)] bg-[var(--header-blur)] px-4 py-3 backdrop-blur-xl md:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-[var(--border)] text-[var(--text-muted)] md:hidden"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open conversations"
            >
              <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-5 w-5">
                <path fillRule="evenodd" d="M2 4.75A.75.75 0 012.75 4h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 4.75zm0 5A.75.75 0 012.75 9h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 9.75zm0 5a.75.75 0 01.75-.75h14.5a.75.75 0 010 1.5H2.75a.75.75 0 01-.75-.75z" clipRule="evenodd" />
              </svg>
            </button>
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[var(--accent)]">
              <span className="text-sm font-semibold text-white">J</span>
            </div>
            <div>
              <h1 className="text-base font-semibold tracking-tight text-[var(--text)]">JARVIS AI</h1>
              <p className="text-xs text-[var(--text-muted)]">Local · Private · Persistent</p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <AppNav />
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
    </div>
  );
}
