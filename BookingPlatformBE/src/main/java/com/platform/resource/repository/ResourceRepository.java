package com.platform.resource.repository;

import com.platform.common.enums.ResourceStatus;
import com.platform.resource.entity.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ResourceRepository extends JpaRepository<Resource, UUID> {

    @EntityGraph(attributePaths = {"location", "category"})
    Page<Resource> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"location", "category"})
    Page<Resource> findByStatus(ResourceStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"location", "category", "images", "resourceFacilities", "resourcesFacilities.facility"})
    Optional<Resource> findWithDetailsById(UUID id);
}
