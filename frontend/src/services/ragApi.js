import { BASE_URL } from './chatApi';

/**
 * Streams a RAG answer as SSE.
 * Events: token (text chunk), meta (sources + developer debug JSON).
 */
export async function streamRagMessage(
  message,
  { conversationId, model, temperature, regenerate } = {},
  { onToken, onMeta, onDone, onError, signal } = {},
) {
  try {
    const response = await fetch(`${BASE_URL}/api/rag/chat/stream`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        Accept: 'text/event-stream',
      },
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
      let detail = `RAG stream failed (${response.status})`;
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
    let eventName = 'message';

    const dispatchBlock = (block) => {
      const lines = block.split('\n');
      let dataLines = [];
      let localEvent = eventName;
      for (const line of lines) {
        if (line.startsWith('event:')) {
          localEvent = line.slice(6).trim();
        } else if (line.startsWith('data:')) {
          dataLines.push(line.slice(5).trimStart());
        }
      }
      const data = dataLines.join('\n');
      if (!data && localEvent === 'message') return;
      if (localEvent === 'token') {
        onToken?.(data);
      } else if (localEvent === 'meta') {
        try {
          onMeta?.(JSON.parse(data));
        } catch {
          onMeta?.({ raw: data });
        }
      }
      eventName = 'message';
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
