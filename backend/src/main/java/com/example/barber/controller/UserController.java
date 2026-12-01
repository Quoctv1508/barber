package com.example.barber.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.barber.dto.PageResponse;
import com.example.barber.dto.UserCreateRequest;
import com.example.barber.dto.UserRespone;
import com.example.barber.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController 
@RequiredArgsConstructor 
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;

   
    @GetMapping
    public PageResponse<UserRespone> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false)
            String keyword) {
        return userService.getUsers(page, size);
    }

    @PostMapping("/register")
    public ResponseEntity<UserRespone> register(@Valid @RequestBody UserCreateRequest request) {
        UserRespone created = userService.registerUser(request);
        return ResponseEntity.created(URI.create("/api/users/" + created.id())).body(created);
    }


}
