package com.platform.availability.service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface BookingConflictPort {
    record BusySlot(Long resourceId, Instant start, Instant end, String reason) {}
    List<BusySlot> findOverlappingBookings(Long resourceId, Instant start, Instant end);
    Set<Long> findResourceIdsWithBookings(Collection<Long> resourceIds, Instant start, Instant end);
}