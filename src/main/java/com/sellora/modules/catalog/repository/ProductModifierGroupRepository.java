package com.sellora.modules.catalog.repository;

import com.sellora.modules.catalog.domain.ProductModifierGroupEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductModifierGroupRepository
        extends JpaRepository<ProductModifierGroupEntity, ProductModifierGroupEntity.ProductModifierGroupId> {

    List<ProductModifierGroupEntity> findByProductIdOrderBySortOrderAsc(String productId);

    void deleteByProductId(String productId);
}
