package com.example.barber.security;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
import com.example.barber.controller.AdminBarberController;
import com.example.barber.dto.PageResponse;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.service.BarberService;

// SPEC mục 6: khách (và thợ) không gọi được API admin, kể cả gọi thẳng API. Filter security thật.
@WebMvcTest(AdminBarberController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtService.class, BookingConfig.class})
@TestPropertySource(properties = {
        "app.jwt.secret=" + JwtServiceTest.SECRET,
        "app.jwt.access-exp-ms=900000",
        "app.jwt.refresh-exp-ms=604800000",
        "app.cors-origin=http://localhost:5173"
})
class AdminBarberSecurityTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtService jwtService;
    @MockitoBean BarberService barberService;

    private static final String URL = "/api/admin/barbers";

    private String tokenFor(Role role) {
        User u = User.builder().id(1L).fullName("U").phone("0900000000").passwordHash("h").role(role).build();
        return "Bearer " + jwtService.createAccessToken(u).value();
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void customer_isForbidden() throws Exception {
        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, tokenFor(Role.CUSTOMER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void barber_isForbidden() throws Exception {
        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, tokenFor(Role.BARBER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void customer_cannotCreateOrLockBarber() throws Exception {
        String token = tokenFor(Role.CUSTOMER);
        mockMvc.perform(post(URL).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch(URL + "/5/active").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void admin_canListBarbers() throws Exception {
        when(barberService.getBarbers(0, 10)).thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, tokenFor(Role.ADMIN)))
                .andExpect(status().isOk());
    }
}
