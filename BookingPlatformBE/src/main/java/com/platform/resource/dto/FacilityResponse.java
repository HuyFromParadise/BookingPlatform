package com.platform.resource.dto;

import java.time.Instant;
import java.util.UUID;

public record FacilityResponse(
        UUID id,
        String name,
        String description,
        Instant createdAt,
        Instant updatedAt
) {}
