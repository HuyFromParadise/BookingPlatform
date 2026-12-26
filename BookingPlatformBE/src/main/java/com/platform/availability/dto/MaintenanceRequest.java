package com.platform.availability.dto;

import java.time.Instant;

public record MaintenanceRequest(
        Instant startTime,
        Instant endTime,
        String description
) {
}
