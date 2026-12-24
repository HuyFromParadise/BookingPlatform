package com.platform.resource.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResourceImageRequest(
        @NotBlank @Size(max = 500) String imageUrl,
        @Min(0) Integer displayOrder
) {}