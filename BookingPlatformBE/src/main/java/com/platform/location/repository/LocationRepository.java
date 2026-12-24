package com.platform.location.repository;

import com.platform.common.enums.LocationStatus;
import com.platform.location.entity.Location;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface LocationRepository extends JpaRepository<Location, UUID> {
    Page<Location> findByStatus(LocationStatus status, Pageable pageable);
}
