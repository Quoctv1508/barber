package com.example.barber.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.barber.entity.TimeOff;

public interface TimeOffRepository extends JpaRepository<TimeOff, Long> {

    // Khoảng nghỉ chưa kết thúc (endAt > now), sắp theo thời gian bắt đầu
    List<TimeOff> findByBarberIdAndEndAtAfterOrderByStartAtAsc(Long barberId, LocalDateTime now);

    /**
     * Khoảng nghỉ đầu tiên chồng với [start, end): start_at < end AND end_at > start
     * (DATABASE.md mục 4.1: kết thúc 10:00 và bắt đầu 10:00 không tính là chồng).
     */
    Optional<TimeOff> findFirstByBarberIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(
            Long barberId, LocalDateTime end, LocalDateTime start);

    // Chỉ xoá được khoảng nghỉ của đúng thợ trên URL
    Optional<TimeOff> findByIdAndBarberId(Long id, Long barberId);
}
