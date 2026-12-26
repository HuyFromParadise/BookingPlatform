package com.platform.availability.dto;

import java.time.Instant;

public record TimeIntervalDto(
        Instant start,
        Instant end,
        String status, // AVAILABLE, BOOKED, HOLD, MAINTENANCE, BLOCKED
        String reason
) {
}
