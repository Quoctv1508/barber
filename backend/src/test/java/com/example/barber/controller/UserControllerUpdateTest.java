package com.example.barber.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.barber.config.BookingConfig;
import com.example.barber.dto.UserResponse;
import com.example.barber.dto.UserUpdateRequest;
import com.example.barber.entity.Role;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.service.UserService;

// Chưa có JWT nên tắt filter security; test này chỉ kiểm tra contract + validate + mã lỗi.
@WebMvcTest(UserController.class)
@Import(BookingConfig.class) // bean Clock cho GlobalExceptionHandler
@AutoConfigureMockMvc(addFilters = false)
class UserControllerUpdateTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    private static final String URL = "/api/users/1";

    private UserResponse sample() {
        LocalDateTime t = LocalDateTime.of(2026, 12, 6, 10, 0, 0);
        return new UserResponse(1L, "Tran Van B", "0912345678", "new@mail.com",
                Role.CUSTOMER, "https://img.com/a.png", true, t, t);
    }

    @Test
    void update_valid_returns200AndBody() throws Exception {
        when(userService.updateUser(eq(1L), any(UserUpdateRequest.class))).thenReturn(sample());

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Tran Van B","email":"new@mail.com","avatarUrl":"https://img.com/a.png"}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Tran Van B"))
                .andExpect(jsonPath("$.email").value("new@mail.com"))
                .andExpect(jsonPath("$.avatarUrl").value("https://img.com/a.png"))
                .andExpect(jsonPath("$.updatedAt").value("2026-12-06T10:00:00"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void update_blankFullName_returns400() throws Exception {
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"   "}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());

        verify(userService, never()).updateUser(any(), any());
    }

    @Test
    void update_invalidEmailAndAvatar_returns400() throws Exception {
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Tran Van B","email":"abc","avatarUrl":"ftp://x"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.avatarUrl").exists());
    }

    @Test
    void update_tooLongFullName_returns400() throws Exception {
        String name = "a".repeat(101);
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"" + name + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void update_malformedJson_returns400() throws Exception {
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("{bad json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_nonNumericId_returns400() throws Exception {
        mockMvc.perform(put("/api/users/abc").contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Tran Van B"}
                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void update_userNotFound_returns404() throws Exception {
        when(userService.updateUser(eq(1L), any()))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy user"));

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Tran Van B"}
                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_emailTaken_returns409WithFieldError() throws Exception {
        when(userService.updateUser(eq(1L), any()))
                .thenThrow(new AlreadyExistsException("email", "Email đã được sử dụng"));

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Tran Van B","email":"taken@mail.com"}
                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.email").value("Email đã được sử dụng"));
    }
}
