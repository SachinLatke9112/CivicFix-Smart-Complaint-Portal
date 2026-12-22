package com.civicfix.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Safely validates and stores uploaded complaint photos on the local disk.
 * Only the generated UUID filename is saved in MySQL.
 */
@Service
public class FileStorageService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private static final Map<String, String> EXTENSION_MAP = Map.of(
            ".jpg", ".jpg",
            ".jpeg", ".jpg",
            ".png", ".png",
            ".webp", ".webp"
    );

    private final Path uploadRoot;

    public FileStorageService(@Value("${civicfix.upload.dir}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize upload directory: " + this.uploadRoot, e);
        }
    }

    /**
     * Validates and saves an optional image file.
     * Returns the saved UUID filename, or null if no file was uploaded.
     */
    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Image must be 5 MB or smaller.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Only JPG, PNG, and WEBP image files are allowed.");
        }

        String originalName = file.getOriginalFilename();
        String extension = extractSafeExtension(originalName);
        if (extension == null) {
            throw new IllegalArgumentException("Invalid image file extension. Allowed: .jpg, .jpeg, .png, .webp.");
        }

        String storedFilename = UUID.randomUUID() + extension;
        Path targetPath = this.uploadRoot.resolve(storedFilename).normalize();

        // Extra safety check: guarantee the target stays inside uploadRoot
        if (!targetPath.startsWith(this.uploadRoot)) {
            throw new IllegalArgumentException("Invalid upload file path.");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            return storedFilename;
        } catch (IOException e) {
            throw new RuntimeException("Failed to save uploaded image. Please try again.", e);
        }
    }

    /**
     * Best-effort cleanup used if saving the complaint record fails after uploading a photo.
     */
    public void deleteQuietly(String filename) {
        if (filename == null || filename.isBlank()) {
            return;
        }
        try {
            Path targetPath = this.uploadRoot.resolve(filename).normalize();
            if (targetPath.startsWith(this.uploadRoot)) {
                Files.deleteIfExists(targetPath);
            }
        } catch (IOException ignored) {
            // Do not mask the original error
        }
    }

    private String extractSafeExtension(String originalName) {
        if (originalName == null) {
            return null;
        }
        int lastDot = originalName.lastIndexOf('.');
        if (lastDot < 0) {
            return null;
        }
        String rawExt = originalName.substring(lastDot).toLowerCase(Locale.ROOT);
        return EXTENSION_MAP.get(rawExt);
    }
}
