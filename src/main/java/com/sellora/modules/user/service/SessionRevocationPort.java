package com.sellora.modules.user.service;

/**
 * Port implemented by auth module to revoke active refresh tokens without creating a circular dependency.
 */
public interface SessionRevocationPort {
    void revokeAllForUser(String userId);
}
