package com.platform.location.service;

import com.platform.common.enums.LocationStatus;
import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.location.dto.CreateLocationRequest;
import com.platform.location.dto.LocationResponse;
import com.platform.location.dto.UpdateLocationRequest;
import com.platform.location.entity.Location;
import com.platform.location.mapper.LocationMapper;
import com.platform.location.repository.LocationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.zone.ZoneRulesException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LocationService {
    private final LocationRepository locationRepository;
    private final LocationMapper locationMapper;

    @Transactional
    public LocationResponse createLocation(CreateLocationRequest request){
        String timezone = validateAndNormalizeTimezone(request.timezone());
        Location location = Location.builder()
                .name(request.name())
                .description(request.description())
                .address(request.address())
                .city(request.city())
                .country(request.country())
                .latitude(request.latitude())
                .longitude(request.longitude())
                .timezone(timezone)
                .status(LocationStatus.ACTIVE)
                .build();
        return locationMapper.toResponse(location);
    }

    @Transactional(readOnly = true)
    public Page<LocationResponse> listLocations(LocationStatus status, Pageable pageable){
        Page<Location> page = (status != null)
                ? locationRepository.findByStatus(status, pageable)
                : locationRepository.findAll(pageable);
        return page.map(locationMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public LocationResponse getLocation(UUID id){
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Location not found id:" + id));
        return locationMapper.toResponse(location);
    }

    @Transactional
    public LocationResponse updateLocation(UUID id, UpdateLocationRequest request){
        Location location = locationRepository.findById(id).orElseThrow(
                () -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Location not found id: " + id)
        );

        String timezone = validateAndNormalizeTimezone(request.timezone());

        locationMapper.updateEntity(request, location);
        locationMapper.updateEntity(request, location);
        location.setName(request.name().trim());
        location.setAddress(request.address().trim());
        location.setCity(request.city().trim());
        location.setCountry(request.country().trim());
        location.setTimezone(timezone);
        return locationMapper.toResponse(locationRepository.save(location));
    }

    @Transactional
    public LocationResponse updateStatus(UUID id, LocationStatus status) {
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Location not found: " + id));

        location.setStatus(status);
        return locationMapper.toResponse(locationRepository.save(location));
    }

    private String validateAndNormalizeTimezone(String timezone) {
        try {
            return ZoneId.of(timezone.trim()).getId();
        } catch (ZoneRulesException | NullPointerException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Invalid timezone identifier: " + timezone);
        }
    }
}
