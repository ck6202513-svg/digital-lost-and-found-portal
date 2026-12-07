package com.campus.lostfound.service;

import com.campus.lostfound.exception.FileStorageException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif"
    );
    private static final long MAX_FILE_BYTES = 5L * 1024L * 1024L;

    private final Path uploadRoot;

    public FileStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException e) {
            throw new FileStorageException("Could not initialize upload directory", e);
        }
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new FileStorageException("Image size must not exceed 5 MB.");
        }

        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "");
        String extension = getExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new FileStorageException("Unsupported image format. Please upload JPG, JPEG, PNG, WEBP, or GIF.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new FileStorageException("Invalid image MIME type. Only standard image files are permitted.");
        }

        String storedFilename = UUID.randomUUID() + "." + extension;
        Path targetLocation = this.uploadRoot.resolve(storedFilename).normalize();
        if (!targetLocation.startsWith(this.uploadRoot)) {
            throw new FileStorageException("Invalid target upload path.");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, targetLocation, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + storedFilename;
        } catch (IOException e) {
            throw new FileStorageException("Failed to save uploaded image.", e);
        }
    }

    public void deleteIfUploaded(String webPath) {
        if (webPath == null || !webPath.startsWith("/uploads/")) {
            return;
        }
        String filename = webPath.substring("/uploads/".length());
        if (filename.contains("..") || filename.contains("/") || filename.contains("\\")) {
            return;
        }
        try {
            Files.deleteIfExists(this.uploadRoot.resolve(filename).normalize());
        } catch (IOException ignored) {
        }
    }

    private String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        return idx > 0 && idx < filename.length() - 1 ? filename.substring(idx + 1) : "";
    }
}
