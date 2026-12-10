package com.eventsphere.auth.service;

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
public class LogoStorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/png", "image/jpeg", "image/jpg", "image/webp"
    );

    private final Path logosDir;

    public LogoStorageService(@Value("${app.upload-dir:./uploads}") String uploadDir) throws IOException {
        this.logosDir = Path.of(uploadDir).toAbsolutePath().normalize().resolve("logos");
        Files.createDirectories(this.logosDir);
    }

    public String storeLogo(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Logo must be PNG, JPG, or WebP");
        }
        String ext = SecuritySanitizer.extractSafeExtension(file.getOriginalFilename(), "png", "jpg", "jpeg", "webp");
        String filename = UUID.randomUUID() + "." + ext;
        Path target = logosDir.resolve(filename).normalize();
        if (!target.startsWith(logosDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path");
        }
        try (var header = file.getInputStream(); var content = file.getInputStream()) {
            if (!FileSignatures.matches(ext, header.readNBytes(FileSignatures.HEADER_LENGTH))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File content does not match its extension");
            }
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
            return "/api/auth/logos/" + filename;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store logo image");
        }
    }

    public Resource loadLogo(String filename) {
        if (filename == null || filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid filename");
        }
        try {
            Path file = logosDir.resolve(filename).normalize();
            if (!file.startsWith(logosDir) || !Files.exists(file)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Logo not found");
            }
            return new UrlResource(file.toUri());
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Logo not found");
        }
    }
}
