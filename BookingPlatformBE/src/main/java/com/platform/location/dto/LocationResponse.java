package com.platform.location.dto;

import com.platform.common.enums.LocationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LocationResponse(
        UUID id,
        String name,
        String description,
        String address,
        String city,
        String country,
        BigDecimal latitude,
        BigDecimal longitude,
        String timezone,
        LocationStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
