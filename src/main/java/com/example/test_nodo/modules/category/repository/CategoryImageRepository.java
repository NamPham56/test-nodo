package com.example.test_nodo.modules.category.repository;

import com.example.test_nodo.modules.category.entity.CategoryImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface CategoryImageRepository extends JpaRepository<CategoryImage, Long> {
    @Query("""
            select categoryImage
            from CategoryImage categoryImage
            join fetch categoryImage.category
            where categoryImage.category.id in :categoryIds
              and categoryImage.status = :status
            """)
    List<CategoryImage> findByCategoryIdInAndStatus(@Param("categoryIds") Collection<Long> categoryIds,
                                                    @Param("status") String status);

    @Query("""
            select categoryImage
            from CategoryImage categoryImage
            where categoryImage.category.id = :categoryId
              and categoryImage.status = :status
            """)
    List<CategoryImage> findByCategoryIdAndStatus(@Param("categoryId") Long categoryId,
                                                  @Param("status") String status);

    @Modifying
    @Query("""
            update CategoryImage categoryImage
            set categoryImage.status = :deletedStatus,
                categoryImage.modifiedDate = :modifiedDate
            where categoryImage.category.id = :categoryId
              and categoryImage.status = :activeStatus
            """)
    int softDeleteActiveByCategoryId(@Param("categoryId") Long categoryId,
                                     @Param("activeStatus") String activeStatus,
                                     @Param("deletedStatus") String deletedStatus,
                                     @Param("modifiedDate") LocalDateTime modifiedDate);

    @Query("""
            select case when count(categoryImage) > 0 then true else false end
            from CategoryImage categoryImage
            where categoryImage.fileUrl = :fileUrl
              and categoryImage.status = :status
            """)
    boolean existsByFileUrlAndStatus(@Param("fileUrl") String fileUrl,
                                     @Param("status") String status);
}
