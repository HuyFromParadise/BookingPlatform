package com.platform.availability.service;

import com.platform.availability.entity.ResourceOperatingHour;
import com.platform.availability.repository.ResourceBlockedPeriodRepository;
import com.platform.availability.repository.ResourceMaintenanceRepository;
import com.platform.availability.repository.ResourceOperatingHourRepository;
import com.platform.common.enums.LocationStatus;
import com.platform.common.enums.ResourceStatus;
import com.platform.common.enums.UnavailabilityReason;
import com.platform.resource.entity.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.*;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AvailabilityValidationService {
    private final ResourceOperatingHourRepository operatingHourRepository;
    private final ResourceBlockedPeriodRepository blockedPeriodRepository;
    private final ResourceMaintenanceRepository maintenanceRepository;

    @Autowired(required = false)
    private BookingConflictPort bookingConflictPort;

    @Autowired(required = false)
    private HoldConflictPort holdConflictPort;

    public record IntervalCheckResult(boolean available, UnavailabilityReason reason){
        public static IntervalCheckResult ok(){
            return new IntervalCheckResult(true, null);
        }

        public static IntervalCheckResult fail(UnavailabilityReason reason){
            return new IntervalCheckResult(false, reason);
        }
    }

    public ZoneId resolveZone(Resource resource){
        return ZoneId.of(resource.getLocation().getTimezone());
    }

    public IntervalCheckResult validate(
            Resource resource,
            LocalDate date,
            LocalTime startLocal,
            LocalTime endLocal,
            Instant requestStart,
            Instant requestEnd
    ){
        if (resource.getLocation() == null || resource.getLocation().getStatus() != LocationStatus.ACTIVE
                || resource.getStatus() != ResourceStatus.ACTIVE) {
            return IntervalCheckResult.fail(UnavailabilityReason.RESOURCE_INACTIVE);
        }

        if (requestStart == null || requestEnd == null || !requestStart.isBefore(requestEnd)) {
            return IntervalCheckResult.fail(UnavailabilityReason.INVALID_DURATION);
        }

        long minutes = Duration.between(requestStart, requestEnd).toMinutes();
        int minMinutes = resource.getMinBookingMinutes() != null ? resource.getMinBookingMinutes() : 30;
        if (minutes < minMinutes) {
            return IntervalCheckResult.fail(UnavailabilityReason.INVALID_DURATION);
        }
        if (resource.getMaxBookingMinutes() != null && minutes > resource.getMaxBookingMinutes()) {
            return IntervalCheckResult.fail(UnavailabilityReason.INVALID_DURATION);
        }

        ZoneId zoneId = resolveZone(resource);
        Optional<ResourceOperatingHour> ohOpt = operatingHourRepository.findByResourceIdAndDayOfWeek(resource.getId(), date.getDayOfWeek());

        if(ohOpt.isEmpty() || Boolean.TRUE.equals(ohOpt.get().getIsClosed())){
            return IntervalCheckResult.fail(UnavailabilityReason.OUTSIDE_OPERATING_HOURS);
        }

        ResourceOperatingHour oh = ohOpt.get();
        if(!isWithinOperatingHours(date, startLocal, endLocal, oh, zoneId)){
            return IntervalCheckResult.fail(UnavailabilityReason.OUTSIDE_OPERATING_HOURS);
        }

        if(!maintenanceRepository.findOverlapping(resource.getId(), requestStart, requestEnd).isEmpty()){
            return IntervalCheckResult.fail(UnavailabilityReason.MAINTENANCE_CONFLICT);
        }

        if(!blockedPeriodRepository.findOverlapping(resource.getId(), requestStart, requestEnd).isEmpty()){
            return IntervalCheckResult.fail(UnavailabilityReason.BLOCKED_PERIOD_CONFLICT);
        }

        if(bookingConflictPort != null &&
            !bookingConflictPort.findOverlappingBookings(resource.getId(), requestStart, requestEnd).isEmpty()
        ){
            return IntervalCheckResult.fail(UnavailabilityReason.BOOKING_CONFLICT);
        }

        if(holdConflictPort != null &&
            !holdConflictPort.findOverlappingHolds(resource.getId(), requestStart, requestEnd).isEmpty()
        ){
            return IntervalCheckResult.fail(UnavailabilityReason.HOLD_CONFLICT);
        }

        return IntervalCheckResult.ok();
    }

    private boolean isWithinOperatingHours(
            LocalDate date,
            LocalTime startLocal,
            LocalTime endLocal,
            ResourceOperatingHour oh,
            ZoneId zoneId
    ) {
        LocalTime open = oh.getOpenTime();
        LocalTime close = oh.getCloseTime();

        // Standard same-day window [open, close)
        if (close.isAfter(open)) {
            return !endLocal.isAfter(close) && !startLocal.isBefore(open) && endLocal.isAfter(startLocal);
        }

        // Cross-midnight window (e.g., 20:00 -> 02:00 next day)
        Instant windowStart = ZonedDateTime.of(date, open, zoneId).toInstant();
        Instant windowEnd = ZonedDateTime.of(date.plusDays(1), close, zoneId).toInstant();
        Instant reqStart = ZonedDateTime.of(date, startLocal, zoneId).toInstant();
        Instant reqEnd = (endLocal.isBefore(startLocal) || endLocal.equals(LocalTime.MIDNIGHT))
                ? ZonedDateTime.of(date.plusDays(1), endLocal, zoneId).toInstant()
                : ZonedDateTime.of(date, endLocal, zoneId).toInstant();

        return !reqStart.isBefore(windowStart) && !reqEnd.isAfter(windowEnd) && reqStart.isBefore(reqEnd);
    }

    public static boolean overlaps(Instant aStart, Instant aEnd, Instant bStart, Instant bEnd) {
        return aStart.isBefore(bEnd) && aEnd.isAfter(bStart);
    }
}
