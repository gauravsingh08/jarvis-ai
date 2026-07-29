import axios from 'axios';

export const BASE_URL = 'http://localhost:8080';

const api = axios.create({ baseURL: BASE_URL });

/**
 * Non-streaming call — sends a message and waits for the full answer.
 * Kept for compatibility; the chat UI now uses streamMessage() below.
 */
export async function sendMessage(message, { model, temperature } = {}) {
  const { data } = await api.post('/api/chat', { message, model, temperature });
  return data.answer;
}

/**
 * Streams the AI response as it is generated, instead of waiting for the
 * full answer. Axios buffers the whole response body in the browser, so it
 * can't expose partial chunks — we use the Fetch API's ReadableStream
 * directly to read bytes as they arrive over the wire.
 *
 * @param {string} message - the user's message
 * @param {{model?: string, temperature?: number}} options - per-request overrides sent to Ollama
 * @param {{onChunk?: (text: string) => void, onDone?: () => void, onError?: (err: Error) => void, signal?: AbortSignal}} handlers
 */
export async function streamMessage(message, { model, temperature } = {}, { onChunk, onDone, onError, signal } = {}) {
  try {
    const response = await fetch(`${BASE_URL}/api/chat/stream`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ message, model, temperature }),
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
    // User clicked "Stop" — treat like a normal finish, not a failure.
    if (error.name === 'AbortError') {
      onDone?.();
      return;
    }
    onError?.(error);
  }
}
