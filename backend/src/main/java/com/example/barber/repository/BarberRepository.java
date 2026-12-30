package com.example.barber.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.barber.entity.Barber;

import jakarta.persistence.LockModeType;

public interface BarberRepository extends JpaRepository<Barber, Long> {

    // Nạp kèm user + branch trong 1 query -> map sang DTO không bị N+1
    @Override
    @EntityGraph(attributePaths = {"user", "branch"})
    Page<Barber> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"user", "branch"})
    Optional<Barber> findById(Long id);

    /**
     * Khoá dòng thợ (SELECT ... FOR UPDATE) tới hết transaction. Dùng khi đổi lịch làm của thợ
     * và (sau này) khi đặt lịch (DATABASE.md mục 4.1 bước 1): hai việc này chạy lần lượt,
     * không chen nhau. Nạp kèm branch để kiểm tra giờ mở cửa.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Barber b JOIN FETCH b.branch WHERE b.id = :id")
    Optional<Barber> findByIdForUpdate(@Param("id") Long id);
}
