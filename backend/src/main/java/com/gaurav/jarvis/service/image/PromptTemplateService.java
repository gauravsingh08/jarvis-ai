package com.gaurav.jarvis.service.image;

import com.gaurav.jarvis.dto.image.PromptTemplateDto;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PromptTemplateService {

    // CPU-friendly sizes/steps for SD 1.5 (raise on GPU / FLUX later)
    private final List<PromptTemplateDto> templates = List.of(
            template("portrait", "Portrait", "Natural portrait photo",
                    "professional portrait photo of a person, soft natural light, shallow depth of field, 85mm lens, detailed skin texture",
                    "cartoon, anime, blurry, deformed, extra limbs", 512, 640, 20, 7.0),
            template("logo", "Logo", "Clean brand mark",
                    "minimal vector logo design, flat shapes, high contrast, centered, white background, professional brand identity",
                    "photo, noise, clutter, 3d render, watermark", 512, 512, 20, 7.0),
            template("wallpaper", "Wallpaper", "Desktop wallpaper",
                    "cinematic wallpaper, atmospheric landscape, volumetric light, highly detailed",
                    "text, watermark, low resolution, blurry", 640, 384, 20, 7.0),
            template("product", "Product Photo", "E-commerce product shot",
                    "studio product photography on seamless backdrop, softbox lighting, crisp reflections, commercial catalog style",
                    "hands, people, clutter, watermark, cartoon", 512, 512, 20, 7.0),
            template("anime", "Anime", "Anime illustration",
                    "anime style illustration, vibrant colors, clean line art, expressive eyes, detailed background",
                    "photorealistic, blurry, low quality, deformed hands", 512, 640, 20, 7.0),
            template("photorealistic", "Photorealistic", "Camera-real scene",
                    "photorealistic photograph, natural lighting, ultra detailed, shot on full-frame camera, true-to-life textures",
                    "illustration, cartoon, anime, painting, CGI artifacts", 512, 512, 20, 7.0),
            template("sketch", "Sketch", "Pencil sketch",
                    "hand-drawn pencil sketch, graphite shading, paper texture, artistic linework, monochrome",
                    "photo, color splash, 3d, blurry", 512, 512, 20, 7.0)
    );

    public List<PromptTemplateDto> list() {
        return templates;
    }

    public PromptTemplateDto find(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return templates.stream().filter(t -> t.getId().equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    private static PromptTemplateDto template(
            String id, String name, String description, String prompt, String negative,
            int w, int h, int steps, double cfg
    ) {
        return new PromptTemplateDto(id, name, description, prompt, negative, w, h, steps, cfg);
    }
}
