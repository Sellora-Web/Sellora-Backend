package com.sellora.modules.user.repository;

import com.sellora.modules.user.domain.UserAddressEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface UserAddressRepository extends JpaRepository<UserAddressEntity, String> {

    List<UserAddressEntity> findByUserIdOrderByIsDefaultDescCreatedAtDesc(String userId);

    Optional<UserAddressEntity> findByIdAndUserId(String id, String userId);

    @Modifying
    @Query("UPDATE UserAddressEntity a SET a.isDefault = false, a.updatedAt = :now WHERE a.userId = :userId AND a.isDefault = true")
    void clearDefaultForUser(@Param("userId") String userId, @Param("now") Instant now);
}
