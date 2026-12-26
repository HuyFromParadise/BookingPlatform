package com.platform.availability.dto;

import com.platform.common.enums.UnavailabilityReason;

import java.time.LocalDate;
import java.util.List;

public record AvailabilityResponse(
        Long resourceId,
        LocalDate date,
        boolean available,
        UnavailabilityReason reason,
        List<TimeIntervalDto> busyIntervals,
        List<TimeIntervalDto> availableIntervals
) {}
