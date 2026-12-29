package com.example.barber.security;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.example.barber.controller.AdminServiceCategoryController;
import com.example.barber.controller.AdminServiceController;
import com.example.barber.dto.PageResponse;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.service.AdminCatalogService;

// DATABASE.md 4.6: quản lý dịch vụ chỉ ADMIN. Filter security thật.
@WebMvcTest({AdminServiceController.class, AdminServiceCategoryController.class})
@Import({SecurityConfig.class, JwtConfig.class, JwtService.class, BookingConfig.class})
@TestPropertySource(properties = {
        "app.jwt.secret=" + JwtServiceTest.SECRET,
        "app.jwt.access-exp-ms=900000",
        "app.jwt.refresh-exp-ms=604800000",
        "app.cors-origin=http://localhost:5173"
})
class AdminServiceSecurityTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtService jwtService;
    @MockitoBean AdminCatalogService adminCatalogService;

    private static final String URL = "/api/admin/services";

    private String tokenFor(Role role) {
        User u = User.builder().id(1L).fullName("U").phone("0900000000").passwordHash("h").role(role).build();
        return "Bearer " + jwtService.createAccessToken(u).value();
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/service-categories")).andExpect(status().isUnauthorized());
    }

    @Test
    void customerAndBarber_areForbidden() throws Exception {
        for (Role role : List.of(Role.CUSTOMER, Role.BARBER)) {
            String token = tokenFor(role);
            mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post(URL).header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put(URL + "/1").header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch(URL + "/1/active").header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/service-categories").header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void admin_canListServicesAndCategories() throws Exception {
        when(adminCatalogService.getServices(0, 10)).thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0));
        when(adminCatalogService.getCategories()).thenReturn(List.of());
        String token = tokenFor(Role.ADMIN);

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/service-categories").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
    }
}
