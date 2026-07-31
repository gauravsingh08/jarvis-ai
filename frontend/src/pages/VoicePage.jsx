import { useEffect, useRef, useState } from 'react';
import {
  base64ToAudioUrl,
  fetchVoiceStatus,
  fetchVoiceVoices,
  speechToText,
  textToSpeech,
  voiceTalk,
} from '../services/voiceApi';

const MODES = [
  { id: 'stt', label: 'Speech → Text' },
  { id: 'tts', label: 'Text → Speech' },
  { id: 'talk', label: 'Voice ↔ Voice' },
];

export default function VoicePage() {
  const [mode, setMode] = useState('talk');
  const [status, setStatus] = useState(null);
  const [voices, setVoices] = useState([]);
  const [voiceId, setVoiceId] = useState('');
  const [rate, setRate] = useState(175);
  const [language, setLanguage] = useState('');
  const [ttsText, setTtsText] = useState('Hello, I am JARVIS running locally.');
  const [transcript, setTranscript] = useState('');
  const [answer, setAnswer] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const [recording, setRecording] = useState(false);
  const [audioUrl, setAudioUrl] = useState('');
  const [conversationId, setConversationId] = useState('');
  const mediaRef = useRef(null);
  const chunksRef = useRef([]);
  const audioObjectUrlRef = useRef('');

  const apiError = (err) =>
    err.response?.data?.error || err.response?.data?.message || err.message || 'Request failed';

  const refresh = async () => {
    try {
      const s = await fetchVoiceStatus();
      setStatus(s);
      setError('');
      if (s.ready) {
        try {
          const list = await fetchVoiceVoices();
          setVoices(list);
          if (!voiceId && list[0]?.id) setVoiceId(list[0].id);
        } catch {
          /* voices optional */
        }
      }
    } catch (err) {
      setStatus(null);
      setError(apiError(err) || 'Voice status failed');
    }
  };

  useEffect(() => {
    refresh();
  }, []);

  useEffect(() => () => {
    if (audioObjectUrlRef.current) URL.revokeObjectURL(audioObjectUrlRef.current);
  }, []);

  const setPlayback = (url) => {
    if (audioObjectUrlRef.current) URL.revokeObjectURL(audioObjectUrlRef.current);
    audioObjectUrlRef.current = url;
    setAudioUrl(url);
  };

  const startRecording = async () => {
    setError('');
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const mime = MediaRecorder.isTypeSupported('audio/webm;codecs=opus')
        ? 'audio/webm;codecs=opus'
        : 'audio/webm';
      const recorder = new MediaRecorder(stream, { mimeType: mime });
      chunksRef.current = [];
      recorder.ondataavailable = (e) => {
        if (e.data?.size) chunksRef.current.push(e.data);
      };
      recorder.onstop = () => {
        stream.getTracks().forEach((t) => t.stop());
      };
      mediaRef.current = recorder;
      recorder.start();
      setRecording(true);
    } catch (err) {
      setError(err.message || 'Microphone permission denied');
    }
  };

  const stopRecording = () => new Promise((resolve) => {
    const recorder = mediaRef.current;
    if (!recorder || recorder.state === 'inactive') {
      resolve(null);
      return;
    }
    recorder.onstop = () => {
      recorder.stream?.getTracks?.().forEach((t) => t.stop());
      const blob = new Blob(chunksRef.current, { type: recorder.mimeType || 'audio/webm' });
      setRecording(false);
      resolve(blob);
    };
    recorder.stop();
  });

  const onRecordToggle = async () => {
    if (recording) {
      const blob = await stopRecording();
      if (!blob || blob.size < 100) {
        setError('Recording too short');
        return;
      }
      setBusy(true);
      try {
        if (mode === 'stt') {
          const data = await speechToText(blob, { language: language || undefined });
          setTranscript(data.text || '');
          setAnswer('');
        } else if (mode === 'talk') {
          const data = await voiceTalk(blob, {
            language: language || undefined,
            conversationId: conversationId || undefined,
            rate,
            voice: voiceId || undefined,
          });
          if (data.conversationId) setConversationId(data.conversationId);
          setTranscript(data.transcript || '');
          setAnswer(data.answer || '');
          if (data.audioBase64) {
            setPlayback(base64ToAudioUrl(data.audioBase64, data.audioContentType || 'audio/wav'));
          }
        }
      } catch (err) {
        setError(apiError(err) || 'Voice request failed');
      } finally {
        setBusy(false);
      }
      return;
    }
    await startRecording();
  };

  const onSpeak = async () => {
    setError('');
    if (!ttsText.trim()) {
      setError('Enter text to speak');
      return;
    }
    setBusy(true);
    try {
      const blob = await textToSpeech(ttsText.trim(), { rate, voice: voiceId || undefined });
      setPlayback(URL.createObjectURL(blob));
    } catch (err) {
      setError(apiError(err) || 'TTS failed');
    } finally {
      setBusy(false);
    }
  };

  const ready = Boolean(status?.ready);

  return (
    <div className="mx-auto flex h-full max-w-5xl flex-col gap-4 overflow-auto p-4 md:p-6">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="text-lg font-semibold">Voice</h2>
          <p className="text-sm text-[var(--text-muted)]">
            Local speech models: Whisper tiny (STT) + Windows SAPI / pyttsx3 (TTS). Voice↔Voice also uses Chat.
          </p>
        </div>
        <button
          type="button"
          onClick={refresh}
          className="rounded-lg border border-[var(--border)] px-3 py-1.5 text-sm"
        >
          Refresh status
        </button>
      </div>

      <div className="rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4 text-sm">
        <div className="flex flex-wrap gap-x-4 gap-y-1">
          <span className={ready ? 'text-emerald-600' : 'text-amber-600'}>
            Worker: {ready ? 'online' : 'offline'}
          </span>
          {status?.sttModel && <span>STT: {status.sttModel}</span>}
          {status?.ttsEngine && <span>TTS: {status.ttsEngine}</span>}
          {status?.baseUrl && <span className="text-[var(--text-muted)]">{status.baseUrl}</span>}
        </div>
        {!ready && (
          <p className="mt-2 text-[var(--text-muted)]">
            {status?.setupHint || 'Start with start-voice-worker.cmd (first run installs Whisper tiny on D:).'}
          </p>
        )}
      </div>

      <div className="flex flex-wrap gap-2">
        {MODES.map((m) => (
          <button
            key={m.id}
            type="button"
            onClick={() => setMode(m.id)}
            className={`rounded-full border px-3 py-1.5 text-sm ${
              mode === m.id
                ? 'border-[var(--accent)] bg-[var(--accent)] text-white'
                : 'border-[var(--border)]'
            }`}
          >
            {m.label}
          </button>
        ))}
      </div>

      <div className="grid gap-4 md:grid-cols-2">
        <div className="space-y-3 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4">
          <label className="block text-xs text-[var(--text-muted)]">
            Language (optional, e.g. en / hi)
            <input
              value={language}
              onChange={(e) => setLanguage(e.target.value)}
              className="mt-1 w-full rounded-lg border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm"
              placeholder="auto-detect"
            />
          </label>
          <label className="block text-xs text-[var(--text-muted)]">
            TTS rate
            <input
              type="number"
              min={100}
              max={300}
              value={rate}
              onChange={(e) => setRate(Number(e.target.value))}
              className="mt-1 w-full rounded-lg border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm"
            />
          </label>
          <label className="block text-xs text-[var(--text-muted)]">
            TTS voice
            <select
              value={voiceId}
              onChange={(e) => setVoiceId(e.target.value)}
              className="mt-1 w-full rounded-lg border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm"
            >
              <option value="">Default</option>
              {voices.map((v) => (
                <option key={v.id} value={v.id}>{v.name || v.id}</option>
              ))}
            </select>
          </label>

          {(mode === 'stt' || mode === 'talk') && (
            <button
              type="button"
              disabled={!ready || busy}
              onClick={onRecordToggle}
              className={`w-full rounded-lg px-4 py-3 text-sm font-medium text-white disabled:opacity-50 ${
                recording ? 'bg-red-600' : 'bg-[var(--accent)]'
              }`}
            >
              {busy ? 'Processing…' : recording ? 'Stop & process' : mode === 'talk' ? 'Hold talk — click to record' : 'Record for STT'}
            </button>
          )}

          {mode === 'tts' && (
            <>
              <textarea
                value={ttsText}
                onChange={(e) => setTtsText(e.target.value)}
                rows={5}
                className="w-full rounded-lg border border-[var(--border)] bg-[var(--bg)] px-3 py-2 text-sm"
              />
              <button
                type="button"
                disabled={!ready || busy}
                onClick={onSpeak}
                className="w-full rounded-lg bg-[var(--accent)] px-4 py-3 text-sm font-medium text-white disabled:opacity-50"
              >
                {busy ? 'Synthesizing…' : 'Speak'}
              </button>
            </>
          )}

          {error && <p className="text-sm text-red-600">{error}</p>}
        </div>

        <div className="space-y-3 rounded-xl border border-[var(--border)] bg-[var(--surface)] p-4">
          <h3 className="text-sm font-semibold">Result</h3>
          {(mode === 'stt' || mode === 'talk') && (
            <div>
              <p className="text-xs text-[var(--text-muted)]">Transcript</p>
              <p className="mt-1 whitespace-pre-wrap text-sm">{transcript || '—'}</p>
            </div>
          )}
          {mode === 'talk' && (
            <div>
              <p className="text-xs text-[var(--text-muted)]">JARVIS reply</p>
              <p className="mt-1 whitespace-pre-wrap text-sm">{answer || '—'}</p>
            </div>
          )}
          {audioUrl && (
            <audio controls autoPlay src={audioUrl} className="w-full">
              <track kind="captions" />
            </audio>
          )}
          {!transcript && !answer && !audioUrl && (
            <p className="text-sm text-[var(--text-muted)]">
              Record speech or synthesize text to see results here.
            </p>
          )}
        </div>
      </div>
    </div>
  );
}
