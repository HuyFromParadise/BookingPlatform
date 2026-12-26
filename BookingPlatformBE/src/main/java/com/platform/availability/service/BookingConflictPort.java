package com.platform.availability.service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface BookingConflictPort {
    record BusySlot(UUID resourceId, Instant start, Instant end, String reason) {}
    List<BusySlot> findOverlappingBookings(UUID resourceId, Instant start, Instant end);
    Set<UUID> findResourceIdsWithBookings(Collection<UUID> resourceIds, Instant start, Instant end);
}