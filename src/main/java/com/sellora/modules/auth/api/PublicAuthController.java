package com.sellora.modules.auth.api;

import com.sellora.modules.auth.dto.AuthDtos.AcceptedMessageDto;
import com.sellora.modules.auth.dto.AuthDtos.AuthSessionDto;
import com.sellora.modules.auth.dto.AuthDtos.EmailRequest;
import com.sellora.modules.auth.dto.AuthDtos.LoginRequest;
import com.sellora.modules.auth.dto.AuthDtos.RefreshTokenRequest;
import com.sellora.modules.auth.dto.AuthDtos.RegisterRequest;
import com.sellora.modules.auth.dto.AuthDtos.ResetPasswordRequest;
import com.sellora.modules.auth.dto.AuthDtos.TokenRequest;
import com.sellora.modules.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/auth")
public class PublicAuthController {

    private final AuthService authService;

    public PublicAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthSessionDto register(@Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        return authService.register(request, http.getHeader(HttpHeaders.USER_AGENT), http.getRemoteAddr());
    }

    @PostMapping("/login")
    public AuthSessionDto login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return authService.login(request, http.getHeader(HttpHeaders.USER_AGENT), http.getRemoteAddr());
    }

    @PostMapping("/refresh")
    public AuthSessionDto refresh(@Valid @RequestBody RefreshTokenRequest request, HttpServletRequest http) {
        return authService.refresh(request, http.getHeader(HttpHeaders.USER_AGENT), http.getRemoteAddr());
    }

    @PostMapping("/verify-email")
    public AcceptedMessageDto verifyEmail(@Valid @RequestBody TokenRequest request) {
        return authService.verifyEmail(request);
    }

    @PostMapping("/resend-verification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AcceptedMessageDto resendVerification(@Valid @RequestBody EmailRequest request) {
        return authService.resendVerification(request);
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public AcceptedMessageDto forgotPassword(@Valid @RequestBody EmailRequest request) {
        return authService.requestPasswordReset(request);
    }

    @PostMapping("/reset-password")
    public AcceptedMessageDto resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return authService.resetPassword(request);
    }
}
