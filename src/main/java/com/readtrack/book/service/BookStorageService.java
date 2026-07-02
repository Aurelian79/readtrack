package com.readtrack.book.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
public class BookStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".pdf");

    @Value("${app.storage.books-dir:uploads/books}")
    private String booksDir;

    public Path store(MultipartFile file, String sanitizedName) {
        try {
            Files.createDirectories(Path.of(booksDir));
            String ext = extension(sanitizedName);
            Path path = Path.of(booksDir, UUID.randomUUID() + ext);
            file.transferTo(path);
            return path;
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to store uploaded file", ex);
        }
    }

    public void validateUpload(MultipartFile file, String sanitizedName) {
        String ext = extension(sanitizedName);
        if (!ALLOWED_EXTENSIONS.contains(ext.toLowerCase())) {
            throw new IllegalArgumentException("Only PDF files are allowed. Got: " + ext);
        }
        validateMagicBytes(file);
    }

    public String sanitizeFilename(String filename) {
        if (filename == null) {
            return "uploaded-book.pdf";
        }
        String sanitized = filename.replaceAll("[^a-zA-Z0-9._\\-()\\[\\] ]", "_");
        if (sanitized.contains("\0")) {
            throw new IllegalArgumentException("Invalid filename");
        }
        if (sanitized.isBlank()) {
            return "uploaded-book.pdf";
        }
        return sanitized;
    }

    public void deleteFile(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Failed to delete file at {}: {}", path, e.getMessage());
        }
    }

    private void validateMagicBytes(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[4];
            int bytesRead = is.read(header);
            if (bytesRead >= 4) {
                boolean isPdfMagic = (header[0] == 0x25 && header[1] == 0x50 && header[2] == 0x44 && header[3] == 0x46);
                if (!isPdfMagic) {
                    throw new IllegalArgumentException("File does not have valid PDF magic bytes");
                }
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("Unable to read uploaded file for validation", ex);
        }
    }

    private String extension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.'));
    }
}
