package com.example.barber.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.barber.entity.Branch;

public interface BranchRepository extends JpaRepository<Branch, Long> {

    
}
