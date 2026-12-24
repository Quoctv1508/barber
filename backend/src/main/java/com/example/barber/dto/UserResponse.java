package com.example.barber.dto;

import java.time.LocalDateTime;

import com.example.barber.entity.Role;
import com.example.barber.entity.User;

public record UserResponse (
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
  public static UserResponse from(User u){
        return new UserResponse(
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
