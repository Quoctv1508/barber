package com.example.barber.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.barber.entity.Branch;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    // MVP chỉ có 1 chi nhánh: chi nhánh đang hoạt động có id nhỏ nhất (V3 seed)
    Optional<Branch> findFirstByActiveTrueOrderByIdAsc();
}
