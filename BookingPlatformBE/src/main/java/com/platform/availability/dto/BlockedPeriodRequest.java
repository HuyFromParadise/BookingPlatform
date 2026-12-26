package com.platform.availability.dto;

import java.time.Instant;

public record BlockedPeriodRequest(
        Instant startTime,
        Instant endTime,
        String reason
) {
}
