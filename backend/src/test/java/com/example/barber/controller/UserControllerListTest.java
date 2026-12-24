package com.example.barber.controller;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.barber.config.BookingConfig;
import com.example.barber.dto.PageResponse;
import com.example.barber.service.UserService;

// Kiểm tra validate tham số phân trang của GET /api/users (security tắt, chỉ test contract + mã lỗi).
@WebMvcTest(UserController.class)
@Import(BookingConfig.class) // bean Clock cho GlobalExceptionHandler
@AutoConfigureMockMvc(addFilters = false)
class UserControllerListTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void list_defaultParams_returns200() throws Exception {
        when(userService.getUsers(0, 10)).thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10));
    }

    @Test
    void list_negativePage_returns400WithFieldError() throws Exception {
        mockMvc.perform(get("/api/users").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.page").exists())
                // timestamp giờ VN, đúng định dạng YYYY-MM-DDTHH:mm:ss (không phần lẻ giây, không Z)
                .andExpect(jsonPath("$.timestamp").value(
                        org.hamcrest.Matchers.matchesPattern("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}")));

        verify(userService, never()).getUsers(anyInt(), anyInt());
    }

    @Test
    void list_sizeZero_returns400WithFieldError() throws Exception {
        mockMvc.perform(get("/api/users").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.size").exists());
    }

    @Test
    void list_sizeTooLarge_returns400WithFieldError() throws Exception {
        mockMvc.perform(get("/api/users").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.size").exists());
    }

    @Test
    void list_nonNumericPage_returns400() throws Exception {
        mockMvc.perform(get("/api/users").param("page", "abc"))
                .andExpect(status().isBadRequest());
    }
}
