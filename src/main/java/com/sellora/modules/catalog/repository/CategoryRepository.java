package com.sellora.modules.catalog.repository;

import com.sellora.modules.catalog.domain.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<CategoryEntity, String> {

    List<CategoryEntity> findByStoreIdOrderBySortOrderAscNameAsc(String storeId);

    List<CategoryEntity> findByStoreIdAndActiveTrueOrderBySortOrderAscNameAsc(String storeId);

    Optional<CategoryEntity> findByIdAndStoreId(String id, String storeId);
}
