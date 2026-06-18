package com.example.test_nodo.modules.category.dto;

import com.example.test_nodo.common.dto.ImageResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class CategoryResponse {
    private Long id;
    private String name;
    @JsonProperty("category_code")
    private String categoryCode;
    private String description;
    private String status;
    private List<ImageResponse> images;
    private LocalDateTime createdDate;
    private LocalDateTime modifiedDate;
    private String createdBy;
    private String modifiedBy;
}
