package com.example.test_nodo.common.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class SearchResponse<T> {
    private List<T> data;
    private PageResponse pagination;
}
