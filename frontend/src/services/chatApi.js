import axios from 'axios';

/**
 * API base URL:
 * - VITE_API_BASE_URL if set
 * - otherwise same hostname as the page (localhost on PC, LAN IP on phone) + :8080
 */
function resolveApiBaseUrl() {
  const fromEnv = import.meta.env.VITE_API_BASE_URL;
  if (typeof fromEnv === 'string' && fromEnv.trim()) {
    return fromEnv.trim().replace(/\/$/, '');
  }
  if (typeof window !== 'undefined' && window.location?.hostname) {
    return `http://${window.location.hostname}:8080`;
  }
  return 'http://localhost:8080';
}

export const BASE_URL = resolveApiBaseUrl();

const api = axios.create({ baseURL: BASE_URL });

/**
 * Non-streaming call — sends a message and waits for the full answer.
 * Kept for compatibility; the chat UI now uses streamMessage() below.
 */
export async function sendMessage(message, { conversationId, model, temperature, regenerate } = {}) {
  const { data } = await api.post('/api/chat', {
    message,
    conversationId,
    model,
    temperature,
    regenerate: Boolean(regenerate),
  });
  return data.answer;
}

/**
 * Streams the AI response as it is generated.
 * conversationId lets the backend attach prior turns from MySQL-backed history.
 */
export async function streamMessage(
  message,
  { conversationId, model, temperature, regenerate } = {},
  { onChunk, onDone, onError, signal } = {},
) {
  try {
    const response = await fetch(`${BASE_URL}/api/chat/stream`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        message,
        conversationId,
        model,
        temperature,
        regenerate: Boolean(regenerate),
      }),
      signal,
    });

    if (!response.ok || !response.body) {
      throw new Error(`Stream request failed with status ${response.status}`);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder('utf-8');

    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;

      const chunkText = decoder.decode(value, { stream: true });
      if (chunkText) onChunk?.(chunkText);
    }

    onDone?.();
  } catch (error) {
    if (error.name === 'AbortError') {
      onDone?.();
      return;
    }
    onError?.(error);
  }
}
