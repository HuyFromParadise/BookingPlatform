package com.platform.availability.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record OperatingHourRequest(
        DayOfWeek dayOfWeek,
        LocalTime openTime,
        LocalTime closeTime,
        Boolean isClosed
) {
}
