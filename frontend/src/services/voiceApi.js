import { BASE_URL } from './chatApi';
import axios from 'axios';

const api = axios.create({
  baseURL: BASE_URL,
  timeout: 180_000,
});

export async function fetchVoiceStatus() {
  const { data } = await api.get('/api/voice/status');
  return data;
}

export async function fetchVoiceVoices() {
  const { data } = await api.get('/api/voice/voices');
  return Array.isArray(data?.voices) ? data.voices : [];
}

export async function speechToText(blob, { language, filename = 'recording.webm' } = {}) {
  const form = new FormData();
  form.append('audio', blob, filename);
  if (language) form.append('language', language);
  const { data } = await api.post('/api/voice/stt', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data;
}

export async function textToSpeech(text, { rate, voice } = {}) {
  const response = await api.post(
    '/api/voice/tts',
    { text, rate, voice },
    { responseType: 'blob' },
  );
  return response.data;
}

export async function voiceTalk(blob, {
  language,
  conversationId,
  model,
  temperature,
  rate,
  voice,
  filename = 'recording.webm',
} = {}) {
  const form = new FormData();
  form.append('audio', blob, filename);
  if (language) form.append('language', language);
  if (conversationId) form.append('conversationId', conversationId);
  if (model) form.append('model', model);
  if (temperature != null) form.append('temperature', String(temperature));
  if (rate != null) form.append('rate', String(rate));
  if (voice) form.append('voice', voice);
  const { data } = await api.post('/api/voice/talk', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 300_000,
  });
  return data;
}

export function base64ToAudioUrl(base64, contentType = 'audio/wav') {
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i);
  const blob = new Blob([bytes], { type: contentType });
  return URL.createObjectURL(blob);
}
