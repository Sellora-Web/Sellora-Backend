package com.sellora.modules.catalog.repository;

import com.sellora.modules.catalog.domain.ModifierGroupEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModifierGroupRepository extends JpaRepository<ModifierGroupEntity, String> {

    List<ModifierGroupEntity> findByIdInOrderBySortOrderAsc(List<String> ids);
}
