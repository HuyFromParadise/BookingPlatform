package com.platform.resource.mapper;

import com.platform.resource.dto.*;
import com.platform.resource.entity.*;
import org.mapstruct.*;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@Mapper(
        componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.IGNORE
)
public interface ResourceMapper {

    CategoryResponse toCategoryResponse(ResourceCategory category);

    FacilityResponse toFacilityResponse(Facility facility);

    ResourceImageResponse toImageResponse(ResourceImage image);

    @Mapping(target = "locationId", source = "location.id")
    @Mapping(target = "locationName", source = "location.name")
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "facilities", source = "resourceFacilities", qualifiedByName = "mapFacilities")
    ResourceResponse toResponse(Resource resource);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "location", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "resourceFacilities", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Resource toEntity(CreateResourceRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "location", ignore = true)
    @Mapping(target = "category", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "resourceFacilities", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(UpdateResourceRequest request, @MappingTarget Resource resource);

    @Named("mapFacilities")
    default Set<FacilityResponse> mapFacilities(Set<ResourceFacility> links) {
        if (links == null || links.isEmpty()) {
            return Collections.emptySet();
        }
        return links.stream()
                .map(link -> toFacilityResponse(link.getFacility()))
                .collect(Collectors.toSet());
    }
}
