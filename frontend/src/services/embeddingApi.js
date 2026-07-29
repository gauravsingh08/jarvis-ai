import axios from 'axios';
import { BASE_URL } from './chatApi';

const api = axios.create({ baseURL: BASE_URL });

export async function fetchEmbeddingModels() {
  const { data } = await api.get('/api/embeddings/models');
  return data;
}

export async function generateEmbedding(text, model) {
  const { data } = await api.post('/api/embeddings', { text, model: model || undefined });
  return data;
}

export async function compareSimilarity(textA, textB, model) {
  const { data } = await api.post('/api/embeddings/similarity', {
    textA,
    textB,
    model: model || undefined,
  });
  return data;
}
