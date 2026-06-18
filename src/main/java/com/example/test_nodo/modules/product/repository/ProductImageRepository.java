package com.example.test_nodo.modules.product.repository;

import com.example.test_nodo.modules.product.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    @Query("""
            select productImage
            from ProductImage productImage
            join fetch productImage.product
            where productImage.product.id in :productIds
              and productImage.status = :status
            """)
    List<ProductImage> findByProductIdInAndStatus(@Param("productIds") Collection<Long> productIds,
                                                  @Param("status") String status);

    @Query("""
            select productImage
            from ProductImage productImage
            where productImage.product.id = :productId
              and productImage.status = :status
            """)
    List<ProductImage> findByProductIdAndStatus(@Param("productId") Long productId,
                                                @Param("status") String status);

    @Modifying
    @Query("""
            update ProductImage productImage
            set productImage.status = :deletedStatus,
                productImage.modifiedDate = :modifiedDate
            where productImage.product.id = :productId
              and productImage.status = :activeStatus
            """)
    int softDeleteActiveByProductId(@Param("productId") Long productId,
                                    @Param("activeStatus") String activeStatus,
                                    @Param("deletedStatus") String deletedStatus,
                                    @Param("modifiedDate") LocalDateTime modifiedDate);

    @Query("""
            select case when count(productImage) > 0 then true else false end
            from ProductImage productImage
            where productImage.fileUrl = :fileUrl
              and productImage.status = :status
            """)
    boolean existsByFileUrlAndStatus(@Param("fileUrl") String fileUrl,
                                     @Param("status") String status);
}
