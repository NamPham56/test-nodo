package com.example.test_nodo.common.service;

import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileStorageServiceTest {
    private final FileStorageService fileStorageService = new FileStorageService();

    @Test
    void storeRejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", new byte[0]);

        assertThatThrownBy(() -> fileStorageService.store(file, "products"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_EMPTY);
    }

    @Test
    void storeRejectsFileThatIsTooLarge() {
        byte[] content = new byte[5 * 1024 * 1024 + 1];
        MockMultipartFile file = new MockMultipartFile("file", "image.png", "image/png", content);

        assertThatThrownBy(() -> fileStorageService.store(file, "products"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_SIZE_EXCEEDED);
    }

    @Test
    void storeRejectsUnsupportedImageType() {
        MockMultipartFile file = new MockMultipartFile("file", "image.svg", "image/svg+xml", "data".getBytes());

        assertThatThrownBy(() -> fileStorageService.store(file, "products"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_TYPE_INVALID);
    }

    @Test
    void storeRejectsTextContentDisguisedAsImage() {
        MockMultipartFile file = new MockMultipartFile("file", "image.png", "image/png", "plain text".getBytes());

        assertThatThrownBy(() -> fileStorageService.store(file, "products"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_TYPE_INVALID);
    }

    @Test
    void storeRejectsImageWhenExtensionDoesNotMatchContentType() {
        MockMultipartFile file = new MockMultipartFile("file", "image.txt", "image/png", pngHeader());

        assertThatThrownBy(() -> fileStorageService.store(file, "products"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_TYPE_INVALID);
    }

    @Test
    void storeRejectsImageWithoutExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "image", "image/png", pngHeader());

        assertThatThrownBy(() -> fileStorageService.store(file, "products"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_TYPE_INVALID);
    }

    @Test
    void storeRejectsBlankFolder() {
        MockMultipartFile file = new MockMultipartFile("file", "image.png", "image/png", "data".getBytes());

        assertThatThrownBy(() -> fileStorageService.store(file, " "))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_UPLOAD_ERROR);
    }

    @Test
    void storeRejectsUnsafeFolder() {
        MockMultipartFile file = new MockMultipartFile("file", "image.png", "image/png", pngHeader());

        assertThatThrownBy(() -> fileStorageService.store(file, "../products"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.FILE_UPLOAD_ERROR);
    }

    @Test
    void hasNewFilesReturnsTrueWhenAtLeastOneFileHasContent() {
        MockMultipartFile emptyFile = new MockMultipartFile("file", new byte[0]);
        MockMultipartFile fileWithContent = new MockMultipartFile("file", "image.png", "image/png", "data".getBytes());

        boolean hasNewFiles = fileStorageService.hasNewFiles(List.of(emptyFile, fileWithContent));

        assertThat(hasNewFiles).isTrue();
    }

    @Test
    void hasNewFilesReturnsFalseForNullOrEmptyFiles() {
        assertThat(fileStorageService.hasNewFiles(null)).isFalse();
        assertThat(fileStorageService.hasNewFiles(List.of())).isFalse();
        assertThat(fileStorageService.hasNewFiles(List.of(new MockMultipartFile("file", new byte[0])))).isFalse();
    }

    private byte[] pngHeader() {
        return new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        };
    }
}
