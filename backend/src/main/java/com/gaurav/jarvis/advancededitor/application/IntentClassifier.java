package com.gaurav.jarvis.advancededitor.application;

import com.gaurav.jarvis.advancededitor.domain.EditIntent;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule/keyword intent classifier (v1). Can be replaced with an LLM classifier later.
 */
@Component
public class IntentClassifier {

    private static final Pattern REMOVE_THE = Pattern.compile("remove\\s+(?:the\\s+)?([a-z0-9 \\-]{2,40})", Pattern.CASE_INSENSITIVE);

    public record Classification(EditIntent intent, String targetSlot) {
    }

    public Classification classify(String prompt) {
        String text = prompt == null ? "" : prompt.trim().toLowerCase(Locale.ROOT);
        if (text.isBlank()) {
            return new Classification(EditIntent.GENERIC_EDIT, null);
        }

        if (containsAny(text, "upscale", "super resolution", "make larger", "increase resolution", "4k", "higher resolution")) {
            return new Classification(EditIntent.UPSCALE, null);
        }
        if (containsAny(text, "face enhance", "enhance face", "enhance the face", "restore face", "fix face",
                "beautify face", "skin restore", "face enhancement", "improve face")) {
            return new Classification(EditIntent.FACE_ENHANCE, null);
        }
        // Sunglasses / eyes BEFORE generic "restore" so "restore the eyes" is not RESTORE
        if (containsAny(text, "sunglasses", "sunglass", "sun glass", "glasses", "spectacles",
                "shades", "goggles", "add eyes", "generate eyes", "restore eyes", "show eyes")) {
            return new Classification(EditIntent.REMOVE_SUNGLASSES, "sunglasses");
        }
        if (containsAny(text, "restore", "repair photo", "fix scratch", "denoise", "old photo")) {
            return new Classification(EditIntent.RESTORE, null);
        }
        if (containsAny(text, "hat", "cap", "beanie", "helmet")) {
            return new Classification(EditIntent.REMOVE_HAT, firstMatchTarget(text, "hat", "cap", "beanie", "helmet"));
        }
        if (containsAny(text, "watch", "wristwatch", "bracelet")) {
            return new Classification(EditIntent.REMOVE_OBJECT, firstMatchTarget(text, "watch", "wristwatch", "bracelet"));
        }
        if (containsAny(text, "remove people", "remove person", "remove the person", "remove man", "remove woman", "remove crowd")) {
            return new Classification(EditIntent.REMOVE_PEOPLE, "person");
        }
        if (containsAny(text, "background", "backdrop") && containsAny(text, "replace", "change", "beach", "studio", "forest", "city")) {
            return new Classification(EditIntent.REPLACE_BACKGROUND, extractBackgroundHint(text));
        }
        if (containsAny(text, "sky", "sunset", "sunrise", "clouds", "blue sky")) {
            return new Classification(EditIntent.CHANGE_SKY, extractSkyHint(text));
        }
        // Rewrite garment (SDXL). Prefer this when user wants a replacement / new clothing.
        if (containsAny(text, "clothes", "clothing", "shirt", "dress", "outfit", "jacket", "coat",
                "hoodie", "sweater", "blazer", "t-shirt", "tshirt")
                && containsAny(text, "change", "replace", "swap", "wear", "to a", "into", "add a", "add an",
                "put on", "with a", "with an")) {
            return new Classification(EditIntent.CHANGE_CLOTHES, "clothes");
        }
        // Plain "remove the jacket" with no replacement → LaMa object remove
        if (text.contains("remove") && containsAny(text, "jacket", "coat", "hoodie", "sweater", "blazer")
                && !containsAny(text, "add", "change", "replace", "swap", "wear", "into", "with")) {
            return new Classification(EditIntent.REMOVE_OBJECT,
                    firstMatchTarget(text, "jacket", "coat", "hoodie", "sweater", "blazer"));
        }
        if (containsAny(text, "hair", "hairstyle", "haircut", "bald")) {
            return new Classification(EditIntent.HAIR_EDIT, "hair");
        }
        if (text.contains("remove")) {
            Matcher m = REMOVE_THE.matcher(prompt);
            if (m.find()) {
                String target = m.group(1).trim().toLowerCase(Locale.ROOT);
                return new Classification(EditIntent.REMOVE_OBJECT, target);
            }
            return new Classification(EditIntent.REMOVE_OBJECT, "object");
        }
        return new Classification(EditIntent.GENERIC_EDIT, null);
    }

    private static String extractBackgroundHint(String text) {
        if (text.contains("beach")) return "beach";
        if (text.contains("studio")) return "studio";
        if (text.contains("forest")) return "forest";
        if (text.contains("city")) return "city";
        return "new-background";
    }

    private static String extractSkyHint(String text) {
        if (text.contains("sunset")) return "sunset";
        if (text.contains("sunrise")) return "sunrise";
        if (text.contains("storm")) return "storm";
        return "sky";
    }

    private static String firstMatchTarget(String text, String... words) {
        for (String w : words) {
            if (text.contains(w)) return w;
        }
        return words[0];
    }

    private static boolean containsAny(String text, String... needles) {
        for (String n : needles) {
            if (text.contains(n)) return true;
        }
        return false;
    }
}
