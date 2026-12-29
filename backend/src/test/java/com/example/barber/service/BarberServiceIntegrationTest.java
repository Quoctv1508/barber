package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.TestcontainersConfiguration;
import com.example.barber.dto.AdminBarberResponse;
import com.example.barber.dto.BarberCreateRequest;
import com.example.barber.dto.LoginRequest;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.repository.BarberRepository;
import com.example.barber.repository.UserRepository;

// Luồng thật trên MySQL (Testcontainers): tạo thợ, trùng SĐT, khoá chặn đăng nhập. Mỗi test rollback.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=" + TestcontainersConfiguration.TEST_JWT_SECRET)
@Transactional
class BarberServiceIntegrationTest {

    @Autowired BarberService barberService;
    @Autowired AuthService authService;
    @Autowired UserRepository userRepository;
    @Autowired BarberRepository barberRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private static BarberCreateRequest req(String phone) {
        return new BarberCreateRequest("Thợ Tích Hợp", phone, null, "secret1", null, "Fade", 2);
    }

    @Test
    void create_persistsBarberAccountWithHashedPassword() {
        AdminBarberResponse res = barberService.createBarber(req("0922222221"));

        User user = userRepository.findById(res.userId()).orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.BARBER);
        assertThat(user.getPasswordHash()).isNotEqualTo("secret1");
        assertThat(passwordEncoder.matches("secret1", user.getPasswordHash())).isTrue();
        assertThat(res.branchName()).isEqualTo("Chi nhánh chính");
        assertThat(res.active()).isTrue();
    }

    @Test
    void create_duplicatePhone_returnsConflictAndAddsNoBarber() {
        barberService.createBarber(req("0922222222"));
        long barbersBefore = barberRepository.count();

        assertThatThrownBy(() -> barberService.createBarber(req("0922222222")))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessage("Số điện thoại đã được đăng ký");
        assertThat(barberRepository.count()).isEqualTo(barbersBefore);
    }

    @Test
    void lockedBarber_cannotLogin_unlockRestoresLogin() {
        AdminBarberResponse res = barberService.createBarber(req("0922222223"));
        LoginRequest login = new LoginRequest("0922222223", "secret1");
        assertThat(authService.login(login).body().user().role()).isEqualTo(Role.BARBER);

        barberService.setActive(res.id(), false);
        assertThatThrownBy(() -> authService.login(login)).isInstanceOf(DisabledException.class);
        assertThat(barberService.getBarber(res.id()).active()).isFalse();

        barberService.setActive(res.id(), true);
        assertThat(authService.login(login).body().user().id()).isEqualTo(res.userId());
    }
}
