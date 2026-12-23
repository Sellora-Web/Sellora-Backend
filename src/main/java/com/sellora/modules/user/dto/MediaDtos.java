package com.sellora.modules.user.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;

public final class MediaDtos {
    private MediaDtos() {
    }

    public record MediaPresignRequest(
            @NotBlank @Pattern(regexp = "avatar|store_logo|store_banner|product_image") String purpose,
            String storeId,
            @NotBlank @Pattern(regexp = "image/jpeg|image/png|image/webp") String contentType,
            @NotNull @Min(1) @Max(5242880) Long sizeBytes
    ) {
    }

    public record MediaPresignResponse(
            String objectKey,
            String uploadUrl,
            String publicUrl,
            Instant expiresAt
    ) {
    }
}
