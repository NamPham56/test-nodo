package com.example.test_nodo.common.controller;

import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import com.example.test_nodo.modules.category.repository.CategoryImageRepository;
import com.example.test_nodo.modules.product.repository.ProductImageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UploadControllerTest {
    @Mock
    private ProductImageRepository productImageRepository;
    @Mock
    private CategoryImageRepository categoryImageRepository;

    private UploadController uploadController;

    @BeforeEach
    void setUp() {
        uploadController = new UploadController(productImageRepository, categoryImageRepository);
    }

    @Test
    void viewImageThrowsWhenImageIsNotActive() {
        String fileUrl = "/uploads/products/image.png";
        when(productImageRepository.existsByFileUrlAndStatus(fileUrl, "1")).thenReturn(false);
        when(categoryImageRepository.existsByFileUrlAndStatus(fileUrl, "1")).thenReturn(false);

        assertThatThrownBy(() -> uploadController.viewImage("products", "image.png"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.IMAGE_NOT_FOUND);
    }
}
