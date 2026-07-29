package com.gaurav.jarvis.domain;

/**
 * Extensible message kinds — Phase 5 uses TEXT only.
 * Future: IMAGE, PDF, VOICE, GENERATED_IMAGE, etc.
 */
public enum MessageType {
    TEXT,
    IMAGE,
    PDF,
    VOICE,
    GENERATED_IMAGE
}
