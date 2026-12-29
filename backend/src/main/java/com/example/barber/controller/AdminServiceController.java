package com.example.barber.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.barber.dto.AdminServiceResponse;
import com.example.barber.dto.PageResponse;
import com.example.barber.dto.ServiceActiveRequest;
import com.example.barber.dto.ServiceRequest;
import com.example.barber.service.AdminCatalogService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

// Quản lý dịch vụ, chỉ ADMIN (SecurityConfig: /api/admin/**).
// Danh sách công khai cho khách vẫn là GET /api/services (SalonServiceController).
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/services")
public class AdminServiceController {
    private final AdminCatalogService adminCatalogService;

    @GetMapping
    public PageResponse<AdminServiceResponse> getAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang phải từ 0 trở lên") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Kích thước trang phải từ 1 đến 100")
            @Max(value = 100, message = "Kích thước trang phải từ 1 đến 100") int size) {
        return adminCatalogService.getServices(page, size);
    }

    @GetMapping("/{id}")
    public AdminServiceResponse getById(@PathVariable Long id) {
        return adminCatalogService.getService(id);
    }

    @PostMapping
    public ResponseEntity<AdminServiceResponse> create(@Valid @RequestBody ServiceRequest request) {
        AdminServiceResponse created = adminCatalogService.createService(request);
        return ResponseEntity.created(URI.create("/api/admin/services/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public AdminServiceResponse update(@PathVariable Long id, @Valid @RequestBody ServiceRequest request) {
        return adminCatalogService.updateService(id, request);
    }

    @PatchMapping("/{id}/active")
    public AdminServiceResponse setActive(@PathVariable Long id, @Valid @RequestBody ServiceActiveRequest request) {
        return adminCatalogService.setActive(id, request.active());
    }
}
