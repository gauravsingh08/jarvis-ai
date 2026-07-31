package com.gaurav.jarvis.advancededitor.domain;

/**
 * High-level edit intent inferred from the user prompt.
 */
public enum EditIntent {
    REMOVE_OBJECT,
    REMOVE_SUNGLASSES,
    REMOVE_HAT,
    REMOVE_PEOPLE,
    REPLACE_BACKGROUND,
    CHANGE_SKY,
    CHANGE_CLOTHES,
    HAIR_EDIT,
    FACE_ENHANCE,
    UPSCALE,
    RESTORE,
    GENERIC_EDIT
}
