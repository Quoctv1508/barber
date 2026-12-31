package com.example.barber.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.barber.dto.TimeOffRequest;
import com.example.barber.dto.TimeOffResponse;
import com.example.barber.dto.WorkingHoursRequest;
import com.example.barber.dto.WorkingHoursResponse;
import com.example.barber.service.BarberScheduleService;
import com.example.barber.service.TimeOffService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// Lịch làm và ngày nghỉ của thợ, chỉ ADMIN (SecurityConfig: /api/admin/**; DATABASE.md mục 4.6, 4.7).
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/barbers/{barberId}")
public class AdminBarberScheduleController {
    private final BarberScheduleService scheduleService;
    private final TimeOffService timeOffService;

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

    // Các khoảng nghỉ chưa kết thúc, sắp theo thời gian bắt đầu
    @GetMapping("/time-off")
    public List<TimeOffResponse> getTimeOff(@PathVariable Long barberId) {
        return timeOffService.getUpcoming(barberId);
    }

    @PostMapping("/time-off")
    public ResponseEntity<TimeOffResponse> createTimeOff(@PathVariable Long barberId,
            @Valid @RequestBody TimeOffRequest request) {
        TimeOffResponse created = timeOffService.create(barberId, request);
        return ResponseEntity.created(URI.create("/api/admin/barbers/" + barberId + "/time-off/" + created.id()))
                .body(created);
    }

    @DeleteMapping("/time-off/{timeOffId}")
    public ResponseEntity<Void> deleteTimeOff(@PathVariable Long barberId, @PathVariable Long timeOffId) {
        timeOffService.delete(barberId, timeOffId);
        return ResponseEntity.noContent().build();
    }
}
