import { Link, useLocation } from 'react-router-dom';

const links = [
  { to: '/', label: 'Chat' },
  { to: '/knowledge', label: 'Knowledge' },
  { to: '/vision', label: 'Vision' },
  { to: '/image-studio', label: 'Image Studio' },
  { to: '/embeddings', label: 'Embeddings' },
  { to: '/semantic-search', label: 'Semantic Search' },
];

export default function AppNav() {
  const location = useLocation();

  return (
    <nav className="flex items-center gap-1 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-1">
      {links.map((link) => {
        const active = location.pathname === link.to;
        return (
          <Link
            key={link.to}
            to={link.to}
            className={`rounded-lg px-3 py-1.5 text-xs font-medium transition-colors ${
              active
                ? 'bg-[var(--accent)] text-white'
                : 'text-[var(--text-muted)] hover:text-[var(--text)]'
            }`}
          >
            {link.label}
          </Link>
        );
      })}
    </nav>
  );
}
