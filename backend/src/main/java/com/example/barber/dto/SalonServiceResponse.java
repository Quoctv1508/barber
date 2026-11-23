package com.example.barber.dto;

import java.math.BigDecimal;

import com.example.barber.entity.SalonService;

public record SalonServiceResponse(
    Long id,
    Long categoryId,
    String categoryName,
    String name,
    String description,
    BigDecimal price,
    Integer durationMinutes,
    String imageUrl
) {
    public static SalonServiceResponse from(SalonService s){
        return new SalonServiceResponse(
            s.getId(),
            s.getCategory() != null ? s.getCategory().getId() : null,
            s.getCategory() != null ? s.getCategory().getName() : null,
            s.getName(),
            s.getDescription(),
            s.getPrice(),
            s.getDurationMinutes(),
            s.getImageUrl()
        );
    }
}