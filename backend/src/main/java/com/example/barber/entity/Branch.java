package com.example.barber.entity;

import java.time.LocalDateTime;
import java.time.LocalTime;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity 
@Table(name = "branches")
@Getter 
@Setter 
@NoArgsConstructor 
public class Branch {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column (nullable = false, length = 150)
    private String name;

    @Column(nullable = false)
    private String address;

    private String phone;

    @Column(name = "open_time", nullable = false)
    private LocalTime openTime;

    @Column(name = "close_time", nullable = false)
    private LocalTime closeTime;

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;

    @CreationTimestamp 
    @Column(name = "created_at", nullable = false, updatable = false)
    private  LocalDateTime createdAt;

}
