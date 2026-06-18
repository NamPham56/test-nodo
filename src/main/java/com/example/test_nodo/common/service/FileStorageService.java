package com.example.test_nodo.common.service;

import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;
    private static final int MAX_FILE_NAME_LENGTH = 200;
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif"
    );
    private static final Map<String, Set<String>> ALLOWED_EXTENSIONS_BY_TYPE = Map.of(
            "image/jpeg", Set.of("jpg", "jpeg"),
            "image/png", Set.of("png"),
            "image/webp", Set.of("webp"),
            "image/gif", Set.of("gif")
    );
    private final Path uploadRoot = Path.of("uploads");

    public StoredFile store(MultipartFile file, String folder) {
        if (!isSafeFolder(folder)) {
            throw new AppException(ErrorCode.FILE_UPLOAD_ERROR);
        }
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.FILE_EMPTY);
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new AppException(ErrorCode.FILE_SIZE_EXCEEDED);
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {
            throw new AppException(ErrorCode.FILE_TYPE_INVALID);
        }

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() == null ? "image" : file.getOriginalFilename());
        if (originalName.length() > MAX_FILE_NAME_LENGTH) {
            throw new AppException(ErrorCode.FILE_UPLOAD_ERROR);
        }
        String normalizedContentType = contentType.toLowerCase();
        validateImageExtension(originalName, normalizedContentType);
        validateImageSignature(file, normalizedContentType);

        String uuid = UUID.randomUUID().toString();
        String storedName = uuid + "_" + originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path folderPath = uploadRoot.resolve(folder).normalize();
        Path target = folderPath.resolve(storedName).normalize();
        if (!target.startsWith(folderPath)) {
            throw new AppException(ErrorCode.FILE_UPLOAD_ERROR);
        }

        try {
            Files.createDirectories(folderPath);
            file.transferTo(target.toAbsolutePath());
            return new StoredFile(originalName, "/uploads/" + folder + "/" + storedName, uuid);
        } catch (IOException exception) {
            throw new AppException(ErrorCode.FILE_UPLOAD_ERROR);
        }
    }

    public boolean hasNewFiles(List<MultipartFile> files) {
        return files != null && files.stream().anyMatch(file -> file != null && !file.isEmpty());
    }

    public void delete(StoredFile storedFile) {
        if (storedFile == null || storedFile.url() == null || !storedFile.url().startsWith("/uploads/")) {
            return;
        }
        Path target = uploadRoot.resolve(storedFile.url().substring("/uploads/".length())).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // Cleanup is best-effort so rollback handling never hides the original error.
        }
    }

    private boolean isSafeFolder(String folder) {
        return folder != null && folder.matches("^[a-zA-Z0-9_-]+$");
    }

    private void validateImageExtension(String fileName, String contentType) {
        String extension = StringUtils.getFilenameExtension(fileName);
        if (extension == null || !ALLOWED_EXTENSIONS_BY_TYPE.getOrDefault(contentType, Set.of()).contains(extension.toLowerCase())) {
            throw new AppException(ErrorCode.FILE_TYPE_INVALID);
        }
    }

    private void validateImageSignature(MultipartFile file, String contentType) {
        try (InputStream inputStream = file.getInputStream()) {
            byte[] header = inputStream.readNBytes(12);
            if (!hasValidImageSignature(contentType, header)) {
                throw new AppException(ErrorCode.FILE_TYPE_INVALID);
            }
        } catch (IOException exception) {
            throw new AppException(ErrorCode.FILE_UPLOAD_ERROR);
        }
    }

    private boolean hasValidImageSignature(String contentType, byte[] header) {
        return switch (contentType) {
            case "image/jpeg" -> isJpeg(header);
            case "image/png" -> isPng(header);
            case "image/webp" -> isWebp(header);
            case "image/gif" -> isGif(header);
            default -> false;
        };
    }

    private boolean isJpeg(byte[] header) {
        return header.length >= 3
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] header) {
        return header.length >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 0x50
                && header[2] == 0x4E
                && header[3] == 0x47
                && header[4] == 0x0D
                && header[5] == 0x0A
                && header[6] == 0x1A
                && header[7] == 0x0A;
    }

    private boolean isWebp(byte[] header) {
        return header.length >= 12
                && header[0] == 0x52
                && header[1] == 0x49
                && header[2] == 0x46
                && header[3] == 0x46
                && header[8] == 0x57
                && header[9] == 0x45
                && header[10] == 0x42
                && header[11] == 0x50;
    }

    private boolean isGif(byte[] header) {
        return header.length >= 6
                && header[0] == 0x47
                && header[1] == 0x49
                && header[2] == 0x46
                && header[3] == 0x38
                && (header[4] == 0x37 || header[4] == 0x39)
                && header[5] == 0x61;
    }

    public record StoredFile(String name, String url, String uuid) {
    }
}
