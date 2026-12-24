package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.barber.dto.LoginRequest;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.repository.UserRepository;
import com.example.barber.security.JwtService;
import com.example.barber.security.JwtService.IssuedToken;
import com.example.barber.service.AuthService.AuthResult;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtService jwtService;
    AuthService authService;

    // Đồng hồ cố định theo giờ VN (giống bean Clock của BookingConfig)
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-09T02:45:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"));

    private User user;

    // 2026-12-09T03:00:00Z = 10:00 giờ VN
    // Có phần lẻ của giây giống token thật -> response phải cắt còn đúng giây
    private final Instant accessExp = Instant.parse("2026-12-09T03:00:00.640336Z");

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, clock, jwtService);
        user = User.builder().id(1L).fullName("Nguyen Van A").phone("0912345678")
                .passwordHash("$hash").role(Role.CUSTOMER).build();
    }

    private void stubTokens() {
        when(jwtService.createAccessToken(user)).thenReturn(new IssuedToken("access-jwt", accessExp));
        when(jwtService.createRefreshToken(user)).thenReturn(new IssuedToken("refresh-jwt", accessExp));
    }

    @Test
    void login_success_returnsTokensAndUser() {
        when(userRepository.findByPhone("0912345678")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret1", "$hash")).thenReturn(true);
        stubTokens();

        AuthResult result = authService.login(new LoginRequest(" 0912345678 ", "secret1"));

        assertThat(result.body().accessToken()).isEqualTo("access-jwt");
        assertThat(result.body().tokenType()).isEqualTo("Bearer");
        assertThat(result.body().expiresAt()).isEqualTo(LocalDateTime.of(2026, 12, 9, 10, 0, 0));
        assertThat(result.body().user().id()).isEqualTo(1L);
        assertThat(result.refreshToken().value()).isEqualTo("refresh-jwt");
    }

    @Test
    void login_wrongPassword_throwsBadCredentials() {
        when(userRepository.findByPhone("0912345678")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("0912345678", "wrong")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage(AuthService.BAD_CREDENTIALS);
        verify(jwtService, never()).createAccessToken(any());
    }

    @Test
    void login_unknownPhone_throwsSameErrorAsWrongPassword() {
        when(userRepository.findByPhone("0999999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("0999999999", "secret1")))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage(AuthService.BAD_CREDENTIALS);
    }

    @Test
    void login_inactiveUser_throwsDisabled() {
        user.setActive(false);
        when(userRepository.findByPhone("0912345678")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret1", "$hash")).thenReturn(true);

        assertThatThrownBy(() -> authService.login(new LoginRequest("0912345678", "secret1")))
                .isInstanceOf(DisabledException.class);
        verify(jwtService, never()).createAccessToken(any());
    }

    @Test
    void refresh_validToken_issuesNewTokens() {
        when(jwtService.parseRefreshToken("old-refresh")).thenReturn(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        stubTokens();

        AuthResult result = authService.refresh("old-refresh");

        assertThat(result.body().accessToken()).isEqualTo("access-jwt");
        assertThat(result.refreshToken().value()).isEqualTo("refresh-jwt");
    }

    @Test
    void refresh_missingCookie_throwsBadCredentials() {
        assertThatThrownBy(() -> authService.refresh(null)).isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> authService.refresh(" ")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_invalidToken_propagatesBadCredentials() {
        when(jwtService.parseRefreshToken("bad"))
                .thenThrow(new BadCredentialsException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"));

        assertThatThrownBy(() -> authService.refresh("bad")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_userDeleted_throwsBadCredentials() {
        when(jwtService.parseRefreshToken("r")).thenReturn(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh("r")).isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void refresh_userDisabledAfterLogin_throwsDisabled() {
        user.setActive(false);
        when(jwtService.parseRefreshToken("r")).thenReturn(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.refresh("r")).isInstanceOf(DisabledException.class);
    }
}
