package com.example.barber.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import com.example.barber.TestcontainersConfiguration;
import com.example.barber.dto.AdminServiceResponse;
import com.example.barber.dto.SalonServiceResponse;
import com.example.barber.dto.ServiceRequest;
import com.example.barber.exception.InvalidFieldException;
import com.example.barber.exception.ResourceNotFoundException;
import com.example.barber.repository.SalonServiceRepository;

// Luồng thật trên MySQL (Testcontainers): thêm, sửa, tắt dịch vụ và ảnh hưởng tới API công khai. Mỗi test rollback.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@TestPropertySource(properties = "app.jwt.secret=" + TestcontainersConfiguration.TEST_JWT_SECRET)
@Transactional
class AdminCatalogServiceIntegrationTest {

    @Autowired AdminCatalogService adminCatalogService;
    @Autowired CatalogService catalogService;
    @Autowired SalonServiceRepository salonServiceRepository;

    private static ServiceRequest req(Long categoryId, String name) {
        return new ServiceRequest(categoryId, name, "Mô tả", new BigDecimal("120000"), 45, null);
    }

    @Test
    void create_persistsWithSeededCategory() {
        AdminServiceResponse res = adminCatalogService.createService(req(1L, "Cắt layer"));

        AdminServiceResponse reloaded = adminCatalogService.getService(res.id());
        assertThat(reloaded.name()).isEqualTo("Cắt layer");
        assertThat(reloaded.categoryName()).isEqualTo("Cắt tóc");
        assertThat(reloaded.price()).isEqualByComparingTo("120000");
        assertThat(reloaded.active()).isTrue();
        assertThat(reloaded.createdAt()).isNotNull();
    }

    @Test
    void create_unknownCategory_addsNothing() {
        long before = salonServiceRepository.count();

        assertThatThrownBy(() -> adminCatalogService.createService(req(9999L, "Không nhóm")))
                .isInstanceOf(InvalidFieldException.class);
        assertThat(salonServiceRepository.count()).isEqualTo(before);
    }

    @Test
    void turnedOffService_isHiddenFromPublicApi_butVisibleToAdmin() {
        AdminServiceResponse res = adminCatalogService.createService(req(null, "Uốn phồng"));
        assertThat(catalogService.getServiceById(res.id()).name()).isEqualTo("Uốn phồng");

        adminCatalogService.setActive(res.id(), false);

        assertThat(catalogService.getActiveServices()).extracting(SalonServiceResponse::id)
                .doesNotContain(res.id());
        assertThatThrownBy(() -> catalogService.getServiceById(res.id()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy dịch vụ");
        assertThat(adminCatalogService.getService(res.id()).active()).isFalse();

        adminCatalogService.setActive(res.id(), true);
        assertThat(catalogService.getServiceById(res.id()).id()).isEqualTo(res.id());
    }

    @Test
    void publicList_orderedByCategorySortOrder_thenName_uncategorizedLast() {
        AdminServiceResponse noCategory = adminCatalogService.createService(req(null, "A không nhóm"));
        AdminServiceResponse firstInCut = adminCatalogService.createService(req(1L, "A cắt đầu tiên"));

        List<SalonServiceResponse> list = catalogService.getActiveServices();

        // Seed: Cắt tóc (1) < Hoá chất (2) < Chăm sóc (3); dịch vụ không nhóm nằm cuối dù tên đứng đầu
        assertThat(list).extracting(SalonServiceResponse::categoryName)
                .containsSubsequence("Cắt tóc", "Hoá chất", "Chăm sóc");
        assertThat(list.get(0).id()).isEqualTo(firstInCut.id());
        assertThat(list.get(list.size() - 1).id()).isEqualTo(noCategory.id());
        assertThat(list.stream().filter(s -> "Hoá chất".equals(s.categoryName())).map(SalonServiceResponse::name))
                .containsExactly("Nhuộm", "Uốn");
    }

    @Test
    void categories_seededInSortOrder() {
        assertThat(adminCatalogService.getCategories()).extracting("name")
                .startsWith("Cắt tóc", "Hoá chất", "Chăm sóc");
    }
}
