package com.platform.location.dto;

import com.platform.common.enums.LocationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateLocationStatusRequest(
        @NotNull LocationStatus status
) { }