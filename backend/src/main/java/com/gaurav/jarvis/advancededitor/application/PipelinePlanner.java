package com.gaurav.jarvis.advancededitor.application;

import com.gaurav.jarvis.advancededitor.domain.EditIntent;
import com.gaurav.jarvis.advancededitor.domain.PipelinePlan;
import com.gaurav.jarvis.advancededitor.domain.StageDefinition;
import com.gaurav.jarvis.advancededitor.domain.StageKind;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class PipelinePlanner {

    public PipelinePlan plan(EditIntent intent, String targetSlot, String prompt) {
        return plan(intent, targetSlot, prompt, Map.of());
    }

    public PipelinePlan plan(EditIntent intent, String targetSlot, String prompt, Map<String, Object> sdxlOptions) {
        List<StageDefinition> stages = new ArrayList<>();
        int i = 0;
        stages.add(stage(i++, StageKind.ANALYZE, "Analyze request", "stub", Map.of()));
        String target = safe(targetSlot);
        String promptSafe = prompt == null ? "" : prompt;
        Map<String, Object> sdxl = sdxlOptions == null ? Map.of() : sdxlOptions;

        switch (intent) {
            case REMOVE_SUNGLASSES -> {
                stages.add(stage(i++, StageKind.DETECT, "Detect sunglasses", "prompt-detect",
                        Map.of("target", "sunglasses")));
                stages.add(stage(i++, StageKind.MASK_REFINE, "Refine glasses mask", "mask-refine", Map.of()));
                stages.add(sdxlInpaint(i++, "SDXL inpaint eyes",
                        Map.of("target", "sunglasses", "prompt", promptSafe), sdxl));
                stages.add(stage(i++, StageKind.FACE_RESTORE, "CodeFormer face restore", "codeformer", Map.of()));
            }
            case REMOVE_HAT -> {
                stages.add(stage(i++, StageKind.DETECT, "Detect hat", "prompt-detect", Map.of("target", "hat")));
                stages.add(stage(i++, StageKind.MASK_REFINE, "Refine mask", "mask-refine", Map.of()));
                stages.add(stage(i++, StageKind.INPAINT, "LaMa inpaint", "lama-inpaint", Map.of("target", "hat")));
                stages.add(stage(i++, StageKind.FACE_RESTORE, "CodeFormer face restore", "codeformer", Map.of()));
            }
            case REMOVE_OBJECT -> {
                String t = (target + " " + promptSafe).toLowerCase(Locale.ROOT);
                if (containsAny(t, "sunglass", "glasses", "spectacle", "shades", "goggle", "add eyes", "generate eyes")) {
                    stages.add(stage(i++, StageKind.DETECT, "Detect sunglasses", "prompt-detect",
                            Map.of("target", "sunglasses")));
                    stages.add(stage(i++, StageKind.MASK_REFINE, "Refine glasses mask", "mask-refine", Map.of()));
                    stages.add(sdxlInpaint(i++, "SDXL inpaint eyes",
                            Map.of("target", "sunglasses", "prompt", promptSafe), sdxl));
                    stages.add(stage(i++, StageKind.FACE_RESTORE, "CodeFormer face restore", "codeformer", Map.of()));
                    break;
                }
                boolean watch = t.contains("watch") || t.contains("wrist");
                stages.add(stage(i++, StageKind.DETECT, "Detect " + target, "prompt-detect",
                        Map.of("target", watch ? "watch" : target)));
                stages.add(stage(i++, StageKind.MASK_REFINE, "Refine mask", "mask-refine", Map.of()));
                stages.add(stage(i++, StageKind.INPAINT, "LaMa inpaint", "lama-inpaint", Map.of("target", target)));
            }
            case REMOVE_PEOPLE -> {
                stages.add(stage(i++, StageKind.SEGMENT, "Segment people", "birefnet-segment",
                        Map.of("target", "person", "invertMask", "true")));
                stages.add(stage(i++, StageKind.MASK_REFINE, "Refine people mask", "mask-refine", Map.of()));
                stages.add(stage(i++, StageKind.INPAINT, "LaMa inpaint people", "lama-inpaint", Map.of()));
            }
            case REPLACE_BACKGROUND -> {
                stages.add(stage(i++, StageKind.SEGMENT, "BiRefNet subject cutout", "birefnet-segment", Map.of()));
                stages.add(stage(i++, StageKind.COMPOSE_BACKGROUND, "Compose background", "rembg-compose",
                        Map.of("backgroundHint", target)));
                stages.add(stage(i++, StageKind.LIGHTING_MATCH, "Match lighting", "lighting-match", Map.of()));
            }
            case CHANGE_SKY -> {
                stages.add(stage(i++, StageKind.SEGMENT, "Sky region", "birefnet-segment", Map.of("region", "sky")));
                stages.add(stage(i++, StageKind.INPAINT, "Sky replace", "sky-inpaint",
                        Map.of("skyHint", target)));
                stages.add(stage(i++, StageKind.COLOR_MATCH, "Color match", "color-grade", Map.of()));
            }
            case CHANGE_CLOTHES -> {
                stages.add(stage(i++, StageKind.SEGMENT, "Segment clothing", "birefnet-segment",
                        Map.of("target", "clothes")));
                stages.add(stage(i++, StageKind.MASK_REFINE, "Refine clothing mask", "mask-refine", Map.of()));
                stages.add(sdxlInpaint(i++, "SDXL rewrite clothes",
                        Map.of("target", "clothes", "prompt", promptSafe), sdxl));
                stages.add(stage(i++, StageKind.IDENTITY_CHECK, "Identity check", "stub", Map.of()));
            }
            case HAIR_EDIT -> {
                stages.add(stage(i++, StageKind.DETECT, "Detect hair", "prompt-detect", Map.of("target", "hair")));
                stages.add(stage(i++, StageKind.MASK_REFINE, "Refine hair mask", "mask-refine", Map.of()));
                stages.add(sdxlInpaint(i++, "SDXL edit hair",
                        Map.of("target", "hair", "prompt", promptSafe), sdxl));
                stages.add(stage(i++, StageKind.FACE_RESTORE, "CodeFormer face restore", "codeformer", Map.of()));
            }
            case FACE_ENHANCE -> {
                stages.add(stage(i++, StageKind.FACE_RESTORE, "CodeFormer enhancement", "codeformer", Map.of()));
                stages.add(stage(i++, StageKind.IDENTITY_CHECK, "Identity check", "stub", Map.of()));
            }
            case UPSCALE -> {
                stages.add(stage(i++, StageKind.UPSCALE, "Real-ESRGAN upscale", "realesrgan-x2", Map.of("scale", 2)));
            }
            case RESTORE -> {
                stages.add(stage(i++, StageKind.FACE_RESTORE, "CodeFormer restore", "codeformer", Map.of()));
                stages.add(stage(i++, StageKind.COLOR_MATCH, "Tone recovery", "color-grade", Map.of()));
                stages.add(stage(i++, StageKind.UPSCALE, "Real-ESRGAN polish", "realesrgan-x2", Map.of("scale", 2)));
            }
            case GENERIC_EDIT -> {
                stages.add(stage(i++, StageKind.DETECT, "Detect region", "prompt-detect", Map.of("target", target)));
                stages.add(stage(i++, StageKind.MASK_REFINE, "Refine mask", "mask-refine", Map.of()));
                stages.add(sdxlInpaint(i++, "SDXL edit", Map.of("prompt", promptSafe), sdxl));
                stages.add(stage(i++, StageKind.FACE_RESTORE, "CodeFormer", "codeformer", Map.of()));
            }
        }

        String description = intent.name() + (targetSlot != null ? " (" + targetSlot + ")" : "");
        return new PipelinePlan(intent, targetSlot, description, stages);
    }

    private static StageDefinition sdxlInpaint(int index, String label, Map<String, Object> base, Map<String, Object> options) {
        Map<String, Object> params = new LinkedHashMap<>(base);
        if (!params.containsKey("steps")) {
            params.put("steps", 40);
        }
        SdxlJobOptions.mergeInto(params, options);
        return stage(index, StageKind.INPAINT, label, "sdxl-inpaint", params);
    }

    private static StageDefinition stage(int index, StageKind kind, String label, String modelId, Map<String, Object> params) {
        return new StageDefinition(index, kind, label, modelId, params);
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "target" : value;
    }

    private static boolean containsAny(String text, String... needles) {
        for (String n : needles) {
            if (text.contains(n)) {
                return true;
            }
        }
        return false;
    }
}
