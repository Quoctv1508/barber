package com.example.barber.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

import lombok.RequiredArgsConstructor;

/**
 * Ngày nghỉ / bận đột xuất của thợ cho admin (DATABASE.md mục 3.8, 4.7).
 * Khoảng nghỉ có thể kéo dài nhiều ngày, không bắt buộc nằm trong giờ mở cửa.
 * Xoá là xoá hẳn: time_off không gắn với lịch sử lịch hẹn.
 */
@Service
@RequiredArgsConstructor
public class TimeOffService {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final BarberRepository barberRepository;
    private final TimeOffRepository timeOffRepository;
    private final BookingProperties booking;
    private final Clock clock; // theo booking.zone

    // Các khoảng nghỉ chưa kết thúc (đang nghỉ hoặc sắp tới). Khoảng đã qua vẫn giữ trong database.
    @Transactional(readOnly = true)
    public List<TimeOffResponse> getUpcoming(Long barberId) {
        requireBarber(barberId);
        return timeOffRepository.findByBarberIdAndEndAtAfterOrderByStartAtAsc(barberId, LocalDateTime.now(clock))
                .stream().map(TimeOffResponse::from).toList();
    }

    /**
     * Thêm khoảng nghỉ. Khoá dòng thợ trước (giống bước 1 của mục 4.1) để hai lần thêm cùng lúc
     * không cùng lọt qua bước kiểm tra chồng, và không chen với lúc khách đặt lịch.
     */
    @Transactional
    public TimeOffResponse create(Long barberId, TimeOffRequest req) {
        Barber barber = barberRepository.findByIdForUpdate(barberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thợ"));
        validate(req);

        timeOffRepository
                .findFirstByBarberIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(
                        barberId, req.endAt(), req.startAt())
                .ifPresent(existing -> {
                    throw new AlreadyExistsException("startAt", "Trùng với khoảng nghỉ "
                            + existing.getStartAt().format(DISPLAY) + " – " + existing.getEndAt().format(DISPLAY));
                });

        TimeOff t = new TimeOff();
        t.setBarber(barber);
        t.setStartAt(req.startAt());
        t.setEndAt(req.endAt());
        t.setReason(blankToNull(req.reason()));
        return TimeOffResponse.from(timeOffRepository.saveAndFlush(t));
    }

    @Transactional
    public void delete(Long barberId, Long timeOffId) {
        requireBarber(barberId);
        TimeOff t = timeOffRepository.findByIdAndBarberId(timeOffId, barberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khoảng nghỉ"));
        timeOffRepository.delete(t);
    }

    // Luật DATABASE.md mục 4.7. Gom lỗi theo ô để form hiện hết trong 1 lần.
    private void validate(TimeOffRequest req) {
        Map<String, String> errors = new LinkedHashMap<>();
        long stepSeconds = booking.slotStep().toSeconds();
        String stepMessage = "Giờ phải là bội số của " + booking.slotStep().toMinutes() + " phút";

        if (!req.endAt().isAfter(req.startAt())) {
            errors.put("endAt", "Thời gian kết thúc phải sau thời gian bắt đầu");
        } else if (!req.endAt().isAfter(LocalDateTime.now(clock))) {
            errors.put("endAt", "Khoảng nghỉ đã kết thúc, không cần thêm");
        }
        if (req.startAt().toLocalTime().toSecondOfDay() % stepSeconds != 0) {
            errors.putIfAbsent("startAt", stepMessage);
        }
        if (req.endAt().toLocalTime().toSecondOfDay() % stepSeconds != 0) {
            errors.putIfAbsent("endAt", stepMessage);
        }

        if (!errors.isEmpty()) {
            throw new InvalidFieldException(errors);
        }
    }

    private void requireBarber(Long barberId) {
        if (!barberRepository.existsById(barberId)) {
            throw new ResourceNotFoundException("Không tìm thấy thợ");
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
