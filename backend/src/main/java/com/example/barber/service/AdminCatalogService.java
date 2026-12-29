package com.example.barber.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.dto.AdminServiceResponse;
import com.example.barber.dto.PageResponse;
import com.example.barber.dto.ServiceCategoryResponse;
import com.example.barber.dto.ServiceRequest;
import com.example.barber.entity.SalonService;
import com.example.barber.entity.ServiceCategory;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.SalonServiceRepository;
import com.example.barber.repository.ServiceCategoryRepository;

import lombok.RequiredArgsConstructor;

/**
 * Quản lý dịch vụ cho admin (DATABASE.md mục 3.4, 3.5, 4.6: chỉ ADMIN). Không xoá cứng: tắt bằng is_active.
 * Tắt dịch vụ không ảnh hưởng lịch cũ: appointment_services lưu bản sao tên/giá lúc đặt (mục 3.10).
 */
@Service
@RequiredArgsConstructor
public class AdminCatalogService {

    private final SalonServiceRepository salonServiceRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;

    @Transactional(readOnly = true)
    public PageResponse<AdminServiceResponse> getServices(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        return PageResponse.from(salonServiceRepository.findAll(pageable).map(AdminServiceResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminServiceResponse getService(Long id) {
        return AdminServiceResponse.from(getServiceOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<ServiceCategoryResponse> getCategories() {
        return serviceCategoryRepository.findAllByOrderBySortOrderAscIdAsc()
                .stream().map(ServiceCategoryResponse::from).toList();
    }

    @Transactional
    public AdminServiceResponse createService(ServiceRequest req) {
        SalonService service = new SalonService();
        apply(service, req);
        return AdminServiceResponse.from(salonServiceRepository.saveAndFlush(service));
    }

    @Transactional
    public AdminServiceResponse updateService(Long id, ServiceRequest req) {
        SalonService service = getServiceOrThrow(id);
        apply(service, req);
        return AdminServiceResponse.from(salonServiceRepository.saveAndFlush(service));
    }

    // Tắt (false) / bật lại (true). Dịch vụ tắt không hiện ở GET /api/services và không đặt lịch được.
    @Transactional
    public AdminServiceResponse setActive(Long id, boolean active) {
        SalonService service = getServiceOrThrow(id);
        service.setActive(active);
        return AdminServiceResponse.from(salonServiceRepository.saveAndFlush(service));
    }

    private void apply(SalonService service, ServiceRequest req) {
        service.setCategory(findCategory(req.categoryId()));
        service.setName(req.name().trim());
        service.setDescription(blankToNull(req.description()));
        // @Digits(fraction = 0) đã chặn số lẻ; setScale(0) chuẩn hoá vd 1E+5 -> 100000
        service.setPrice(req.price().setScale(0));
        service.setDurationMinutes(req.durationMinutes());
        service.setImageUrl(blankToNull(req.imageUrl()));
    }

    private ServiceCategory findCategory(Long categoryId) {
        if (categoryId == null) return null;
        return serviceCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new InvalidFieldException("categoryId", "Nhóm dịch vụ không tồn tại"));
    }

    private SalonService getServiceOrThrow(Long id) {
        return salonServiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy dịch vụ"));
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }
}
