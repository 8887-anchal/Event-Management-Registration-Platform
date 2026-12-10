package com.eventsphere.event.service;

import com.eventsphere.common.util.FileSignatures;
import com.eventsphere.common.util.SecuritySanitizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaStorageService {

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp"
    );

    private final Path mediaDir;

    public MediaStorageService(@Value("${app.upload-dir:./uploads}") String uploadDir) throws IOException {
        this.mediaDir = Path.of(uploadDir).toAbsolutePath().normalize().resolve("events");
        Files.createDirectories(this.mediaDir);
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image file is required");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PNG, JPG, and WebP images are allowed");
        }
        String ext = SecuritySanitizer.extractSafeExtension(file.getOriginalFilename(), "png", "jpg", "jpeg", "webp");
        String filename = UUID.randomUUID() + "." + ext;
        Path target = mediaDir.resolve(filename).normalize();
        if (!target.startsWith(mediaDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path");
        }
        try (var header = file.getInputStream(); var content = file.getInputStream()) {
            if (!FileSignatures.matches(ext, header.readNBytes(FileSignatures.HEADER_LENGTH))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File content does not match its extension");
            }
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
            return "/api/media/" + filename;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store media file");
        }
    }

    public Resource loadMedia(String filename) {
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid filename");
        }
        try {
            Path target = mediaDir.resolve(filename).normalize();
            if (!target.startsWith(mediaDir) || !Files.exists(target)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Media file not found");
            }
            return new UrlResource(target.toUri());
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Media file not found");
        }
    }
}
