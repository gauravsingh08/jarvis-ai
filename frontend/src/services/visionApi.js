import { BASE_URL } from './chatApi';
import axios from 'axios';

const api = axios.create({ baseURL: BASE_URL });

/** Ollama often rejects WebP — convert non-PNG/JPEG to PNG in the browser first. */
async function normalizeImageFile(file) {
  const type = (file.type || '').toLowerCase();
  if (type === 'image/png' || type === 'image/jpeg' || type === 'image/jpg') {
    return file;
  }
  try {
    const bitmap = await createImageBitmap(file);
    const canvas = document.createElement('canvas');
    canvas.width = bitmap.width;
    canvas.height = bitmap.height;
    const ctx = canvas.getContext('2d');
    ctx.drawImage(bitmap, 0, 0);
    bitmap.close?.();
    const blob = await new Promise((resolve, reject) => {
      canvas.toBlob(
        (b) => (b ? resolve(b) : reject(new Error('Failed to convert image to PNG'))),
        'image/png',
      );
    });
    const base = (file.name || 'image').replace(/\.[^.]+$/, '');
    return new File([blob], `${base}.png`, { type: 'image/png' });
  } catch {
    return file;
  }
}

async function normalizeImageFiles(files) {
  return Promise.all((files || []).map(normalizeImageFile));
}

export async function fetchVisionModels() {
  const { data } = await api.get('/api/vision/models');
  return data;
}

export async function fetchVisionStatus() {
  const { data } = await api.get('/api/vision/status');
  return data;
}

export async function runOcr(files, model) {
  const form = new FormData();
  const normalized = await normalizeImageFiles(files);
  for (const file of normalized) {
    form.append('images', file);
  }
  if (model) form.append('model', model);
  const { data } = await api.post('/api/vision/ocr', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data;
}

/**
 * Streams vision chat as SSE (token + meta).
 */
export async function streamVisionChat(
  { message, files, model, temperature, runOcr },
  { onToken, onMeta, onDone, onError, signal } = {},
) {
  try {
    const form = new FormData();
    form.append('message', message);
    if (model) form.append('model', model);
    if (temperature != null) form.append('temperature', String(temperature));
    form.append('runOcr', String(Boolean(runOcr)));
    const normalized = await normalizeImageFiles(files);
    for (const file of normalized) {
      form.append('images', file);
    }

    const response = await fetch(`${BASE_URL}/api/vision/chat/stream`, {
      method: 'POST',
      headers: { Accept: 'text/event-stream' },
      body: form,
      signal,
    });

    if (!response.ok || !response.body) {
      let detail = `Vision stream failed (${response.status})`;
      try {
        const err = await response.json();
        if (err?.error) detail = err.error;
      } catch {
        /* ignore */
      }
      throw new Error(detail);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');
    let buffer = '';

    const dispatchBlock = (block) => {
      const lines = block.split('\n');
      let localEvent = 'message';
      const dataLines = [];
      for (const line of lines) {
        if (line.startsWith('event:')) localEvent = line.slice(6).trim();
        else if (line.startsWith('data:')) dataLines.push(line.slice(5).trimStart());
      }
      const data = dataLines.join('\n');
      if (!data) return;
      if (localEvent === 'token') onToken?.(data);
      else if (localEvent === 'meta') {
        try {
          onMeta?.(JSON.parse(data));
        } catch {
          onMeta?.({ raw: data });
        }
      }
    };

    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;
      buffer += decoder.decode(value, { stream: true });
      const parts = buffer.split('\n\n');
      buffer = parts.pop() || '';
      for (const part of parts) {
        if (part.trim()) dispatchBlock(part);
      }
    }
    if (buffer.trim()) dispatchBlock(buffer);
    onDone?.();
  } catch (error) {
    if (error.name === 'AbortError') {
      onDone?.();
      return;
    }
    onError?.(error);
  }
}

export function visionImageUrl(pathOrId) {
  if (!pathOrId) return '';
  if (pathOrId.startsWith('http')) return pathOrId;
  if (pathOrId.startsWith('/')) return `${BASE_URL}${pathOrId}`;
  return `${BASE_URL}/api/vision/images/${pathOrId}`;
}
