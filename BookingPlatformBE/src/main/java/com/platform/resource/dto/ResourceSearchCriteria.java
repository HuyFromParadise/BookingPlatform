package com.platform.resource.dto;

import com.platform.common.enums.ResourceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ResourceSearchCriteria(
        UUID locationId,
        UUID categoryId,
        String keyword,
        Integer minCapacity,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        Set<UUID> facilityIds,
        Boolean approvalRequired,
        ResourceStatus status,
        Instant startTime,
        Instant endTime
) {}