package com.gaurav.jarvis.service.voice;

import com.gaurav.jarvis.config.VoiceProperties;
import com.gaurav.jarvis.service.ChatService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class VoiceService {

    private final VoiceWorkerClient workerClient;
    private final VoiceProperties properties;
    private final ChatService chatService;

    public VoiceService(VoiceWorkerClient workerClient, VoiceProperties properties, ChatService chatService) {
        this.workerClient = workerClient;
        this.properties = properties;
        this.chatService = chatService;
    }

    public Map<String, Object> status() {
        Map<String, Object> health = workerClient.health();
        Map<String, Object> out = new LinkedHashMap<>(health);
        out.put("storagePath", properties.getStoragePath());
        out.put("ready", Boolean.TRUE.equals(health.get("available")));
        out.put("setupHint", Boolean.TRUE.equals(health.get("available"))
                ? null
                : "Start the voice worker: start-voice-worker.cmd (Whisper tiny + Windows TTS on D:)");
        return out;
    }

    public Map<String, Object> speechToText(MultipartFile audio, String language) throws IOException {
        if (audio == null || audio.isEmpty()) {
            throw new IllegalArgumentException("Audio file is required");
        }
        Path dir = Path.of(properties.getStoragePath(), "stt");
        Files.createDirectories(dir);
        String name = audio.getOriginalFilename() == null ? "audio.webm" : audio.getOriginalFilename();
        Path saved = dir.resolve(UUID.randomUUID() + "-" + sanitize(name));
        audio.transferTo(saved);

        Map<String, Object> result = workerClient.transcribe(
                Files.readAllBytes(saved),
                name,
                language
        );
        result.put("savedPath", saved.toAbsolutePath().toString());
        return result;
    }

    public byte[] textToSpeech(String text, Integer rate, String voice) throws IOException {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Text is required");
        }
        byte[] wav = workerClient.synthesize(text.trim(), rate, voice);
        Path dir = Path.of(properties.getStoragePath(), "tts");
        Files.createDirectories(dir);
        Path saved = dir.resolve(UUID.randomUUID() + ".wav");
        Files.write(saved, wav);
        return wav;
    }

    public Map<String, Object> voiceToVoice(
            MultipartFile audio,
            String language,
            String conversationId,
            String model,
            Double temperature,
            Integer rate,
            String voice
    ) throws IOException {
        Map<String, Object> stt = speechToText(audio, language);
        String transcript = String.valueOf(stt.getOrDefault("text", "")).trim();
        if (transcript.isBlank()) {
            throw new IllegalArgumentException("Could not transcribe speech (empty transcript)");
        }
        // Chat history requires a non-null conversation id (JPA). Voice UI may omit it.
        String chatConversationId = (conversationId == null || conversationId.isBlank())
                ? UUID.randomUUID().toString()
                : conversationId.trim();
        String answer = chatService.chat(chatConversationId, transcript, model, temperature, false);
        byte[] wav = textToSpeech(answer, rate, voice);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("conversationId", chatConversationId);
        out.put("transcript", transcript);
        out.put("answer", answer);
        out.put("stt", stt);
        out.put("audioBase64", java.util.Base64.getEncoder().encodeToString(wav));
        out.put("audioContentType", "audio/wav");
        return out;
    }

    public List<Map<String, Object>> listVoices() {
        return workerClient.listVoices();
    }

    private static String sanitize(String name) {
        String n = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        return n.length() > 80 ? n.substring(n.length() - 80) : n;
    }
}
