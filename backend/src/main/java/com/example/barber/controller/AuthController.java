package com.example.barber.controller;

import java.net.URI;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.barber.dto.LoginRequest;
import com.example.barber.dto.LoginResponse;
import com.example.barber.dto.UserCreateRequest;
import com.example.barber.dto.UserResponse;
import com.example.barber.security.JwtService;
import com.example.barber.service.AuthService;
import com.example.barber.service.AuthService.AuthResult;
import com.example.barber.service.UserService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
@Validated
public class AuthController {

    public static final String REFRESH_COOKIE = "refresh_token";

    private final UserService userService;
    private final AuthService authService;
    private final JwtService jwtService;

    @Value("${app.cookie-secure}")
    private boolean cookieSecure;

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody UserCreateRequest request) {
        UserResponse created = userService.registerUser(request);
        return ResponseEntity.created(URI.create("/api/users/" + created.id())).body(created);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return withRefreshCookie(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        return withRefreshCookie(authService.refresh(refreshToken));
    }

    // Xoá cookie refresh_token (HttpOnly nên frontend không tự xoá được).
    // Luôn trả 204, kể cả khi chưa đăng nhập hoặc không có cookie.
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString())
                .build();
    }

    private ResponseEntity<LoginResponse> withRefreshCookie(AuthResult result) {
        ResponseCookie cookie = refreshCookie(result.refreshToken().value(), jwtService.getRefreshTtl());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.body());
    }

    // Thuộc tính phải giống hệt lúc đặt (nhất là path) thì trình duyệt mới xoá đúng cookie
    private ResponseCookie refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)              // JS không đọc được -> chống XSS lấy token
                .secure(cookieSecure)        // true khi chạy HTTPS
                .sameSite("Strict")
                .path("/api/auth")           // chỉ gửi kèm các request /api/auth/**
                .maxAge(maxAge)
                .build();
    }
}
