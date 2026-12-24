package com.example.barber.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.barber.entity.User;


public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByPhone(String phone);

    boolean existsByPhone(String phone);
    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}