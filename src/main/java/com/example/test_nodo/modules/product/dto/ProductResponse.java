package com.example.test_nodo.modules.product.dto;

import com.example.test_nodo.common.dto.ImageResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class ProductResponse {
    private Long id;
    private String name;
    @JsonProperty("product_code")
    private String productCode;
    private String description;
    private Double price;
    private Long quantity;
    private String status;
    private String categories;
    private List<ImageResponse> images;
    private LocalDateTime createdDate;
    private LocalDateTime modifiedDate;
    private String createdBy;
    private String modifiedBy;
}
