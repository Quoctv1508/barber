package com.example.barber.dto;

import java.time.LocalDateTime;

import com.example.barber.entity.Role;
import com.example.barber.entity.User;

public record UserRespone (
    Long id,
    String fullName,
    String phone,
    String email,
    Role role,
    String avatarUrl,
    Boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
){
  public static UserRespone from(User u){
        return new UserRespone(
            u.getId(),
            u.getFullName(),
            u.getPhone(),
            u.getEmail(),
            u.getRole(),
            u.getAvatarUrl(),
            u.isActive(),
            u.getCreatedAt(),
            u.getUpdatedAt()
        );
    }

}
