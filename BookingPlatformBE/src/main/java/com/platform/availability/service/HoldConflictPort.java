package com.platform.availability.service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface HoldConflictPort {
    List<BookingConflictPort.BusySlot> findOverlappingHolds(UUID resourceId, Instant start, Instant end);
    Set<UUID> findResourceIdsWithHolds(Collection<UUID> resourceIds, Instant start, Instant end);
}