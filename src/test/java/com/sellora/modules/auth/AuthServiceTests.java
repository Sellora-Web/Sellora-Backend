package com.sellora.modules.auth;

import com.sellora.common.ApiException;
import com.sellora.config.JwtProperties;
import com.sellora.config.JwtService;
import com.sellora.modules.auth.domain.AuthTokenEntity;
import com.sellora.modules.auth.domain.RefreshTokenEntity;
import com.sellora.modules.auth.dto.AuthDtos.EmailRequest;
import com.sellora.modules.auth.dto.AuthDtos.LoginRequest;
import com.sellora.modules.auth.dto.AuthDtos.RefreshTokenRequest;
import com.sellora.modules.auth.dto.AuthDtos.RegisterRequest;
import com.sellora.modules.auth.dto.AuthDtos.ResetPasswordRequest;
import com.sellora.modules.auth.repository.AuthTokenRepository;
import com.sellora.modules.auth.repository.RefreshTokenRepository;
import com.sellora.modules.auth.service.AuthService;
import com.sellora.modules.auth.service.EmailSender;
import com.sellora.modules.auth.service.TokenHasher;
import com.sellora.modules.user.domain.UserEntity;
import com.sellora.modules.user.domain.UserRoleEntity;
import com.sellora.modules.user.dto.UserDtos.UserProfileDto;
import com.sellora.modules.user.repository.UserRepository;
import com.sellora.modules.user.repository.UserRoleRepository;
import com.sellora.modules.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTests {

    @Mock UserRepository userRepository;
    @Mock UserRoleRepository userRoleRepository;
    @Mock RefreshTokenRepository refreshTokenRepository;
    @Mock AuthTokenRepository authTokenRepository;
    @Mock UserService userService;
    @Mock EmailSender emailSender;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        var props = new JwtProperties(
                "0123456789abcdef0123456789abcdef-test-secret",
                900,
                2592000,
                "sellora-api"
        );
        authService = new AuthService(
                userRepository,
                userRoleRepository,
                refreshTokenRepository,
                authTokenRepository,
                userService,
                new JwtService(props),
                props,
                passwordEncoder,
                emailSender
        );
    }

    @Test
    void registerAlwaysAssignsCustomerRoleAndHashesTokens() {
        when(userRepository.existsByEmailIgnoreCase("buyer@example.com")).thenReturn(false);
        when(userService.loadRoles(any())).thenReturn(List.of("CUSTOMER"));
        when(userService.toProfileDto(any())).thenAnswer(inv -> {
            UserEntity u = inv.getArgument(0);
            return new UserProfileDto(u.getId(), u.getEmail(), u.isEmailVerified(), u.getFullName(),
                    u.getPhone(), u.getAvatarUrl(), List.of("CUSTOMER"), List.of(), u.getStatus(), u.getCreatedAt());
        });

        var session = authService.register(
                new RegisterRequest("Buyer@Example.com", "Str0ngPass!", "Nguyen Minh", "0901234567"),
                "JUnit",
                "127.0.0.1"
        );

        assertEquals("Bearer", session.tokenType());
        assertEquals("buyer@example.com", session.user().email());
        assertFalse(session.user().emailVerified());

        var roleCaptor = ArgumentCaptor.forClass(UserRoleEntity.class);
        verify(userRoleRepository).save(roleCaptor.capture());
        assertEquals("CUSTOMER", roleCaptor.getValue().getRole());

        var refreshCaptor = ArgumentCaptor.forClass(RefreshTokenEntity.class);
        verify(refreshTokenRepository).save(refreshCaptor.capture());
        assertEquals(TokenHasher.sha256Hex(session.refreshToken()), refreshCaptor.getValue().getTokenHash());
        assertNotEquals(session.refreshToken(), refreshCaptor.getValue().getTokenHash());

        verify(emailSender).sendEmailVerification(eq("buyer@example.com"), eq("Nguyen Minh"), any());
    }

    @Test
    void registerDuplicateEmailThrowsConflict409() {
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);
        var ex = assertThrows(ApiException.class, () ->
                authService.register(new RegisterRequest("dup@example.com", "Str0ngPass!", "Dup", null), null, null));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void loginSuspendedUserThrowsForbidden403() {
        var user = new UserEntity("usr-1", "s@example.com", passwordEncoder.encode("Str0ngPass!"),
                "Suspended", null, true, "suspended", Instant.now());
        when(userRepository.findByEmailIgnoreCase("s@example.com")).thenReturn(Optional.of(user));

        var ex = assertThrows(ApiException.class, () ->
                authService.login(new LoginRequest("s@example.com", "Str0ngPass!"), null, null));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void refreshRotatesActiveTokenAndRejectsRevoked() {
        String rawOld = TokenHasher.generateOpaqueToken("rt");
        Instant now = Instant.now();
        var active = new RefreshTokenEntity("rt-1", "usr-1", TokenHasher.sha256Hex(rawOld),
                now.plusSeconds(3600), null, null, now);
        var user = new UserEntity("usr-1", "a@example.com", "hash", "Alice", null, true, "active", now);

        when(refreshTokenRepository.findByTokenHash(TokenHasher.sha256Hex(rawOld))).thenReturn(Optional.of(active));
        when(userRepository.findById("usr-1")).thenReturn(Optional.of(user));
        when(userService.loadRoles("usr-1")).thenReturn(List.of("CUSTOMER"));
        when(userService.toProfileDto(user)).thenReturn(new UserProfileDto(
                "usr-1", "a@example.com", true, "Alice", null, null, List.of("CUSTOMER"), List.of(), "active", now));

        var rotated = authService.refresh(new RefreshTokenRequest(rawOld), "JUnit", "127.0.0.1");
        assertNotNull(active.getRevokedAt());
        assertNotEquals(rawOld, rotated.refreshToken());

        var ex = assertThrows(ApiException.class, () ->
                authService.refresh(new RefreshTokenRequest(rawOld), "JUnit", "127.0.0.1"));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatus());
    }

    @Test
    void forgotPasswordDoesNotLeakUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("nobody@example.com")).thenReturn(Optional.empty());
        var res = authService.requestPasswordReset(new EmailRequest("nobody@example.com"));
        assertTrue(res.accepted());
        verifyNoInteractions(emailSender);
    }

    @Test
    void resetPasswordMarksTokenUsedAndRevokesAllSessions() {
        String rawToken = TokenHasher.generateOpaqueToken("atk");
        Instant now = Instant.now();
        var authToken = new AuthTokenEntity("atk-1", "usr-1", AuthTokenEntity.PURPOSE_PASSWORD_RESET,
                TokenHasher.sha256Hex(rawToken), now.plusSeconds(600), now);
        var user = new UserEntity("usr-1", "a@example.com", "old-hash", "Alice", null, true, "active", now);

        when(authTokenRepository.findByTokenHashAndPurpose(TokenHasher.sha256Hex(rawToken), AuthTokenEntity.PURPOSE_PASSWORD_RESET))
                .thenReturn(Optional.of(authToken));
        when(userRepository.findById("usr-1")).thenReturn(Optional.of(user));

        var res = authService.resetPassword(new ResetPasswordRequest(rawToken, "N3wStr0ngPass!"));
        assertTrue(res.accepted());
        assertNotNull(authToken.getUsedAt());
        assertTrue(passwordEncoder.matches("N3wStr0ngPass!", user.getPasswordHash()));
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq("usr-1"), any());
    }
}
