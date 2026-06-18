package com.example.test_nodo.modules.category.dto;

import com.example.test_nodo.common.validation.ValidImageFiles;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class CategoryRequest {
    public interface Create extends Default {
    }

    public interface Update extends Default {
    }

    @NotBlank(message = "{validation.not_blank}", groups = Create.class)
    @Pattern(regexp = ".*\\S.*", message = "{validation.not_blank}", groups = Update.class)
    @Pattern(regexp = "^\\s*$|.*[\\p{L}\\p{N}].*", message = "{validation.name_pattern}")
    @Size(max = 100, message = "{validation.size_max}")
    private String name;

    @NotBlank(message = "{validation.not_blank}", groups = Create.class)
    @Size(max = 50, message = "{validation.size_max}")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "{validation.code_pattern}")
    private String categoryCode;

    @Size(max = 200, message = "{validation.size_max}")
    private String description;

    @Valid
    @ValidImageFiles(message = "{validation.image_files}")
    private List<MultipartFile> images = new ArrayList<>();

    public void setCategory_code(String categoryCode) {
        setCategoryCode(categoryCode);
    }

    public void setName(String name) {
        this.name = trim(name);
    }

    public void setCategoryCode(String categoryCode) {
        this.categoryCode = trim(categoryCode);
        if (this.categoryCode != null) {
            this.categoryCode = this.categoryCode.toUpperCase();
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
