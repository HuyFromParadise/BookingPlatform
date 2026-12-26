package com.platform.availability.repository;

import com.platform.availability.entity.ResourceMaintenance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ResourceMaintenanceRepository extends JpaRepository<ResourceMaintenance, UUID> {
    @Query("SELECT rm FROM ResourceMaintenance rm WHERE rm.resource.id = :resourceId AND rm.status IN ('SCHEDULED', 'IN_PRGRESS') AND rm.startTime < :endTime AND rm.endTime > :startTime")
    List<ResourceMaintenance> findOverlapping(@Param("resourceId") UUID resourceId, @Param("startTime") Instant startTime, @Param("endTime") Instant endTime);

    @Query("""
    SELECT DISTINCT rm.resource.id FROM ResourceMaintenance rm
    WHERE rm.resource.id IN :resourceIds
    AND rm.status IN ('SCHEDULED', 'IN_PRGRESS') 
    AND rm.startTime < :endTime 
    AND rm.endTime > :startTime
""")
    Set<UUID> findResourceIdsWithOverlaps(
            @Param("resourceIds") Collection<UUID> resourceIds,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime
    );
}
