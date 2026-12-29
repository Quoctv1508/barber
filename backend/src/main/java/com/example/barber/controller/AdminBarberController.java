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

import com.example.barber.dto.AdminBarberResponse;
import com.example.barber.dto.BarberActiveRequest;
import com.example.barber.dto.BarberCreateRequest;
import com.example.barber.dto.BarberUpdateRequest;
import com.example.barber.dto.PageResponse;
import com.example.barber.service.BarberService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

// Quản lý thợ, chỉ ADMIN (SecurityConfig: /api/admin/**).
// /api/barbers để dành cho danh sách thợ công khai khi khách đặt lịch.
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/barbers")
public class AdminBarberController {
    private final BarberService barberService;

    @GetMapping
    public PageResponse<AdminBarberResponse> getAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang phải từ 0 trở lên") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Kích thước trang phải từ 1 đến 100")
            @Max(value = 100, message = "Kích thước trang phải từ 1 đến 100") int size) {
        return barberService.getBarbers(page, size);
    }

    @GetMapping("/{id}")
    public AdminBarberResponse getById(@PathVariable Long id) {
        return barberService.getBarber(id);
    }

    @PostMapping
    public ResponseEntity<AdminBarberResponse> create(@Valid @RequestBody BarberCreateRequest request) {
        AdminBarberResponse created = barberService.createBarber(request);
        return ResponseEntity.created(URI.create("/api/admin/barbers/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public AdminBarberResponse update(@PathVariable Long id, @Valid @RequestBody BarberUpdateRequest request) {
        return barberService.updateBarber(id, request);
    }

    @PatchMapping("/{id}/active")
    public AdminBarberResponse setActive(@PathVariable Long id, @Valid @RequestBody BarberActiveRequest request) {
        return barberService.setActive(id, request.active());
    }
}
