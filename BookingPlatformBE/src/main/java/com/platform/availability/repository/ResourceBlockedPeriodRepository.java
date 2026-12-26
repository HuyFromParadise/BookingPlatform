package com.platform.availability.repository;

import com.platform.availability.entity.ResourceBlockedPeriod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ResourceBlockedPeriodRepository extends JpaRepository<ResourceBlockedPeriod, UUID> {
    @Query("""
        SELECT b FROM ResourceBlockedPeriod b
        WHERE b.resource.id = :resourceId
        AND b.startTime < :endTime
        AND b.endTime > :startTime
        ORDER BY b.startTime ASC
        """)
    List<ResourceBlockedPeriod> findOverlapping(
            @Param("resourceId") UUID resourceId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );

    @Query("""
        SELECT DISTINCT b.resource.id
        FROM ResourceBlockedPeriod b
        WHERE b.resource.id IN :resourceIds
        AND b.startTime < :endTime
        AND b.endTime > :startTime
        """)
    Set<Long> findResourceIdsWithOverlaps(
            @Param("resourceIds")Collection<UUID> resourceIds,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );
}
