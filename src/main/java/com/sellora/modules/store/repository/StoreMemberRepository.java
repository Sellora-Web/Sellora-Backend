package com.sellora.modules.store.repository;

import com.sellora.modules.store.domain.StoreMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StoreMemberRepository extends JpaRepository<StoreMemberEntity, StoreMemberEntity.StoreMemberId> {

    Optional<StoreMemberEntity> findByStoreIdAndUserId(String storeId, String userId);

    boolean existsByStoreIdAndUserIdAndStatus(String storeId, String userId, String status);

    List<StoreMemberEntity> findByUserIdAndStatus(String userId, String status);
}
