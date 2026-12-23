package com.sellora.modules.user.repository;

import com.sellora.modules.user.domain.MediaAssetEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MediaAssetRepository extends JpaRepository<MediaAssetEntity, String> {
}
