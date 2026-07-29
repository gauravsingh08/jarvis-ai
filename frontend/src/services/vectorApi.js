import axios from 'axios';
import { BASE_URL } from './chatApi';

const api = axios.create({ baseURL: BASE_URL });

export async function searchVectors({ text, topK, minSimilarity, embeddingModel }) {
  const { data } = await api.post('/api/vector/search', {
    text,
    topK: topK || undefined,
    minSimilarity: minSimilarity ?? undefined,
    embeddingModel: embeddingModel || undefined,
  });
  return data;
}

export async function storeVector(payload) {
  const { data } = await api.post('/api/vector', payload);
  return data;
}

export async function getVectorStats() {
  const { data } = await api.get('/api/vector/stats');
  return data;
}
