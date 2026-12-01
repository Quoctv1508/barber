package com.example.barber.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.config.SecurityConfig;
import com.example.barber.dto.PageResponse;
import com.example.barber.dto.UserCreateRequest;
import com.example.barber.dto.UserRespone;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.exception.EmailAlreadyExistsException;
import com.example.barber.exception.PhoneAlreadyExistsException;
import com.example.barber.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service 
@RequiredArgsConstructor 
public class UserService {

    private final UserRepository userRepository;
    private final SecurityConfig securityConfig;


    @Transactional (readOnly = true)
    public PageResponse<UserRespone> getUsers(int page, int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        Page<UserRespone> result =  userRepository.findAll(pageable).map(UserRespone::from);
        return PageResponse.from(result);
    }

    @Transactional
    public UserRespone registerUser(UserCreateRequest u){
        checkDuplicate(u.phone(), u.email());
        User user = User.builder()
                .fullName(u.fullName().trim())
                .phone(u.phone())
                .email(blankToNull(u.email()))
                .passwordHash(securityConfig.passwordEncoder().encode(u.password()))
                .role(Role.CUSTOMER) // khách tự đăng ký luôn là CUSTOMER
                .build();
        return UserRespone.from(userRepository.save(user));
    }

    private void checkDuplicate(String phone, String email) {
        if (userRepository.existsByPhone(phone)) {
            throw new PhoneAlreadyExistsException("Số điện thoại đã được đăng ký");
        }
        String e = blankToNull(email);
        if (e != null && userRepository.existsByEmail(e)) {
            throw new EmailAlreadyExistsException("Email đã được sử dụng");
        }
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

}
