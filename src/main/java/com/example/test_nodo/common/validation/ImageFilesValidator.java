package com.example.test_nodo.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ImageFilesValidator implements ConstraintValidator<ValidImageFiles, List<MultipartFile>> {
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;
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

    @Override
    public boolean isValid(List<MultipartFile> files, ConstraintValidatorContext context) {
        if (files == null) {
            return true;
        }
        return files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .allMatch(this::isValidImage);
    }

    private boolean isValidImage(MultipartFile file) {
        if (file.getSize() > MAX_IMAGE_SIZE) {
            return false;
        }
        String contentType = file.getContentType();
        if (contentType == null) {
            return false;
        }
        String normalizedContentType = contentType.toLowerCase();
        if (!ALLOWED_IMAGE_TYPES.contains(normalizedContentType)) {
            return false;
        }
        if (!hasValidExtension(file.getOriginalFilename(), normalizedContentType)) {
            return false;
        }
        try {
            return hasValidSignature(normalizedContentType, file.getInputStream().readNBytes(12));
        } catch (IOException exception) {
            return false;
        }
    }

    private boolean hasValidExtension(String fileName, String contentType) {
        String extension = StringUtils.getFilenameExtension(fileName);
        return extension != null
                && ALLOWED_EXTENSIONS_BY_TYPE.getOrDefault(contentType, Set.of()).contains(extension.toLowerCase());
    }

    private boolean hasValidSignature(String contentType, byte[] header) {
        return switch (contentType) {
            case "image/jpeg" -> header.length >= 3
                    && (header[0] & 0xFF) == 0xFF
                    && (header[1] & 0xFF) == 0xD8
                    && (header[2] & 0xFF) == 0xFF;
            case "image/png" -> header.length >= 8
                    && (header[0] & 0xFF) == 0x89
                    && header[1] == 0x50
                    && header[2] == 0x4E
                    && header[3] == 0x47
                    && header[4] == 0x0D
                    && header[5] == 0x0A
                    && header[6] == 0x1A
                    && header[7] == 0x0A;
            case "image/webp" -> header.length >= 12
                    && header[0] == 0x52
                    && header[1] == 0x49
                    && header[2] == 0x46
                    && header[3] == 0x46
                    && header[8] == 0x57
                    && header[9] == 0x45
                    && header[10] == 0x42
                    && header[11] == 0x50;
            case "image/gif" -> header.length >= 6
                    && header[0] == 0x47
                    && header[1] == 0x49
                    && header[2] == 0x46
                    && header[3] == 0x38
                    && (header[4] == 0x37 || header[4] == 0x39)
                    && header[5] == 0x61;
            default -> false;
        };
    }
}
