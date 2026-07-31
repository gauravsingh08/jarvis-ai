package com.gaurav.jarvis.advancededitor.application;

import com.gaurav.jarvis.advancededitor.domain.EditIntent;
import com.gaurav.jarvis.advancededitor.domain.PipelinePlan;
import com.gaurav.jarvis.advancededitor.domain.StageKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PipelinePlannerTest {

    private final IntentClassifier classifier = new IntentClassifier();
    private final PipelinePlanner planner = new PipelinePlanner();

    @Test
    void removeSunglassesUsesSdxlAndCodeformer() {
        IntentClassifier.Classification c = classifier.classify("Remove the sunglasses");
        assertEquals(EditIntent.REMOVE_SUNGLASSES, c.intent());
        PipelinePlan plan = planner.plan(c.intent(), c.targetSlot(), "Remove the sunglasses");
        assertTrue(plan.stages().stream().anyMatch(s -> "sdxl-inpaint".equals(s.preferredModelId())));
        assertTrue(plan.stages().stream().anyMatch(s -> "codeformer".equals(s.preferredModelId())));
        assertTrue(plan.stages().stream().noneMatch(s -> "simple-inpaint".equals(s.preferredModelId())));
    }

    @Test
    void sdxlOptionsMergeIntoSunglassesPlan() {
        var opts = SdxlJobOptions.normalize(55, 9.5, 768, null, null, 0.9);
        PipelinePlan plan = planner.plan(EditIntent.REMOVE_SUNGLASSES, "sunglasses", "Remove sunglasses", opts);
        var inpaint = plan.stages().stream()
                .filter(s -> "sdxl-inpaint".equals(s.preferredModelId()))
                .findFirst()
                .orElseThrow();
        assertEquals(55, ((Number) inpaint.params().get("steps")).intValue());
        assertEquals(9.5, ((Number) inpaint.params().get("guidance")).doubleValue(), 0.001);
        assertEquals(768, ((Number) inpaint.params().get("maxEdge")).intValue());
    }

    @Test
    void restoreEyesStillSunglassesNotRestore() {
        assertEquals(EditIntent.REMOVE_SUNGLASSES,
                classifier.classify("Remove the sunglasses and restore the eyes").intent());
    }

    @Test
    void singularSunglassAndAddEyesUseSdxlNotLama() {
        IntentClassifier.Classification c = classifier.classify("Remove the sunglass from face and add eyes.");
        assertEquals(EditIntent.REMOVE_SUNGLASSES, c.intent());
        PipelinePlan plan = planner.plan(c.intent(), c.targetSlot(), "Remove the sunglass from face and add eyes.");
        assertTrue(plan.stages().stream().anyMatch(s -> "sdxl-inpaint".equals(s.preferredModelId())));
        assertTrue(plan.stages().stream().noneMatch(s -> "lama-inpaint".equals(s.preferredModelId())));
    }

    @Test
    void removeWatchUsesLama() {
        IntentClassifier.Classification c = classifier.classify("Remove the watch");
        assertEquals(EditIntent.REMOVE_OBJECT, c.intent());
        assertEquals("watch", c.targetSlot());
        PipelinePlan plan = planner.plan(c.intent(), c.targetSlot(), "Remove the watch");
        assertTrue(plan.stages().stream().anyMatch(s -> "lama-inpaint".equals(s.preferredModelId())));
        assertTrue(plan.stages().stream().anyMatch(s -> s.kind() == StageKind.DETECT));
    }

    @Test
    void removeHatPipeline() {
        IntentClassifier.Classification c = classifier.classify("Remove the hat.");
        assertEquals(EditIntent.REMOVE_HAT, c.intent());
        PipelinePlan plan = planner.plan(c.intent(), c.targetSlot(), "Remove the hat.");
        assertTrue(plan.stages().stream().anyMatch(s -> s.kind() == StageKind.DETECT));
        assertTrue(plan.stages().stream().anyMatch(s -> "lama-inpaint".equals(s.preferredModelId())));
        assertTrue(plan.stages().stream().anyMatch(s -> s.kind() == StageKind.FACE_RESTORE));
    }

    @Test
    void replaceBackgroundUsesBirefnet() {
        IntentClassifier.Classification c = classifier.classify("Replace the background with a beach");
        assertEquals(EditIntent.REPLACE_BACKGROUND, c.intent());
        PipelinePlan plan = planner.plan(c.intent(), c.targetSlot(), "Replace the background with a beach");
        assertTrue(plan.stages().stream().anyMatch(s -> "birefnet-segment".equals(s.preferredModelId())));
        assertTrue(plan.stages().stream().anyMatch(s -> s.kind() == StageKind.COMPOSE_BACKGROUND));
    }

    @Test
    void sunsetSkyPipeline() {
        IntentClassifier.Classification c = classifier.classify("Turn this into sunset");
        assertEquals(EditIntent.CHANGE_SKY, c.intent());
        PipelinePlan plan = planner.plan(c.intent(), c.targetSlot(), "Turn this into sunset");
        assertTrue(plan.stages().stream().anyMatch(s -> "sky-inpaint".equals(s.preferredModelId())));
    }

    @Test
    void upscaleAndFacePipelines() {
        assertEquals(EditIntent.UPSCALE, classifier.classify("Upscale this image").intent());
        PipelinePlan up = planner.plan(EditIntent.UPSCALE, null, "Upscale this image");
        assertTrue(up.stages().stream().anyMatch(s -> "realesrgan-x2".equals(s.preferredModelId())));

        assertEquals(EditIntent.FACE_ENHANCE, classifier.classify("Enhance the face").intent());
        PipelinePlan face = planner.plan(EditIntent.FACE_ENHANCE, null, "Enhance the face");
        assertTrue(face.stages().stream().anyMatch(s -> "codeformer".equals(s.preferredModelId())));

        assertEquals(EditIntent.HAIR_EDIT, classifier.classify("Change the hair style").intent());
        assertEquals(EditIntent.CHANGE_CLOTHES, classifier.classify("Change the clothes to a red shirt").intent());
        assertEquals(EditIntent.CHANGE_CLOTHES, classifier.classify("Remove the jacket and add a sweater").intent());
        PipelinePlan clothes = planner.plan(EditIntent.CHANGE_CLOTHES, "clothes", "Remove the jacket and add a sweater");
        assertTrue(clothes.stages().stream().anyMatch(s -> "sdxl-inpaint".equals(s.preferredModelId())));
    }
}
