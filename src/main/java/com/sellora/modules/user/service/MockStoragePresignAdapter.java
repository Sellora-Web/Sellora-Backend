package com.sellora.modules.user.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Local/dev presign adapter. Replace with Cloudflare R2 / S3Presigner implementation for production.
 */
@Component
public class MockStoragePresignAdapter implements StoragePresignPort {
    private static final Logger log = LoggerFactory.getLogger(MockStoragePresignAdapter.class);

    @Override
    public PresignResult createUploadUrl(String objectKey, String contentType, long sizeBytes, Duration ttl) {
        Instant expiresAt = Instant.now().plus(ttl);
        String uploadUrl = "https://r2-dev.sellora.local/upload/" + objectKey + "?expires=" + expiresAt.getEpochSecond();
        String publicUrl = "https://cdn-dev.sellora.local/" + objectKey;
        log.info("[DEV STORAGE] Presigned URL generated key={} type={} bytes={}", objectKey, contentType, sizeBytes);
        return new PresignResult(uploadUrl, publicUrl, expiresAt);
    }
}
