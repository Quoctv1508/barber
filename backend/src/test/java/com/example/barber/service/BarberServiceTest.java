package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.barber.dto.AdminBarberResponse;
import com.example.barber.dto.BarberCreateRequest;
import com.example.barber.dto.BarberUpdateRequest;
import com.example.barber.dto.UserUpdateRequest;
import com.example.barber.entity.Barber;
import com.example.barber.entity.Branch;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.BarberRepository;
import com.example.barber.repository.BranchRepository;

@ExtendWith(MockitoExtension.class)
class BarberServiceTest {

    @Mock BarberRepository barberRepository;
    @Mock BranchRepository branchRepository;
    @Mock UserService userService;
    @InjectMocks BarberService barberService;

    private Branch branch;
    private User user;

    @BeforeEach
    void setUp() {
        branch = new Branch();
        branch.setId(1L);
        branch.setName("Chi nhánh chính");
        user = User.builder().id(10L).fullName("Thợ A").phone("0911111111")
                .passwordHash("$hash").role(Role.BARBER).build();
    }

    private Barber barber() {
        Barber b = new Barber();
        b.setId(5L);
        b.setUser(user);
        b.setBranch(branch);
        b.setExperienceYears(3);
        return b;
    }

    private static BarberCreateRequest createReq() {
        return new BarberCreateRequest(" Thợ A ", "0911111111", "a@mail.com", "secret1",
                null, "  Chuyên fade  ", 3);
    }

    @Test
    void create_makesBarberAccountInDefaultBranch() {
        when(branchRepository.findFirstByActiveTrueOrderByIdAsc()).thenReturn(Optional.of(branch));
        when(userService.createAccount(" Thợ A ", "0911111111", "a@mail.com", "secret1", null, Role.BARBER))
                .thenReturn(user);
        when(barberRepository.saveAndFlush(any(Barber.class))).thenAnswer(inv -> {
            Barber b = inv.getArgument(0);
            b.setId(5L);
            return b;
        });

        AdminBarberResponse res = barberService.createBarber(createReq());

        ArgumentCaptor<Barber> saved = ArgumentCaptor.forClass(Barber.class);
        verify(barberRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getUser()).isSameAs(user);
        assertThat(saved.getValue().getBranch()).isSameAs(branch);
        assertThat(saved.getValue().getBio()).isEqualTo("Chuyên fade");
        assertThat(saved.getValue().getActive()).isTrue();
        assertThat(res.id()).isEqualTo(5L);
        assertThat(res.userId()).isEqualTo(10L);
        assertThat(res.branchName()).isEqualTo("Chi nhánh chính");
    }

    @Test
    void create_withoutActiveBranch_failsBeforeCreatingAccount() {
        when(branchRepository.findFirstByActiveTrueOrderByIdAsc()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> barberService.createBarber(createReq()))
                .isInstanceOf(IllegalStateException.class);
        verify(userService, never()).createAccount(any(), any(), any(), any(), any(), any());
    }

    @Test
    void create_duplicatePhone_propagatesConflictAndSavesNoBarber() {
        when(branchRepository.findFirstByActiveTrueOrderByIdAsc()).thenReturn(Optional.of(branch));
        when(userService.createAccount(any(), any(), any(), any(), any(), eq(Role.BARBER)))
                .thenThrow(new AlreadyExistsException("phone", "Số điện thoại đã được đăng ký"));

        assertThatThrownBy(() -> barberService.createBarber(createReq()))
                .isInstanceOf(AlreadyExistsException.class);
        verify(barberRepository, never()).saveAndFlush(any());
    }

    @Test
    void update_changesUserFieldsViaUserServiceAndBarberFields() {
        Barber b = barber();
        when(barberRepository.findById(5L)).thenReturn(Optional.of(b));
        when(barberRepository.saveAndFlush(b)).thenReturn(b);

        barberService.updateBarber(5L, new BarberUpdateRequest("Thợ B", "b@mail.com", null, "   ", 7));

        verify(userService).updateUser(10L, new UserUpdateRequest("Thợ B", "b@mail.com", null));
        assertThat(b.getBio()).isNull(); // chuỗi trắng -> null
        assertThat(b.getExperienceYears()).isEqualTo(7);
    }

    @Test
    void update_notFound_throws404() {
        when(barberRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> barberService.updateBarber(99L,
                new BarberUpdateRequest("X", null, null, null, 0)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void lock_disablesBothBarberAndLogin() {
        Barber b = barber();
        when(barberRepository.findById(5L)).thenReturn(Optional.of(b));
        when(barberRepository.saveAndFlush(b)).thenReturn(b);

        AdminBarberResponse res = barberService.setActive(5L, false);

        assertThat(b.getActive()).isFalse();
        assertThat(user.isActive()).isFalse();
        assertThat(res.active()).isFalse();
    }

    @Test
    void unlock_enablesBothBarberAndLogin() {
        Barber b = barber();
        b.setActive(false);
        user.setActive(false);
        when(barberRepository.findById(5L)).thenReturn(Optional.of(b));
        when(barberRepository.saveAndFlush(b)).thenReturn(b);

        barberService.setActive(5L, true);

        assertThat(b.getActive()).isTrue();
        assertThat(user.isActive()).isTrue();
    }
}
