package com.sellora.modules.user.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class UserDtos {
    private UserDtos() {
    }

    public record StoreMembershipDto(
            String storeId,
            String storeName,
            String memberRole,
            String status
    ) {
    }

    public record UserProfileDto(
            String userId,
            String email,
            boolean emailVerified,
            String fullName,
            String phone,
            String avatarUrl,
            List<String> roles,
            List<StoreMembershipDto> storeMemberships,
            String status,
            Instant createdAt
    ) {
    }

    public record UpdateProfileRequest(
            @Size(min = 1, max = 120) String fullName,
            @Size(max = 20) String phone,
            @Size(max = 1000) String avatarUrl
    ) {
    }

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {
    }

    public record AdminCreateUserRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotBlank @Size(min = 1, max = 120) String fullName,
            @Size(max = 20) String phone,
            @NotEmpty Set<@Pattern(regexp = "ADMIN|SELLER|CUSTOMER") String> roles,
            Boolean emailVerified
    ) {
    }

    public record UpdateUserStatusRequest(
            @NotBlank @Pattern(regexp = "active|suspended") String status,
            @Size(max = 500) String reason
    ) {
    }

    public record AddressDto(
            String addressId,
            String label,
            String recipientName,
            String recipientPhone,
            String addressLine,
            double latitude,
            double longitude,
            boolean isDefault,
            Instant createdAt
    ) {
    }

    public record AddressListDto(List<AddressDto> items) {
    }

    public record CreateAddressRequest(
            @NotBlank @Size(min = 1, max = 60) String label,
            @NotBlank @Size(min = 1, max = 120) String recipientName,
            @NotBlank @Size(min = 6, max = 20) String recipientPhone,
            @NotBlank @Size(min = 3, max = 300) String addressLine,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            Boolean isDefault
    ) {
    }

    public record UpdateAddressRequest(
            @Size(min = 1, max = 60) String label,
            @Size(min = 1, max = 120) String recipientName,
            @Size(min = 6, max = 20) String recipientPhone,
            @Size(min = 3, max = 300) String addressLine,
            @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            Boolean isDefault
    ) {
    }
}
