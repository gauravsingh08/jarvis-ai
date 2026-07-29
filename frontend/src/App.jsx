import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import ChatPage from './pages/ChatPage';
import EmbeddingsPage from './pages/EmbeddingsPage';
import KnowledgePage from './pages/KnowledgePage';
import SemanticSearchPage from './pages/SemanticSearchPage';

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<ChatPage />} />
        <Route path="/knowledge" element={<KnowledgePage />} />
        <Route path="/embeddings" element={<EmbeddingsPage />} />
        <Route path="/semantic-search" element={<SemanticSearchPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
