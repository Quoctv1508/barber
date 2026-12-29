package com.example.barber.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.dto.AdminBarberResponse;
import com.example.barber.dto.BarberCreateRequest;
import com.example.barber.dto.BarberUpdateRequest;
import com.example.barber.dto.PageResponse;
import com.example.barber.dto.UserUpdateRequest;
import com.example.barber.entity.Barber;
import com.example.barber.entity.Branch;
import com.example.barber.entity.Role;
import com.example.barber.entity.User;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.BarberRepository;
import com.example.barber.repository.BranchRepository;

import lombok.RequiredArgsConstructor;

// Quản lý thợ cho admin (DATABASE.md mục 3.3, 4.6: chỉ ADMIN). Không xoá cứng: khoá bằng is_active.
@Service
@RequiredArgsConstructor
public class BarberService {

    private final BarberRepository barberRepository;
    private final BranchRepository branchRepository;
    private final UserService userService;

    @Transactional(readOnly = true)
    public PageResponse<AdminBarberResponse> getBarbers(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        return PageResponse.from(barberRepository.findAll(pageable).map(AdminBarberResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminBarberResponse getBarber(Long id) {
        return AdminBarberResponse.from(getBarberOrThrow(id));
    }

    // Tạo user role BARBER + dòng barbers trong cùng 1 transaction: lỗi ở bước nào cũng không để lại user lẻ
    @Transactional
    public AdminBarberResponse createBarber(BarberCreateRequest req) {
        Branch branch = branchRepository.findFirstByActiveTrueOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Chưa có chi nhánh nào đang hoạt động"));
        User user = userService.createAccount(req.fullName(), req.phone(), req.email(), req.password(),
                req.avatarUrl(), Role.BARBER);

        Barber barber = new Barber();
        barber.setUser(user);
        barber.setBranch(branch);
        barber.setBio(blankToNull(req.bio()));
        barber.setExperienceYears(req.experienceYears());
        return AdminBarberResponse.from(barberRepository.saveAndFlush(barber));
    }


    @Transactional
    public AdminBarberResponse updateBarber(Long id, BarberUpdateRequest req) {
        Barber barber = getBarberOrThrow(id);
        // Họ tên, email (kiểm tra trùng), ảnh nằm ở users -> dùng lại luồng sửa user
        userService.updateUser(barber.getUser().getId(),
                new UserUpdateRequest(req.fullName(), req.email(), req.avatarUrl()));

        barber.setBio(blankToNull(req.bio()));
        barber.setExperienceYears(req.experienceYears());
        return AdminBarberResponse.from(barberRepository.saveAndFlush(barber));
    }

    /**
     * Khoá (false) / mở khoá (true): đổi cả barbers.is_active (không nhận lịch mới)
     * và users.is_active (không đăng nhập, không refresh được phiên).
     */
    @Transactional
    public AdminBarberResponse setActive(Long id, boolean active) {
        Barber barber = getBarberOrThrow(id);
        barber.setActive(active);
        barber.getUser().setActive(active);
        return AdminBarberResponse.from(barberRepository.saveAndFlush(barber));
    }

    private Barber getBarberOrThrow(Long id) {
        return barberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy thợ"));
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
