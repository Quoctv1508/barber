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
import com.example.barber.dto.AdminServiceResponse;
import com.example.barber.dto.PageResponse;
import com.example.barber.dto.ServiceCategoryResponse;
import com.example.barber.dto.ServiceRequest;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.service.AdminCatalogService;

// Contract + validate + mã lỗi của /api/admin/services và /api/admin/service-categories
// (security tắt; phân quyền test ở AdminServiceSecurityTest)
@WebMvcTest({AdminServiceController.class, AdminServiceCategoryController.class})
@Import(BookingConfig.class) // bean Clock cho GlobalExceptionHandler
@AutoConfigureMockMvc(addFilters = false)
class AdminServiceControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AdminCatalogService adminCatalogService;

    private static final String URL = "/api/admin/services";

    private static final String VALID = """
            {"categoryId":1,"name":"Cắt tóc nam","description":null,"price":100000,
             "durationMinutes":30,"imageUrl":null}
            """;

    private static AdminServiceResponse sample(boolean active) {
        return new AdminServiceResponse(8L, 1L, "Cắt tóc", "Cắt tóc nam", null, new BigDecimal("100000"),
                30, null, active, LocalDateTime.of(2026, 12, 29, 10, 0, 0));
    }

    private static String body(String price, String duration) {
        return """
                {"name":"Cắt tóc nam","price":%s,"durationMinutes":%s}
                """.formatted(price, duration);
    }

    @Test
    void list_returnsPage() throws Exception {
        when(adminCatalogService.getServices(0, 10))
                .thenReturn(new PageResponse<>(List.of(sample(false)), 0, 10, 1, 1));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(8))
                .andExpect(jsonPath("$.content[0].price").value(100000))
                .andExpect(jsonPath("$.content[0].categoryName").value("Cắt tóc"))
                .andExpect(jsonPath("$.content[0].active").value(false))
                .andExpect(jsonPath("$.content[0].createdAt").value("2026-12-29T10:00:00"));
    }

    @Test
    void list_invalidPage_returns400() throws Exception {
        mockMvc.perform(get(URL).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.page").exists());
    }

    @Test
    void getById_notFound_returns404() throws Exception {
        when(adminCatalogService.getService(99L)).thenThrow(new ResourceNotFoundException("Không tìm thấy dịch vụ"));

        mockMvc.perform(get(URL + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy dịch vụ"));
    }

    @Test
    void create_valid_returns201WithLocation() throws Exception {
        when(adminCatalogService.createService(any(ServiceRequest.class))).thenReturn(sample(true));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/admin/services/8"))
                .andExpect(jsonPath("$.id").value(8));
    }

    @Test
    void create_freeService_isAllowed() throws Exception {
        when(adminCatalogService.createService(any(ServiceRequest.class))).thenReturn(sample(true));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body("0", "15")))
                .andExpect(status().isCreated());
    }

    @Test
    void create_invalidFields_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"name":" ","price":-1,"durationMinutes":0,"imageUrl":"ftp://x"}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").value("Giá không được âm"))
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").exists())
                .andExpect(jsonPath("$.fieldErrors.imageUrl").exists());

        verify(adminCatalogService, never()).createService(any());
    }

    @Test
    void create_fractionalPrice_returns400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body("100000.5", "30")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").value("Giá phải là số nguyên, tối đa 12 chữ số"));
    }

    @Test
    void create_durationOver480_returns400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body("100000", "481")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").value("Thời lượng phải từ 1 đến 480 phút"));
    }

    @Test
    void create_missingPriceAndDuration_returns400() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Gội\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.durationMinutes").exists());
    }

    @Test
    void create_unknownCategory_returns400WithFieldError() throws Exception {
        when(adminCatalogService.createService(any()))
                .thenThrow(new InvalidFieldException("categoryId", "Nhóm dịch vụ không tồn tại"));

        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.categoryId").value("Nhóm dịch vụ không tồn tại"));
    }

    @Test
    void update_valid_returns200() throws Exception {
        when(adminCatalogService.updateService(eq(8L), any(ServiceRequest.class))).thenReturn(sample(true));

        mockMvc.perform(put(URL + "/8").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(8));
    }

    @Test
    void setActive_off_returns200() throws Exception {
        when(adminCatalogService.setActive(8L, false)).thenReturn(sample(false));

        mockMvc.perform(patch(URL + "/8/active").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void setActive_missingValue_returns400() throws Exception {
        mockMvc.perform(patch(URL + "/8/active").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.active").exists());

        verify(adminCatalogService, never()).setActive(any(), anyBoolean());
    }

    @Test
    void categories_returnsList() throws Exception {
        when(adminCatalogService.getCategories())
                .thenReturn(List.of(new ServiceCategoryResponse(1L, "Cắt tóc", 1)));

        mockMvc.perform(get("/api/admin/service-categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Cắt tóc"));
    }
}
