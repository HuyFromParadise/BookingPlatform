package com.platform.resource.dto;

import com.platform.common.enums.ResourceStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateResourceStatusRequest(
        @NotNull ResourceStatus status
) {}
