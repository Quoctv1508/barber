package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.barber.config.BookingProperties;
import com.example.barber.dto.TimeOffRequest;
import com.example.barber.dto.TimeOffResponse;
import com.example.barber.entity.Barber;
import com.example.barber.entity.TimeOff;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.BarberRepository;
import com.example.barber.repository.TimeOffRepository;

// Luật ngày nghỉ DATABASE.md mục 4.7. "Bây giờ" cố định: 01/01/2027 10:00 giờ VN.
@ExtendWith(MockitoExtension.class)
class TimeOffServiceTest {

    private static final ZoneId VN = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 1, 10, 0);

    @Mock BarberRepository barberRepository;
    @Mock TimeOffRepository timeOffRepository;

    private TimeOffService service;
    private Barber barber;

    @BeforeEach
    void setUp() {
        BookingProperties booking = new BookingProperties(VN, Duration.ofMinutes(15), Duration.ofMinutes(30),
                Duration.ofDays(30), Duration.ofHours(2), Duration.ofMinutes(15));
        Clock clock = Clock.fixed(NOW.atZone(VN).toInstant(), VN);
        service = new TimeOffService(barberRepository, timeOffRepository, booking, clock);
        barber = new Barber();
        barber.setId(5L);
    }

    private static TimeOffRequest req(String start, String end, String reason) {
        return new TimeOffRequest(LocalDateTime.parse(start), LocalDateTime.parse(end), reason);
    }

    private static TimeOff timeOff(long id, String start, String end) {
        TimeOff t = new TimeOff();
        t.setId(id);
        t.setStartAt(LocalDateTime.parse(start));
        t.setEndAt(LocalDateTime.parse(end));
        return t;
    }

    private void barberLocked() {
        when(barberRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(barber));
    }

    private Map<String, String> errorsOf(TimeOffRequest request) {
        barberLocked();
        InvalidFieldException ex = org.junit.jupiter.api.Assertions.assertThrows(InvalidFieldException.class,
                () -> service.create(5L, request));
        verify(timeOffRepository, never()).saveAndFlush(any());
        return ex.getFieldErrors();
    }

    @Test
    void create_valid_savesTrimmedReasonAndChecksOverlapWithSameRange() {
        barberLocked();
        when(timeOffRepository.findFirstByBarberIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(
                5L, LocalDateTime.parse("2027-01-07T21:00:00"), LocalDateTime.parse("2027-01-05T08:00:00")))
                .thenReturn(Optional.empty());
        when(timeOffRepository.saveAndFlush(any(TimeOff.class))).thenAnswer(inv -> {
            TimeOff t = inv.getArgument(0);
            t.setId(9L);
            return t;
        });

        TimeOffResponse res = service.create(5L, req("2027-01-05T08:00:00", "2027-01-07T21:00:00", "  Về quê  "));

        ArgumentCaptor<TimeOff> captor = ArgumentCaptor.forClass(TimeOff.class);
        verify(timeOffRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getBarber()).isSameAs(barber);
        assertThat(captor.getValue().getReason()).isEqualTo("Về quê");
        assertThat(res.id()).isEqualTo(9L);
    }

    @Test
    void create_blankReason_savesNull() {
        barberLocked();
        when(timeOffRepository.findFirstByBarberIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(
                anyLong(), any(), any())).thenReturn(Optional.empty());
        when(timeOffRepository.saveAndFlush(any(TimeOff.class))).thenAnswer(inv -> inv.getArgument(0));

        TimeOffResponse res = service.create(5L, req("2027-01-02T08:00:00", "2027-01-02T12:00:00", "   "));

        assertThat(res.reason()).isNull();
    }

    @Test
    void create_alreadyStartedButNotEnded_isAllowed() {
        // Đang nghỉ (bắt đầu 08:00, giờ là 10:00) vẫn thêm được: vd thợ báo ốm giữa buổi
        barberLocked();
        when(timeOffRepository.findFirstByBarberIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(
                anyLong(), any(), any())).thenReturn(Optional.empty());
        when(timeOffRepository.saveAndFlush(any(TimeOff.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.create(5L, req("2027-01-01T08:00:00", "2027-01-01T21:00:00", null))).isNotNull();
    }

    @Test
    void create_endNotAfterStart_returns400() {
        assertThat(errorsOf(req("2027-01-05T12:00:00", "2027-01-05T12:00:00", null)))
                .containsEntry("endAt", "Thời gian kết thúc phải sau thời gian bắt đầu");
    }

    @Test
    void create_alreadyEnded_returns400() {
        assertThat(errorsOf(req("2026-12-30T08:00:00", "2027-01-01T10:00:00", null)))
                .containsEntry("endAt", "Khoảng nghỉ đã kết thúc, không cần thêm");
    }

    @Test
    void create_notMultipleOfSlotStep_returns400ForEachField() {
        assertThat(errorsOf(req("2027-01-05T08:10:00", "2027-01-05T12:00:30", null)))
                .containsEntry("startAt", "Giờ phải là bội số của 15 phút")
                .containsEntry("endAt", "Giờ phải là bội số của 15 phút");
    }

    @Test
    void create_overlapsExisting_returns409AndSavesNothing() {
        barberLocked();
        when(timeOffRepository.findFirstByBarberIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(
                anyLong(), any(), any()))
                .thenReturn(Optional.of(timeOff(3L, "2027-01-05T08:00:00", "2027-01-07T21:00:00")));

        assertThatThrownBy(() -> service.create(5L, req("2027-01-06T08:00:00", "2027-01-06T12:00:00", null)))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Trùng với khoảng nghỉ 05/01/2027 08:00 – 07/01/2027 21:00")
                .extracting("field").isEqualTo("startAt");
        verify(timeOffRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_barberNotFound_returns404() {
        when(barberRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(99L, req("2027-01-05T08:00:00", "2027-01-05T12:00:00", null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy thợ");
    }

    @Test
    void getUpcoming_usesClockNow() {
        when(barberRepository.existsById(5L)).thenReturn(true);
        when(timeOffRepository.findByBarberIdAndEndAtAfterOrderByStartAtAsc(5L, NOW))
                .thenReturn(List.of(timeOff(1L, "2027-01-05T08:00:00", "2027-01-05T12:00:00")));

        assertThat(service.getUpcoming(5L)).extracting(TimeOffResponse::id).containsExactly(1L);
    }

    @Test
    void getUpcoming_barberNotFound_returns404() {
        when(barberRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.getUpcoming(99L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_removesOwnTimeOff() {
        TimeOff t = timeOff(9L, "2027-01-05T08:00:00", "2027-01-05T12:00:00");
        when(barberRepository.existsById(5L)).thenReturn(true);
        when(timeOffRepository.findByIdAndBarberId(9L, 5L)).thenReturn(Optional.of(t));

        service.delete(5L, 9L);

        verify(timeOffRepository).delete(t);
    }

    @Test
    void delete_timeOffOfOtherBarber_returns404() {
        when(barberRepository.existsById(5L)).thenReturn(true);
        when(timeOffRepository.findByIdAndBarberId(9L, 5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(5L, 9L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy khoảng nghỉ");
        verify(timeOffRepository, never()).delete(any());
    }
}
