package com.example.barber.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.barber.dto.SalonServiceResponse;
import com.example.barber.entity.SalonService;

public interface SalonServiceRepository extends JpaRepository<SalonService, Long> {
    @Query("SELECT s FROM SalonService s LEFT JOIN FETCH s.category WHERE s.active = true ")
    List<SalonService> findActiveWithCategory();
    
   @EntityGraph(attributePaths = "category")
    Optional<SalonService> findById(Long id);
}
