package com.gaurav.jarvis.service.embedding;

/**
 * Pure math utility — no Spring, no AI dependencies.
 *
 * Cosine similarity measures the angle between two vectors:
 *   cos(θ) = (A · B) / (|A| × |B|)
 *
 * Result range: -1.0 (opposite) … 0.0 (orthogonal) … 1.0 (same direction).
 * For embedding models, semantically similar texts cluster toward 1.0.
 */
public final class CosineSimilarity {

    private CosineSimilarity() {
    }

    /**
     * @throws IllegalArgumentException if vectors are null, empty, or different lengths
     */
    public static double compute(float[] a, float[] b) {
        if (a == null || b == null) {
            throw new IllegalArgumentException("Vectors must not be null");
        }
        if (a.length == 0 || b.length == 0) {
            throw new IllegalArgumentException("Vectors must not be empty");
        }
        if (a.length != b.length) {
            throw new IllegalArgumentException(
                    "Vector dimensions must match: " + a.length + " vs " + b.length);
        }

        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < a.length; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }

        if (normA == 0.0 || normB == 0.0) {
            throw new IllegalArgumentException("Cannot compute cosine similarity for a zero vector");
        }

        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    /**
     * Maps cosine similarity to a 0–100% score for UI display.
     * Embedding cosines are typically in [0, 1] for natural language;
     * negative values (rare) clamp to 0%.
     */
    public static double toPercent(double cosine) {
        return Math.max(0.0, Math.min(1.0, cosine)) * 100.0;
    }
}
