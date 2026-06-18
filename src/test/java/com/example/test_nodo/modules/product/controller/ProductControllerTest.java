package com.example.test_nodo.modules.product.controller;

import com.example.test_nodo.common.dto.PageResponse;
import com.example.test_nodo.common.dto.IdResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.common.service.MessageService;
import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import com.example.test_nodo.modules.product.dto.ProductRequest;
import com.example.test_nodo.modules.product.dto.ProductResponse;
import com.example.test_nodo.modules.product.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {
    @Mock
    private ProductService productService;
    @Mock
    private MessageService messageService;

    private ProductController productController;

    @BeforeEach
    void setUp() {
        productController = new ProductController(productService, messageService);
    }

    @Test
    void searchReturnsJsonWhenExportIsFalse() {
        ProductResponse product = ProductResponse.builder()
                .id(1L)
                .name("Product")
                .build();
        SearchResponse<ProductResponse> searchResponse = new SearchResponse<>(
                List.of(product),
                new PageResponse(0, 10, 1, 1, false, false)
        );
        when(productService.search("ao", null, null, null, 2L, 0, 10)).thenReturn(searchResponse);

        ResponseEntity<?> response = productController.search("ao", null, null, null, 2L, 0, 10, false, new MockHttpServletRequest());

        assertThat(response.getBody()).isSameAs(searchResponse);
        verify(productService, never()).export(null, null, null, null, null);
    }

    @Test
    void searchReturnsExcelWhenExportIsTrue() {
        byte[] excelBytes = "excel".getBytes();
        when(productService.export("ao", null, null, null, 2L)).thenReturn(excelBytes);

        ResponseEntity<?> response = productController.search("ao", null, null, null, 2L, 0, 10, true, new MockHttpServletRequest());

        assertThat(response.getBody()).isEqualTo(excelBytes);
        assertThat(response.getHeaders().getContentType())
                .isEqualTo(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).contains("products.xlsx");
        verify(productService, never()).search("ao", null, null, null, 2L, 0, 10);
    }

    @Test
    void searchThrowsWhenNameParameterIsDuplicated() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("name", "ao");
        request.addParameter("name", "quan");

        assertThatThrownBy(() -> productController.search("ao,quan", null, null, null, null, 0, 10, false, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_PARAMETER);
    }

    @Test
    void createThrowsWhenNameFieldIsDuplicated() {
        ProductRequest productRequest = new ProductRequest();
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.addParameter("name", "ao");
        servletRequest.addParameter("name", "quan");

        assertThatThrownBy(() -> productController.create(productRequest, null, servletRequest))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_PARAMETER);

        verify(productService, never()).create(productRequest);
    }
}
