package com.platform.resource.dto;

import java.util.UUID;

public record ResourceImageResponse(
        UUID id,
        String imageUrl,
        Integer displayOrder
) {}