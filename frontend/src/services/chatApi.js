import axios from 'axios';

export const BASE_URL = 'http://localhost:8080';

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
