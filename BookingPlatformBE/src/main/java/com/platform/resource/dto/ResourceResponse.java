package com.platform.resource.dto;

import com.platform.common.enums.ResourceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record ResourceResponse(
        UUID id,
        UUID locationId,
        String locationName,
        UUID categoryId,
        String categoryName,
        String name,
        String description,
        Integer capacity,
        BigDecimal pricePerHour,
        String currency,
        Integer minBookingMinutes,
        Integer maxBookingMinutes,
        ResourceStatus status,
        Boolean approvalRequired,
        Set<FacilityResponse> facilities,
        List<ResourceImageResponse> images,
        Instant createdAt,
        Instant updatedAt
) {}