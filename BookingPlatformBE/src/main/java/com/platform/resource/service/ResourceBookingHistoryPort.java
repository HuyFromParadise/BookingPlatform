package com.platform.resource.service;

import java.util.UUID;

public interface ResourceBookingHistoryPort {
    boolean existsBookingHistoryForResource(UUID resourceId);
}
