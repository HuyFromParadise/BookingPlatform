package com.platform.resource.controller;

import com.platform.common.response.ApiResponse;
import com.platform.resource.dto.CategoryRequest;
import com.platform.resource.dto.CategoryResponse;
import com.platform.resource.service.ResourceCategoryService;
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
public class ResourceCategoryController {

    private final ResourceCategoryService categoryService;

    @GetMapping("/api/resource-categories")
    public ApiResponse<List<CategoryResponse>> list() {
        return ApiResponse.success(HttpStatus.OK.toString(), "Categories fetched", categoryService.listAll());
    }

    @PostMapping("/api/admin/resource-categories")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success(HttpStatus.CREATED.toString(), "Category created", categoryService.create(request));
    }

    @GetMapping("/api/resource-categories/{id}")
    public ApiResponse<CategoryResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(HttpStatus.OK.toString(), "Category fetched", categoryService.getById(id));
    }

    @PutMapping("/api/admin/resource-categories/{id}")
    @ResponseStatus(HttpStatus.OK)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<CategoryResponse> update(@PathVariable UUID id, @Valid @RequestBody CategoryRequest request) {
        return ApiResponse.success(HttpStatus.OK.toString(), "Category updated", categoryService.update(id, request));
    }

}
