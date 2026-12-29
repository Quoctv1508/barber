package com.example.barber.dto;

import com.example.barber.entity.ServiceCategory;

// Nhóm dịch vụ để chọn trong form thêm/sửa dịch vụ
public record ServiceCategoryResponse(Long id, String name, Integer sortOrder) {
    public static ServiceCategoryResponse from(ServiceCategory c) {
        return new ServiceCategoryResponse(c.getId(), c.getName(), c.getSortOrder());
    }
}
