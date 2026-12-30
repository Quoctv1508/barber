package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.barber.dto.AdminServiceResponse;
import com.example.barber.dto.ServiceRequest;
import com.example.barber.entity.SalonService;
import com.example.barber.entity.ServiceCategory;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.SalonServiceRepository;
import com.example.barber.repository.ServiceCategoryRepository;

@ExtendWith(MockitoExtension.class)
class AdminCatalogServiceTest {

    @Mock SalonServiceRepository salonServiceRepository;
    @Mock ServiceCategoryRepository serviceCategoryRepository;
    @InjectMocks AdminCatalogService adminCatalogService;

    private static ServiceCategory category(long id, String name) {
        ServiceCategory c = new ServiceCategory();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private static ServiceRequest req(Long categoryId) {
        return new ServiceRequest(categoryId, "  Cắt tóc nam  ", "  ", new BigDecimal("100000"), 30, "");
    }

    private void saveReturnsArgument() {
        when(salonServiceRepository.saveAndFlush(any(SalonService.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void create_trimsNameAndStoresBlankAsNull() {
        when(serviceCategoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "Cắt tóc")));
        saveReturnsArgument();

        AdminServiceResponse res = adminCatalogService.createService(req(1L));

        assertThat(res.name()).isEqualTo("Cắt tóc nam");
        assertThat(res.description()).isNull();
        assertThat(res.imageUrl()).isNull();
        assertThat(res.categoryId()).isEqualTo(1L);
        assertThat(res.categoryName()).isEqualTo("Cắt tóc");
        assertThat(res.price()).isEqualByComparingTo("100000");
        assertThat(res.active()).isTrue();
    }

    @Test
    void create_withoutCategory_isAllowed() {
        saveReturnsArgument();

        AdminServiceResponse res = adminCatalogService.createService(req(null));

        assertThat(res.categoryId()).isNull();
        assertThat(res.categoryName()).isNull();
        verify(serviceCategoryRepository, never()).findById(any());
    }

    @Test
    void create_unknownCategory_throwsInvalidFieldAndSavesNothing() {
        when(serviceCategoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminCatalogService.createService(req(99L)))
                .isInstanceOf(InvalidFieldException.class)
                .hasMessage("Nhóm dịch vụ không tồn tại")
                .extracting("fieldErrors").isEqualTo(java.util.Map.of("categoryId", "Nhóm dịch vụ không tồn tại"));
        verify(salonServiceRepository, never()).saveAndFlush(any());
    }

    @Test
    void create_normalizesPriceScale() {
        saveReturnsArgument();
        ServiceRequest r = new ServiceRequest(null, "Gội", null, new BigDecimal("1E+5"), 15, null);

        AdminServiceResponse res = adminCatalogService.createService(r);

        assertThat(res.price().scale()).isZero();
        assertThat(res.price().toPlainString()).isEqualTo("100000");
    }

    @Test
    void update_notFound_throws() {
        when(salonServiceRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> adminCatalogService.updateService(5L, req(null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy dịch vụ");
    }

    @Test
    void update_canRemoveCategory() {
        SalonService existing = new SalonService();
        existing.setId(5L);
        existing.setCategory(category(1L, "Cắt tóc"));
        when(salonServiceRepository.findById(5L)).thenReturn(Optional.of(existing));
        saveReturnsArgument();

        AdminServiceResponse res = adminCatalogService.updateService(5L, req(null));

        assertThat(res.categoryId()).isNull();
        assertThat(res.name()).isEqualTo("Cắt tóc nam");
    }

    @Test
    void setActive_turnsServiceOffAndOn() {
        SalonService existing = new SalonService();
        existing.setId(5L);
        when(salonServiceRepository.findById(5L)).thenReturn(Optional.of(existing));
        saveReturnsArgument();

        assertThat(adminCatalogService.setActive(5L, false).active()).isFalse();
        assertThat(adminCatalogService.setActive(5L, true).active()).isTrue();
    }

    @Test
    void getCategories_mapsInRepositoryOrder() {
        when(serviceCategoryRepository.findAllByOrderBySortOrderAscIdAsc())
                .thenReturn(List.of(category(2L, "Hoá chất"), category(1L, "Cắt tóc")));

        assertThat(adminCatalogService.getCategories())
                .extracting("name").containsExactly("Hoá chất", "Cắt tóc");
    }
}
