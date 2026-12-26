package com.platform.resource.service;

import com.platform.common.enums.LocationStatus;
import com.platform.common.enums.ResourceStatus;
import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.location.entity.Location;
import com.platform.resource.entity.Resource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;

@Component
public class ResourcePolicy {

    private static final Pattern CURRENCY_PATTERN = Pattern.compile("^[A-Z]{3}$");
    private static final BigDecimal SECONDS_PER_HOUR = BigDecimal.valueOf(3600);

    public void validateNumericConstraints(Integer capacity, BigDecimal pricePerHour) {
        if (capacity == null || capacity <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Capacity must be greater than zero");
        }
        if (pricePerHour == null || pricePerHour.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Price cannot be negative");
        }
    }

    public void validateCurrency(String currency) {
        if (currency == null || !CURRENCY_PATTERN.matcher(currency).matches()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Currency must be a valid 3-letter ISO code");
        }
    }

    public void validateDurationConstraints(Integer minBookingMinutes, Integer maxBookingMinutes) {
        if (minBookingMinutes == null || minBookingMinutes <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Minimum booking duration must be greater than zero");
        }
        if (maxBookingMinutes != null && maxBookingMinutes < minBookingMinutes) {
            throw new BusinessException(
                    ErrorCode.BAD_REQUEST,
                    "Maximum booking duration must be greater than or equal to minimum booking duration"
            );
        }
    }

    public void validateLocationActive(Location location) {
        if (location == null || location.getStatus() != LocationStatus.ACTIVE) {
            String status = (location == null || location.getStatus() == null) ? "UNKNOWN" : location.getStatus().name();
            throw new BusinessException(ErrorCode.CONFLICT, "Location is not active (status: " + status + ")");
        }
    }

    public void validateBookable(Resource resource) {
        if (resource == null) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found");
        }
        validateLocationActive(resource.getLocation());
        if (resource.getStatus() != ResourceStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "Resource is not bookable in status: " + resource.getStatus()
            );
        }
        validateNumericConstraints(resource.getCapacity(), resource.getPricePerHour());
        validateCurrency(resource.getCurrency());
        validateDurationConstraints(resource.getMinBookingMinutes(), resource.getMaxBookingMinutes());
    }

    public void validateCanDelete(boolean hasBookingHistory) {
        if (hasBookingHistory) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "Cannot delete a resource with booking history; set status to INACTIVE instead"
            );
        }
    }

    public void validateCanChangeStatus(ResourceStatus current, ResourceStatus target, boolean hasActiveBookings) {
        if (target == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Target resource status is required");
        }
        if (current != target
                && (target == ResourceStatus.INACTIVE || target == ResourceStatus.MAINTENANCE)
                && hasActiveBookings) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "Cannot change resource status to " + target + " while it has active bookings"
            );
        }
    }

    public PriceSnapshot snapshotPrice(Resource resource, Instant startTime, Instant endTime) {
        validateBookable(resource);
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Booking end time must be after start time");
        }
        long seconds = Duration.between(startTime, endTime).toSeconds();
        if (seconds <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Booking end time must be after start time");
        }
        long minSeconds = resource.getMinBookingMinutes().longValue() * 60L;
        if (seconds < minSeconds) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Booking duration must be at least " + resource.getMinBookingMinutes() + " minutes"
            );
        }
        if (resource.getMaxBookingMinutes() != null) {
            long maxSeconds = resource.getMaxBookingMinutes().longValue() * 60L;
            if (seconds > maxSeconds) {
                throw new BusinessException(
                        ErrorCode.BUSINESS_RULE_VIOLATION,
                        "Booking duration must not exceed " + resource.getMaxBookingMinutes() + " minutes"
                );
            }
        }
        BigDecimal unitPrice = resource.getPricePerHour();
        BigDecimal hours = BigDecimal.valueOf(seconds).divide(SECONDS_PER_HOUR, 6, RoundingMode.HALF_UP);
        BigDecimal total = unitPrice.multiply(hours).setScale(2, RoundingMode.HALF_UP);
        return new PriceSnapshot(unitPrice, total, resource.getCurrency());
    }

    public record PriceSnapshot(BigDecimal pricePerHourSnapshot, BigDecimal totalAmount, String currency) {}
}
