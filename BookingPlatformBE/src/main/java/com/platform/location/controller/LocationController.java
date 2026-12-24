package com.platform.location.controller;

import com.platform.common.enums.LocationStatus;
import com.platform.common.response.ApiResponse;
import com.platform.location.dto.CreateLocationRequest;
import com.platform.location.dto.LocationResponse;
import com.platform.location.dto.UpdateLocationRequest;
import com.platform.location.dto.UpdateLocationStatusRequest;
import com.platform.location.service.LocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class LocationController {
    private final LocationService locationService;

    @GetMapping("/api/locations")
    public ApiResponse<Page<LocationResponse>> list(
            @RequestParam(required = false) LocationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()), "Locations fetched", locationService.listLocations(status, pageable));
    }

    @GetMapping("/api/locations/{id}")
    public ApiResponse<LocationResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()), "Location details", locationService.getLocation(id));
    }

    @PostMapping("/api/admin/locations")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LocationResponse> create(@Valid @RequestBody CreateLocationRequest request) {
        LocationResponse created = locationService.createLocation(request);
        return ApiResponse.success(HttpStatus.CREATED.toString(), "Location created", created);
    }

    @PutMapping("/api/admin/locations/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<LocationResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateLocationRequest request
    ) {
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()), "Location updated", locationService.updateLocation(id, request));
    }

    @PatchMapping("/api/admin/locations/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<LocationResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateLocationStatusRequest request
    ) {
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()), "Location status updated", locationService.updateStatus(id, request.status()));
    }
}
