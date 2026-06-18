package com.example.test_nodo.common.controller;

import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import com.example.test_nodo.modules.category.repository.CategoryImageRepository;
import com.example.test_nodo.modules.product.repository.ProductImageRepository;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
public class UploadController {
    private static final String ACTIVE = "1";
    private static final Path UPLOAD_ROOT = Path.of("uploads").normalize();

    private final ProductImageRepository productImageRepository;
    private final CategoryImageRepository categoryImageRepository;

    public UploadController(ProductImageRepository productImageRepository,
                            CategoryImageRepository categoryImageRepository) {
        this.productImageRepository = productImageRepository;
        this.categoryImageRepository = categoryImageRepository;
    }

    @GetMapping("/uploads/{folder}/{fileName:.+}")
    public ResponseEntity<Resource> viewImage(@PathVariable String folder,
                                              @PathVariable String fileName) {
        String fileUrl = "/uploads/" + folder + "/" + fileName;
        if (!isActiveImage(fileUrl)) {
            throw new AppException(ErrorCode.IMAGE_NOT_FOUND);
        }

        Path folderPath = UPLOAD_ROOT.resolve(folder).normalize();
        Path filePath = folderPath.resolve(fileName).normalize();
        if (!filePath.startsWith(folderPath) || !Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new AppException(ErrorCode.IMAGE_NOT_FOUND);
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(resolveContentType(filePath)))
                    .body(resource);
        } catch (MalformedURLException exception) {
            throw new AppException(ErrorCode.IMAGE_NOT_FOUND);
        }
    }

    private boolean isActiveImage(String fileUrl) {
        return productImageRepository.existsByFileUrlAndStatus(fileUrl, ACTIVE)
                || categoryImageRepository.existsByFileUrlAndStatus(fileUrl, ACTIVE);
    }

    private String resolveContentType(Path filePath) {
        try {
            String contentType = Files.probeContentType(filePath);
            if (contentType != null && contentType.startsWith("image/")) {
                return contentType;
            }
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        } catch (Exception exception) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
    }
}
