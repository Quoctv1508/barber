package com.example.barber.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.dto.PageResponse;
import com.example.barber.dto.UserCreateRequest;
import com.example.barber.dto.UserResponse;
import com.example.barber.dto.UserUpdateRequest;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.exception.AlreadyExistsException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;


    @Transactional (readOnly = true)
    public PageResponse<UserResponse> getUsers(int page, int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<UserResponse> result =  userRepository.findAll(pageable).map(UserResponse::from);
        return PageResponse.from(result);
    }

    @Transactional
    public UserResponse registerUser(UserCreateRequest u){
        checkDuplicate(u.phone(), u.email());
        User user = User.builder()
                .fullName(u.fullName().trim())
                .phone(u.phone())
                .email(blankToNull(u.email()))
                .passwordHash(passwordEncoder.encode(u.password()))
                .role(Role.CUSTOMER) // khách tự đăng ký luôn là CUSTOMER
                .build();
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponse findById(Long id){
        return UserResponse.from(getUserOrThrow(id));
    }

    // Cập nhật hồ sơ: chỉ fullName, email, avatarUrl.
    // phone (dùng để đăng nhập), role, is_active, password đổi qua luồng riêng.
    @Transactional
    public UserResponse updateUser(Long id, UserUpdateRequest req) {
        User user = getUserOrThrow(id);

        String email = blankToNull(req.email());
        if (email != null && userRepository.existsByEmailAndIdNot(email, id)) {
            throw new AlreadyExistsException("email", "Email đã được sử dụng");
        }

        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setAvatarUrl(blankToNull(req.avatarUrl()));

        // saveAndFlush để @UpdateTimestamp và ràng buộc UNIQUE được áp dụng ngay
        return UserResponse.from(userRepository.saveAndFlush(user));
    }

    private User getUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy user"));
    }

    

    private void checkDuplicate(String phone, String email) {
        if (userRepository.existsByPhone(phone)) {
            throw new AlreadyExistsException("phone","Số điện thoại đã được đăng ký");
        }
        String e = blankToNull(email);
        if (e != null && userRepository.existsByEmail(e)) {
            throw new AlreadyExistsException("email","Email đã được sử dụng");
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

}
