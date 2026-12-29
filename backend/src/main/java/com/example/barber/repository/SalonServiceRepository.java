package com.example.barber.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.barber.entity.SalonService;

public interface SalonServiceRepository extends JpaRepository<SalonService, Long> {
    @Query("SELECT s FROM SalonService s LEFT JOIN FETCH s.category WHERE s.active = true ")
    List<SalonService> findActiveWithCategory();

    // Admin: xem được cả dịch vụ đã tắt
    @EntityGraph(attributePaths = "category")
    Optional<SalonService> findById(Long id);

    // Công khai: dịch vụ đã tắt coi như không tồn tại
    @EntityGraph(attributePaths = "category")
    Optional<SalonService> findByIdAndActiveTrue(Long id);

    // Danh sách admin có phân trang, gồm cả dịch vụ đã tắt
    @Override
    @EntityGraph(attributePaths = "category")
    Page<SalonService> findAll(Pageable pageable);
}
