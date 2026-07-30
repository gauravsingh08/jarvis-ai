import { useCallback, useEffect, useRef, useState } from 'react';
import ChatBubble from '../components/ChatBubble';
import ChatInput from '../components/ChatInput';
import DeveloperPanel from '../components/DeveloperPanel';
import EmptyState from '../components/EmptyState';
import LoadingIndicator from '../components/LoadingIndicator';
import ModelSelector from '../components/ModelSelector';
import PanelEdgeToggle from '../components/PanelEdgeToggle';
import Sidebar from '../components/Sidebar';
import SourceCitations from '../components/SourceCitations';
import TemperatureSlider from '../components/TemperatureSlider';
import { streamMessage } from '../services/chatApi';
import {
  deleteConversation,
  fetchConversation,
  fetchConversations,
  renameConversation,
} from '../services/conversationApi';
import { fetchKnowledgeDocument, knowledgeDownloadUrl } from '../services/knowledgeApi';
import { streamRagMessage } from '../services/ragApi';

const FALLBACK_ERROR_TEXT = 'Sorry, I could not reach the AI service. Is the backend and Ollama running?';
const LAST_CONV_KEY = 'jarvis-last-conversation-id';
const KB_TOGGLE_KEY = 'jarvis-use-knowledge';
const CHAT_SIDEBAR_KEY = 'jarvis-chat-sidebar-open';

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

function readChatSidebarOpen() {
  try {
    const v = localStorage.getItem(CHAT_SIDEBAR_KEY);
    if (v === '0') return false;
    if (v === '1') return true;
  } catch {
    /* ignore */
  }
  return typeof window !== 'undefined' ? window.matchMedia('(min-width: 768px)').matches : true;
}

