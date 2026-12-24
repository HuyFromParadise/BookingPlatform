package com.platform.resource.service;

import com.platform.common.enums.ResourceStatus;
import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.resource.entity.Resource;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
@Component
public class ResourcePolicy {

    public void validateNumericConstraints(Integer capacity, BigDecimal pricePerHour) {
        if (capacity == null || capacity <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Capacity must be greater than zero");
        }
        if (pricePerHour == null || pricePerHour.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Price cannot be negative");
        }
    }

    public void validateBookable(Resource resource) {
        if (resource.getStatus() != ResourceStatus.ACTIVE) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "Resource is not bookable in status: " + resource.getStatus()
            );
        }
        validateNumericConstraints(resource.getCapacity(), resource.getPricePerHour());
    }

    public void validateCanDelete(boolean hasBookingHistory) {
        if (hasBookingHistory) {
            throw new BusinessException(
                    ErrorCode.CONFLICT,
                    "Cannot delete a resource with booking history; set status to INACTIVE instead"
            );
        }
    }

    public PriceSnapshot snapshotPrice(Resource resource, Instant startTime, Instant endTime) {
        validateBookable(resource);
        long minutes = Duration.between(startTime, endTime).toMinutes();
        if (minutes <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Booking end time must be after start time");
        }
        BigDecimal unitPrice = resource.getPricePerHour();
        BigDecimal hours = BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        BigDecimal total = unitPrice.multiply(hours).setScale(2, RoundingMode.HALF_UP);
        return new PriceSnapshot(unitPrice, total);
    }

    public record PriceSnapshot(BigDecimal pricePerHourSnapshot, BigDecimal totalAmount) {}
}