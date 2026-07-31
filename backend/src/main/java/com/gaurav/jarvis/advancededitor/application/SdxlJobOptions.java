package com.gaurav.jarvis.advancededitor.application;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Optional SDXL inference knobs from the UI (steps / CFG / working resolution).
 */
public final class SdxlJobOptions {

    private SdxlJobOptions() {
    }

    public static Map<String, Object> normalize(
            Integer steps,
            Double guidance,
            Integer maxEdge,
            Integer width,
            Integer height,
            Double strength
    ) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("steps", clampInt(steps, 40, 10, 80));
        out.put("guidance", clampDouble(guidance, 7.0, 1.0, 20.0));
        out.put("maxEdge", clampInt(maxEdge, 1024, 512, 1536));
        out.put("strength", clampDouble(strength, 0.92, 0.35, 1.0));
        if (width != null && width > 0) {
            out.put("width", align8(clampInt(width, 1024, 512, 1536)));
        }
        if (height != null && height > 0) {
            out.put("height", align8(clampInt(height, 1024, 512, 1536)));
        }
        return out;
    }

    public static void mergeInto(Map<String, Object> stageParams, Map<String, Object> options) {
        if (options == null || options.isEmpty()) {
            return;
        }
        for (Map.Entry<String, Object> e : options.entrySet()) {
            if (e.getValue() != null) {
                stageParams.put(e.getKey(), e.getValue());
            }
        }
    }

    private static int clampInt(Integer value, int fallback, int min, int max) {
        int v = value == null ? fallback : value;
        return Math.max(min, Math.min(max, v));
    }

    private static double clampDouble(Double value, double fallback, double min, double max) {
        double v = value == null ? fallback : value;
        return Math.max(min, Math.min(max, v));
    }

    private static int align8(int v) {
        return Math.max(512, (v / 8) * 8);
    }
}
