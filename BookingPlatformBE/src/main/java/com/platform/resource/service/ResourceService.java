package com.platform.resource.service;

import com.platform.common.enums.ResourceStatus;
import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.location.entity.Location;
import com.platform.location.repository.LocationRepository;
import com.platform.location.security.ManagerLocationGuard;
import com.platform.resource.dto.*;
import com.platform.resource.entity.*;
import com.platform.resource.mapper.ResourceMapper;
import com.platform.resource.repository.FacilityRepository;
import com.platform.resource.repository.ResourceCategoryRepository;
import com.platform.resource.repository.ResourceRepository;
import com.platform.resource.repository.ResourceSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ResourceService {

    private static final String DEFAULT_CURRENCY = "USD";
    private static final int DEFAULT_MIN_BOOKING_MINUTES = 30;

    private final ResourceRepository resourceRepository;
    private final LocationRepository locationRepository;
    private final ResourceCategoryRepository categoryRepository;
    private final FacilityRepository facilityRepository;
    private final ResourceMapper resourceMapper;
    private final ResourcePolicy resourcePolicy;
    private final ManagerLocationGuard managerLocationGuard;

    @Autowired(required = false)
    private ResourceBookingHistoryPort bookingHistoryPort;

    @Autowired(required = false)
    private ResourceAvailabilityPort availabilityPort;

    @Transactional
    public ResourceResponse create(CreateResourceRequest request, Authentication authentication) {
        resourcePolicy.validateNumericConstraints(request.capacity(), request.pricePerHour());

        String currency = request.currency() != null ? request.currency().trim().toUpperCase(Locale.ROOT) : DEFAULT_CURRENCY;
        Integer minBookingMinutes = request.minBookingMinutes() != null ? request.minBookingMinutes() : DEFAULT_MIN_BOOKING_MINUTES;
        resourcePolicy.validateCurrency(currency);
        resourcePolicy.validateDurationConstraints(minBookingMinutes, request.maxBookingMinutes());

        Location location = locationRepository.findById(request.locationId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Location not found: " + request.locationId()));

        managerLocationGuard.assertCanManageLocation(authentication, location.getId());
        resourcePolicy.validateLocationActive(location);

        ResourceCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Category not found: " + request.categoryId()));

        Resource resource = resourceMapper.toEntity(request);
        resource.setLocation(location);
        resource.setCategory(category);
        resource.setName(request.name().trim());
        resource.setCurrency(currency);
        resource.setMinBookingMinutes(minBookingMinutes);
        resource.setMaxBookingMinutes(request.maxBookingMinutes());
        resource.setStatus(ResourceStatus.ACTIVE);
        resource.setApprovalRequired(Boolean.TRUE.equals(request.approvalRequired()));

        Resource saved = resourceRepository.saveAndFlush(resource);
        syncFacilities(saved, request.facilityIds());
        syncImages(saved, request.images());

        Resource persisted = resourceRepository.save(saved);
        return resourceMapper.toResponse(persisted);
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> search(ResourceSearchCriteria criteria, Pageable pageable) {
        validateSearchCriteria(criteria);

        Specification<Resource> spec = ResourceSpecifications.fromCriteria(criteria);

        if (criteria.startTime() != null && availabilityPort != null) {
            List<UUID> candidateIds = resourceRepository.findAll(spec).stream()
                    .map(Resource::getId)
                    .toList();
            if (candidateIds.isEmpty()) {
                return Page.empty(pageable);
            }
            Set<UUID> unavailableIds = availabilityPort.findUnavailableResourceIds(
                    candidateIds, criteria.startTime(), criteria.endTime()
            );
            spec = spec.and(ResourceSpecifications.excludeIds(unavailableIds));
        }

        return resourceRepository.findAll(spec, pageable).map(resourceMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ResourceResponse getById(UUID id) {
        Resource resource = resourceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found: " + id));
        return resourceMapper.toResponse(resource);
    }

    @Transactional
    public ResourceResponse update(UUID id, UpdateResourceRequest request, Authentication authentication) {
        resourcePolicy.validateNumericConstraints(request.capacity(), request.pricePerHour());

        Resource resource = resourceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found: " + id));

        managerLocationGuard.assertCanManageLocation(authentication, resource.getLocation().getId());

        String currency = request.currency() != null
                ? request.currency().trim().toUpperCase(Locale.ROOT)
                : resource.getCurrency();
        Integer minBookingMinutes = request.minBookingMinutes() != null
                ? request.minBookingMinutes()
                : resource.getMinBookingMinutes();
        Integer maxBookingMinutes = request.maxBookingMinutes() != null
                ? request.maxBookingMinutes()
                : resource.getMaxBookingMinutes();
        resourcePolicy.validateCurrency(currency);
        resourcePolicy.validateDurationConstraints(minBookingMinutes, maxBookingMinutes);

        ResourceCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Category not found: " + request.categoryId()));

        resourceMapper.updateEntity(request, resource);
        resource.setCategory(category);
        resource.setName(request.name().trim());
        resource.setCurrency(currency);
        resource.setMinBookingMinutes(minBookingMinutes);
        resource.setMaxBookingMinutes(maxBookingMinutes);
        if (request.approvalRequired() != null) {
            resource.setApprovalRequired(request.approvalRequired());
        }

        syncFacilities(resource, request.facilityIds());
        syncImages(resource, request.images());

        return resourceMapper.toResponse(resourceRepository.save(resource));
    }

    @Transactional
    public ResourceResponse updateStatus(UUID id, ResourceStatus status, Authentication authentication) {
        Resource resource = resourceRepository.findWithDetailsById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found: " + id));

        managerLocationGuard.assertCanManageLocation(authentication, resource.getLocation().getId());

        boolean hasActiveBookings = bookingHistoryPort != null && bookingHistoryPort.hasActiveBookingsForResource(id);
        resourcePolicy.validateCanChangeStatus(resource.getStatus(), status, hasActiveBookings);

        resource.setStatus(status);
        return resourceMapper.toResponse(resourceRepository.save(resource));
    }

    @Transactional
    public void delete(UUID id, Authentication authentication) {
        Resource resource = resourceRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Resource not found: " + id));

        managerLocationGuard.assertCanManageLocation(authentication, resource.getLocation().getId());

        boolean hasHistory = bookingHistoryPort != null && bookingHistoryPort.existsBookingHistoryForResource(id);
        resourcePolicy.validateCanDelete(hasHistory);

        resourceRepository.delete(resource);
    }

    private void validateSearchCriteria(ResourceSearchCriteria criteria) {
        if ((criteria.startTime() == null) != (criteria.endTime() == null)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Both startTime and endTime must be provided together");
        }
        if (criteria.startTime() != null && !criteria.startTime().isBefore(criteria.endTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "startTime must be before endTime");
        }
        if (criteria.minCapacity() != null && criteria.minCapacity() <= 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "minCapacity must be greater than zero");
        }
        if (criteria.minPrice() != null && criteria.minPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "minPrice cannot be negative");
        }
        if (criteria.maxPrice() != null && criteria.maxPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "maxPrice cannot be negative");
        }
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "minPrice cannot be greater than maxPrice");
        }
    }

    private void syncFacilities(Resource resource, Set<UUID> requestedFacilityIds) {
        Set<UUID> targetIds = (requestedFacilityIds == null) ? Collections.emptySet() : requestedFacilityIds;

        // Remove links that are no longer requested (avoids composite PK insert-before-delete collision)
        resource.getResourceFacilities().removeIf(link -> !targetIds.contains(link.getFacility().getId()));

        if (targetIds.isEmpty()) {
            return;
        }

        List<Facility> facilities = facilityRepository.findAllById(targetIds);
        if (facilities.size() != targetIds.size()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "One or more facilities were not found");
        }

        Set<UUID> existingIds = new HashSet<>();
        for (ResourceFacility link : resource.getResourceFacilities()) {
            existingIds.add(link.getFacility().getId());
        }

        for (Facility facility : facilities) {
            if (!existingIds.contains(facility.getId())) {
                ResourceFacility link = ResourceFacility.builder()
                        .id(new ResourceFacility.ResourceFacilityId(resource.getId(), facility.getId()))
                        .resource(resource)
                        .facility(facility)
                        .build();
                resource.getResourceFacilities().add(link);
            }
        }
    }

    private void syncImages(Resource resource, List<ResourceImageRequest> imageRequests) {
        resource.getImages().clear();
        if (imageRequests == null || imageRequests.isEmpty()) {
            return;
        }
        for (int i = 0; i < imageRequests.size(); i++) {
            ResourceImageRequest img = imageRequests.get(i);
            ResourceImage entity = ResourceImage.builder()
                    .resource(resource)
                    .imageUrl(img.imageUrl().trim())
                    .displayOrder(img.displayOrder() != null ? img.displayOrder() : i)
                    .build();
            resource.getImages().add(entity);
        }
    }
}
