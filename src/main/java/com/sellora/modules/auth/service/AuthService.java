package com.sellora.modules.auth.service;

import com.sellora.common.ApiException;
import com.sellora.common.IdGenerator;
import com.sellora.config.JwtProperties;
import com.sellora.config.JwtService;
import com.sellora.modules.auth.domain.AuthTokenEntity;
import com.sellora.modules.auth.domain.RefreshTokenEntity;
import com.sellora.modules.auth.dto.AuthDtos.AcceptedMessageDto;
import com.sellora.modules.auth.dto.AuthDtos.AuthSessionDto;
import com.sellora.modules.auth.dto.AuthDtos.EmailRequest;
import com.sellora.modules.auth.dto.AuthDtos.LoginRequest;
import com.sellora.modules.auth.dto.AuthDtos.LogoutRequest;
import com.sellora.modules.auth.dto.AuthDtos.RefreshTokenRequest;
import com.sellora.modules.auth.dto.AuthDtos.RegisterRequest;
import com.sellora.modules.auth.dto.AuthDtos.ResetPasswordRequest;
import com.sellora.modules.auth.dto.AuthDtos.TokenRequest;
import com.sellora.modules.auth.repository.AuthTokenRepository;
import com.sellora.modules.auth.repository.RefreshTokenRepository;
import com.sellora.modules.user.domain.UserEntity;
import com.sellora.modules.user.domain.UserRoleEntity;
import com.sellora.modules.user.repository.UserRepository;
import com.sellora.modules.user.repository.UserRoleRepository;
import com.sellora.modules.user.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class AuthService {

    private static final Duration EMAIL_VERIFY_TTL = Duration.ofHours(24);
    private static final Duration PASSWORD_RESET_TTL = Duration.ofHours(1);
    private static final String GENERIC_ACCEPTED_MSG = "If the account exists, instructions have been sent.";

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuthTokenRepository authTokenRepository;
    private final UserService userService;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;
    private final EmailSender emailSender;

    public AuthService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuthTokenRepository authTokenRepository,
            UserService userService,
            JwtService jwtService,
            JwtProperties jwtProperties,
            PasswordEncoder passwordEncoder,
            EmailSender emailSender
    ) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.authTokenRepository = authTokenRepository;
        this.userService = userService;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
    }

    @Transactional
    public AuthSessionDto register(RegisterRequest request, String userAgent, String ipAddress) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "email_exists", "An account with this email already exists.");
        }

        Instant now = Instant.now();
        var user = new UserEntity(
                IdGenerator.nextId("usr"),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                trimOrNull(request.phone()),
                false,
                "active",
                now
        );
        userRepository.save(user);
        // Public registration always creates CUSTOMER accounts (B2B model: staff/seller provisioned by Admin).
        userRoleRepository.save(new UserRoleEntity(user.getId(), "CUSTOMER", now));

        String verifyToken = issueAuthToken(user.getId(), AuthTokenEntity.PURPOSE_EMAIL_VERIFY, EMAIL_VERIFY_TTL, now);
        emailSender.sendEmailVerification(user.getEmail(), user.getFullName(), verifyToken);

        return issueSession(user, userAgent, ipAddress, now);
    }

    @Transactional
    public AuthSessionDto login(LoginRequest request, String userAgent, String ipAddress) {
        String normalizedEmail = normalizeEmail(request.email());
        UserEntity user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "invalid_credentials", "Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_credentials", "Invalid email or password.");
        }
        if ("suspended".equals(user.getStatus())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "account_suspended", "Account is suspended.");
        }

        return issueSession(user, userAgent, ipAddress, Instant.now());
    }

    @Transactional
    public AuthSessionDto refresh(RefreshTokenRequest request, String userAgent, String ipAddress) {
        Instant now = Instant.now();
        String tokenHash = TokenHasher.sha256Hex(request.refreshToken());
        RefreshTokenEntity existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "invalid_refresh_token", "Invalid refresh token."));

        if (!existing.isActive(now)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "invalid_refresh_token", "Refresh token is expired or revoked.");
        }

        UserEntity user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "invalid_refresh_token", "User no longer exists."));
        if ("suspended".equals(user.getStatus())) {
            existing.revoke(now);
            throw new ApiException(HttpStatus.FORBIDDEN, "account_suspended", "Account is suspended.");
        }

        existing.revoke(now);
        return issueSession(user, userAgent, ipAddress, now);
    }

    @Transactional
    public void logout(String userId, LogoutRequest request) {
        Instant now = Instant.now();
        if (request != null && Boolean.TRUE.equals(request.allSessions())) {
            refreshTokenRepository.revokeAllActiveByUserId(userId, now);
            return;
        }
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            String hash = TokenHasher.sha256Hex(request.refreshToken());
            refreshTokenRepository.findByTokenHash(hash)
                    .filter(t -> t.getUserId().equals(userId) && t.getRevokedAt() == null)
                    .ifPresent(t -> t.revoke(now));
        }
    }

    @Transactional
    public AcceptedMessageDto verifyEmail(TokenRequest request) {
        Instant now = Instant.now();
        AuthTokenEntity authToken = authTokenRepository
                .findByTokenHashAndPurpose(TokenHasher.sha256Hex(request.token()), AuthTokenEntity.PURPOSE_EMAIL_VERIFY)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_token", "Verification token is invalid or expired."));
        if (!authToken.isUsable(now)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_token", "Verification token is invalid or expired.");
        }

        UserEntity user = userRepository.findById(authToken.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_token", "Verification token is invalid or expired."));
        user.markEmailVerified(now);
        authToken.markUsed(now);
        return new AcceptedMessageDto(true, "Email verified successfully.");
    }

    @Transactional
    public AcceptedMessageDto resendVerification(EmailRequest request) {
        Instant now = Instant.now();
        userRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .filter(u -> !u.isEmailVerified() && "active".equals(u.getStatus()))
                .ifPresent(user -> {
                    String token = issueAuthToken(user.getId(), AuthTokenEntity.PURPOSE_EMAIL_VERIFY, EMAIL_VERIFY_TTL, now);
                    emailSender.sendEmailVerification(user.getEmail(), user.getFullName(), token);
                });
        return new AcceptedMessageDto(true, GENERIC_ACCEPTED_MSG);
    }

    @Transactional
    public AcceptedMessageDto requestPasswordReset(EmailRequest request) {
        Instant now = Instant.now();
        userRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .filter(u -> "active".equals(u.getStatus()))
                .ifPresent(user -> {
                    String token = issueAuthToken(user.getId(), AuthTokenEntity.PURPOSE_PASSWORD_RESET, PASSWORD_RESET_TTL, now);
                    emailSender.sendPasswordReset(user.getEmail(), user.getFullName(), token);
                });
        return new AcceptedMessageDto(true, GENERIC_ACCEPTED_MSG);
    }

    @Transactional
    public AcceptedMessageDto resetPassword(ResetPasswordRequest request) {
        Instant now = Instant.now();
        AuthTokenEntity authToken = authTokenRepository
                .findByTokenHashAndPurpose(TokenHasher.sha256Hex(request.token()), AuthTokenEntity.PURPOSE_PASSWORD_RESET)
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_token", "Reset token is invalid or expired."));
        if (!authToken.isUsable(now)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_token", "Reset token is invalid or expired.");
        }

        UserEntity user = userRepository.findById(authToken.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_token", "Reset token is invalid or expired."));
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()), now);
        authToken.markUsed(now);
        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
        return new AcceptedMessageDto(true, "Password reset successfully.");
    }

    private AuthSessionDto issueSession(UserEntity user, String userAgent, String ipAddress, Instant now) {
        List<String> roles = userService.loadRoles(user.getId());
        String accessToken = jwtService.generateAccessToken(user.getId(), user.getEmail(), roles, user.isEmailVerified());
        String rawRefreshToken = TokenHasher.generateOpaqueToken("rt");

        var refreshEntity = new RefreshTokenEntity(
                IdGenerator.nextId("rt"),
                user.getId(),
                TokenHasher.sha256Hex(rawRefreshToken),
                now.plusSeconds(jwtProperties.refreshTtlSeconds()),
                trimAndLimit(userAgent, 255),
                trimAndLimit(ipAddress, 64),
                now
        );
        refreshTokenRepository.save(refreshEntity);

        return new AuthSessionDto(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtProperties.accessTtlSeconds(),
                userService.toProfileDto(user)
        );
    }

    private String issueAuthToken(String userId, String purpose, Duration ttl, Instant now) {
        authTokenRepository.invalidateUnusedByUserIdAndPurpose(userId, purpose, now);
        String rawToken = TokenHasher.generateOpaqueToken("atk");
        var entity = new AuthTokenEntity(
                IdGenerator.nextId("atk"),
                userId,
                purpose,
                TokenHasher.sha256Hex(rawToken),
                now.plus(ttl),
                now
        );
        authTokenRepository.save(entity);
        return rawToken;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String trimAndLimit(String value, int maxLen) {
        String trimmed = trimOrNull(value);
        if (trimmed == null) return null;
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }
}
