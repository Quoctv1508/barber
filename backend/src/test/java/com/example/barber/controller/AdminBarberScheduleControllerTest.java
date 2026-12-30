package com.example.barber.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.barber.config.BookingConfig;
import com.example.barber.dto.WorkingHourResponse;
import com.example.barber.dto.WorkingHoursRequest;
import com.example.barber.dto.WorkingHoursResponse;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.service.BarberScheduleService;

// Contract + validate + mã lỗi của /api/admin/barbers/{id}/working-hours
// (security tắt; phân quyền test ở AdminBarberScheduleSecurityTest)
@WebMvcTest(AdminBarberScheduleController.class)
@Import(BookingConfig.class) // bean Clock cho GlobalExceptionHandler
@AutoConfigureMockMvc(addFilters = false)
class AdminBarberScheduleControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean BarberScheduleService scheduleService;

    private static final String URL = "/api/admin/barbers/5/working-hours";

    private static WorkingHoursResponse sample() {
        return new WorkingHoursResponse(5L, LocalTime.of(8, 0), LocalTime.of(21, 0), 15,
                List.of(new WorkingHourResponse(1L, 1, LocalTime.of(9, 0), LocalTime.of(12, 30))));
    }

    @Test
    void get_returnsTimesAsHourMinute() throws Exception {
        when(scheduleService.getWorkingHours(5L)).thenReturn(sample());

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.barberId").value(5))
                .andExpect(jsonPath("$.openTime").value("08:00"))
                .andExpect(jsonPath("$.closeTime").value("21:00"))
                .andExpect(jsonPath("$.stepMinutes").value(15))
                .andExpect(jsonPath("$.shifts[0].dayOfWeek").value(1))
                .andExpect(jsonPath("$.shifts[0].startTime").value("09:00"))
                .andExpect(jsonPath("$.shifts[0].endTime").value("12:30"));
    }

    @Test
    void get_barberNotFound_returns404() throws Exception {
        when(scheduleService.getWorkingHours(99L)).thenThrow(new ResourceNotFoundException("Không tìm thấy thợ"));

        mockMvc.perform(get("/api/admin/barbers/99/working-hours"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy thợ"));
    }

    @Test
    void put_valid_parsesHourMinuteAndReturns200() throws Exception {
        when(scheduleService.replaceWorkingHours(eq(5L), any())).thenReturn(sample());

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"shifts":[{"dayOfWeek":1,"startTime":"09:00","endTime":"12:30"}]}
                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shifts[0].endTime").value("12:30"));

        ArgumentCaptor<WorkingHoursRequest> captor = ArgumentCaptor.forClass(WorkingHoursRequest.class);
        verify(scheduleService).replaceWorkingHours(eq(5L), captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().shifts().get(0).endTime())
                .isEqualTo(LocalTime.of(12, 30));
    }

    @Test
    void put_missingShifts_returns400() throws Exception {
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.shifts").exists());

        verify(scheduleService, never()).replaceWorkingHours(any(), any());
    }

    @Test
    void put_invalidShiftFields_returnsErrorsByPosition() throws Exception {
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"shifts":[
                  {"dayOfWeek":1,"startTime":"09:00","endTime":"12:00"},
                  {"dayOfWeek":8,"startTime":null,"endTime":"12:00"}
                ]}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors['shifts[1].dayOfWeek']").exists())
                .andExpect(jsonPath("$.fieldErrors['shifts[1].startTime']").exists())
                .andExpect(jsonPath("$.fieldErrors['shifts[0].dayOfWeek']").doesNotExist());

        verify(scheduleService, never()).replaceWorkingHours(any(), any());
    }

    @Test
    void put_badTimeFormat_returns400() throws Exception {
        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"shifts":[{"dayOfWeek":1,"startTime":"9h","endTime":"12:00"}]}
                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void put_businessRuleErrors_returnAllFieldErrors() throws Exception {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("shifts[0].startTime", "Ca làm phải nằm trong giờ mở cửa 08:00–21:00");
        errors.put("shifts[1].startTime", "Trùng giờ với ca 09:00–17:00 cùng ngày");
        when(scheduleService.replaceWorkingHours(eq(5L), any())).thenThrow(new InvalidFieldException(errors));

        mockMvc.perform(put(URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"shifts":[
                  {"dayOfWeek":1,"startTime":"07:00","endTime":"12:00"},
                  {"dayOfWeek":2,"startTime":"10:00","endTime":"11:00"}
                ]}
                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dữ liệu không hợp lệ"))
                .andExpect(jsonPath("$.fieldErrors['shifts[0].startTime']")
                        .value("Ca làm phải nằm trong giờ mở cửa 08:00–21:00"))
                .andExpect(jsonPath("$.fieldErrors['shifts[1].startTime']")
                        .value("Trùng giờ với ca 09:00–17:00 cùng ngày"));
    }

    @Test
    void put_nonNumericBarberId_returns400() throws Exception {
        mockMvc.perform(put("/api/admin/barbers/abc/working-hours").contentType(MediaType.APPLICATION_JSON)
                .content("{\"shifts\":[]}"))
                .andExpect(status().isBadRequest());
    }
}
