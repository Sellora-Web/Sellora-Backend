package com.sellora.modules.auth.api;

import com.sellora.common.SecurityUtils;
import com.sellora.modules.auth.dto.AuthDtos.LogoutRequest;
import com.sellora.modules.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shared/auth")
public class SharedAuthController {

    private final AuthService authService;

    public SharedAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody(required = false) LogoutRequest request) {
        authService.logout(SecurityUtils.currentUserId(), request);
    }
}
