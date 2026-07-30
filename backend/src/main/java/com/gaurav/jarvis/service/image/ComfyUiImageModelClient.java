package com.gaurav.jarvis.service.image;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.gaurav.jarvis.config.ImageGenerationProperties;
import com.gaurav.jarvis.exception.ImageGenerationException;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * ComfyUI HTTP adapter (/prompt + /history + /view).
 * Uses a configurable checkpoint workflow suitable for FLUX Schnell fp8 checkpoints
 * loaded via CheckpointLoaderSimple, or a DualCLIP flux-schnell graph.
 */
@Component
public class ComfyUiImageModelClient implements ImageModelClient {

    private final ImageGenerationProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public ComfyUiImageModelClient(ImageGenerationProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public String providerId() {
        return "comfyui";
    }

    @Override
    public boolean isAvailable() {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(base() + "/system_stats"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            return res.statusCode() >= 200 && res.statusCode() < 500;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public ImageModelResult generate(ImageModelRequest request) {
        ensureReachable();
        ObjectNode workflow = buildTxt2ImgWorkflow(request);
        return execute(workflow, request, "generate");
    }

    @Override
    public ImageModelResult edit(ImageModelRequest request, byte[] sourceImageBytes, String sourceContentType) {
        ensureReachable();
        String uploadedName = uploadImage(sourceImageBytes, sourceContentType);
        ObjectNode workflow = buildImg2ImgWorkflow(request, uploadedName);
        return execute(workflow, request, "edit");
    }

    private void ensureReachable() {
        if (!isAvailable()) {
            throw new ImageGenerationException(
                    "ComfyUI is not reachable at " + base()
                            + ". Start ComfyUI (python main.py) and ensure port 8188 is listening.");
        }
    }

    private ImageModelResult execute(ObjectNode workflow, ImageModelRequest request, String mode) {
        try {
            String clientId = UUID.randomUUID().toString();
            ObjectNode payload = objectMapper.createObjectNode();
            payload.set("prompt", workflow);
            payload.put("client_id", clientId);

            HttpRequest promptReq = HttpRequest.newBuilder()
                    .uri(URI.create(base() + "/prompt"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                    .build();
            HttpResponse<String> promptRes = httpClient.send(promptReq, HttpResponse.BodyHandlers.ofString());
            if (promptRes.statusCode() >= 400) {
                String body = promptRes.body() == null ? "" : promptRes.body();
                String hint = body.toLowerCase().contains("checkpoint") || body.toLowerCase().contains("ckpt")
                        ? " Check that '" + properties.getComfyui().getCheckpoint()
                        + "' exists under ComfyUI/models/checkpoints/."
                        : "";
                throw new ImageGenerationException("ComfyUI /prompt failed: " + body + hint);
            }
            JsonNode promptJson = objectMapper.readTree(promptRes.body());
            String promptId = promptJson.path("prompt_id").asText(null);
            if (promptId == null || promptId.isBlank()) {
                throw new ImageGenerationException("ComfyUI did not return prompt_id");
            }

            long deadline = System.currentTimeMillis()
                    + properties.getComfyui().getTimeoutSeconds() * 1000L;
            JsonNode outputs = null;
            JsonNode statusNode = null;
            while (System.currentTimeMillis() < deadline) {
                Thread.sleep(properties.getComfyui().getPollIntervalMs());
                if (!isAvailable()) {
                    throw new ImageGenerationException(
                            "ComfyUI became unreachable during generation (likely OOM/crash). "
                                    + "On CPU, use a smaller checkpoint such as v1-5-pruned-emaonly.safetensors. "
                                    + "FLUX.1 Schnell usually needs a CUDA GPU.");
                }
                HttpRequest histReq = HttpRequest.newBuilder()
                        .uri(URI.create(base() + "/history/" + promptId))
                        .timeout(Duration.ofSeconds(15))
                        .GET()
                        .build();
                HttpResponse<String> histRes = httpClient.send(histReq, HttpResponse.BodyHandlers.ofString());
                if (histRes.statusCode() >= 400 || histRes.body().isBlank() || "{}".equals(histRes.body().trim())) {
                    continue;
                }
                JsonNode hist = objectMapper.readTree(histRes.body());
                JsonNode entry = hist.path(promptId);
                if (entry.isMissingNode()) {
                    continue;
                }
                statusNode = entry.get("status");
                if (statusNode != null && statusNode.path("status_str").asText("").equalsIgnoreCase("error")) {
                    throw new ImageGenerationException(
                            "ComfyUI reported an error for prompt_id=" + promptId + ": " + statusNode);
                }
                // Wait until SaveImage (or equivalent) actually published image metadata.
                // Breaking on an empty "outputs" object causes missed saves while ComfyUI still writes files.
                if (entry.has("outputs")) {
                    JsonNode candidate = entry.get("outputs");
                    if (findFirstImage(candidate) != null) {
                        outputs = candidate;
                        break;
                    }
                }
                boolean completed = statusNode != null && statusNode.path("completed").asBoolean(false);
                if (completed && entry.has("outputs") && findFirstImage(entry.get("outputs")) == null) {
                    // Completed with no image — keep polling briefly; then fail below on timeout
                    continue;
                }
            }
            if (outputs == null) {
                throw new ImageGenerationException(
                        "ComfyUI timed out after " + properties.getComfyui().getTimeoutSeconds()
                                + "s waiting for image (prompt_id=" + promptId
                                + "). status=" + (statusNode != null ? statusNode.toString() : "null"));
            }

            JsonNode imageMeta = findFirstImage(outputs);
            if (imageMeta == null) {
                throw new ImageGenerationException("ComfyUI finished without image outputs");
            }
            String filename = imageMeta.path("filename").asText();
            String subfolder = imageMeta.path("subfolder").asText("");
            String type = imageMeta.path("type").asText("output");
            String viewUrl = base() + "/view?filename=" + encode(filename)
                    + "&subfolder=" + encode(subfolder)
                    + "&type=" + encode(type);

            HttpRequest viewReq = HttpRequest.newBuilder()
                    .uri(URI.create(viewUrl))
                    .timeout(Duration.ofSeconds(60))
                    .GET()
                    .build();
            HttpResponse<byte[]> viewRes = httpClient.send(viewReq, HttpResponse.BodyHandlers.ofByteArray());
            if (viewRes.statusCode() >= 400) {
                throw new ImageGenerationException("ComfyUI /view failed HTTP " + viewRes.statusCode());
            }

            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("mode", mode);
            meta.put("promptId", promptId);
            meta.put("filename", filename);
            meta.put("workflow", properties.getComfyui().getWorkflow());
            meta.put("checkpoint", properties.getComfyui().getCheckpoint());
            meta.put("width", request.width());
            meta.put("height", request.height());
            meta.put("steps", request.steps());
            meta.put("cfgScale", request.cfgScale());
            meta.put("denoise", request.denoise());
            meta.put("seed", request.seed());
            if (request.loras() != null && !request.loras().isEmpty()) {
                List<Map<String, Object>> loraMeta = new ArrayList<>();
                for (ImageModelRequest.LoraRef ref : request.loras()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", ref.name());
                    row.put("strength", ref.strength());
                    loraMeta.add(row);
                }
                meta.put("loras", loraMeta);
                meta.put("loraName", request.loras().get(0).name());
                meta.put("loraStrength", request.loras().get(0).strength());
            }
            return new ImageModelResult(viewRes.body(), "image/png", providerId(), meta);
        } catch (ImageGenerationException e) {
            throw e;
        } catch (Exception e) {
            throw new ImageGenerationException("ComfyUI generation failed: " + e.getMessage(), e);
        }
    }

    private String uploadImage(byte[] bytes, String contentType) {
        try {
            String boundary = "----Jarvis" + UUID.randomUUID().toString().replace("-", "");
            String filename = "edit-source.png";
            String mime = contentType != null ? contentType : "image/png";
            byte[] preamble = ("--" + boundary + "\r\n"
                    + "Content-Disposition: form-data; name=\"image\"; filename=\"" + filename + "\"\r\n"
                    + "Content-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8);
            byte[] epilogue = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);
            byte[] body = new byte[preamble.length + bytes.length + epilogue.length];
            System.arraycopy(preamble, 0, body, 0, preamble.length);
            System.arraycopy(bytes, 0, body, preamble.length, bytes.length);
            System.arraycopy(epilogue, 0, body, preamble.length + bytes.length, epilogue.length);

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(base() + "/upload/image"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();
            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() >= 400) {
                throw new ImageGenerationException("ComfyUI upload failed: " + res.body());
            }
            JsonNode json = objectMapper.readTree(res.body());
            String name = json.path("name").asText(null);
            if (name == null || name.isBlank()) {
                throw new ImageGenerationException("ComfyUI upload missing name");
            }
            return name;
        } catch (ImageGenerationException e) {
            throw e;
        } catch (Exception e) {
            throw new ImageGenerationException("ComfyUI upload failed: " + e.getMessage(), e);
        }
    }

    private ObjectNode buildTxt2ImgWorkflow(ImageModelRequest request) {
        if ("flux-schnell".equalsIgnoreCase(properties.getComfyui().getWorkflow())) {
            return buildFluxSchnellWorkflow(request);
        }
        return buildCheckpointWorkflow(request, null);
    }

    private ObjectNode buildImg2ImgWorkflow(ImageModelRequest request, String uploadedName) {
        // Checkpoint img2img: LoadImage -> VAEEncode -> KSampler densoise 0.55
        ObjectNode root = buildCheckpointWorkflow(request, uploadedName);
        return root;
    }

    private ObjectNode buildCheckpointWorkflow(ImageModelRequest request, String uploadedName) {
        ObjectNode root = objectMapper.createObjectNode();
        String ckpt = properties.getComfyui().getCheckpoint();

        ObjectNode n4 = root.putObject("4");
        n4.put("class_type", "CheckpointLoaderSimple");
        ObjectNode i4 = n4.putObject("inputs");
        i4.put("ckpt_name", ckpt);

        // Model/CLIP source for encode + sampler (optionally through chained LoraLoader nodes)
        String modelNode = "4";
        String clipNode = "4";
        int modelSlot = 0;
        int clipSlot = 1;

        List<ImageModelRequest.LoraRef> loras = request.loras() != null ? request.loras() : List.of();
        int loraNodeId = 10;
        for (ImageModelRequest.LoraRef ref : loras) {
            if (ref == null || ref.name() == null || ref.name().isBlank()) {
                continue;
            }
            String id = String.valueOf(loraNodeId);
            ObjectNode nLora = root.putObject(id);
            nLora.put("class_type", "LoraLoader");
            ObjectNode iLora = nLora.putObject("inputs");
            iLora.put("lora_name", ref.name());
            iLora.put("strength_model", ref.strength());
            iLora.put("strength_clip", ref.strength());
            iLora.putArray("model").add(modelNode).add(modelSlot);
            iLora.putArray("clip").add(clipNode).add(clipSlot);
            modelNode = id;
            clipNode = id;
            modelSlot = 0;
            clipSlot = 1;
            loraNodeId++;
        }

        ObjectNode n6 = root.putObject("6");
        n6.put("class_type", "CLIPTextEncode");
        ObjectNode i6 = n6.putObject("inputs");
        i6.put("text", request.prompt());
        i6.putArray("clip").add(clipNode).add(clipSlot);

        ObjectNode n7 = root.putObject("7");
        n7.put("class_type", "CLIPTextEncode");
        ObjectNode i7 = n7.putObject("inputs");
        i7.put("text", request.negativePrompt() != null ? request.negativePrompt() : "");
        i7.putArray("clip").add(clipNode).add(clipSlot);

        if (uploadedName != null) {
            ObjectNode n20 = root.putObject("20");
            n20.put("class_type", "LoadImage");
            n20.putObject("inputs").put("image", uploadedName);

            ObjectNode n21 = root.putObject("21");
            n21.put("class_type", "VAEEncode");
            ObjectNode i21 = n21.putObject("inputs");
            i21.putArray("pixels").add("20").add(0);
            i21.putArray("vae").add("4").add(2);

            ObjectNode n3 = root.putObject("3");
            n3.put("class_type", "KSampler");
            ObjectNode i3 = n3.putObject("inputs");
            i3.put("seed", request.seed());
            i3.put("steps", request.steps());
            i3.put("cfg", request.cfgScale());
            i3.put("sampler_name", "euler");
            i3.put("scheduler", "normal");
            i3.put("denoise", request.denoise() > 0 ? request.denoise() : 0.55);
            i3.putArray("model").add(modelNode).add(modelSlot);
            i3.putArray("positive").add("6").add(0);
            i3.putArray("negative").add("7").add(0);
            i3.putArray("latent_image").add("21").add(0);
        } else {
            ObjectNode n5 = root.putObject("5");
            n5.put("class_type", "EmptyLatentImage");
            ObjectNode i5 = n5.putObject("inputs");
            i5.put("width", request.width());
            i5.put("height", request.height());
            i5.put("batch_size", 1);

            ObjectNode n3 = root.putObject("3");
            n3.put("class_type", "KSampler");
            ObjectNode i3 = n3.putObject("inputs");
            i3.put("seed", request.seed());
            i3.put("steps", request.steps());
            i3.put("cfg", request.cfgScale());
            i3.put("sampler_name", "euler");
            i3.put("scheduler", "normal");
            i3.put("denoise", 1.0);
            i3.putArray("model").add(modelNode).add(modelSlot);
            i3.putArray("positive").add("6").add(0);
            i3.putArray("negative").add("7").add(0);
            i3.putArray("latent_image").add("5").add(0);
        }

        ObjectNode n8 = root.putObject("8");
        n8.put("class_type", "VAEDecode");
        ObjectNode i8 = n8.putObject("inputs");
        i8.putArray("samples").add("3").add(0);
        i8.putArray("vae").add("4").add(2);

        ObjectNode n9 = root.putObject("9");
        n9.put("class_type", "SaveImage");
        ObjectNode i9 = n9.putObject("inputs");
        i9.put("filename_prefix", "jarvis");
        i9.putArray("images").add("8").add(0);
        return root;
    }

    private ObjectNode buildFluxSchnellWorkflow(ImageModelRequest request) {
        // API-format DualCLIP + UNETLoader style graph using configured checkpoint name as unet.
        ObjectNode root = objectMapper.createObjectNode();
        String unet = properties.getComfyui().getCheckpoint();

        ObjectNode n1 = root.putObject("1");
        n1.put("class_type", "UNETLoader");
        ObjectNode i1 = n1.putObject("inputs");
        i1.put("unet_name", unet);
        i1.put("weight_dtype", "fp8_e4m3fn");

        ObjectNode n2 = root.putObject("2");
        n2.put("class_type", "DualCLIPLoader");
        ObjectNode i2 = n2.putObject("inputs");
        i2.put("clip_name1", "clip_l.safetensors");
        i2.put("clip_name2", "t5xxl_fp8_e4m3fn.safetensors");
        i2.put("type", "flux");

        ObjectNode n3 = root.putObject("3");
        n3.put("class_type", "VAELoader");
        n3.putObject("inputs").put("vae_name", "ae.safetensors");

        ObjectNode n4 = root.putObject("4");
        n4.put("class_type", "CLIPTextEncode");
        ObjectNode i4 = n4.putObject("inputs");
        i4.put("text", request.prompt());
        i4.putArray("clip").add("2").add(0);

        ObjectNode n5 = root.putObject("5");
        n5.put("class_type", "CLIPTextEncode");
        ObjectNode i5 = n5.putObject("inputs");
        i5.put("text", request.negativePrompt() != null ? request.negativePrompt() : "");
        i5.putArray("clip").add("2").add(0);

        ObjectNode n6 = root.putObject("6");
        n6.put("class_type", "EmptyLatentImage");
        ObjectNode i6 = n6.putObject("inputs");
        i6.put("width", request.width());
        i6.put("height", request.height());
        i6.put("batch_size", 1);

        ObjectNode n7 = root.putObject("7");
        n7.put("class_type", "KSampler");
        ObjectNode i7 = n7.putObject("inputs");
        i7.put("seed", request.seed());
        i7.put("steps", request.steps());
        i7.put("cfg", request.cfgScale());
        i7.put("sampler_name", "euler");
        i7.put("scheduler", "simple");
        i7.put("denoise", 1.0);
        i7.putArray("model").add("1").add(0);
        i7.putArray("positive").add("4").add(0);
        i7.putArray("negative").add("5").add(0);
        i7.putArray("latent_image").add("6").add(0);

        ObjectNode n8 = root.putObject("8");
        n8.put("class_type", "VAEDecode");
        ObjectNode i8 = n8.putObject("inputs");
        i8.putArray("samples").add("7").add(0);
        i8.putArray("vae").add("3").add(0);

        ObjectNode n9 = root.putObject("9");
        n9.put("class_type", "SaveImage");
        ObjectNode i9 = n9.putObject("inputs");
        i9.put("filename_prefix", "jarvis_flux");
        i9.putArray("images").add("8").add(0);
        return root;
    }

    private JsonNode findFirstImage(JsonNode outputs) {
        if (outputs == null || !outputs.isObject()) {
            return null;
        }
        var fields = outputs.fields();
        while (fields.hasNext()) {
            var entry = fields.next();
            JsonNode images = entry.getValue().path("images");
            if (images.isArray() && !images.isEmpty()) {
                return images.get(0);
            }
        }
        return null;
    }

    private String base() {
        String url = properties.getComfyui().getBaseUrl();
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }
}
