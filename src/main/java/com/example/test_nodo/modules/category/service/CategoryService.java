package com.example.test_nodo.modules.category.service;

import com.example.test_nodo.common.dto.IdResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.modules.category.dto.CategoryRequest;
import com.example.test_nodo.modules.category.dto.CategoryResponse;

import java.time.LocalDateTime;

public interface CategoryService {
    IdResponse create(CategoryRequest request);

    SearchResponse<CategoryResponse> search(String name, String categoryCode, LocalDateTime createdFrom,
                                            LocalDateTime createdTo, int page, int size);

    CategoryResponse getDetail(Long id);

    CategoryResponse update(Long id, CategoryRequest request);

    void softDelete(Long id);

    byte[] export(String name, String categoryCode, LocalDateTime createdFrom, LocalDateTime createdTo);
}
