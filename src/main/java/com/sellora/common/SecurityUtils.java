package com.sellora.common;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    private SecurityUtils() {
    }

    public static String currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", "Authentication required.");
        }
        String userId = String.valueOf(auth.getPrincipal());
        if (userId.isBlank() || "anonymousUser".equals(userId)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", "Authentication required.");
        }
        return userId;
    }
}
