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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ResourceService {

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

        Location location = locationRepository.findById(request.locationId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Location not found: " + request.locationId()));

        managerLocationGuard.assertCanManageLocation(authentication, location.getId());

        ResourceCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Category not found: " + request.categoryId()));

        Resource resource = resourceMapper.toEntity(request);
        resource.setLocation(location);
        resource.setCategory(category);
        resource.setName(request.name().trim());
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
        if ((criteria.startTime() == null) != (criteria.endTime() == null)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Both startTime and endTime must be provided together");
        }
        if (criteria.startTime() != null && !criteria.startTime().isBefore(criteria.endTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "startTime must be before endTime");
        }

        Page<Resource> page = resourceRepository.findAll(ResourceSpecifications.fromCriteria(criteria), pageable);

        if (criteria.startTime() != null && availabilityPort != null && !page.isEmpty()) {
            List<UUID> candidateIds = page.getContent().stream().map(Resource::getId).toList();
            Set<UUID> unavailableIds = availabilityPort.findUnavailableResourceIds(
                    candidateIds, criteria.startTime(), criteria.endTime()
            );
            List<ResourceResponse> filtered = page.getContent().stream()
                    .filter(r -> !unavailableIds.contains(r.getId()))
                    .map(resourceMapper::toResponse)
                    .toList();
            return new PageImpl<>(filtered, pageable, page.getTotalElements());
        }

        return page.map(resourceMapper::toResponse);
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

        ResourceCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Category not found: " + request.categoryId()));

        resourceMapper.updateEntity(request, resource);
        resource.setCategory(category);
        resource.setName(request.name().trim());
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

    private void syncFacilities(Resource resource, Set<UUID> facilityIds) {
        resource.getResourceFacilities().clear();
        if (facilityIds == null || facilityIds.isEmpty()) {
            return;
        }
        List<Facility> facilities = facilityRepository.findAllById(facilityIds);
        if (facilities.size() != facilityIds.size()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "One or more facilities were not found");
        }
        for (Facility facility : facilities) {
            ResourceFacility link = ResourceFacility.builder()
                    .id(new ResourceFacility.ResourceFacilityId(resource.getId(), facility.getId()))
                    .resource(resource)
                    .facility(facility)
                    .build();
            resource.getResourceFacilities().add(link);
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