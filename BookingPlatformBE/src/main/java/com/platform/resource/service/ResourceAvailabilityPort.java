package com.platform.resource.service;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public interface ResourceAvailabilityPort {
    Set<UUID> findUnavailableResourceIds(Collection<UUID> candidateIds, Instant startTime, Instant endTime);
}
