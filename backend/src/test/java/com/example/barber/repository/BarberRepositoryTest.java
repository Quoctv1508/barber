package com.example.barber.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.TestcontainersConfiguration;
import com.example.barber.entity.Barber;
import com.example.barber.entity.Branch;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;

import jakarta.persistence.EntityManager;

// Chạy trên MySQL thật (Testcontainers). @Transactional: mỗi test rollback, không để lại dữ liệu.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=" + TestcontainersConfiguration.TEST_JWT_SECRET)
@Transactional
class BarberRepositoryTest {

    @Autowired BarberRepository barberRepository;
    @Autowired BranchRepository branchRepository;
    @Autowired UserRepository userRepository;
    @Autowired EntityManager em;

    private Barber newBarber(String phone) {
        User user = userRepository.save(User.builder()
                .fullName("Thợ " + phone).phone(phone)
                .passwordHash("$2a$10$hash").role(Role.BARBER).build());
        Barber barber = new Barber();
        barber.setUser(user);
        barber.setBranch(branchRepository.findAll().get(0));
        barber.setBio("Chuyên fade");
        barber.setExperienceYears(5);
        return barber;
    }

    @Test
    void defaultBranch_isSeededByV3() {
        Branch branch = branchRepository.findAll().get(0);

        assertThat(branch.getName()).isEqualTo("Chi nhánh chính");
        assertThat(branch.getOpenTime()).hasToString("08:00");
        assertThat(branch.getCloseTime()).hasToString("21:00");
        assertThat(branch.getActive()).isTrue();
    }

    @Test
    void save_appliesDefaults() {
        Barber saved = barberRepository.saveAndFlush(newBarber("0900000001"));
        em.clear();

        Barber found = barberRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getActive()).isTrue();
        assertThat(found.getRatingAvg()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(found.getRatingCount()).isZero();
        assertThat(found.getExperienceYears()).isEqualTo(5);
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    void findById_loadsUserAndBranchWithoutLazyQuery() {
        Barber saved = barberRepository.saveAndFlush(newBarber("0900000002"));
        em.clear();

        Barber found = barberRepository.findById(saved.getId()).orElseThrow();
        // @EntityGraph: user và branch đã nạp sẵn, không phải proxy chưa khởi tạo
        assertThat(Hibernate.isInitialized(found.getUser())).isTrue();
        assertThat(Hibernate.isInitialized(found.getBranch())).isTrue();
        assertThat(found.getUser().getPhone()).isEqualTo("0900000002");
    }

    @Test
    void findAllPaged_loadsUserAndBranch() {
        barberRepository.saveAndFlush(newBarber("0900000003"));
        em.clear();

        var page = barberRepository.findAll(PageRequest.of(0, 10));
        assertThat(page.getContent()).isNotEmpty();
        page.getContent().forEach(b -> {
            assertThat(Hibernate.isInitialized(b.getUser())).isTrue();
            assertThat(Hibernate.isInitialized(b.getBranch())).isTrue();
        });
    }

    @Test
    void sameUserTwice_violatesUniqueUserId() {
        Barber first = barberRepository.saveAndFlush(newBarber("0900000004"));

        Barber second = new Barber();
        second.setUser(first.getUser());
        second.setBranch(first.getBranch());

        assertThatThrownBy(() -> barberRepository.saveAndFlush(second))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
