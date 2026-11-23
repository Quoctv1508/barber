package com.example.barber.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.barber.entity.ServiceCategory;

public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, Long> {

    
}
