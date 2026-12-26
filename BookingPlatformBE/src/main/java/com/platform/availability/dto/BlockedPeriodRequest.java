package com.platform.availability.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record BlockedPeriodRequest(
        DayOfWeek dayOfWeek,
        LocalTime openTime,
        LocalTime closeTime,
        Boolean isClosed
) {
}
