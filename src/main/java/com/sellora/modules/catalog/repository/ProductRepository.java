package com.sellora.modules.catalog.repository;

import com.sellora.modules.catalog.domain.ProductEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<ProductEntity, String>, JpaSpecificationExecutor<ProductEntity> {

    Optional<ProductEntity> findByIdAndStoreId(String id, String storeId);

    @Query("""
            SELECT COUNT(p) > 0 FROM ProductEntity p
            WHERE p.categoryId = :categoryId AND p.storeId = :storeId AND p.availability <> 'archived'
            """)
    boolean existsActiveProductInCategory(@Param("categoryId") String categoryId, @Param("storeId") String storeId);

    @Query("""
            SELECT p FROM ProductEntity p
            WHERE p.storeId = :storeId AND p.availability IN ('available', 'out_of_stock')
            ORDER BY p.sortOrder ASC, p.name ASC
            """)
    List<ProductEntity> findVisibleForStore(@Param("storeId") String storeId);

    @Modifying
    @Query("""
            UPDATE ProductEntity p
            SET p.reservedQuantity = p.reservedQuantity + :qty, p.updatedAt = :now
            WHERE p.id = :productId
              AND p.storeId = :storeId
              AND p.availability = 'available'
              AND (p.stockQuantity - p.reservedQuantity) >= :qty
            """)
    int reserveStockAtomic(
            @Param("productId") String productId,
            @Param("storeId") String storeId,
            @Param("qty") int qty,
            @Param("now") Instant now
    );

    @Modifying
    @Query("""
            UPDATE ProductEntity p
            SET p.reservedQuantity = p.reservedQuantity - :qty, p.updatedAt = :now
            WHERE p.id = :productId
              AND p.storeId = :storeId
              AND p.reservedQuantity >= :qty
            """)
    int releaseStockAtomic(
            @Param("productId") String productId,
            @Param("storeId") String storeId,
            @Param("qty") int qty,
            @Param("now") Instant now
    );

    @Modifying
    @Query("""
            UPDATE ProductEntity p
            SET p.stockQuantity = p.stockQuantity - :qty,
                p.reservedQuantity = p.reservedQuantity - :qty,
                p.updatedAt = :now
            WHERE p.id = :productId
              AND p.storeId = :storeId
              AND p.reservedQuantity >= :qty
              AND p.stockQuantity >= :qty
            """)
    int commitStockAtomic(
            @Param("productId") String productId,
            @Param("storeId") String storeId,
            @Param("qty") int qty,
            @Param("now") Instant now
    );
}
