package com.platform.availability.repository;

import com.platform.availability.entity.ResourceOperatingHour;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.Optional;
import java.util.UUID;

public interface ResourceOperatingHourRepository extends JpaRepository<ResourceOperatingHour, UUID> {
    Optional<ResourceOperatingHour> findByResourceIdAndDayOfWeek(UUID resourceId, DayOfWeek dayOfWeek);
}
