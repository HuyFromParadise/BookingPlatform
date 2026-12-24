package com.platform.location.repository;

import com.platform.location.entity.ManagerLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ManagerLocationRepository extends JpaRepository<ManagerLocation, ManagerLocation.ManagerLocationId> {

    boolean existsByIdUserIdAndIdLocationId(UUID idUserId, UUID idLocationId);
}
