package com.platform.resource.dto;

import jakarta.validation.Valid;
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
        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter ISO code") String currency,
        @Min(1) Integer minBookingMinutes,
        @Min(1) Integer maxBookingMinutes,
        Boolean approvalRequired,
        Set<UUID> facilityIds,
        @Valid List<ResourceImageRequest> images
) {}
