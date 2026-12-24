package com.example.barber.dto;

import java.time.LocalDateTime;

// Refresh token KHÔNG nằm ở đây: nó được gửi qua cookie HttpOnly "refresh_token".
public record LoginResponse(
    String accessToken,
    String tokenType,          // luôn "Bearer"
    LocalDateTime expiresAt,   // giờ VN, hạn của access token
    UserResponse user
) {
}
