package com.example.barber.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.barber.dto.WorkingHoursRequest;
import com.example.barber.dto.WorkingHoursResponse;
import com.example.barber.service.BarberScheduleService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// Lịch làm của thợ, chỉ ADMIN (SecurityConfig: /api/admin/**; DATABASE.md mục 4.6, 4.7).
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/barbers/{barberId}")
public class AdminBarberScheduleController {
    private final BarberScheduleService scheduleService;

    @GetMapping("/working-hours")
    public WorkingHoursResponse getWorkingHours(@PathVariable Long barberId) {
        return scheduleService.getWorkingHours(barberId);
    }

    // Thay toàn bộ ca của cả tuần bằng danh sách gửi lên
    @PutMapping("/working-hours")
    public WorkingHoursResponse replaceWorkingHours(@PathVariable Long barberId,
            @Valid @RequestBody WorkingHoursRequest request) {
        return scheduleService.replaceWorkingHours(barberId, request);
    }
}
