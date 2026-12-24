package com.example.barber.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.barber.dto.PageResponse;
import com.example.barber.dto.UserResponse;
import com.example.barber.dto.UserUpdateRequest;
import com.example.barber.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    @GetMapping
    // Spring MVC tự validate @Min/@Max trên tham số; vi phạm -> 400 (GlobalExceptionHandler)
    public PageResponse<UserResponse> getAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang phải từ 0 trở lên") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Kích thước trang phải từ 1 đến 100")
            @Max(value = 100, message = "Kích thước trang phải từ 1 đến 100") int size) {
        return userService.getUsers(page, size);
    }

    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable Long id) {
        return userService.findById(id);
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserUpdateRequest request) {
        return userService.updateUser(id, request);
    }
}
