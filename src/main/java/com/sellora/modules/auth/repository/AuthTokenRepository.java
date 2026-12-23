package com.sellora.modules.auth.repository;

import com.sellora.modules.auth.domain.AuthTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface AuthTokenRepository extends JpaRepository<AuthTokenEntity, String> {

    Optional<AuthTokenEntity> findByTokenHashAndPurpose(String tokenHash, String purpose);

    @Modifying
    @Query("UPDATE AuthTokenEntity t SET t.usedAt = :now WHERE t.userId = :userId AND t.purpose = :purpose AND t.usedAt IS NULL")
    int invalidateUnusedByUserIdAndPurpose(
            @Param("userId") String userId,
            @Param("purpose") String purpose,
            @Param("now") Instant now
    );
}
