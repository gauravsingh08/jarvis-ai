import { BASE_URL } from './chatApi';
import axios from 'axios';

// Image Studio CPU runs can take many hours
const api = axios.create({
  baseURL: BASE_URL,
  timeout: 60 * 60 * 60 * 1000, // 60 hours
});

export async function fetchImageStatus() {
  const { data } = await api.get('/api/images/status');
  return data;
}

export async function fetchPromptTemplates() {
  const { data } = await api.get('/api/images/templates');
  return data;
}

export async function fetchLoras() {
  const { data } = await api.get('/api/images/loras');
  return Array.isArray(data) ? data : [];
}

export async function generateImage(payload) {
  const { data } = await api.post('/api/images/generate', payload);
  return data;
}

export async function editImage(file, fields = {}) {
  const form = new FormData();
  form.append('image', file);
  Object.entries(fields).forEach(([key, value]) => {
    if (value != null && value !== '') form.append(key, String(value));
  });
  const { data } = await api.post('/api/images/edit', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data;
}

export async function fetchImageHistory() {
  const { data } = await api.get('/api/images/history');
  return data;
}

export async function deleteGeneratedImage(id) {
  await api.delete(`/api/images/${id}`);
}

export function generatedImageUrl(pathOrId) {
  if (!pathOrId) return '';
  if (pathOrId.startsWith('http')) return pathOrId;
  if (pathOrId.startsWith('/')) return `${BASE_URL}${pathOrId}`;
  return `${BASE_URL}/api/images/${pathOrId}`;
}

export function formatDuration(ms) {
  if (ms == null || Number.isNaN(ms)) return '—';
  const totalSec = Math.max(0, Math.round(ms / 1000));
  const m = Math.floor(totalSec / 60);
  const s = totalSec % 60;
  if (m <= 0) return `${s}s (${ms} ms)`;
  return `${m}m ${s}s (${ms} ms)`;
}
