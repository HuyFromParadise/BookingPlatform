package com.platform.availability.service;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface HoldConflictPort {
    List<BookingConflictPort.BusySlot> findOverlappingHolds(Long resourceId, Instant start, Instant end);
    Set<Long> findResourceIdsWithHolds(Collection<Long> resourceIds, Instant start, Instant end);
}