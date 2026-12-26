package com.platform.availability.service;

import com.platform.availability.dto.*;
import com.platform.availability.entity.ResourceBlockedPeriod;
import com.platform.availability.entity.ResourceMaintenance;
import com.platform.availability.entity.ResourceOperatingHour;
import com.platform.availability.repository.ResourceBlockedPeriodRepository;
import com.platform.availability.repository.ResourceMaintenanceRepository;
import com.platform.availability.repository.ResourceOperatingHourRepository;
import com.platform.common.enums.MaintenanceStatus;
import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.location.security.ManagerLocationGuard;
import com.platform.resource.entity.Resource;
import com.platform.resource.repository.ResourceRepository;
import com.platform.resource.service.ResourceAvailabilityPort;
import com.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AvailabilityService implements ResourceAvailabilityPort {

    private final ResourceRepository resourceRepository;
    private final ResourceOperatingHourRepository operatingHourRepository;
    private final ResourceBlockedPeriodRepository blockedPeriodRepository;
    private final ResourceMaintenanceRepository maintenanceRepository;
    private final AvailabilityValidationService validationService;
    private final ManagerLocationGuard managerLocationGuard;
    private final UserRepository userRepository;

    @Autowired(required = false)
    private BookingConflictPort bookingConflictPort;

    @Autowired(required = false)
    private HoldConflictPort holdConflictPort;

    @Transactional(readOnly = true)
    public AvailabilityResponse checkAvailability(UUID resourceId, LocalDate date, LocalTime startTime, LocalTime endTime) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found: " + resourceId));

        ZoneId zoneId = validationService.resolveZone(resource);
        Instant dayStart = date.atStartOfDay(zoneId).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(zoneId).toInstant();

        List<TimeIntervalDto> busy = collectBusyIntervals(resourceId, dayStart, dayEnd);
        List<TimeIntervalDto> availableSlots = computeFreeIntervals(dayStart, dayEnd, busy);

        LocalTime effectiveStart = (startTime != null) ? startTime : LocalTime.MIN;
        LocalTime effectiveEnd = (endTime != null) ? endTime : LocalTime.of(23, 59, 59);

        Instant reqStart = ZonedDateTime.of(date, effectiveStart, zoneId).toInstant();
        Instant reqEnd = (effectiveEnd.isBefore(effectiveStart))
                ? ZonedDateTime.of(date.plusDays(1), effectiveEnd, zoneId).toInstant()
                : ZonedDateTime.of(date, effectiveEnd, zoneId).toInstant();

        var check = validationService.validate(resource, date, effectiveStart, effectiveEnd, reqStart, reqEnd);

        return new AvailabilityResponse(
                resourceId,
                date,
                check.available(),
                check.reason(),
                busy,
                availableSlots
        );
    }

    @Transactional
    public ResourceOperatingHour upsertOperatingHour(UUID resourceId, OperatingHourRequest req, Authentication auth) {
        Resource resource = requireManagedResource(resourceId, auth);
        if (req.openTime() == null || req.closeTime() == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "openTime and closeTime are required");
        }
        ResourceOperatingHour entity = operatingHourRepository
                .findByResourceIdAndDayOfWeek(resourceId, req.dayOfWeek())
                .orElseGet(() -> ResourceOperatingHour.builder().resource(resource).dayOfWeek(req.dayOfWeek()).build());

        entity.setOpenTime(req.openTime());
        entity.setCloseTime(req.closeTime());
        entity.setIsClosed(Boolean.TRUE.equals(req.isClosed()));
        return operatingHourRepository.save(entity);
    }

    @Transactional
    public ResourceBlockedPeriod createBlockedPeriod(UUID resourceId, BlockedPeriodRequest req, Authentication auth) {
        Resource resource = requireManagedResource(resourceId, auth);
        validateRange(req.startTime(), req.endTime());

        ResourceBlockedPeriod block = ResourceBlockedPeriod.builder()
                .resource(resource)
                .startTime(req.startTime())
                .endTime(req.endTime())
                .reason(req.reason().trim())
                .createdBy(resolveUserId(auth))
                .build();
        return blockedPeriodRepository.save(block);
    }

    @Transactional
    public ResourceMaintenance createMaintenance(UUID resourceId, MaintenanceRequest req, Authentication auth) {
        Resource resource = requireManagedResource(resourceId, auth);
        validateRange(req.startTime(), req.endTime());

        ResourceMaintenance maintenance = ResourceMaintenance.builder()
                .resource(resource)
                .startTime(req.startTime())
                .endTime(req.endTime())
                .description(req.description())
                .status(MaintenanceStatus.SCHEDULED)
                .createdBy(resolveUserId(auth))
                .build();
        return maintenanceRepository.save(maintenance);
    }

    @Override
    public Set<UUID> findUnavailableResourceIds(Collection<UUID> candidateIds, Instant startTime, Instant endTime) {
        if (candidateIds == null || candidateIds.isEmpty()) {
            return Set.of();
        }
        Set<UUID> unavailable = new HashSet<>();
        unavailable.addAll(maintenanceRepository.findResourceIdsWithOverlaps(candidateIds, startTime, endTime));
        unavailable.addAll(blockedPeriodRepository.findResourceIdsWithOverlaps(candidateIds, startTime, endTime));
        if (bookingConflictPort != null) {
            unavailable.addAll(bookingConflictPort.findResourceIdsWithBookings(candidateIds, startTime, endTime));
        }
        if (holdConflictPort != null) {
            unavailable.addAll(holdConflictPort.findResourceIdsWithHolds(candidateIds, startTime, endTime));
        }
        return unavailable;
    }

    private Resource requireManagedResource(UUID resourceId, Authentication auth) {
        Resource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found: " + resourceId));
        managerLocationGuard.assertCanManageLocation(auth, resource.getLocation().getId());
        return resource;
    }

    private UUID resolveUserId(Authentication auth) {
        if (auth == null || auth.getName() == null) return null;
        return userRepository.findByEmail(auth.getName()).map(u -> u.getId()).orElse(null);
    }

    private void validateRange(Instant start, Instant end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "endTime must be after startTime");
        }
    }

    private List<TimeIntervalDto> collectBusyIntervals(UUID resourceId, Instant dayStart, Instant dayEnd) {
        List<TimeIntervalDto> busy = new ArrayList<>();

        maintenanceRepository.findOverlapping(resourceId, dayStart, dayEnd)
                .forEach(m -> busy.add(new TimeIntervalDto(m.getStartTime(), m.getEndTime(), "MAINTENANCE", m.getDescription())));

        blockedPeriodRepository.findOverlapping(resourceId, dayStart, dayEnd)
                .forEach(b -> busy.add(new TimeIntervalDto(b.getStartTime(), b.getEndTime(), "BLOCKED", b.getReason())));

        if (bookingConflictPort != null) {
            bookingConflictPort.findOverlappingBookings(resourceId, dayStart, dayEnd)
                    .forEach(s -> busy.add(new TimeIntervalDto(s.start(), s.end(), "BOOKED", s.reason())));
        }
        if (holdConflictPort != null) {
            holdConflictPort.findOverlappingHolds(resourceId, dayStart, dayEnd)
                    .forEach(s -> busy.add(new TimeIntervalDto(s.start(), s.end(), "HOLD", s.reason())));
        }

        busy.sort(Comparator.comparing(TimeIntervalDto::start));
        return busy;
    }

    private List<TimeIntervalDto> computeFreeIntervals(Instant dayStart, Instant dayEnd, List<TimeIntervalDto> busy) {
        List<TimeIntervalDto> free = new ArrayList<>();
        Instant cursor = dayStart;

        for (TimeIntervalDto slot : busy) {
            Instant s = slot.start().isBefore(dayStart) ? dayStart : slot.start();
            Instant e = slot.end().isAfter(dayEnd) ? dayEnd : slot.end();
            if (cursor.isBefore(s)) {
                free.add(new TimeIntervalDto(cursor, s, "AVAILABLE", null));
            }
            if (e.isAfter(cursor)) {
                cursor = e;
            }
        }
        if (cursor.isBefore(dayEnd)) {
            free.add(new TimeIntervalDto(cursor, dayEnd, "AVAILABLE", null));
        }
        return free;
    }

}
