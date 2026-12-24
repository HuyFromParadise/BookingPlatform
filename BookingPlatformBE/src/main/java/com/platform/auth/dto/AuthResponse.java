package com.platform.auth.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        Instant accessTokenExpiresAt,
        UserSummaryResponse user
) {
    public record UserSummaryResponse(
            UUID id,
            String fullName,
            String email,
            Set<String> roles
    ) {}
}
