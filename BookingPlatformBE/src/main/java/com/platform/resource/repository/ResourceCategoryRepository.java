package com.platform.resource.repository;

import com.platform.resource.entity.ResourceCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ResourceCategoryRepository extends JpaRepository<ResourceCategory, UUID> {
    boolean existsByNameIgnoreCase(String name);
}
