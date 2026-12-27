package com.platform.resource.controller;

import com.platform.common.response.ApiResponse;
import com.platform.resource.dto.FacilityRequest;
import com.platform.resource.dto.FacilityResponse;
import com.platform.resource.service.FacilityService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class FacilityController {

    private final FacilityService facilityService;

    @GetMapping("/api/facilities")
    public ApiResponse<List<FacilityResponse>> list() {
        return ApiResponse.success(HttpStatus.OK.toString(), "Facilities fetched", facilityService.listAll());
    }

    @GetMapping("/api/facilities/{id}")
    public ApiResponse<FacilityResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(HttpStatus.OK.toString(), "Facility fetched", facilityService.getById(id));
    }

    @PostMapping("/api/manager/facilities")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<FacilityResponse> create(@Valid @RequestBody FacilityRequest request) {
        return ApiResponse.success(HttpStatus.CREATED.toString(), "Facility created", facilityService.create(request));
    }

    @PutMapping("/api/manager/facilities/{id}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<FacilityResponse> update(@PathVariable UUID id, @Valid @RequestBody FacilityRequest request) {
        return ApiResponse.success(HttpStatus.OK.toString(), "Facility updated", facilityService.update(id, request));
    }

}
