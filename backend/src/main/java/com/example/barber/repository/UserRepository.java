package com.example.barber.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.barber.entity.User;


public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByPhone(String phone);
    boolean existsByEmail(String email);

  
}