package com.college.blog.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

/** All uploads/downloads go through here: allow-list, unique stored names, traversal-safe paths. */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "doc", "docx", "txt", "ppt", "pptx", "zip", "png", "jpg", "jpeg");

    public record StoredFile(String storedFileName, String originalFileName) {}

    private final Path baseDir;

    public FileStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.baseDir = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    public StoredFile store(MultipartFile file, String subFolder) throws IOException {
        String original = Paths.get(file.getOriginalFilename() == null ? "" : file.getOriginalFilename())
                .getFileName().toString();
        String ext = extensionOf(original);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException(
                    "File type not allowed: ." + ext + " (allowed: pdf, doc, docx, txt, ppt, pptx, zip, png, jpg, jpeg)");
        }
        String stored = UUID.randomUUID() + "." + ext;
        Path dir = resolveIn(subFolder);
        Files.createDirectories(dir);
        Path target = dir.resolve(stored).normalize();
        if (!target.startsWith(dir)) {
            throw new IllegalArgumentException("Invalid file path");
        }
        Files.copy(file.getInputStream(), target); // no REPLACE_EXISTING: UUID names never collide
        log.info("Stored upload {} (original: {}) in {}", stored, original, subFolder);
        return new StoredFile(stored, original);
    }

    /** Resolves a stored file for download; returns null when missing or escaping the upload dir. */
    public Path resolveForDownload(String subFolder, String storedFileName) {
        if (storedFileName == null || storedFileName.isBlank()) return null;
        Path dir = resolveIn(subFolder);
        Path file = dir.resolve(storedFileName).normalize();
        if (!file.startsWith(dir) || !Files.isRegularFile(file)) return null;
        return file;
    }

    /** Legacy notes lived directly in the upload root under their original name. */
    public Path resolveLegacy(String fileName) {
        if (fileName == null || fileName.isBlank()) return null;
        Path file = baseDir.resolve(fileName).normalize();
        if (!file.startsWith(baseDir) || !Files.isRegularFile(file)) return null;
        return file;
    }

    private Path resolveIn(String subFolder) {
        Path dir = subFolder == null || subFolder.isBlank() ? baseDir
                : baseDir.resolve(subFolder).normalize();
        if (!dir.startsWith(baseDir)) {
            throw new IllegalArgumentException("Invalid storage folder");
        }
        return dir;
    }

    static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase();
    }
}
