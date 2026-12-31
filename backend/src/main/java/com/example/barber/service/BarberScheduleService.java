package com.example.barber.service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.config.BookingProperties;
import com.example.barber.dto.WorkingHourRequest;
import com.example.barber.dto.WorkingHourResponse;
import com.example.barber.dto.WorkingHoursRequest;
import com.example.barber.dto.WorkingHoursResponse;
import com.example.barber.entity.Barber;
import com.example.barber.entity.Branch;
import com.example.barber.entity.WorkingHour;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.BarberRepository;
import com.example.barber.repository.WorkingHourRepository;

import lombok.RequiredArgsConstructor;

/**
 * Lịch làm của thợ cho admin (DATABASE.md mục 3.7, 4.7). Thợ bị khoá vẫn sửa được lịch
 * (mở khoá lại là dùng tiếp), nhưng không nhận lịch hẹn mới.
 */
@Service
@RequiredArgsConstructor
public class BarberScheduleService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final Comparator<WorkingHour> BY_DAY_THEN_START =
            Comparator.comparing(WorkingHour::getDayOfWeek).thenComparing(WorkingHour::getStartTime);

    private final BarberRepository barberRepository;
    private final WorkingHourRepository workingHourRepository;
    private final BookingProperties booking;

    @Transactional(readOnly = true)
    public WorkingHoursResponse getWorkingHours(Long barberId) {
        Barber barber = barberRepository.findById(barberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thợ"));
        return toResponse(barber, workingHourRepository.findByBarberIdOrderByDayOfWeekAscStartTimeAsc(barberId));
    }

    /**
     * Lưu cả tuần: xoá hết ca cũ rồi thêm danh sách mới, trong 1 transaction.
     * Khoá dòng thợ trước để hai lần lưu cùng lúc (hoặc lưu lịch trong lúc khách đặt) không chen nhau.
     * Sai ở bất kỳ ca nào -> 400 kèm lỗi từng ô, không ca nào bị đổi.
     */
    @Transactional
    public WorkingHoursResponse replaceWorkingHours(Long barberId, WorkingHoursRequest req) {
        Barber barber = barberRepository.findByIdForUpdate(barberId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thợ"));
        validate(req.shifts(), barber.getBranch());

        workingHourRepository.deleteByBarberId(barberId);
        List<WorkingHour> saved = workingHourRepository.saveAll(req.shifts().stream()
                .map(s -> {
                    WorkingHour w = new WorkingHour();
                    w.setBarber(barber);
                    w.setDayOfWeek(s.dayOfWeek());
                    w.setStartTime(s.startTime());
                    w.setEndTime(s.endTime());
                    return w;
                })
                .toList());
        return toResponse(barber, saved.stream().sorted(BY_DAY_THEN_START).toList());
    }

    // Luật DATABASE.md mục 4.7. Gom hết lỗi (theo vị trí ca) để form hiện lỗi ở mọi dòng sai trong 1 lần.
    private void validate(List<WorkingHourRequest> shifts, Branch branch) {
        Map<String, String> errors = new LinkedHashMap<>();
        LocalTime open = branch.getOpenTime();
        LocalTime close = branch.getCloseTime();
        String openHours = open.format(HH_MM) + "–" + close.format(HH_MM);
        long stepSeconds = booking.slotStep().toSeconds();
        String stepMessage = "Giờ phải là bội số của " + booking.slotStep().toMinutes() + " phút";

        for (int i = 0; i < shifts.size(); i++) {
            WorkingHourRequest s = shifts.get(i);
            String start = "shifts[" + i + "].startTime";
            String end = "shifts[" + i + "].endTime";

            if (!s.endTime().isAfter(s.startTime())) {
                errors.putIfAbsent(end, "Giờ kết thúc phải sau giờ bắt đầu");
            }
            if (s.startTime().isBefore(open)) {
                errors.putIfAbsent(start, "Ca làm phải nằm trong giờ mở cửa " + openHours);
            }
            if (s.endTime().isAfter(close)) {
                errors.putIfAbsent(end, "Ca làm phải nằm trong giờ mở cửa " + openHours);
            }
            if (s.startTime().toSecondOfDay() % stepSeconds != 0) {
                errors.putIfAbsent(start, stepMessage);
            }
            if (s.endTime().toSecondOfDay() % stepSeconds != 0) {
                errors.putIfAbsent(end, stepMessage);
            }
        }

        checkOverlaps(shifts, errors);

        if (!errors.isEmpty()) {
            throw new InvalidFieldException(errors);
        }
    }

    // Các ca cùng ngày không được chồng nhau. Ca kết thúc 12:00 và ca bắt đầu 12:00 không tính là chồng.
    private static void checkOverlaps(List<WorkingHourRequest> shifts, Map<String, String> errors) {
        List<Integer> order = IntStream.range(0, shifts.size())
                .filter(i -> shifts.get(i).endTime().isAfter(shifts.get(i).startTime())) // ca sai giờ đã báo lỗi ở trên
                .boxed()
                .sorted(Comparator.comparing((Integer i) -> shifts.get(i).dayOfWeek())
                        .thenComparing(i -> shifts.get(i).startTime()))
                .toList();

        Integer latest = null; // ca kết thúc muộn nhất trong các ca đã duyệt của ngày đang xét
        for (int i : order) {
            WorkingHourRequest cur = shifts.get(i);
            if (latest != null && shifts.get(latest).dayOfWeek().equals(cur.dayOfWeek())) {
                WorkingHourRequest prev = shifts.get(latest);
                if (cur.startTime().isBefore(prev.endTime())) {
                    errors.putIfAbsent("shifts[" + i + "].startTime", "Trùng giờ với ca "
                            + prev.startTime().format(HH_MM) + "–" + prev.endTime().format(HH_MM) + " cùng ngày");
                }
                if (cur.endTime().isAfter(prev.endTime())) {
                    latest = i;
                }
            } else {
                latest = i;
            }
        }
    }

    private WorkingHoursResponse toResponse(Barber barber, List<WorkingHour> shifts) {
        Branch branch = barber.getBranch();
        return new WorkingHoursResponse(
                barber.getId(),
                branch.getOpenTime(),
                branch.getCloseTime(),
                (int) booking.slotStep().toMinutes(),
                shifts.stream().map(WorkingHourResponse::from).toList());
    }
}
