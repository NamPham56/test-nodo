package com.example.test_nodo.modules.category.repository;

import com.example.test_nodo.modules.category.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long>, JpaSpecificationExecutor<Category> {
    @Query("""
            select case when count(category) > 0 then true else false end
            from Category category
            where category.categoryCode = :categoryCode
              and category.status = :status
            """)
    boolean existsByCategoryCodeAndStatus(@Param("categoryCode") String categoryCode, @Param("status") String status);

    @Query("""
            select case when count(category) > 0 then true else false end
            from Category category
            where category.categoryCode = :categoryCode
              and category.id <> :id
              and category.status = :status
            """)
    boolean existsByCategoryCodeAndIdNotAndStatus(@Param("categoryCode") String categoryCode,
                                                  @Param("id") Long id,
                                                  @Param("status") String status);

    @Query("""
            select category
            from Category category
            where category.id = :id
              and category.status = :status
            """)
    Optional<Category> findByIdAndStatus(@Param("id") Long id, @Param("status") String status);
}
