package com.example.test_nodo.modules.product.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ProductRequestValidationTest {
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void validRequestHasNoValidationErrors() {
        ProductRequest request = validRequest();

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).isEmpty();
    }

    @Test
    void nameIsRequired() {
        ProductRequest request = validRequest();
        request.setName("");

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("name"));
        assertThat(errors)
                .filteredOn(error -> error.getPropertyPath().toString().equals("name"))
                .hasSize(1);
    }

    @Test
    void productCodeOnlyAllowsLettersNumbersUnderscoreAndDash() {
        ProductRequest request = validRequest();
        request.setProductCode("SP 01!");

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("productCode"));
    }

    @Test
    void nameCannotContainOnlySpecialCharacters() {
        ProductRequest request = validRequest();
        request.setName("-");

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("name"));
    }

    @Test
    void nameCanContainOnlyNumbers() {
        ProductRequest request = validRequest();
        request.setName("123");

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).isEmpty();
    }

    @Test
    void productCodeIsTrimmedAndUppercased() {
        ProductRequest request = validRequest();
        request.setProductCode(" sp_01 ");

        assertThat(request.getProductCode()).isEqualTo("SP_01");
    }

    @Test
    void blankDescriptionIsTreatedAsMissing() {
        ProductRequest request = validRequest();
        request.setDescription("   ");

        assertThat(request.getDescription()).isNull();
    }

    @Test
    void priceCannotBeNegative() {
        ProductRequest request = validRequest();
        request.setPrice(-1.0);

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("price"));
    }

    @Test
    void priceAllowsOnlyTwoDecimalPlaces() {
        ProductRequest request = validRequest();
        request.setPrice(10.123);

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("price"));
    }

    @Test
    void categoryIdsCannotBeEmpty() {
        ProductRequest request = validRequest();
        request.setCategoryIds(List.of());

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("categoryIds"));
    }

    @Test
    void categoryIdsMustBePositive() {
        ProductRequest request = validRequest();
        request.setCategoryIds(List.of(0L));

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().contains("categoryIds"));
    }

    @Test
    void categoryIdsCannotContainDuplicates() {
        ProductRequest request = validRequest();
        request.setCategoryIds(List.of(1L, 1L, 2L));

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("categoryIds"));
    }

    @Test
    void updateAllowsOnlyName() {
        ProductRequest request = new ProductRequest();
        request.setName("Product 2");

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Update.class);

        assertThat(errors).isEmpty();
    }

    @Test
    void updateRejectsBlankNameWhenProvided() {
        ProductRequest request = new ProductRequest();
        request.setName(" ");

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request, ProductRequest.Update.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("name"));
        assertThat(errors)
                .filteredOn(error -> error.getPropertyPath().toString().equals("name"))
                .hasSize(1);
    }

    @Test
    void quantityHasMaxValue() {
        ProductRequest request = validRequest();
        request.setQuantity(1_000_000_000L);

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("quantity"));
    }

    @Test
    void imagesMustBeValidImageFiles() {
        ProductRequest request = validRequest();
        request.setImages(List.of(new MockMultipartFile("images", "image.png", "image/png", "plain text".getBytes())));

        Set<ConstraintViolation<ProductRequest>> errors = validator.validate(request);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("images"));
    }

    private ProductRequest validRequest() {
        ProductRequest request = new ProductRequest();
        request.setName("Product 1");
        request.setProductCode("SP_01");
        request.setDescription("Description");
        request.setPrice(100.50);
        request.setQuantity(10L);
        request.setCategoryIds(List.of(1L));
        return request;
    }
}
