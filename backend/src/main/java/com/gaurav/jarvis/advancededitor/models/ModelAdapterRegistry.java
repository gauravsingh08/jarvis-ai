package com.gaurav.jarvis.advancededitor.models;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Component
public class ModelAdapterRegistry {

    private final Map<ModelCapability, List<ModelAdapter>> byCapability = new EnumMap<>(ModelCapability.class);

    public ModelAdapterRegistry(List<ModelAdapter> adapters) {
        for (ModelAdapter adapter : adapters) {
            byCapability.computeIfAbsent(adapter.capability(), k -> new ArrayList<>()).add(adapter);
        }
    }

    public ModelAdapter resolve(ModelCapability capability, String preferredModelId) {
        List<ModelAdapter> candidates = byCapability.getOrDefault(capability, List.of());
        if (candidates.isEmpty()) {
            throw new IllegalStateException("No model adapters registered for " + capability);
        }
        if (preferredModelId != null && !preferredModelId.isBlank()) {
            String want = preferredModelId.trim().toLowerCase(Locale.ROOT);
            for (ModelAdapter adapter : candidates) {
                if (adapter.modelId().equalsIgnoreCase(want) && adapter.isAvailable()) {
                    return adapter;
                }
            }
        }
        for (ModelAdapter adapter : candidates) {
            if (adapter.isAvailable() && !"stub".equalsIgnoreCase(adapter.modelId())) {
                return adapter;
            }
        }
        for (ModelAdapter adapter : candidates) {
            if (adapter.isAvailable()) {
                return adapter;
            }
        }
        throw new IllegalStateException("No available model adapter for " + capability);
    }

    public List<Map<String, Object>> listAdapters() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (List<ModelAdapter> group : byCapability.values()) {
            for (ModelAdapter adapter : group) {
                out.add(Map.of(
                        "capability", adapter.capability().name(),
                        "modelId", adapter.modelId(),
                        "available", adapter.isAvailable()
                ));
            }
        }
        out.sort((a, b) -> Objects.toString(a.get("capability")).compareTo(Objects.toString(b.get("capability"))));
        return out;
    }
}
