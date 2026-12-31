package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.barber.config.BookingProperties;
import com.example.barber.dto.WorkingHourRequest;
import com.example.barber.dto.WorkingHoursRequest;
import com.example.barber.dto.WorkingHoursResponse;
import com.example.barber.entity.Barber;
import com.example.barber.entity.Branch;
import com.example.barber.entity.WorkingHour;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.BarberRepository;
import com.example.barber.repository.WorkingHourRepository;

// Luật giờ làm DATABASE.md mục 4.7 (chi nhánh mở 08:00–21:00, bước slot 15 phút)
@ExtendWith(MockitoExtension.class)
class BarberScheduleServiceTest {

    @Mock BarberRepository barberRepository;
    @Mock WorkingHourRepository workingHourRepository;

    private BarberScheduleService service;
    private Barber barber;

    @BeforeEach
    void setUp() {
        BookingProperties booking = new BookingProperties(ZoneId.of("Asia/Ho_Chi_Minh"), Duration.ofMinutes(15),
                Duration.ofMinutes(30), Duration.ofDays(30), Duration.ofHours(2), Duration.ofMinutes(15));
        service = new BarberScheduleService(barberRepository, workingHourRepository, booking);

        Branch branch = new Branch();
        branch.setId(1L);
        branch.setOpenTime(LocalTime.of(8, 0));
        branch.setCloseTime(LocalTime.of(21, 0));
        barber = new Barber();
        barber.setId(5L);
        barber.setBranch(branch);
    }

    private static WorkingHourRequest shift(int day, String start, String end) {
        return new WorkingHourRequest(day, LocalTime.parse(start), LocalTime.parse(end));
    }

    private void barberExistsForUpdate() {
        when(barberRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(barber));
    }

    // Gọi replace với danh sách sai, trả về fieldErrors; kiểm tra luôn là không xoá / thêm ca nào
    private Map<String, String> errorsOf(WorkingHourRequest... shifts) {
        barberExistsForUpdate();
        InvalidFieldException ex = org.junit.jupiter.api.Assertions.assertThrows(InvalidFieldException.class,
                () -> service.replaceWorkingHours(5L, new WorkingHoursRequest(List.of(shifts))));
        verify(workingHourRepository, never()).deleteByBarberId(anyLong());
        verify(workingHourRepository, never()).saveAll(any());
        return ex.getFieldErrors();
    }

    @Test
    void replace_valid_deletesOldThenSavesSortedAndReturnsBranchLimits() {
        barberExistsForUpdate();
        when(workingHourRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkingHoursResponse res = service.replaceWorkingHours(5L, new WorkingHoursRequest(List.of(
                shift(2, "14:00", "21:00"),
                shift(1, "09:00", "12:00"),
                shift(2, "08:00", "12:00"))));

        verify(workingHourRepository).deleteByBarberId(5L);
        assertThat(res.barberId()).isEqualTo(5L);
        assertThat(res.openTime()).isEqualTo(LocalTime.of(8, 0));
        assertThat(res.closeTime()).isEqualTo(LocalTime.of(21, 0));
        assertThat(res.stepMinutes()).isEqualTo(15);
        assertThat(res.shifts()).extracting(s -> s.dayOfWeek() + " " + s.startTime())
                .containsExactly("1 09:00", "2 08:00", "2 14:00");
    }

    @Test
    void replace_emptyList_meansDayOffAllWeek() {
        barberExistsForUpdate();
        when(workingHourRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkingHoursResponse res = service.replaceWorkingHours(5L, new WorkingHoursRequest(List.of()));

        verify(workingHourRepository).deleteByBarberId(5L);
        assertThat(res.shifts()).isEmpty();
    }

    @Test
    void replace_touchingShiftsAndSameHoursOnOtherDays_areAllowed() {
        barberExistsForUpdate();
        when(workingHourRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkingHoursResponse res = service.replaceWorkingHours(5L, new WorkingHoursRequest(List.of(
                shift(1, "08:00", "12:00"),
                shift(1, "12:00", "21:00"),
                shift(7, "08:00", "12:00"))));

        assertThat(res.shifts()).hasSize(3);
    }

    @Test
    void replace_endNotAfterStart_returnsErrorOnEndTime() {
        assertThat(errorsOf(shift(1, "10:00", "10:00"), shift(1, "15:00", "14:00")))
                .containsEntry("shifts[0].endTime", "Giờ kết thúc phải sau giờ bắt đầu")
                .containsEntry("shifts[1].endTime", "Giờ kết thúc phải sau giờ bắt đầu");
    }

    @Test
    void replace_outsideBranchHours_returnsErrors() {
        assertThat(errorsOf(shift(1, "07:45", "12:00"), shift(2, "18:00", "21:15")))
                .containsEntry("shifts[0].startTime", "Ca làm phải nằm trong giờ mở cửa 08:00–21:00")
                .containsEntry("shifts[1].endTime", "Ca làm phải nằm trong giờ mở cửa 08:00–21:00");
    }

    @Test
    void replace_notMultipleOfSlotStep_returnsErrors() {
        assertThat(errorsOf(shift(1, "09:10", "12:00"), shift(2, "09:00", "11:50")))
                .containsEntry("shifts[0].startTime", "Giờ phải là bội số của 15 phút")
                .containsEntry("shifts[1].endTime", "Giờ phải là bội số của 15 phút");
    }

    @Test
    void replace_overlapSameDay_returnsErrorOnLaterShift() {
        Map<String, String> errors = errorsOf(
                shift(3, "13:00", "18:00"),
                shift(3, "09:00", "17:00"));

        assertThat(errors).containsOnlyKeys("shifts[0].startTime")
                .containsEntry("shifts[0].startTime", "Trùng giờ với ca 09:00–17:00 cùng ngày");
    }

    @Test
    void replace_overlapWithLongShiftNotAdjacentInOrder_isDetected() {
        // 09–17 bao cả 10–11 và 12–13: ca 12–13 phải bị báo dù ca liền trước (10–11) không chồng với nó
        Map<String, String> errors = errorsOf(
                shift(4, "09:00", "17:00"),
                shift(4, "10:00", "11:00"),
                shift(4, "12:00", "13:00"));

        assertThat(errors).containsOnlyKeys("shifts[1].startTime", "shifts[2].startTime");
    }

    @Test
    void replace_barberNotFound_returns404() {
        when(barberRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.replaceWorkingHours(99L, new WorkingHoursRequest(List.of())))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy thợ");
        verify(workingHourRepository, never()).deleteByBarberId(anyLong());
    }

    @Test
    void get_returnsShiftsWithBranchLimits() {
        WorkingHour w = new WorkingHour();
        w.setId(1L);
        w.setBarber(barber);
        w.setDayOfWeek(1);
        w.setStartTime(LocalTime.of(9, 0));
        w.setEndTime(LocalTime.of(12, 0));
        when(barberRepository.findById(5L)).thenReturn(Optional.of(barber));
        when(workingHourRepository.findByBarberIdOrderByDayOfWeekAscStartTimeAsc(5L)).thenReturn(List.of(w));

        WorkingHoursResponse res = service.getWorkingHours(5L);

        assertThat(res.shifts()).singleElement()
                .satisfies(s -> assertThat(s.endTime()).isEqualTo(LocalTime.of(12, 0)));
        assertThat(res.closeTime()).isEqualTo(LocalTime.of(21, 0));
    }

    @Test
    void get_barberNotFound_returns404() {
        when(barberRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getWorkingHours(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
