package com.example.test_nodo.modules.product.repository;

import com.example.test_nodo.modules.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    @Query("""
            select case when count(product) > 0 then true else false end
            from Product product
            where product.productCode = :productCode
              and product.status = :status
            """)
    boolean existsByProductCodeAndStatus(@Param("productCode") String productCode, @Param("status") String status);

    @Query("""
            select case when count(product) > 0 then true else false end
            from Product product
            where product.productCode = :productCode
              and product.id <> :id
              and product.status = :status
            """)
    boolean existsByProductCodeAndIdNotAndStatus(@Param("productCode") String productCode,
                                                 @Param("id") Long id,
                                                 @Param("status") String status);

    @Query("""
            select product
            from Product product
            where product.id = :id
              and product.status = :status
            """)
    Optional<Product> findByIdAndStatus(@Param("id") Long id, @Param("status") String status);
}
