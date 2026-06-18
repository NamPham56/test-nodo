package com.example.test_nodo.modules.product.service;

import com.example.test_nodo.common.dto.IdResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.modules.product.dto.ProductRequest;
import com.example.test_nodo.modules.product.dto.ProductResponse;

import java.time.LocalDateTime;

public interface ProductService {
    IdResponse create(ProductRequest request);

    SearchResponse<ProductResponse> search(String name, String productCode, LocalDateTime createdFrom,
                                           LocalDateTime createdTo, Long categoryId, int page, int size);

    ProductResponse getDetail(Long id);

    ProductResponse update(Long id, ProductRequest request);

    void softDelete(Long id);

    byte[] export(String name, String productCode, LocalDateTime createdFrom, LocalDateTime createdTo, Long categoryId);
}
