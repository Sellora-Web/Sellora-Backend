package com.sellora.modules.catalog.repository;

import com.sellora.modules.catalog.domain.ModifierOptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ModifierOptionRepository extends JpaRepository<ModifierOptionEntity, String> {

    List<ModifierOptionEntity> findByModifierGroupIdInOrderBySortOrderAsc(List<String> groupIds);

    void deleteByModifierGroupIdIn(List<String> groupIds);
}
