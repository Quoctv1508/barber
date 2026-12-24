package com.example.barber.security;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.barber.config.BookingConfig;
import com.example.barber.config.SecurityConfig;
import com.example.barber.controller.UserController;
import com.example.barber.dto.UserResponse;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.service.UserService;

// Chạy filter security thật (JWT decoder + entry point + CORS) với 1 endpoint cần đăng nhập.
@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtService.class, BookingConfig.class})
@TestPropertySource(properties = {
        "app.jwt.secret=" + JwtServiceTest.SECRET,
        "app.jwt.access-exp-ms=900000",
        "app.jwt.refresh-exp-ms=604800000",
        "app.cors-origin=http://localhost:5173"
})
class SecurityFilterChainTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtService jwtService;
    @MockitoBean UserService userService;

    private final User user = User.builder().id(1L).fullName("A").phone("0912345678")
            .passwordHash("h").role(Role.CUSTOMER).build();

    private void stubUser() {
        LocalDateTime t = LocalDateTime.of(2026, 12, 9, 10, 0, 0);
        when(userService.findById(1L)).thenReturn(new UserResponse(1L, "A", "0912345678", null,
                Role.CUSTOMER, null, true, t, t));
    }

    @Test
    void noToken_returns401JsonError() throws Exception {
        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Bạn cần đăng nhập để thực hiện thao tác này"));
    }

    @Test
    void adminToken_canAccessUsersApi() throws Exception {
        stubUser();
        User admin = User.builder().id(2L).fullName("Admin").phone("0900000001")
                .passwordHash("h").role(Role.ADMIN).build();
        String access = jwtService.createAccessToken(admin).value();

        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + access))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void customerToken_isForbiddenFromUsersApi_with403Json() throws Exception {
        // /api/users/** chỉ dành cho ADMIN (SecurityConfig)
        String access = jwtService.createAccessToken(user).value(); // user = CUSTOMER

        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + access))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Bạn không có quyền thực hiện thao tác này"));
    }

    @Test
    void refreshTokenAsBearer_returns401() throws Exception {
        String refresh = jwtService.createRefreshToken(user).value();

        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, "Bearer " + refresh))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void garbageToken_returns401() throws Exception {
        mockMvc.perform(get("/api/users/1").header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void corsPreflight_fromFrontendOrigin_isAllowedWithCredentials() throws Exception {
        mockMvc.perform(options("/api/users/1")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }

    @Test
    void corsPreflight_fromOtherOrigin_isRejected() throws Exception {
        mockMvc.perform(options("/api/users/1")
                        .header(HttpHeaders.ORIGIN, "http://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }
}
