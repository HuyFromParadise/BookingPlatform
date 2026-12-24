package com.platform.resource.repository;

import com.platform.resource.entity.Facility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FacilityRepository extends JpaRepository<Facility, UUID> {
    boolean existsByNameIgnoreCase(String name);
}
