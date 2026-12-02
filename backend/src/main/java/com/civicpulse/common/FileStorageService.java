package com.civicpulse.common;

import com.civicpulse.config.AppProperties;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp", ".pdf");
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf"
    );

    private final Path uploadRoot;
    private final long maxBytes;

    public FileStorageService(AppProperties properties) {
        this.uploadRoot = Paths.get(properties.upload().dir()).toAbsolutePath().normalize();
        this.maxBytes = properties.upload().maxBytes();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize upload directory", ex);
        }
    }

    public Map<String, Object> store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No file provided.");
        }
        if (file.getSize() > maxBytes) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File exceeds maximum 5 MB limit.");
        }

        String originalName = file.getOriginalFilename() != null ? Paths.get(file.getOriginalFilename()).getFileName().toString() : "upload";
        String lower = originalName.toLowerCase();
        int dot = lower.lastIndexOf('.');
        String ext = dot >= 0 ? lower.substring(dot) : "";
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";

        if (!ALLOWED_EXTENSIONS.contains(ext) || !ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Only JPG, PNG, WEBP images and PDF documents up to 5 MB are allowed.");
        }

        byte[] header = new byte[12];
        int headerLen;
        try (InputStream is = file.getInputStream()) {
            headerLen = is.readNBytes(header, 0, header.length);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Could not inspect uploaded file.");
        }

        if (!matchesMagicBytes(ext, header, headerLen)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Uploaded file content does not match the declared image or PDF format.");
        }

        String safeFileName = UUID.randomUUID() + ext;
        Path target = uploadRoot.resolve(safeFileName).normalize();
        if (!target.startsWith(uploadRoot)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Invalid storage path.");
        }

        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store uploaded file.");
        }

        return Map.of(
                "fileName", safeFileName,
                "originalName", originalName,
                "mimeType", contentType,
                "sizeBytes", file.getSize(),
                "url", "/api/uploads/" + safeFileName
        );
    }

    public Resource loadAsResource(String filename) {
        String cleanName = Paths.get(filename).getFileName().toString();
        Path resolved = uploadRoot.resolve(cleanName).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Invalid file path.");
        }
        try {
            Resource resource = new UrlResource(resolved.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Uploaded file not found.");
            }
            return resource;
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Uploaded file not found.");
        }
    }

    private boolean matchesMagicBytes(String ext, byte[] h, int len) {
        return switch (ext) {
            case ".jpg", ".jpeg" -> len >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case ".png" -> len >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 0x50 && h[2] == 0x4E && h[3] == 0x47
                    && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] == 0x0A;
            case ".webp" -> len >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            case ".pdf" -> len >= 5 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F' && h[4] == '-';
            default -> false;
        };
    }
}
