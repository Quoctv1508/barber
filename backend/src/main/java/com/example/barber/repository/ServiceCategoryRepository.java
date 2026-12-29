package com.example.barber.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.barber.entity.ServiceCategory;

public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, Long> {

    List<ServiceCategory> findAllByOrderBySortOrderAscIdAsc();
}
