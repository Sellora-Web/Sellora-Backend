package com.sellora.modules.user.service;

import java.time.Duration;
import java.time.Instant;

/**
 * Port for issuing short-lived presigned PUT URLs (swap mock adapter for Cloudflare R2 S3Presigner in prod).
 */
public interface StoragePresignPort {

    record PresignResult(String uploadUrl, String publicUrl, Instant expiresAt) {
    }

    PresignResult createUploadUrl(String objectKey, String contentType, long sizeBytes, Duration ttl);
}
