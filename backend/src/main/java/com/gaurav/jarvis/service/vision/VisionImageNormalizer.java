package com.gaurav.jarvis.service.vision;

import com.gaurav.jarvis.exception.VisionException;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Base64;

/**
 * Ollama vision backends (llama.cpp / stb_image) often reject WebP/AVIF.
 * Re-encode to PNG so /api/chat always receives a supported payload.
 */
@Component
public class VisionImageNormalizer {

    private static final int MAX_EDGE = 2048;

    public String toBase64Png(Path path) {
        return Base64.getEncoder().encodeToString(toPngBytes(path));
    }

    public byte[] toPngBytes(Path path) {
        try {
            BufferedImage image = ImageIO.read(path.toFile());
            if (image == null) {
                throw new VisionException(
                        "Cannot decode image '" + path.getFileName()
                                + "'. Use PNG/JPEG, or convert WebP before upload.");
            }
            BufferedImage rgb = ensureRgb(image);
            BufferedImage scaled = maybeScale(rgb);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (!ImageIO.write(scaled, "png", out)) {
                throw new VisionException("Failed to encode image as PNG for the vision model");
            }
            return out.toByteArray();
        } catch (VisionException e) {
            throw e;
        } catch (IOException e) {
            throw new VisionException("Failed to normalize image for vision model", e);
        }
    }

    private static BufferedImage ensureRgb(BufferedImage source) {
        if (source.getType() == BufferedImage.TYPE_INT_RGB
                || source.getType() == BufferedImage.TYPE_3BYTE_BGR) {
            return source;
        }
        BufferedImage rgb = new BufferedImage(
                source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        try {
            g.drawImage(source, 0, 0, null);
        } finally {
            g.dispose();
        }
        return rgb;
    }

    private static BufferedImage maybeScale(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        int max = Math.max(w, h);
        if (max <= MAX_EDGE) {
            return source;
        }
        double scale = (double) MAX_EDGE / max;
        int nw = Math.max(1, (int) Math.round(w * scale));
        int nh = Math.max(1, (int) Math.round(h * scale));
        BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, nw, nh, null);
        } finally {
            g.dispose();
        }
        return out;
    }
}
