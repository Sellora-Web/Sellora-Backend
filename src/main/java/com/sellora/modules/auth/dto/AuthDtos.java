package com.sellora.modules.auth.dto;

import com.sellora.modules.user.dto.UserDtos.UserProfileDto;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @NotBlank @Size(min = 1, max = 120) String fullName,
            @Size(max = 20) String phone
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }

    public record RefreshTokenRequest(
            @NotBlank @Size(min = 16) String refreshToken
    ) {
    }

    public record LogoutRequest(
            @Size(min = 16) String refreshToken,
            Boolean allSessions
    ) {
    }

    public record TokenRequest(
            @NotBlank @Size(min = 16) String token
    ) {
    }

    public record EmailRequest(
            @NotBlank @Email String email
    ) {
    }

    public record ResetPasswordRequest(
            @NotBlank @Size(min = 16) String token,
            @NotBlank @Size(min = 8, max = 128) String newPassword
    ) {
    }

    public record AuthSessionDto(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds,
            UserProfileDto user
    ) {
    }

    public record AcceptedMessageDto(
            boolean accepted,
            String message
    ) {
    }
}
