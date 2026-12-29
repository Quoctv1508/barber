package com.example.barber.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.barber.dto.ServiceCategoryResponse;
import com.example.barber.service.AdminCatalogService;

import lombok.RequiredArgsConstructor;

// Danh sách nhóm dịch vụ cho form admin (chỉ đọc; MVP chưa có màn hình quản lý nhóm). Chỉ ADMIN.
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/service-categories")
public class AdminServiceCategoryController {
    private final AdminCatalogService adminCatalogService;

    @GetMapping
    public List<ServiceCategoryResponse> getAll() {
        return adminCatalogService.getCategories();
    }
}
