package com.example.test_nodo.modules.product.mapper;

import java.util.List;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.example.test_nodo.common.dto.ImageResponse;
import com.example.test_nodo.modules.product.dto.ProductRequest;
import com.example.test_nodo.modules.product.dto.ProductResponse;
import com.example.test_nodo.modules.product.entity.Product;

@Mapper(componentModel = "spring")
public interface ProductMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdDate", ignore = true)
    @Mapping(target = "modifiedDate", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "modifiedBy", ignore = true)
    @Mapping(target = "status", constant = "1")
    @Mapping(target = "productCategories", ignore = true)
    @Mapping(target = "images", ignore = true)
    Product toEntity(ProductRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdDate", ignore = true)
    @Mapping(target = "modifiedDate", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "modifiedBy", ignore = true)
    @Mapping(target = "status", constant = "1")
    @Mapping(target = "productCategories", ignore = true)
    @Mapping(target = "images", ignore = true)
    void updateEntity(@MappingTarget Product product, ProductRequest request);

    @Mapping(target = "categories", source = "categories")
    @Mapping(target = "images", source = "images")
    ProductResponse toResponse(Product product, String categories, List<ImageResponse> images);
}
