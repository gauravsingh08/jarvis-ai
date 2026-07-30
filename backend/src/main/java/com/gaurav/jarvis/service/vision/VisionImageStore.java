package com.gaurav.jarvis.service.vision;

import com.gaurav.jarvis.config.VisionProperties;
import com.gaurav.jarvis.dto.vision.VisionImageDto;
import com.gaurav.jarvis.exception.DocumentTooLargeException;
import com.gaurav.jarvis.exception.UnsupportedDocumentException;
import com.gaurav.jarvis.exception.VisionException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class VisionImageStore {

    private final VisionProperties properties;
    private final VisionImageNormalizer imageNormalizer;

    public VisionImageStore(VisionProperties properties, VisionImageNormalizer imageNormalizer) {
        this.properties = properties;
        this.imageNormalizer = imageNormalizer;
    }

    public List<StoredVisionImage> store(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new VisionException("At least one image is required");
        }
        if (files.size() > properties.getMaxImages()) {
            throw new VisionException("Maximum " + properties.getMaxImages() + " images allowed");
        }

        try {
            Path dir = Path.of(properties.getStoragePath()).toAbsolutePath().normalize();
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new VisionException("Cannot create vision storage directory", e);
        }

        List<StoredVisionImage> stored = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                continue;
            }
            validate(file);
            String id = UUID.randomUUID().toString().replace("-", "");
            String ext = extensionOf(file.getOriginalFilename());
            Path dest = Path.of(properties.getStoragePath()).toAbsolutePath().normalize().resolve(id + "." + ext);
            try {
                file.transferTo(dest);
            } catch (IOException e) {
                throw new VisionException("Failed to store image: " + file.getOriginalFilename(), e);
            }
            stored.add(new StoredVisionImage(
                    id,
                    file.getOriginalFilename(),
                    file.getContentType() != null ? file.getContentType() : "image/" + ext,
                    file.getSize(),
                    dest
            ));
        }
        if (stored.isEmpty()) {
            throw new VisionException("At least one image is required");
        }
        return stored;
    }

    public VisionImageDto toDto(StoredVisionImage image) {
        return new VisionImageDto(
                image.id(),
                image.filename(),
                image.contentType(),
                image.sizeBytes(),
                "/api/vision/images/" + image.id()
        );
    }

    public Path resolvePath(String id) {
        if (id == null || id.isBlank() || id.contains("..") || id.contains("/") || id.contains("\\")) {
            throw new VisionException("Invalid image id");
        }
        Path dir = Path.of(properties.getStoragePath()).toAbsolutePath().normalize();
        try (var stream = Files.list(dir)) {
            return stream
                    .filter(p -> p.getFileName().toString().startsWith(id + "."))
                    .findFirst()
                    .orElseThrow(() -> new VisionException("Image not found: " + id));
        } catch (IOException e) {
            throw new VisionException("Failed to resolve image", e);
        }
    }

    /** Base64 PNG for Ollama — WebP/odd formats are re-encoded first. */
    public String toBase64(Path path) {
        return imageNormalizer.toBase64Png(path);
    }

    private void validate(MultipartFile file) {
        if (file.getSize() > properties.getMaxFileSizeBytes()) {
            throw new DocumentTooLargeException(
                    "Image exceeds max size of " + properties.getMaxFileSizeMb() + "MB");
        }
        String name = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
        String ext = extensionOf(name);
        if (!properties.getAllowedExtensions().contains(ext)) {
            throw new UnsupportedDocumentException(
                    "Unsupported image type '" + ext + "'. Allowed: " + properties.getAllowedExtensions());
        }
    }

    private static String extensionOf(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    public record StoredVisionImage(
            String id,
            String filename,
            String contentType,
            long sizeBytes,
            Path path
    ) {
    }
}
