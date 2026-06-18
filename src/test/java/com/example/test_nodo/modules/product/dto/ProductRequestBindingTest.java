package com.example.test_nodo.modules.product.dto;

import org.junit.jupiter.api.Test;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.validation.DataBinder;
import org.springframework.beans.MutablePropertyValues;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ProductRequestBindingTest {

    @Test
    void categoryIdsAcceptsCommaSeparatedValues() {
        ProductRequest request = new ProductRequest();
        DataBinder binder = new DataBinder(request);
        binder.setConversionService(new DefaultFormattingConversionService());

        MutablePropertyValues values = new MutablePropertyValues();
        values.add("categoryIds", "1, 2, 3");

        binder.bind(values);

        assertThat(binder.getBindingResult().hasErrors()).isFalse();
        assertThat(request.getCategoryIds()).isEqualTo(List.of(1L, 2L, 3L));
    }
}
