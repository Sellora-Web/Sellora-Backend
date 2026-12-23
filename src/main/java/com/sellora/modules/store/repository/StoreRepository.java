package com.sellora.modules.store.repository;

import com.sellora.modules.store.domain.StoreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface StoreRepository extends JpaRepository<StoreEntity, String>, JpaSpecificationExecutor<StoreEntity> {

    boolean existsBySlug(String slug);

    Optional<StoreEntity> findByIdAndStatus(String id, String status);

    List<StoreEntity> findByStatusOrderByCreatedAtDesc(String status);
}
