package com.example.barber.controller;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.http.Cookie;

import com.example.barber.config.BookingConfig;
import com.example.barber.dto.LoginResponse;
import com.example.barber.dto.UserResponse;
import com.example.barber.entity.Role;
import com.example.barber.security.JwtService;
import com.example.barber.security.JwtService.IssuedToken;
import com.example.barber.service.AuthService;
import com.example.barber.service.AuthService.AuthResult;
import com.example.barber.service.UserService;

// Test contract của /login và /refresh; filter security được test riêng ở SecurityFilterChainTest.
@WebMvcTest(AuthController.class)
@Import(BookingConfig.class) // bean Clock cho GlobalExceptionHandler
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = "app.cookie-secure=true")
class AuthControllerLoginTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AuthService authService;
    @MockitoBean UserService userService;
    @MockitoBean JwtService jwtService;

    private AuthResult result;

    @BeforeEach
    void setUp() {
        LocalDateTime t = LocalDateTime.of(2026, 12, 9, 10, 0, 0);
        UserResponse user = new UserResponse(1L, "Nguyen Van A", "0912345678", null,
                Role.CUSTOMER, null, true, t, t);
        result = new AuthResult(
                new LoginResponse("access-jwt", "Bearer", LocalDateTime.of(2026, 12, 9, 10, 15, 0), user),
                new IssuedToken("refresh-jwt", Instant.now()));
        when(jwtService.getRefreshTtl()).thenReturn(Duration.ofDays(7));
    }

    @Test
    void login_success_returnsBodyAndHttpOnlyRefreshCookie() throws Exception {
        when(authService.login(any())).thenReturn(result);

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"phone":"0912345678","password":"secret1"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-jwt"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresAt").value("2026-12-09T10:15:00"))
                .andExpect(jsonPath("$.user.phone").value("0912345678"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("refresh_token=refresh-jwt"),
                        containsString("HttpOnly"),
                        containsString("Secure"),
                        containsString("SameSite=Strict"),
                        containsString("Path=/api/auth"),
                        containsString("Max-Age=604800"))));
    }

    @Test
    void login_missingFields_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"phone":"","password":""}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());

        verify(authService, never()).login(any());
    }

    @Test
    void login_badCredentials_returns401() throws Exception {
        when(authService.login(any()))
                .thenThrow(new BadCredentialsException("Số điện thoại hoặc mật khẩu không đúng"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"phone":"0912345678","password":"wrong"}
                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Số điện thoại hoặc mật khẩu không đúng"))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    void login_disabledAccount_returns401() throws Exception {
        when(authService.login(any())).thenThrow(new DisabledException("Tài khoản đã bị vô hiệu hoá"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                {"phone":"0912345678","password":"secret1"}
                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Tài khoản đã bị vô hiệu hoá"));
    }

    @Test
    void refresh_withCookie_returnsNewTokensAndRotatesCookie() throws Exception {
        when(authService.refresh("old-refresh")).thenReturn(result);

        mockMvc.perform(post("/api/auth/refresh").cookie(new Cookie("refresh_token", "old-refresh")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-jwt"))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=refresh-jwt")));
    }

    @Test
    void logout_clearsRefreshCookie_returns204() throws Exception {
        mockMvc.perform(post("/api/auth/logout").cookie(new Cookie("refresh_token", "old-refresh")))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, allOf(
                        containsString("refresh_token=;"),
                        containsString("Max-Age=0"),
                        containsString("Path=/api/auth"),
                        containsString("HttpOnly"))));
    }

    @Test
    void logout_withoutCookie_stillReturns204() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent());
    }

    @Test
    void refresh_withoutCookie_returns401() throws Exception {
        when(authService.refresh(null))
                .thenThrow(new BadCredentialsException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"));

        mockMvc.perform(post("/api/auth/refresh"))
                .andExpect(status().isUnauthorized());
    }
}
