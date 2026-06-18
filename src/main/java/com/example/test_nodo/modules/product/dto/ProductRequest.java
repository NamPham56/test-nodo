package com.example.test_nodo.modules.product.dto;

import com.example.test_nodo.common.validation.ValidImageFiles;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.UniqueElements;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ProductRequest {
    public interface Create extends Default {
    }

    public interface Update extends Default {
    }

    @NotBlank(message = "{validation.not_blank}", groups = Create.class)
    @Pattern(regexp = ".*\\S.*", message = "{validation.not_blank}", groups = Update.class)
    @Pattern(regexp = "^\\s*$|.*[\\p{L}\\p{N}].*", message = "{validation.name_pattern}")
    @Size(max = 200, message = "{validation.size_max}")
    private String name;

    @NotBlank(message = "{validation.not_blank}", groups = Create.class)
    @Size(max = 50, message = "{validation.size_max}")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "{validation.code_pattern}")
    private String productCode;

    @Size(max = 500, message = "{validation.size_max}")
    private String description;

    @NotNull(message = "{validation.not_null}", groups = Create.class)
    @DecimalMin(value = "0.0", message = "{validation.min}")
    @Digits(integer = 12, fraction = 2, message = "{validation.digits}")
    private Double price;

    @NotNull(message = "{validation.not_null}", groups = Create.class)
    @Min(value = 0, message = "{validation.min}")
    @Max(value = 999999999, message = "{validation.max}")
    private Long quantity;

    @NotEmpty(message = "{validation.not_empty}", groups = Create.class)
    @Size(max = 50, message = "{validation.size_max}")
    @UniqueElements(message = "{validation.unique_elements}")
    private List<@NotNull(message = "{validation.not_null}") @Positive(message = "{validation.positive}") Long> categoryIds;

    @Valid
    @ValidImageFiles(message = "{validation.image_files}")
    private List<MultipartFile> images = new ArrayList<>();

    public void setProduct_code(String productCode) {
        setProductCode(productCode);
    }

    public void setName(String name) {
        this.name = trim(name);
    }

    public void setProductCode(String productCode) {
        this.productCode = trim(productCode);
        if (this.productCode != null) {
            this.productCode = this.productCode.toUpperCase();
        }
    }

    public void setDescription(String description) {
        this.description = trimToNull(description);
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String trimToNull(String value) {
        String trimmed = trim(value);
        return trimmed == null || trimmed.isBlank() ? null : trimmed;
    }
}
