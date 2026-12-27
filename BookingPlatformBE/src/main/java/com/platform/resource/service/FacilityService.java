package com.platform.resource.service;

import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.resource.dto.FacilityRequest;
import com.platform.resource.dto.FacilityResponse;
import com.platform.resource.entity.Facility;
import com.platform.resource.mapper.ResourceMapper;
import com.platform.resource.repository.FacilityRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FacilityService {

    private final FacilityRepository facilityRepository;
    private final ResourceMapper resourceMapper;

    @Transactional
    public FacilityResponse create(FacilityRequest request) {
        String normalized = request.name().trim();
        if (facilityRepository.existsByNameIgnoreCase(normalized)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Facility already exists: " + normalized);
        }
        Facility facility = Facility.builder()
                .name(normalized)
                .description(request.description())
                .build();
        return resourceMapper.toFacilityResponse(facilityRepository.save(facility));
    }

    @Transactional
    public FacilityResponse update(UUID id, FacilityRequest request) {
        Facility facility = facilityRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Facility not found: " + id));
        String normalized = request.name().trim();
        if (facilityRepository.existsByNameIgnoreCase(normalized)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Facility already exists: " + normalized);
        }
        facility.setName(normalized);
        facility.setDescription(request.description());
        return resourceMapper.toFacilityResponse(facilityRepository.save(facility));
    }

    @Transactional(readOnly = true)
    public FacilityResponse getById(UUID id) {
        Facility facility = facilityRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Facility not found: " + id));
        return resourceMapper.toFacilityResponse(facility);
    }

    @Transactional
    public void delete(UUID id) {
        Facility facility = facilityRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Facility not found: " + id));
        facilityRepository.delete(facility);
    }

    @Transactional(readOnly = true)
    public List<FacilityResponse> listAll() {
        return facilityRepository.findAll().stream()
                .map(resourceMapper::toFacilityResponse)
                .toList();
    }
}