package com.example.test_nodo.modules.category.entity;

import com.example.test_nodo.common.entity.BaseEntity;
import com.example.test_nodo.modules.product.entity.ProductCategory;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "categories")
@Getter
@Setter
public class Category extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "category_code", nullable = false, length = 50)
    private String categoryCode;

    @Column(length = 200)
    private String description;

    @OneToMany(
            mappedBy = "category",
            cascade = {CascadeType.PERSIST, CascadeType.MERGE},
            fetch = FetchType.LAZY
    )
    private List<ProductCategory> productCategories = new ArrayList<>();

    @OneToMany(
            mappedBy = "category",
            cascade = {CascadeType.PERSIST, CascadeType.MERGE},
            fetch = FetchType.LAZY
    )
    private List<CategoryImage> images = new ArrayList<>();
}
