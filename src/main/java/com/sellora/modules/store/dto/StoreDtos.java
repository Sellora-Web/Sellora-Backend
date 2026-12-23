package com.sellora.modules.store.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class StoreDtos {
    private StoreDtos() {
    }

    public record OpeningHourSlotDto(
            @Min(1) @Max(7) int dayOfWeek,
            @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$") String openTime,
            @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$") String closeTime,
            boolean closed
    ) {
    }

    public record ReplaceOpeningHoursRequest(
            @Size(max = 64) String timezone,
            @NotNull @Valid List<OpeningHourSlotDto> slots
    ) {
    }

    public record StoreOpeningHoursDto(
            String storeId,
            String timezone,
            boolean isOpenNow,
            boolean temporarilyClosed,
            List<OpeningHourSlotDto> slots
    ) {
    }

    public record StoreDto(
            String storeId,
            String name,
            String slug,
            String description,
            String publicPolicy,
            String logoUrl,
            String bannerUrl,
            String phone,
            String addressLine,
            double latitude,
            double longitude,
            Double distanceKm,
            BigDecimal maxDeliveryRadiusKm,
            long baseDeliveryFeeMinor,
            long perKmFeeMinor,
            long minOrderAmountMinor,
            String currency,
            String deliveryMode,
            String timezone,
            boolean temporarilyClosed,
            boolean isOpenNow,
            List<OpeningHourSlotDto> openingHours,
            String status,
            String statusReason,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record CreateStoreRequest(
            @NotBlank @Size(min = 2, max = 120) String name,
            @Size(max = 2000) String description,
            @Size(max = 2000) String publicPolicy,
            @Size(max = 1000) String logoUrl,
            @Size(max = 1000) String bannerUrl,
            @NotBlank @Size(min = 6, max = 20) String phone,
            @NotBlank @Size(min = 3, max = 300) String addressLine,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            @NotNull @DecimalMin("0.5") @DecimalMax("50.0") BigDecimal maxDeliveryRadiusKm,
            @NotNull @Min(0) Long baseDeliveryFeeMinor,
            @NotNull @Min(0) Long perKmFeeMinor,
            @NotNull @Min(0) Long minOrderAmountMinor,
            @Pattern(regexp = "^[A-Z]{3}$") String currency,
            @Pattern(regexp = "SELF_DELIVERY|THIRD_PARTY") String deliveryMode,
            @Size(max = 64) String timezone
    ) {
    }

    public record UpdateStoreRequest(
            @Size(min = 2, max = 120) String name,
            @Size(max = 2000) String description,
            @Size(max = 2000) String publicPolicy,
            @Size(max = 1000) String logoUrl,
            @Size(max = 1000) String bannerUrl,
            @Size(min = 6, max = 20) String phone,
            @Size(min = 3, max = 300) String addressLine,
            @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            @DecimalMin("0.5") @DecimalMax("50.0") BigDecimal maxDeliveryRadiusKm,
            @Min(0) Long baseDeliveryFeeMinor,
            @Min(0) Long perKmFeeMinor,
            @Min(0) Long minOrderAmountMinor,
            @Pattern(regexp = "SELF_DELIVERY|THIRD_PARTY") String deliveryMode,
            Boolean temporarilyClosed
    ) {
    }

    public record UpdateStoreStatusRequest(
            @NotBlank @Pattern(regexp = "active|suspended") String status,
            @Size(max = 500) String reason
    ) {
    }

    public record AssignStoreMemberRequest(
            @NotBlank String userId,
            @NotBlank @Pattern(regexp = "OWNER|MANAGER|STAFF") String memberRole,
            @Pattern(regexp = "active|inactive") String status
    ) {
    }
}
