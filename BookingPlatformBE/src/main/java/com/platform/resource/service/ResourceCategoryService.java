package com.platform.resource.service;

import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.resource.dto.CategoryRequest;
import com.platform.resource.dto.CategoryResponse;
import com.platform.resource.entity.ResourceCategory;
import com.platform.resource.mapper.ResourceMapper;
import com.platform.resource.repository.ResourceCategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ResourceCategoryService {

    private final ResourceCategoryRepository categoryRepository;
    private final ResourceMapper resourceMapper;

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String normalized = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(normalized)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Category already exists: " + normalized);
        }
        ResourceCategory category = ResourceCategory.builder()
                .name(normalized)
                .description(request.description())
                .build();
        return resourceMapper.toCategoryResponse(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listAll() {
        return categoryRepository.findAll().stream()
                .map(resourceMapper::toCategoryResponse)
                .toList();
    }
}