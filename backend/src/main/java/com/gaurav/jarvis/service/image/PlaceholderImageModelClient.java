package com.gaurav.jarvis.service.image;

import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Always-available fallback so Image Studio UI/gallery works without ComfyUI.
 * Renders a deterministic abstract panel from seed + prompt (not a diffusion model).
 */
@Component
public class PlaceholderImageModelClient implements ImageModelClient {

    @Override
    public String providerId() {
        return "placeholder";
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public ImageModelResult generate(ImageModelRequest request) {
        return render(request, "GENERATE");
    }

    @Override
    public ImageModelResult edit(ImageModelRequest request, byte[] sourceImageBytes, String sourceContentType) {
        return render(request, "EDIT");
    }

    private ImageModelResult render(ImageModelRequest request, String mode) {
        try {
            int w = Math.max(256, Math.min(request.width(), 2048));
            int h = Math.max(256, Math.min(request.height(), 2048));
            BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Random rnd = new Random(request.seed());
            Color c1 = new Color(30 + rnd.nextInt(80), 40 + rnd.nextInt(90), 70 + rnd.nextInt(120));
            Color c2 = new Color(120 + rnd.nextInt(100), 60 + rnd.nextInt(100), 40 + rnd.nextInt(80));
            g.setColor(c1);
            g.fillRect(0, 0, w, h);
            for (int i = 0; i < 18; i++) {
                g.setColor(new Color(
                        Math.min(255, c2.getRed() + rnd.nextInt(60)),
                        Math.min(255, c2.getGreen() + rnd.nextInt(60)),
                        Math.min(255, c2.getBlue() + rnd.nextInt(60)),
                        90 + rnd.nextInt(120)
                ));
                int rw = 40 + rnd.nextInt(Math.max(40, w / 3));
                int rh = 40 + rnd.nextInt(Math.max(40, h / 3));
                g.fillOval(rnd.nextInt(w), rnd.nextInt(h), rw, rh);
            }

            g.setColor(new Color(255, 255, 255, 220));
            g.setFont(new Font("SansSerif", Font.BOLD, Math.max(16, w / 28)));
            g.drawString("JARVIS · Placeholder · " + mode, 24, 40);
            g.setFont(new Font("SansSerif", Font.PLAIN, Math.max(12, w / 42)));
            String prompt = request.prompt() == null ? "" : request.prompt();
            drawWrapped(g, prompt, 24, 70, w - 48, Math.max(14, w / 40));
            g.setColor(new Color(255, 255, 255, 160));
            g.drawString("seed " + request.seed() + " · " + w + "×" + h + " · steps " + request.steps(),
                    24, h - 28);
            g.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            Map<String, Object> meta = new LinkedHashMap<>();
            meta.put("note", "ComfyUI unavailable — placeholder rendered so the studio stays usable.");
            meta.put("mode", mode);
            return new ImageModelResult(baos.toByteArray(), "image/png", providerId(), meta);
        } catch (Exception e) {
            throw new IllegalStateException("Placeholder render failed: " + e.getMessage(), e);
        }
    }

    private static void drawWrapped(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight) {
        if (text == null || text.isBlank()) {
            return;
        }
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int cy = y;
        int lines = 0;
        for (String word : words) {
            String trial = line.isEmpty() ? word : line + " " + word;
            if (g.getFontMetrics().stringWidth(trial) > maxWidth && !line.isEmpty()) {
                g.drawString(line.toString(), x, cy);
                line = new StringBuilder(word);
                cy += lineHeight;
                lines++;
                if (lines > 8) {
                    g.drawString("…", x, cy);
                    return;
                }
            } else {
                line = new StringBuilder(trial);
            }
        }
        if (!line.isEmpty()) {
            g.drawString(line.toString(), x, cy);
        }
    }
}
