package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.TestcontainersConfiguration;
import com.example.barber.dto.BarberCreateRequest;
import com.example.barber.dto.TimeOffRequest;
import com.example.barber.dto.TimeOffResponse;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.TimeOffRepository;

// Luồng thật trên MySQL (Testcontainers): bảng time_off từ V4, chồng giờ, xoá. Mỗi test rollback.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=" + TestcontainersConfiguration.TEST_JWT_SECRET)
@Transactional
class TimeOffServiceIntegrationTest {

    @Autowired TimeOffService timeOffService;
    @Autowired BarberService barberService;
    @Autowired TimeOffRepository timeOffRepository;
    @Autowired Clock clock;

    private Long barberId;
    private Long otherBarberId;
    private LocalDateTime tomorrow8h; // ngày mai 08:00, luôn ở tương lai và đúng bước 15 phút

    @BeforeEach
    void setUp() {
        barberId = barberService.createBarber(
                new BarberCreateRequest("Thợ Nghỉ", "0944444441", null, "secret1", null, null, 1)).id();
        otherBarberId = barberService.createBarber(
                new BarberCreateRequest("Thợ Khác", "0944444442", null, "secret1", null, null, 1)).id();
        tomorrow8h = LocalDateTime.now(clock).truncatedTo(ChronoUnit.DAYS).plusDays(1).withHour(8);
    }

    private TimeOffRequest req(LocalDateTime start, LocalDateTime end) {
        return new TimeOffRequest(start, end, "Việc riêng");
    }

    @Test
    void create_thenListUpcoming_sortedByStart() {
        timeOffService.create(barberId, req(tomorrow8h.plusDays(3), tomorrow8h.plusDays(3).plusHours(4)));
        TimeOffResponse first = timeOffService.create(barberId, req(tomorrow8h, tomorrow8h.plusDays(1).withHour(21)));

        assertThat(timeOffService.getUpcoming(barberId)).extracting(TimeOffResponse::startAt)
                .containsExactly(tomorrow8h, tomorrow8h.plusDays(3));
        assertThat(timeOffRepository.findById(first.id()).orElseThrow().getReason()).isEqualTo("Việc riêng");
        assertThat(timeOffService.getUpcoming(otherBarberId)).isEmpty();
    }

    @Test
    void overlap_isRejected_butTouchingAndOtherBarberAreAllowed() {
        timeOffService.create(barberId, req(tomorrow8h, tomorrow8h.plusHours(4))); // 08:00–12:00

        assertThatThrownBy(() -> timeOffService.create(barberId, req(tomorrow8h.plusHours(3), tomorrow8h.plusHours(6))))
                .isInstanceOf(AlreadyExistsException.class);

        // Kết thúc 12:00 và bắt đầu 12:00 không tính là chồng (DATABASE.md mục 4.1)
        timeOffService.create(barberId, req(tomorrow8h.plusHours(4), tomorrow8h.plusHours(6)));
        // Thợ khác cùng giờ: không liên quan
        timeOffService.create(otherBarberId, req(tomorrow8h, tomorrow8h.plusHours(4)));

        assertThat(timeOffService.getUpcoming(barberId)).hasSize(2);
    }

    @Test
    void delete_removesRow_andOtherBarbersIdIsNotFound() {
        TimeOffResponse created = timeOffService.create(barberId, req(tomorrow8h, tomorrow8h.plusHours(2)));

        assertThatThrownBy(() -> timeOffService.delete(otherBarberId, created.id()))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThat(timeOffRepository.existsById(created.id())).isTrue();

        timeOffService.delete(barberId, created.id());
        assertThat(timeOffRepository.existsById(created.id())).isFalse();
    }

    @Test
    void endedTimeOff_isKeptButNotListed() {
        TimeOffResponse created = timeOffService.create(barberId, req(tomorrow8h, tomorrow8h.plusHours(2)));
        // Giả lập khoảng nghỉ đã qua: sửa thẳng dòng trong database
        var entity = timeOffRepository.findById(created.id()).orElseThrow();
        entity.setStartAt(tomorrow8h.minusDays(3));
        entity.setEndAt(tomorrow8h.minusDays(2));
        timeOffRepository.saveAndFlush(entity);

        assertThat(timeOffService.getUpcoming(barberId)).isEmpty();
        assertThat(timeOffRepository.existsById(created.id())).isTrue();
    }
}
