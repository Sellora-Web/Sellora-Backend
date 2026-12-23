package com.sellora.modules.user.service;

import com.sellora.common.ApiException;
import com.sellora.common.ErrorResponse.FieldErrorItem;
import com.sellora.common.IdGenerator;
import com.sellora.modules.user.domain.MediaAssetEntity;
import com.sellora.modules.user.dto.MediaDtos.MediaPresignRequest;
import com.sellora.modules.user.dto.MediaDtos.MediaPresignResponse;
import com.sellora.modules.user.repository.MediaAssetRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class MediaService {
    private static final Duration PRESIGN_TTL = Duration.ofMinutes(10);
    private static final Map<String, String> EXT_BY_TYPE = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final MediaAssetRepository mediaAssetRepository;
    private final StoreMembershipReader storeMembershipReader;
    private final StoragePresignPort storagePresignPort;

    public MediaService(
            MediaAssetRepository mediaAssetRepository,
            StoreMembershipReader storeMembershipReader,
            StoragePresignPort storagePresignPort
    ) {
        this.mediaAssetRepository = mediaAssetRepository;
        this.storeMembershipReader = storeMembershipReader;
        this.storagePresignPort = storagePresignPort;
    }

    @Transactional
    public MediaPresignResponse createPresign(String userId, MediaPresignRequest req) {
        boolean isStorePurpose = !"avatar".equals(req.purpose());
        String storeId = req.storeId() != null && !req.storeId().isBlank() ? req.storeId().trim() : null;

        if (isStorePurpose) {
            if (storeId == null) {
                throw new ApiException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "store_id_required",
                        "storeId is required for store media uploads.",
                        List.of(new FieldErrorItem("storeId", "Required for " + req.purpose() + "."))
                );
            }
            if (!storeMembershipReader.hasActiveStoreAccess(userId, storeId)) {
                throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found.");
            }
        }

        String ext = EXT_BY_TYPE.get(req.contentType());
        String assetId = IdGenerator.nextId("med");
        String objectKey = isStorePurpose
                ? "stores/" + storeId + "/" + req.purpose() + "/" + assetId + "." + ext
                : "avatars/" + userId + "/" + assetId + "." + ext;

        var presign = storagePresignPort.createUploadUrl(objectKey, req.contentType(), req.sizeBytes(), PRESIGN_TTL);
        mediaAssetRepository.save(new MediaAssetEntity(
                assetId,
                userId,
                isStorePurpose ? storeId : null,
                req.purpose(),
                objectKey,
                presign.publicUrl(),
                req.contentType(),
                req.sizeBytes(),
                Instant.now()
        ));
        return new MediaPresignResponse(objectKey, presign.uploadUrl(), presign.publicUrl(), presign.expiresAt());
    }
}
