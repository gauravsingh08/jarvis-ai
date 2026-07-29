import axios from 'axios';
import { BASE_URL } from './chatApi';

const api = axios.create({ baseURL: BASE_URL });

export async function fetchKnowledgeStats() {
  const { data } = await api.get('/api/knowledge/stats');
  return data;
}

export async function fetchKnowledgeDocuments(q) {
  const { data } = await api.get('/api/knowledge/documents', {
    params: q ? { q } : undefined,
  });
  return data;
}

export async function fetchKnowledgeDocument(id) {
  const { data } = await api.get(`/api/knowledge/documents/${id}`);
  return data;
}

export async function uploadKnowledgeDocument(file, onUploadProgress) {
  const form = new FormData();
  form.append('file', file);
  const { data } = await api.post('/api/knowledge/documents', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress,
  });
  return data;
}

export async function deleteKnowledgeDocument(id) {
  await api.delete(`/api/knowledge/documents/${id}`);
}

export async function reindexKnowledgeDocument(id) {
  const { data } = await api.post(`/api/knowledge/documents/${id}/reindex`);
  return data;
}

export function knowledgeDownloadUrl(id) {
  return `${BASE_URL}/api/knowledge/documents/${id}/download`;
}
