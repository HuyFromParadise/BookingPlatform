package com.platform.availability.controller;

import com.platform.availability.dto.AvailabilityResponse;
import com.platform.availability.dto.BlockedPeriodRequest;
import com.platform.availability.dto.MaintenanceRequest;
import com.platform.availability.dto.OperatingHourRequest;
import com.platform.availability.entity.ResourceBlockedPeriod;
import com.platform.availability.entity.ResourceMaintenance;
import com.platform.availability.entity.ResourceOperatingHour;
import com.platform.availability.service.AvailabilityService;
import com.platform.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    @GetMapping("/api/resources/{id}/availability")
    public ApiResponse<AvailabilityResponse> getAvailability(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime
    ) {
        return ApiResponse.success(
                HttpStatus.OK.toString(),
                "Availability calculated",
                availabilityService.checkAvailability(id, date, startTime, endTime)
        );
    }

    @PostMapping("/api/manager/resources/{id}/operating-hours")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<ResourceOperatingHour> setOperatingHour(
            @PathVariable UUID id,
            @Valid @RequestBody OperatingHourRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(
                HttpStatus.CREATED.toString(),
                "Operating hours saved",
                availabilityService.upsertOperatingHour(id, request, authentication)
        );
    }

    @PostMapping("/api/manager/resources/{id}/blocked-periods")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<ResourceBlockedPeriod> createBlockedPeriod(
            @PathVariable UUID id,
            @Valid @RequestBody BlockedPeriodRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(
                HttpStatus.CREATED.toString(),
                "Blocked period created",
                availabilityService.createBlockedPeriod(id, request, authentication)
        );
    }

    @PostMapping("/api/manager/resources/{id}/maintenance")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<ResourceMaintenance> createMaintenance(
            @PathVariable UUID id,
            @Valid @RequestBody MaintenanceRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(
                HttpStatus.CREATED.toString(),
                "Maintenance scheduled",
                availabilityService.createMaintenance(id, request, authentication)
        );
    }
}