package com.example.barber.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.barber.entity.WorkingHour;

public interface WorkingHourRepository extends JpaRepository<WorkingHour, Long> {

    List<WorkingHour> findByBarberIdOrderByDayOfWeekAscStartTimeAsc(Long barberId);

    // Xoá cả tuần bằng 1 câu DELETE (lưu lịch tuần = thay toàn bộ ca cũ).
    // Không clear persistence context: thợ đang bị khoá FOR UPDATE phải còn được quản lý để gắn vào ca mới.
    @Modifying(flushAutomatically = true)
    @Query("DELETE FROM WorkingHour w WHERE w.barber.id = :barberId")
    int deleteByBarberId(@Param("barberId") Long barberId);
}
