package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.barber.dto.UserResponse;
import com.example.barber.dto.UserUpdateRequest;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceUpdateTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User existing;

    @BeforeEach
    void setUp() {
        existing = User.builder()
                .id(1L)
                .fullName("Nguyen Van A")
                .phone("0912345678")
                .email("old@mail.com")
                .passwordHash("hash")
                .role(Role.CUSTOMER)
                .avatarUrl("https://img.com/old.png")
                .build();
    }

    @Test
    void update_success_changesProfileFields() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmailAndIdNot("new@mail.com", 1L)).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse res = userService.updateUser(1L,
                new UserUpdateRequest("  Tran Van B  ", " new@mail.com ", "https://img.com/new.png"));

        assertThat(res.fullName()).isEqualTo("Tran Van B");
        assertThat(res.email()).isEqualTo("new@mail.com");
        assertThat(res.avatarUrl()).isEqualTo("https://img.com/new.png");
        // Các field không được sửa qua API này phải giữ nguyên
        assertThat(res.phone()).isEqualTo("0912345678");
        assertThat(res.role()).isEqualTo(Role.CUSTOMER);
        assertThat(existing.getPasswordHash()).isEqualTo("hash");
        assertThat(res.active()).isTrue();
    }

    @Test
    void update_blankEmailAndAvatar_becomeNull_andSkipDuplicateCheck() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse res = userService.updateUser(1L, new UserUpdateRequest("Nguyen Van A", "   ", null));

        assertThat(res.email()).isNull();
        assertThat(res.avatarUrl()).isNull();
        verify(userRepository, never()).existsByEmailAndIdNot(anyString(), anyLong());
    }

    @Test
    void update_keepSameEmail_isAllowed() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        // Email của chính user này -> existsByEmailAndIdNot trả false
        when(userRepository.existsByEmailAndIdNot("old@mail.com", 1L)).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse res = userService.updateUser(1L,
                new UserUpdateRequest("Nguyen Van A", "old@mail.com", null));

        assertThat(res.email()).isEqualTo("old@mail.com");
    }

    @Test
    void update_emailUsedByOtherUser_throwsAlreadyExists() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmailAndIdNot("taken@mail.com", 1L)).thenReturn(true);

        assertThatThrownBy(() -> userService.updateUser(1L,
                new UserUpdateRequest("Nguyen Van A", "taken@mail.com", null)))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("field").isEqualTo("email");

        verify(userRepository, never()).saveAndFlush(any());
        assertThat(existing.getEmail()).isEqualTo("old@mail.com");
    }

    @Test
    void update_userNotFound_throwsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateUser(99L,
                new UserUpdateRequest("Nguyen Van A", null, null)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).saveAndFlush(any());
    }
}
