package com.example.barber.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.barber.entity.Barber;

public interface BarberRepository extends JpaRepository<Barber, Long> {

    // Nạp kèm user + branch trong 1 query -> map sang DTO không bị N+1
    @Override
    @EntityGraph(attributePaths = {"user", "branch"})
    Page<Barber> findAll(Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"user", "branch"})
    Optional<Barber> findById(Long id);
}
