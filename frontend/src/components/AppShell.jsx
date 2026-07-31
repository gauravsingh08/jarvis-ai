import { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import PanelEdgeToggle from './PanelEdgeToggle';
import ThemeToggle from './ThemeToggle';
import { useTheme } from '../hooks/useTheme';
import ChatPage from '../pages/ChatPage';
import EmbeddingsPage from '../pages/EmbeddingsPage';
import AdvancedAiEditorPage from '../pages/AdvancedAiEditorPage';
import ImageStudioPage from '../pages/ImageStudioPage';
import KnowledgePage from '../pages/KnowledgePage';
import SemanticSearchPage from '../pages/SemanticSearchPage';
import VisionPage from '../pages/VisionPage';
import VoicePage from '../pages/VoicePage';

const RAIL_KEY = 'jarvis-nav-rail-open';

const PRIMARY = [
  { to: '/', label: 'Chat', match: (p) => p === '/' },
  {
    id: 'knowledge',
    to: '/knowledge',
    label: 'Knowledge',
    match: (p) => p === '/knowledge' || p === '/embeddings' || p === '/semantic-search',
    children: [
      { to: '/knowledge', label: 'Documents' },
      { to: '/embeddings', label: 'Embeddings' },
      { to: '/semantic-search', label: 'Semantic Search' },
    ],
  },
  { to: '/vision', label: 'Vision', match: (p) => p === '/vision' },
  { to: '/voice', label: 'Voice', match: (p) => p === '/voice' },
  {
    id: 'studio',
    to: '/image-studio/generate',
    label: 'AI Image Studio',
    match: (p) => p.startsWith('/image-studio') || p.startsWith('/advanced-editor'),
    children: [
      { to: '/image-studio/generate', label: 'Quick Generator' },
      { to: '/image-studio/edit', label: 'Quick Generator · Edit' },
      { to: '/advanced-editor', label: 'Advanced AI Editor' },
    ],
  },
];

const PANELS = [
  { id: 'chat', match: (p) => p === '/', Page: ChatPage },
  { id: 'knowledge', match: (p) => p === '/knowledge', Page: KnowledgePage },
  { id: 'embeddings', match: (p) => p === '/embeddings', Page: EmbeddingsPage },
  { id: 'semantic', match: (p) => p === '/semantic-search', Page: SemanticSearchPage },
  { id: 'vision', match: (p) => p === '/vision', Page: VisionPage },
  { id: 'voice', match: (p) => p === '/voice', Page: VoicePage },
  { id: 'image', match: (p) => p.startsWith('/image-studio'), Page: ImageStudioPage },
  { id: 'advanced-editor', match: (p) => p.startsWith('/advanced-editor'), Page: AdvancedAiEditorPage },
];

function metaFor(pathname) {
  if (pathname === '/') {
    return { title: 'Chat', subtitle: 'Local conversations' };
  }
  if (pathname === '/knowledge') {
    return { title: 'Documents', subtitle: 'Upload and index for RAG' };
  }
  if (pathname === '/embeddings') {
    return { title: 'Embeddings', subtitle: 'Vectors and cosine similarity' };
  }
  if (pathname === '/semantic-search') {
    return { title: 'Semantic Search', subtitle: 'pgvector similarity search' };
  }
  if (pathname === '/vision') {
    return { title: 'Vision', subtitle: 'Ask questions about images' };
  }
  if (pathname === '/voice') {
    return { title: 'Voice', subtitle: 'STT · TTS · Voice-to-voice' };
  }
  if (pathname.startsWith('/advanced-editor')) {
    return { title: 'Advanced AI Editor', subtitle: 'Multi-stage quality editing' };
  }
  if (pathname === '/image-studio/edit' || pathname.endsWith('/edit')) {
    return { title: 'Quick Generator · Edit', subtitle: 'SD 1.5 image-to-image' };
  }
  if (pathname.startsWith('/image-studio')) {
    return { title: 'Quick Generator', subtitle: 'SD 1.5 text-to-image' };
  }
  return { title: 'JARVIS', subtitle: 'Local · Private' };
}

function sectionOpenByPath(pathname) {
  return {
    knowledge: pathname === '/knowledge' || pathname === '/embeddings' || pathname === '/semantic-search',
    studio: pathname.startsWith('/image-studio') || pathname.startsWith('/advanced-editor'),
  };
}

function readRailOpen() {
  try {
    const v = localStorage.getItem(RAIL_KEY);
    if (v === '0') return false;
    if (v === '1') return true;
  } catch {
    /* ignore */
  }
  return true;
}

export default function AppShell() {
  const location = useLocation();
  const navigate = useNavigate();
  const { theme, toggleTheme } = useTheme();
  const [railOpen, setRailOpen] = useState(readRailOpen);
  const [sectionOpen, setSectionOpen] = useState(() => sectionOpenByPath(location.pathname));
  const page = metaFor(location.pathname);

  useEffect(() => {
    try {
      localStorage.setItem(RAIL_KEY, railOpen ? '1' : '0');
    } catch {
      /* ignore */
    }
  }, [railOpen]);

  useEffect(() => {
    const next = sectionOpenByPath(location.pathname);
    setSectionOpen((prev) => ({
      knowledge: next.knowledge ? true : prev.knowledge,
      studio: next.studio ? true : prev.studio,
    }));
  }, [location.pathname]);

  useEffect(() => {
    if (location.pathname === '/image-studio') {
      navigate('/image-studio/generate', { replace: true });
    }
  }, [location.pathname, navigate]);

  useEffect(() => {
    if (typeof window !== 'undefined' && window.matchMedia('(max-width: 1023px)').matches) {
      setRailOpen(false);
    }
  }, [location.pathname]);

  useEffect(() => {
    const known = PANELS.some((p) => p.match(location.pathname))
      || location.pathname === '/image-studio';
    if (!known) navigate('/', { replace: true });
  }, [location.pathname, navigate]);

  const toggleRail = () => setRailOpen((v) => !v);

  return (
    <div className="flex h-dvh overflow-hidden bg-[var(--bg)] text-[var(--text)]">
      {railOpen && (
        <button
          type="button"
          aria-label="Close navigation"
          className="fixed inset-0 z-40 bg-black/40 lg:hidden"
          onClick={() => setRailOpen(false)}
        />
      )}

      <div
        className={`hidden shrink-0 transition-[width] duration-200 lg:block ${railOpen ? 'w-[240px]' : 'w-0'}`}
        aria-hidden
      />

      <div className="relative z-50">
        <aside
          className={`fixed inset-y-0 left-0 z-50 flex w-[240px] flex-col border-r border-[var(--border)] bg-[var(--surface)] transition-transform duration-200 ${
            railOpen ? 'translate-x-0' : '-translate-x-full'
          }`}
        >
          <div className="flex items-center gap-2 border-b border-[var(--border)] px-3 py-3">
            <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[var(--accent)]">
              <span className="text-sm font-semibold text-white">J</span>
            </div>
            <div className="min-w-0">
              <p className="truncate text-sm font-semibold tracking-tight">JARVIS AI</p>
              <p className="truncate text-[10px] text-[var(--text-muted)]">Local · Private</p>
            </div>
          </div>

          <nav className="flex-1 space-y-1 overflow-y-auto p-2">
            {PRIMARY.map((item) => {
              const active = item.match(location.pathname);
              if (item.children) {
                const open = sectionOpen[item.id];
                return (
                  <div key={item.id || item.to} className="space-y-0.5">
                    <button
                      type="button"
                      onClick={() => {
                        setSectionOpen((prev) => ({ ...prev, [item.id]: !prev[item.id] }));
                        if (!active) navigate(item.to);
                      }}
                      className={`flex w-full items-center justify-between rounded-lg px-3 py-2 text-left text-sm font-medium transition-colors ${
                        active
                          ? 'bg-[var(--accent)]/15 text-[var(--accent)]'
                          : 'text-[var(--text-muted)] hover:bg-[var(--bg)] hover:text-[var(--text)]'
                      }`}
                    >
                      <span>{item.label}</span>
                      <span className="text-[10px]">{open ? '▾' : '▸'}</span>
                    </button>
                    {open && (
                      <div className="ml-2 space-y-0.5 border-l border-[var(--border)] pl-2">
                        {item.children.map((child) => {
                          const childActive = location.pathname === child.to;
                          return (
                            <Link
                              key={child.to}
                              to={child.to}
                              className={`block rounded-lg px-3 py-1.5 text-xs font-medium transition-colors ${
                                childActive
                                  ? 'bg-[var(--accent)] text-white'
                                  : 'text-[var(--text-muted)] hover:text-[var(--text)]'
                              }`}
                            >
                              {child.label}
                            </Link>
                          );
                        })}
                      </div>
                    )}
                  </div>
                );
              }
              return (
                <Link
                  key={item.to}
                  to={item.to}
                  className={`block rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                    active
                      ? 'bg-[var(--accent)] text-white'
                      : 'text-[var(--text-muted)] hover:bg-[var(--bg)] hover:text-[var(--text)]'
                  }`}
                >
                  {item.label}
                </Link>
              );
            })}
          </nav>

          <div className="border-t border-[var(--border)] p-3">
            <ThemeToggle theme={theme} onToggle={toggleTheme} />
          </div>
        </aside>

        <PanelEdgeToggle
          open={railOpen}
          onToggle={toggleRail}
          panelWidth={240}
          top="42%"
          labelOpen="Close menu"
          labelClosed="Open menu"
        />
      </div>

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center gap-3 border-b border-[var(--border)] bg-[var(--header-blur)] px-3 py-2.5 backdrop-blur-md lg:px-4">
          <button
            type="button"
            className="flex h-9 w-9 items-center justify-center rounded-xl border border-[var(--border)] text-[var(--text-muted)] lg:hidden"
            onClick={toggleRail}
            aria-label={railOpen ? 'Close navigation' : 'Open navigation'}
          >
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor" className="h-5 w-5">
              <path fillRule="evenodd" d="M2 4.75A.75.75 0 012.75 4h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 4.75zm0 5A.75.75 0 012.75 9h14.5a.75.75 0 010 1.5H2.75A.75.75 0 012 9.75zm0 5a.75.75 0 01.75-.75h14.5a.75.75 0 010 1.5H2.75a.75.75 0 01-.75-.75z" clipRule="evenodd" />
            </svg>
          </button>
          <div className="min-w-0">
            <h1 className="truncate text-sm font-semibold tracking-tight">{page.title}</h1>
            <p className="truncate text-[11px] text-[var(--text-muted)]">{page.subtitle}</p>
          </div>
        </header>

        <div className="relative min-h-0 flex-1">
          {PANELS.map((panel) => {
            const active = panel.match(location.pathname);
            const Page = panel.Page;
            return (
              <div
                key={panel.id}
                className="absolute inset-0 overflow-auto"
                aria-hidden={!active}
                style={{ display: active ? 'block' : 'none' }}
              >
                <Page />
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
