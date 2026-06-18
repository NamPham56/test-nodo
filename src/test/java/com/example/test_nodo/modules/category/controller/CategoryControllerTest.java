package com.example.test_nodo.modules.category.controller;

import com.example.test_nodo.common.dto.PageResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.common.service.MessageService;
import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import com.example.test_nodo.modules.category.dto.CategoryRequest;
import com.example.test_nodo.modules.category.dto.CategoryResponse;
import com.example.test_nodo.modules.category.service.CategoryService;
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
class CategoryControllerTest {
    @Mock
    private CategoryService categoryService;
    @Mock
    private MessageService messageService;

    private CategoryController categoryController;

    @BeforeEach
    void setUp() {
        categoryController = new CategoryController(categoryService, messageService);
    }

    @Test
    void searchReturnsJsonWhenExportIsFalse() {
        CategoryResponse category = CategoryResponse.builder()
                .id(1L)
                .name("Category")
                .build();
        SearchResponse<CategoryResponse> searchResponse = new SearchResponse<>(
                List.of(category),
                new PageResponse(0, 10, 1, 1, false, false)
        );
        when(categoryService.search("ao", null, null, null, 0, 10)).thenReturn(searchResponse);

        ResponseEntity<?> response = categoryController.search("ao", null, null, null, 0, 10, false, new MockHttpServletRequest());

        assertThat(response.getBody()).isSameAs(searchResponse);
        verify(categoryService, never()).export(null, null, null, null);
    }

    @Test
    void searchReturnsExcelWhenExportIsTrue() {
        byte[] excelBytes = "excel".getBytes();
        when(categoryService.export("ao", null, null, null)).thenReturn(excelBytes);

        ResponseEntity<?> response = categoryController.search("ao", null, null, null, 0, 10, true, new MockHttpServletRequest());

        assertThat(response.getBody()).isEqualTo(excelBytes);
        assertThat(response.getHeaders().getContentType())
                .isEqualTo(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        assertThat(response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION)).contains("categories.xlsx");
        verify(categoryService, never()).search("ao", null, null, null, 0, 10);
    }

    @Test
    void searchThrowsWhenNameParameterIsDuplicated() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("name", "ao");
        request.addParameter("name", "quan");

        assertThatThrownBy(() -> categoryController.search("ao,quan", null, null, null, 0, 10, false, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_PARAMETER);
    }

    @Test
    void createThrowsWhenNameFieldIsDuplicated() {
        CategoryRequest categoryRequest = new CategoryRequest();
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.addParameter("name", "ao");
        servletRequest.addParameter("name", "quan");

        assertThatThrownBy(() -> categoryController.create(categoryRequest, null, servletRequest))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_PARAMETER);

        verify(categoryService, never()).create(categoryRequest);
    }
}
