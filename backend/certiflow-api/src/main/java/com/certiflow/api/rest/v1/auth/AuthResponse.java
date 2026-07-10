package com.certiflow.api.rest.v1.auth;

import java.util.List;

public record AuthResponse(
    String token,
    String tokenType,
    long expiresIn,
    UserInfo user
) {
    public AuthResponse(String token, long expiresIn, UserInfo user) {
        this(token, "Bearer", expiresIn, user);
    }

    public record UserInfo(
        String id,
        String email,
        String displayName,
        String tenantId,
        String supplierId,
        List<String> roles
    ) {}
}