export default function ChatPage() {
  const [conversationId, setConversationId] = useState(() => crypto.randomUUID());
  const [conversations, setConversations] = useState([]);
  const [sidebarLoading, setSidebarLoading] = useState(true);
  const [sidebarError, setSidebarError] = useState('');
  const [sidebarOpen, setSidebarOpen] = useState(readChatSidebarOpen);
  const [messages, setMessages] = useState([]);
  const [loading, setLoading] = useState(false);
  const [streaming, setStreaming] = useState(false);
  const [selectedModel, setSelectedModel] = useState('');
  const [temperature, setTemperature] = useState(0.7);
  const [useKnowledge, setUseKnowledge] = useState(() => localStorage.getItem(KB_TOGGLE_KEY) === 'true');
  const [ragMeta, setRagMeta] = useState(null);
  const [sourcePreview, setSourcePreview] = useState(null);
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
    localStorage.setItem(KB_TOGGLE_KEY, String(useKnowledge));
  }, [useKnowledge]);

  useEffect(() => {
    try {
      localStorage.setItem(CHAT_SIDEBAR_KEY, sidebarOpen ? '1' : '0');
    } catch {
      /* ignore */
    }
  }, [sidebarOpen]);

  useEffect(() => {
    if (shouldAutoScrollRef.current) {
      messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, loading, ragMeta]);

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
    setRagMeta(null);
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

  const applyToken = (id, isRegenerate, chunk, firstChunkReceivedRef) => {
    if (!firstChunkReceivedRef.current) {
      firstChunkReceivedRef.current = true;
      setLoading(false);
      if (isRegenerate) {
        setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: chunk } : m)));
      } else {
        setMessages((prev) => [...prev, createMessage('assistant', chunk, { id, streaming: true })]);
      }
    } else {
      setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: m.content + chunk } : m)));
    }
  };

  const runAssistantStream = async (promptText, assistantId = null) => {
    setLoading(true);
    setStreaming(true);
    setRagMeta(null);
    shouldAutoScrollRef.current = true;

    const isRegenerate = assistantId !== null;
    const id = assistantId ?? crypto.randomUUID();
    const firstChunkReceivedRef = { current: false };

    if (isRegenerate) {
      setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: '', streaming: true } : m)));
    }

    const controller = new AbortController();
    abortControllerRef.current = controller;

    const commonOpts = {
      conversationId: conversationIdRef.current,
      model: selectedModel,
      temperature,
      regenerate: isRegenerate,
    };

    const finishOk = () => {
      setLoading(false);
      setStreaming(false);
      abortControllerRef.current = null;
      if (firstChunkReceivedRef.current) {
        setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, streaming: false } : m)));
      }
      refreshSidebar();
    };

    const finishErr = (err) => {
      setLoading(false);
      setStreaming(false);
      abortControllerRef.current = null;
      const text = err?.message || FALLBACK_ERROR_TEXT;
      if (firstChunkReceivedRef.current) {
        setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, streaming: false } : m)));
      } else if (isRegenerate) {
        setMessages((prev) => prev.map((m) => (m.id === id ? { ...m, content: text, streaming: false } : m)));
      } else {
        setMessages((prev) => [...prev, createMessage('assistant', text, { id })]);
      }
    };

    if (useKnowledge) {
      await streamRagMessage(promptText, commonOpts, {
        signal: controller.signal,
        onToken: (chunk) => applyToken(id, isRegenerate, chunk, firstChunkReceivedRef),
        onMeta: (meta) => setRagMeta(meta),
        onDone: finishOk,
        onError: finishErr,
      });
    } else {
      await streamMessage(promptText, commonOpts, {
        signal: controller.signal,
        onChunk: (chunk) => applyToken(id, isRegenerate, chunk, firstChunkReceivedRef),
        onDone: finishOk,
        onError: () => finishErr(),
      });
    }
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
    setRagMeta(null);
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

  const openSource = async (source) => {
    try {
      if (source.knowledgeDocumentId || source.documentId) {
        const docId = source.knowledgeDocumentId || source.documentId;
        const doc = await fetchKnowledgeDocument(docId);
        setSourcePreview({ doc, source });
      } else {
        setSourcePreview({ doc: null, source });
      }
    } catch {
      setSourcePreview({ doc: null, source });
    }
  };

  return (
    <div className="relative flex h-full w-full overflow-hidden">
      <Sidebar
        conversations={conversations}
        activeId={conversationId}
        loading={sidebarLoading}
        error={sidebarError}
        onSelect={(id) => {
          openConversation(id);
          if (typeof window !== 'undefined' && window.matchMedia('(max-width: 767px)').matches) {
            setSidebarOpen(false);
          }
        }}
        onNewChat={handleNewChat}
        onRename={handleRename}
        onDelete={handleDelete}
        onRefresh={refreshSidebar}
        disabled={streaming}
        open={sidebarOpen}
        onClose={() => setSidebarOpen(false)}
      />

      <PanelEdgeToggle
        open={sidebarOpen}
        onToggle={() => setSidebarOpen((v) => !v)}
        panelWidth={280}
        position="absolute"
        top="58%"
        labelOpen="Close chats"
        labelClosed="Open chats"
      />

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-10 flex w-full flex-wrap items-center justify-between gap-3 border-b border-[var(--border)] bg-[var(--header-blur)] px-4 py-2.5 backdrop-blur-xl md:px-6">
          <div className="flex items-center gap-2">
            <button
              type="button"
              className="flex h-9 w-9 items-center justify-center rounded-xl border border-[var(--border)] text-[var(--text-muted)] md:hidden"
              onClick={() => setSidebarOpen((v) => !v)}
              aria-label={sidebarOpen ? 'Close conversations' : 'Open conversations'}
            >
              <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-5 w-5">
                <path fillRule="evenodd" d="M2 4.75A.75.75 0 012.75 4h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 4.75zm0 5A.75.75 0 012.75 9h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 9.75zm0 5a.75.75 0 01.75-.75h14.5a.75.75 0 010 1.5H2.75a.75.75 0 01-.75-.75z" clipRule="evenodd" />
              </svg>
            </button>
            <p className="text-xs text-[var(--text-muted)]">
              {useKnowledge ? 'Knowledge mode · RAG' : 'Local chat history'}
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <label className="flex items-center gap-2 rounded-xl border border-[var(--border)] bg-[var(--surface)] px-2.5 py-1.5 text-xs text-[var(--text-muted)]">
              <input
                type="checkbox"
                checked={useKnowledge}
                disabled={streaming}
                onChange={(e) => setUseKnowledge(e.target.checked)}
                className="accent-[var(--accent)]"
              />
              Use Knowledge Base
            </label>
            <ModelSelector selectedModel={selectedModel} onChange={setSelectedModel} disabled={streaming} />
            <TemperatureSlider temperature={temperature} onChange={setTemperature} disabled={streaming} />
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
                {!streaming && ragMeta?.sources && (
                  <SourceCitations sources={ragMeta.sources} onOpenSource={openSource} />
                )}
                {!streaming && ragMeta && <DeveloperPanel meta={ragMeta} />}
                <div ref={messagesEndRef} />
              </div>
            )}
          </div>

          <ChatInput onSend={handleSend} onStop={handleStop} isStreaming={streaming} />
        </main>
      </div>

      {sourcePreview && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4" onClick={() => setSourcePreview(null)}>
          <div
            className="max-h-[80vh] w-full max-w-lg overflow-auto rounded-2xl border border-[var(--border)] bg-[var(--surface)] p-5"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-lg font-semibold">
              {sourcePreview.source.documentName || sourcePreview.doc?.originalFilename || 'Source'}
            </h3>
            <p className="mt-2 text-xs text-[var(--text-muted)]">
              {sourcePreview.source.pageNumber != null ? `Page ${sourcePreview.source.pageNumber}` : ''}
              {sourcePreview.source.chunkNumber != null ? ` · Chunk ${sourcePreview.source.chunkNumber}` : ''}
            </p>
            <p className="mt-3 text-sm leading-relaxed text-[var(--text)]">
              {sourcePreview.source.content || sourcePreview.source.text || 'No chunk text available.'}
            </p>
            {sourcePreview.doc && (
              <a
                href={knowledgeDownloadUrl(sourcePreview.doc.id)}
                className="mt-4 inline-block rounded-xl bg-[var(--accent)] px-3 py-1.5 text-sm font-semibold text-white"
              >
                Download original
              </a>
            )}
            <button
              type="button"
              className="mt-3 ml-2 rounded-xl border border-[var(--border)] px-3 py-1.5 text-sm"
              onClick={() => setSourcePreview(null)}
            >
              Close
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
