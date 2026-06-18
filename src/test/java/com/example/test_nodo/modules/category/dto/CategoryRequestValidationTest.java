package com.example.test_nodo.modules.category.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryRequestValidationTest {
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void validRequestHasNoValidationErrors() {
        CategoryRequest request = validRequest();

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request, CategoryRequest.Create.class);

        assertThat(errors).isEmpty();
    }

    @Test
    void nameIsRequired() {
        CategoryRequest request = validRequest();
        request.setName(" ");

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request, CategoryRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("name"));
        assertThat(errors)
                .filteredOn(error -> error.getPropertyPath().toString().equals("name"))
                .hasSize(1);
    }

    @Test
    void categoryCodeOnlyAllowsLettersNumbersUnderscoreAndDash() {
        CategoryRequest request = validRequest();
        request.setCategoryCode("CAT 01!");

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("categoryCode"));
    }

    @Test
    void nameCannotContainOnlySpecialCharacters() {
        CategoryRequest request = validRequest();
        request.setName("-");

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request, CategoryRequest.Create.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("name"));
    }

    @Test
    void nameCanContainOnlyNumbers() {
        CategoryRequest request = validRequest();
        request.setName("123");

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request, CategoryRequest.Create.class);

        assertThat(errors).isEmpty();
    }

    @Test
    void updateAllowsMissingCategoryCode() {
        CategoryRequest request = new CategoryRequest();
        request.setName("Category 1");

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request, CategoryRequest.Update.class);

        assertThat(errors).isEmpty();
    }

    @Test
    void updateRejectsBlankNameWhenProvided() {
        CategoryRequest request = new CategoryRequest();
        request.setName(" ");

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request, CategoryRequest.Update.class);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("name"));
        assertThat(errors)
                .filteredOn(error -> error.getPropertyPath().toString().equals("name"))
                .hasSize(1);
    }

    @Test
    void categoryCodeIsTrimmedAndUppercased() {
        CategoryRequest request = validRequest();
        request.setCategoryCode(" cat_01 ");

        assertThat(request.getCategoryCode()).isEqualTo("CAT_01");
    }

    @Test
    void blankDescriptionIsTreatedAsMissing() {
        CategoryRequest request = validRequest();
        request.setDescription("   ");

        assertThat(request.getDescription()).isNull();
    }

    @Test
    void descriptionHasMaxLength() {
        CategoryRequest request = validRequest();
        request.setDescription("a".repeat(201));

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("description"));
    }

    @Test
    void imagesMustBeValidImageFiles() {
        CategoryRequest request = validRequest();
        request.setImages(List.of(new MockMultipartFile("images", "image.png", "image/png", "plain text".getBytes())));

        Set<ConstraintViolation<CategoryRequest>> errors = validator.validate(request);

        assertThat(errors).anyMatch(error -> error.getPropertyPath().toString().equals("images"));
    }

    private CategoryRequest validRequest() {
        CategoryRequest request = new CategoryRequest();
        request.setName("Category 1");
        request.setCategoryCode("CAT_01");
        request.setDescription("Description");
        return request;
    }
}
