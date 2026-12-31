package com.example.barber.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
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
import com.example.barber.service.TimeOffService;
import com.example.barber.dto.TimeOffRequest;
import com.example.barber.dto.TimeOffResponse;
import com.example.barber.exception.AlreadyExistsException;

// Contract + validate + mã lỗi của /api/admin/barbers/{id}/working-hours
// (security tắt; phân quyền test ở AdminBarberScheduleSecurityTest)
@WebMvcTest(AdminBarberScheduleController.class)
@Import(BookingConfig.class) // bean Clock cho GlobalExceptionHandler
@AutoConfigureMockMvc(addFilters = false)
class AdminBarberScheduleControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean BarberScheduleService scheduleService;
    @MockitoBean TimeOffService timeOffService;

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

    // ===== Ngày nghỉ =====

    private static final String TIME_OFF_URL = "/api/admin/barbers/5/time-off";

    private static TimeOffResponse sampleTimeOff() {
        return new TimeOffResponse(9L, LocalDateTime.of(2027, 1, 5, 8, 0), LocalDateTime.of(2027, 1, 7, 21, 0), "Về quê");
    }

    @Test
    void getTimeOff_returnsVietnamTimeWithoutZone() throws Exception {
        when(timeOffService.getUpcoming(5L)).thenReturn(List.of(sampleTimeOff()));

        mockMvc.perform(get(TIME_OFF_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(9))
                .andExpect(jsonPath("$[0].startAt").value("2027-01-05T08:00:00"))
                .andExpect(jsonPath("$[0].endAt").value("2027-01-07T21:00:00"))
                .andExpect(jsonPath("$[0].reason").value("Về quê"));
    }

    @Test
    void createTimeOff_valid_returns201WithLocation() throws Exception {
        when(timeOffService.create(eq(5L), any(TimeOffRequest.class))).thenReturn(sampleTimeOff());

        mockMvc.perform(post(TIME_OFF_URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"startAt":"2027-01-05T08:00:00","endAt":"2027-01-07T21:00:00","reason":"Về quê"}
                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/admin/barbers/5/time-off/9"))
                .andExpect(jsonPath("$.id").value(9));

        ArgumentCaptor<TimeOffRequest> captor = ArgumentCaptor.forClass(TimeOffRequest.class);
        verify(timeOffService).create(eq(5L), captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().startAt())
                .isEqualTo(LocalDateTime.of(2027, 1, 5, 8, 0));
    }

    @Test
    void createTimeOff_missingTimesAndLongReason_returns400() throws Exception {
        mockMvc.perform(post(TIME_OFF_URL).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"" + "a".repeat(256) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startAt").exists())
                .andExpect(jsonPath("$.fieldErrors.endAt").exists())
                .andExpect(jsonPath("$.fieldErrors.reason").exists());

        verify(timeOffService, never()).create(any(), any());
    }

    @Test
    void createTimeOff_badDateFormat_returns400() throws Exception {
        mockMvc.perform(post(TIME_OFF_URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"startAt":"05/01/2027 08:00","endAt":"2027-01-07T21:00:00"}
                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTimeOff_overlap_returns409WithFieldError() throws Exception {
        when(timeOffService.create(eq(5L), any()))
                .thenThrow(new AlreadyExistsException("startAt", "Trùng với khoảng nghỉ 05/01/2027 08:00 – 07/01/2027 21:00"));

        mockMvc.perform(post(TIME_OFF_URL).contentType(MediaType.APPLICATION_JSON).content("""
                {"startAt":"2027-01-06T08:00:00","endAt":"2027-01-06T12:00:00"}
                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.fieldErrors.startAt")
                        .value("Trùng với khoảng nghỉ 05/01/2027 08:00 – 07/01/2027 21:00"));
    }

    @Test
    void deleteTimeOff_returns204() throws Exception {
        mockMvc.perform(delete(TIME_OFF_URL + "/9")).andExpect(status().isNoContent());

        verify(timeOffService).delete(5L, 9L);
    }

    @Test
    void deleteTimeOff_notFound_returns404() throws Exception {
        org.mockito.Mockito.doThrow(new ResourceNotFoundException("Không tìm thấy khoảng nghỉ"))
                .when(timeOffService).delete(5L, 99L);

        mockMvc.perform(delete(TIME_OFF_URL + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy khoảng nghỉ"));
    }

    @Test
    void put_nonNumericBarberId_returns400() throws Exception {
        mockMvc.perform(put("/api/admin/barbers/abc/working-hours").contentType(MediaType.APPLICATION_JSON)
                .content("{\"shifts\":[]}"))
                .andExpect(status().isBadRequest());
    }
}
