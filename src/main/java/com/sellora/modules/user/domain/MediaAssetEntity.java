package com.sellora.modules.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "media_assets")
public class MediaAssetEntity {

    @Id
    @Column(name = "id", length = 64, nullable = false)
    private String id;

    @Column(name = "owner_user_id", length = 64, nullable = false)
    private String ownerUserId;

    @Column(name = "store_id", length = 64)
    private String storeId;

    @Column(name = "purpose", length = 32, nullable = false)
    private String purpose;

    @Column(name = "object_key", length = 500, nullable = false, unique = true)
    private String objectKey;

    @Column(name = "public_url", columnDefinition = "TEXT", nullable = false)
    private String publicUrl;

    @Column(name = "content_type", length = 64, nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected MediaAssetEntity() {
    }

    public MediaAssetEntity(
            String id,
            String ownerUserId,
            String storeId,
            String purpose,
            String objectKey,
            String publicUrl,
            String contentType,
            long sizeBytes,
            Instant createdAt
    ) {
        this.id = id;
        this.ownerUserId = ownerUserId;
        this.storeId = storeId;
        this.purpose = purpose;
        this.objectKey = objectKey;
        this.publicUrl = publicUrl;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getOwnerUserId() { return ownerUserId; }
    public String getStoreId() { return storeId; }
    public String getPurpose() { return purpose; }
    public String getObjectKey() { return objectKey; }
    public String getPublicUrl() { return publicUrl; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
    public Instant getCreatedAt() { return createdAt; }
}
