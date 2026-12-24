package com.example.barber.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.dto.LoginRequest;
import com.example.barber.dto.LoginResponse;
import com.example.barber.dto.UserResponse;
import com.example.barber.entity.User;
import com.example.barber.repository.UserRepository;
import com.example.barber.security.JwtService;
import com.example.barber.security.JwtService.IssuedToken;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    static final String BAD_CREDENTIALS = "Số điện thoại hoặc mật khẩu không đúng";
    static final String DISABLED = "Tài khoản đã bị vô hiệu hoá";

    /** Kết quả cho controller: body trả về + refresh token để đặt vào cookie. */
    public record AuthResult(LoginResponse body, IssuedToken refreshToken) {}

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock; // theo booking.zone (BookingConfig)
    private final JwtService jwtService;

    @Transactional(readOnly = true)
    public AuthResult login(LoginRequest req) {
        // Sai phone hay sai mật khẩu đều trả cùng 1 lỗi -> không lộ số nào đã đăng ký
        User user = userRepository.findByPhone(req.phone().trim())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException(BAD_CREDENTIALS));
        if (!user.isActive()) {
            throw new DisabledException(DISABLED);
        }
        return issueTokens(user);
    }

    /** Đổi refresh token (cookie) lấy access token mới; refresh token cũng được cấp lại. */
    @Transactional(readOnly = true)
    public AuthResult refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BadCredentialsException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
        }
        Long userId = jwtService.parseRefreshToken(refreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"));
        if (!user.isActive()) {
            throw new DisabledException(DISABLED);
        }
        return issueTokens(user);
    }

    private AuthResult issueTokens(User user) {
        IssuedToken access = jwtService.createAccessToken(user);
        IssuedToken refresh = jwtService.createRefreshToken(user);
        LoginResponse body = new LoginResponse(
                access.value(),
                "Bearer",
                // Cắt phần lẻ của giây -> đúng định dạng YYYY-MM-DDTHH:mm:ss
                LocalDateTime.ofInstant(access.expiresAt(), clock.getZone()).truncatedTo(ChronoUnit.SECONDS),
                UserResponse.from(user));
        return new AuthResult(body, refresh);
    }
}
