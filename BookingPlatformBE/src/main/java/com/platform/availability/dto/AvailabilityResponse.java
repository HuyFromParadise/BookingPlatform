package com.platform.availability.dto;

import com.platform.common.enums.UnavailabilityReason;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AvailabilityResponse(
        UUID resourceId,
        LocalDate date,
        boolean available,
        UnavailabilityReason reason,
        List<TimeIntervalDto> busyIntervals,
        List<TimeIntervalDto> availableIntervals
) {}
