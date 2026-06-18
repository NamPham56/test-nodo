package com.example.test_nodo.modules.category.entity;

import com.example.test_nodo.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "category_images")
@Getter
@Setter
public class CategoryImage extends BaseEntity {
    private String fileName;

    private String fileUrl;

    private String uuid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;
}
