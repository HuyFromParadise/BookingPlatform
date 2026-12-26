package com.platform.resource.controller;

import com.platform.common.enums.ResourceStatus;
import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.common.response.ApiResponse;
import com.platform.resource.dto.*;
import com.platform.resource.service.ResourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ResourceController {

    private static final int MAX_PAGE_SIZE = 100;

    private final ResourceService resourceService;

    @GetMapping("/api/resources")
    public ApiResponse<Page<ResourceResponse>> search(
            @RequestParam(required = false) UUID locationId,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer minCapacity,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Set<UUID> facilityIds,
            @RequestParam(required = false) Boolean approvalRequired,
            @RequestParam(required = false) ResourceStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant startTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        if (page < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "page must be greater than or equal to 0");
        }
        if (size <= 0 || size > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "size must be between 1 and " + MAX_PAGE_SIZE);
        }
        ResourceSearchCriteria criteria = new ResourceSearchCriteria(
                locationId, categoryId, keyword, minCapacity, minPrice, maxPrice, facilityIds, approvalRequired, status, startTime, endTime
        );
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return ApiResponse.success(HttpStatus.OK.toString(), "Resources fetched", resourceService.search(criteria, pageable));
    }

    @GetMapping("/api/resources/{id}")
    public ApiResponse<ResourceResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(HttpStatus.OK.toString(), "Resource details", resourceService.getById(id));
    }

    @PostMapping("/api/manager/resources")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<ResourceResponse> create(
            @Valid @RequestBody CreateResourceRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(HttpStatus.CREATED.toString(), "Resource created", resourceService.create(request, authentication));
    }

    @RequestMapping(value = "/api/manager/resources/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<ResourceResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateResourceRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(HttpStatus.OK.toString(), "Resource updated", resourceService.update(id, request, authentication));
    }

    @PatchMapping("/api/manager/resources/{id}/status")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<ResourceResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateResourceStatusRequest request,
            Authentication authentication
    ) {
        return ApiResponse.success(HttpStatus.OK.toString(), "Resource status updated", resourceService.updateStatus(id, request.status(), authentication));
    }

    @DeleteMapping("/api/manager/resources/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    public ApiResponse<Void> delete(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        resourceService.delete(id, authentication);
        return ApiResponse.success(HttpStatus.OK.toString(), "Resource deleted", null);
    }
}
