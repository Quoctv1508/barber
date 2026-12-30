package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.TestcontainersConfiguration;
import com.example.barber.dto.BarberCreateRequest;
import com.example.barber.dto.WorkingHourRequest;
import com.example.barber.dto.WorkingHoursRequest;
import com.example.barber.dto.WorkingHoursResponse;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.repository.WorkingHourRepository;

// Luồng thật trên MySQL (Testcontainers): lưu lịch tuần, thay lịch cũ, lịch sai không đổi gì. Mỗi test rollback.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=" + TestcontainersConfiguration.TEST_JWT_SECRET)
@Transactional
class BarberScheduleServiceIntegrationTest {

    @Autowired BarberScheduleService scheduleService;
    @Autowired BarberService barberService;
    @Autowired WorkingHourRepository workingHourRepository;

    private Long barberId;

    @BeforeEach
    void createBarber() {
        barberId = barberService.createBarber(
                new BarberCreateRequest("Thợ Lịch", "0933333331", null, "secret1", null, null, 1)).id();
    }

    private static WorkingHourRequest shift(int day, String start, String end) {
        return new WorkingHourRequest(day, LocalTime.parse(start), LocalTime.parse(end));
    }

    @Test
    void newBarber_hasNoShifts_andSeededBranchHours() {
        WorkingHoursResponse res = scheduleService.getWorkingHours(barberId);

        assertThat(res.shifts()).isEmpty();
        assertThat(res.openTime()).isEqualTo(LocalTime.of(8, 0)); // V3__seed_default_branch.sql
        assertThat(res.closeTime()).isEqualTo(LocalTime.of(21, 0));
        assertThat(res.stepMinutes()).isEqualTo(15); // booking.slot-step
    }

    @Test
    void replace_persistsShifts_thenReplacingRemovesOldOnes() {
        scheduleService.replaceWorkingHours(barberId, new WorkingHoursRequest(List.of(
                shift(1, "09:00", "12:00"),
                shift(1, "14:00", "21:00"),
                shift(7, "08:00", "12:00"))));

        WorkingHoursResponse first = scheduleService.getWorkingHours(barberId);
        assertThat(first.shifts()).extracting(s -> s.dayOfWeek() + " " + s.startTime() + "-" + s.endTime())
                .containsExactly("1 09:00-12:00", "1 14:00-21:00", "7 08:00-12:00");

        scheduleService.replaceWorkingHours(barberId, new WorkingHoursRequest(List.of(shift(3, "10:00", "18:00"))));

        WorkingHoursResponse second = scheduleService.getWorkingHours(barberId);
        assertThat(second.shifts()).singleElement()
                .satisfies(s -> assertThat(s.dayOfWeek()).isEqualTo(3));
        assertThat(workingHourRepository.findByBarberIdOrderByDayOfWeekAscStartTimeAsc(barberId)).hasSize(1);
    }

    @Test
    void replace_invalid_keepsExistingShifts() {
        scheduleService.replaceWorkingHours(barberId, new WorkingHoursRequest(List.of(shift(2, "09:00", "17:00"))));

        assertThatThrownBy(() -> scheduleService.replaceWorkingHours(barberId, new WorkingHoursRequest(List.of(
                shift(2, "09:00", "12:00"),
                shift(2, "11:00", "13:00")))))
                .isInstanceOf(InvalidFieldException.class);

        assertThat(scheduleService.getWorkingHours(barberId).shifts()).singleElement()
                .satisfies(s -> assertThat(s.endTime()).isEqualTo(LocalTime.of(17, 0)));
    }

    @Test
    void lockedBarber_canStillHaveScheduleEdited() {
        barberService.setActive(barberId, false);

        WorkingHoursResponse res = scheduleService.replaceWorkingHours(barberId,
                new WorkingHoursRequest(List.of(shift(5, "08:00", "21:00"))));

        assertThat(res.shifts()).hasSize(1);
    }
}
