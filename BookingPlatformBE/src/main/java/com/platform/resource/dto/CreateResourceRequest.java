package com.platform.resource.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CreateResourceRequest(
        @NotNull UUID locationId,
        @NotNull UUID categoryId,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 4000) String description,
        @NotNull @Min(1) Integer capacity,
        @NotNull @DecimalMin("0.00") BigDecimal pricePerHour,
        Boolean approvalRequired,
        Set<Long> facilityIds,
        List<ResourceImageRequest> images
) {}
