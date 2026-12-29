package com.example.barber.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.barber.config.BookingConfig;
import com.example.barber.config.SecurityConfig;
import com.example.barber.controller.MeController;
import com.example.barber.dto.UserResponse;
import com.example.barber.dto.UserUpdateRequest;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.service.UserService;

// /api/me: filter security thật. Mọi vai trò đã đăng nhập đều dùng được, id luôn lấy từ JWT.
@WebMvcTest(MeController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtService.class, BookingConfig.class})
@TestPropertySource(properties = {
        "app.jwt.secret=" + JwtServiceTest.SECRET,
        "app.jwt.access-exp-ms=900000",
        "app.jwt.refresh-exp-ms=604800000",
        "app.cors-origin=http://localhost:5173"
})
class MeSecurityTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtService jwtService;
    @MockitoBean UserService userService;

    private static final String URL = "/api/me";
    private static final String VALID_BODY = """
            {"fullName":"Tran Van B","email":"new@mail.com","avatarUrl":"https://img.com/a.png"}
            """;

    private String tokenFor(Long id, Role role) {
        User u = User.builder().id(id).fullName("U").phone("0900000000").passwordHash("h").role(role).build();
        return "Bearer " + jwtService.createAccessToken(u).value();
    }

    private static UserResponse sample(Long id, Role role) {
        LocalDateTime t = LocalDateTime.of(2026, 12, 6, 10, 0, 0);
        return new UserResponse(id, "Tran Van B", "0912345678", "new@mail.com",
                role, "https://img.com/a.png", true, t, t);
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verify(userService, never()).findById(any());
        verify(userService, never()).updateUser(any(), any());
    }

    @Test
    void invalidToken_returns401() throws Exception {
        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void get_everyRole_returnsOwnProfile() throws Exception {
        long id = 10;
        for (Role role : List.of(Role.CUSTOMER, Role.BARBER, Role.ADMIN)) {
            id++;
            when(userService.findById(id)).thenReturn(sample(id, role));

            mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, tokenFor(id, role)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id))
                    .andExpect(jsonPath("$.role").value(role.name()))
                    .andExpect(jsonPath("$.passwordHash").doesNotExist());
        }
    }

    @Test
    void put_updatesUserFromTokenOnly() throws Exception {
        when(userService.updateUser(eq(7L), any(UserUpdateRequest.class))).thenReturn(sample(7L, Role.CUSTOMER));

        // Thêm id vào body cũng không có tác dụng: UserUpdateRequest không có trường id
        mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, tokenFor(7L, Role.CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"id":99,"fullName":"Tran Van B","email":"new@mail.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.updatedAt").value("2026-12-06T10:00:00"));

        verify(userService).updateUser(eq(7L), any(UserUpdateRequest.class));
        verify(userService, never()).updateUser(eq(99L), any());
    }

    @Test
    void put_invalidBody_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, tokenFor(7L, Role.CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"fullName":"  ","email":"abc","avatarUrl":"ftp://x"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.avatarUrl").exists());

        verify(userService, never()).updateUser(any(), any());
    }

    @Test
    void put_emailTaken_returns409WithFieldError() throws Exception {
        when(userService.updateUser(eq(7L), any()))
                .thenThrow(new AlreadyExistsException("email", "Email đã được sử dụng"));

        mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, tokenFor(7L, Role.CUSTOMER))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.email").value("Email đã được sử dụng"));
    }

    @Test
    void get_userGone_returns404() throws Exception {
        when(userService.findById(7L)).thenThrow(new ResourceNotFoundException("Không tìm thấy user"));

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, tokenFor(7L, Role.CUSTOMER)))
                .andExpect(status().isNotFound());
    }
}
