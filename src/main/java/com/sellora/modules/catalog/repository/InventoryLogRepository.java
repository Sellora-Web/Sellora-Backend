package com.sellora.modules.catalog.repository;

import com.sellora.modules.catalog.domain.InventoryLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryLogRepository extends JpaRepository<InventoryLogEntity, String> {

    boolean existsByProductIdAndReasonAndReferenceId(String productId, String reason, String referenceId);
}
