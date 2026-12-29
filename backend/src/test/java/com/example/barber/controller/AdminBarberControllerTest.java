package com.example.barber.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.barber.config.BookingConfig;
import com.example.barber.dto.AdminBarberResponse;
import com.example.barber.dto.BarberCreateRequest;
import com.example.barber.dto.BarberUpdateRequest;
import com.example.barber.dto.PageResponse;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.service.BarberService;

// Contract + validate + mã lỗi của /api/admin/barbers (security tắt; phân quyền test ở AdminBarberSecurityTest)
@WebMvcTest(AdminBarberController.class)
@Import(BookingConfig.class) // bean Clock cho GlobalExceptionHandler
@AutoConfigureMockMvc(addFilters = false)
class AdminBarberControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean BarberService barberService;

    private static final String URL = "/api/admin/barbers";

    private static final String VALID_CREATE = """
            {"fullName":"Thợ A","phone":"0911111111","email":"a@mail.com","password":"secret1",
             "bio":"Chuyên fade","experienceYears":3}
            """;

    private static AdminBarberResponse sample(boolean active) {
        LocalDateTime t = LocalDateTime.of(2026, 12, 26, 9, 30, 0);
        return new AdminBarberResponse(5L, 10L, "Thợ A", "0911111111", "a@mail.com", null,
                1L, "Chi nhánh chính", "Chuyên fade", 3, new BigDecimal("0.00"), 0, active, t);
    }

    @Test
    void list_returnsPage() throws Exception {
        when(barberService.getBarbers(0, 10))
                .thenReturn(new PageResponse<>(List.of(sample(true)), 0, 10, 1, 1));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.content[0].fullName").value("Thợ A"))
                .andExpect(jsonPath("$.content[0].ratingAvg").value(0.0))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-12-26T09:30:00"))
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void list_invalidSize_returns400() throws Exception {
        mockMvc.perform(get(URL).param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.size").exists());
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        when(barberService.getBarber(99L)).thenThrow(new ResourceNotFoundException("Không tìm thấy thợ"));

        mockMvc.perform(get(URL + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy thợ"));
    }

    @Test
    void create_valid_returns201WithLocation() throws Exception {
        when(barberService.createBarber(any(BarberCreateRequest.class))).thenReturn(sample(true));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/admin/barbers/5"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void create_invalidFields_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":" ","phone":"123","email":"abc","password":"12345","experienceYears":61}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists())
                .andExpect(jsonPath("$.fieldErrors.experienceYears").exists());

        verify(barberService, never()).createBarber(any());
    }

    @Test
    void create_missingExperienceYears_returns400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Thợ A","phone":"0911111111","password":"secret1"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.experienceYears").exists());
    }

    @Test
    void create_phoneTaken_returns409WithFieldError() throws Exception {
        when(barberService.createBarber(any()))
                .thenThrow(new AlreadyExistsException("phone", "Số điện thoại đã được đăng ký"));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID_CREATE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.phone").value("Số điện thoại đã được đăng ký"));
    }

    @Test
    void update_valid_returns200() throws Exception {
        when(barberService.updateBarber(eq(5L), any(BarberUpdateRequest.class))).thenReturn(sample(true));

        mockMvc.perform(put(URL + "/5").contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Thợ A","email":null,"avatarUrl":null,"bio":"Chuyên fade","experienceYears":3}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void update_invalidAvatar_returns400() throws Exception {
        mockMvc.perform(put(URL + "/5").contentType(MediaType.APPLICATION_JSON).content("""
                {"fullName":"Thợ A","avatarUrl":"ftp://x","experienceYears":3}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.avatarUrl").exists());
    }

    @Test
    void setActive_lock_returns200() throws Exception {
        when(barberService.setActive(5L, false)).thenReturn(sample(false));

        mockMvc.perform(patch(URL + "/5/active").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void setActive_missingValue_returns400() throws Exception {
        mockMvc.perform(patch(URL + "/5/active").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.active").exists());

        verify(barberService, never()).setActive(any(), anyBoolean());
    }
}
