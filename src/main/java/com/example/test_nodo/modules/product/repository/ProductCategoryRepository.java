package com.example.test_nodo.modules.product.repository;

import com.example.test_nodo.modules.product.entity.ProductCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, Long> {
    @Query("""
            select productCategory
            from ProductCategory productCategory
            join fetch productCategory.category
            where productCategory.product.id = :productId
            """)
    List<ProductCategory> findByProductId(@Param("productId") Long productId);

    @Query("""
            select productCategory
            from ProductCategory productCategory
            where productCategory.product.id = :productId
              and productCategory.category.id = :categoryId
            """)
    Optional<ProductCategory> findByProductIdAndCategoryId(@Param("productId") Long productId,
                                                           @Param("categoryId") Long categoryId);

    @Query("""
            select productCategory
            from ProductCategory productCategory
            join fetch productCategory.product
            join fetch productCategory.category
            where productCategory.product.id in :productIds
              and productCategory.status = :status
              and productCategory.category.status = :status
            """)
    List<ProductCategory> findActiveWithCategoryByProductIds(@Param("productIds") Collection<Long> productIds,
                                                             @Param("status") String status);

    @Query("""
            select case when count(productCategory) > 0 then true else false end
            from ProductCategory productCategory
            where productCategory.category.id = :categoryId
              and productCategory.status = :activeStatus
              and productCategory.product.status = :activeStatus
              and not exists (
                  select otherProductCategory.id
                  from ProductCategory otherProductCategory
                  where otherProductCategory.product.id = productCategory.product.id
                    and otherProductCategory.category.id <> :categoryId
                    and otherProductCategory.status = :activeStatus
                    and otherProductCategory.category.status = :activeStatus
              )
            """)
    boolean existsActiveProductUsingOnlyCategory(@Param("categoryId") Long categoryId,
                                                 @Param("activeStatus") String activeStatus);

    @Modifying
    @Query("""
            update ProductCategory productCategory
            set productCategory.status = :deletedStatus,
                productCategory.modifiedDate = :modifiedDate
            where productCategory.category.id = :categoryId
              and productCategory.status = :activeStatus
            """)
    int softDeleteActiveByCategoryId(@Param("categoryId") Long categoryId,
                                     @Param("activeStatus") String activeStatus,
                                     @Param("deletedStatus") String deletedStatus,
                                     @Param("modifiedDate") LocalDateTime modifiedDate);

    @Modifying
    @Query("""
            update ProductCategory productCategory
            set productCategory.status = :deletedStatus,
                productCategory.modifiedDate = :modifiedDate
            where productCategory.product.id = :productId
              and productCategory.status = :activeStatus
            """)
    int softDeleteActiveByProductId(@Param("productId") Long productId,
                                    @Param("activeStatus") String activeStatus,
                                    @Param("deletedStatus") String deletedStatus,
                                    @Param("modifiedDate") LocalDateTime modifiedDate);
}
