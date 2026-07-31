import { BASE_URL } from './chatApi';
import axios from 'axios';

const api = axios.create({
  baseURL: BASE_URL,
  timeout: 60_000,
});

export async function fetchAdvancedEditorStatus() {
  const { data } = await api.get('/api/advanced-editor/status');
  return data;
}

export async function createAdvancedEditJob(file, prompt, sdxlOptions = {}) {
  const form = new FormData();
  form.append('image', file);
  form.append('prompt', prompt);
  const {
    steps,
    guidance,
    maxEdge,
    width,
    height,
    strength,
  } = sdxlOptions || {};
  if (steps != null && steps !== '') form.append('steps', String(steps));
  if (guidance != null && guidance !== '') form.append('guidance', String(guidance));
  if (maxEdge != null && maxEdge !== '') form.append('maxEdge', String(maxEdge));
  if (width != null && width !== '') form.append('width', String(width));
  if (height != null && height !== '') form.append('height', String(height));
  if (strength != null && strength !== '') form.append('strength', String(strength));
  const { data } = await api.post('/api/advanced-editor/jobs', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data;
}

export async function fetchAdvancedEditJob(id) {
  const { data } = await api.get(`/api/advanced-editor/jobs/${id}`);
  return data;
}

export async function fetchAdvancedEditJobs() {
  const { data } = await api.get('/api/advanced-editor/jobs');
  return Array.isArray(data) ? data : [];
}

export async function cancelAdvancedEditJob(id) {
  const { data } = await api.post(`/api/advanced-editor/jobs/${id}/cancel`);
  return data;
}

export async function retryAdvancedEditJob(id) {
  const { data } = await api.post(`/api/advanced-editor/jobs/${id}/retry`);
  return data;
}

export function advancedEditorArtifactUrl(pathOrUrl) {
  if (!pathOrUrl) return '';
  if (pathOrUrl.startsWith('http://') || pathOrUrl.startsWith('https://')) return pathOrUrl;
  return `${BASE_URL}${pathOrUrl.startsWith('/') ? '' : '/'}${pathOrUrl}`;
}
