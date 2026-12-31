package com.example.barber.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalTime;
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
import com.example.barber.controller.AdminBarberScheduleController;
import com.example.barber.dto.WorkingHoursResponse;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.service.BarberScheduleService;
import com.example.barber.service.TimeOffService;

// DATABASE.md 4.6: API admin sửa lịch làm chỉ ADMIN. Thợ tự sửa lịch của mình sẽ có API riêng sau. Filter security thật.
@WebMvcTest(AdminBarberScheduleController.class)
@Import({SecurityConfig.class, JwtConfig.class, JwtService.class, BookingConfig.class})
@TestPropertySource(properties = {
        "app.jwt.secret=" + JwtServiceTest.SECRET,
        "app.jwt.access-exp-ms=900000",
        "app.jwt.refresh-exp-ms=604800000",
        "app.cors-origin=http://localhost:5173"
})
class AdminBarberScheduleSecurityTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtService jwtService;
    @MockitoBean BarberScheduleService scheduleService;
    @MockitoBean TimeOffService timeOffService;

    private static final String URL = "/api/admin/barbers/5/working-hours";
    private static final String BODY = "{\"shifts\":[]}";

    private String tokenFor(Role role) {
        User u = User.builder().id(5L).fullName("U").phone("0900000000").passwordHash("h").role(role).build();
        return "Bearer " + jwtService.createAccessToken(u).value();
    }

    @Test
    void noToken_returns401() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerAndBarber_areForbidden() throws Exception {
        for (Role role : List.of(Role.CUSTOMER, Role.BARBER)) {
            String token = tokenFor(role);
            mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content(BODY))
                    .andExpect(status().isForbidden());
        }
        verify(scheduleService, never()).replaceWorkingHours(any(), any());
    }

    @Test
    void timeOff_customerAndBarberForbidden_noTokenUnauthorized() throws Exception {
        String url = "/api/admin/barbers/5/time-off";
        String body = "{\"startAt\":\"2027-01-05T08:00:00\",\"endAt\":\"2027-01-05T12:00:00\"}";

        mockMvc.perform(get(url)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete(url + "/1")).andExpect(status().isUnauthorized());
        for (Role role : List.of(Role.CUSTOMER, Role.BARBER)) {
            String token = tokenFor(role);
            mockMvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isForbidden());
            mockMvc.perform(post(url).header(HttpHeaders.AUTHORIZATION, token)
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete(url + "/1").header(HttpHeaders.AUTHORIZATION, token))
                    .andExpect(status().isForbidden());
        }
        verify(timeOffService, never()).create(any(), any());
        verify(timeOffService, never()).delete(any(), any());
    }

    @Test
    void timeOff_adminCanListAndDelete() throws Exception {
        when(timeOffService.getUpcoming(5L)).thenReturn(List.of());
        String token = tokenFor(Role.ADMIN);

        mockMvc.perform(get("/api/admin/barbers/5/time-off").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/api/admin/barbers/5/time-off/1").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNoContent());
    }

    @Test
    void admin_canReadAndReplace() throws Exception {
        WorkingHoursResponse empty = new WorkingHoursResponse(5L, LocalTime.of(8, 0), LocalTime.of(21, 0), 15, List.of());
        when(scheduleService.getWorkingHours(5L)).thenReturn(empty);
        when(scheduleService.replaceWorkingHours(eq(5L), any())).thenReturn(empty);
        String token = tokenFor(Role.ADMIN);

        mockMvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, token)).andExpect(status().isOk());
        mockMvc.perform(put(URL).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }
}
